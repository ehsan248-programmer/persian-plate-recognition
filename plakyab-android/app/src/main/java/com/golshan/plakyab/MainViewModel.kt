package com.golshan.plakyab

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.golshan.plakyab.data.CityResolver
import com.golshan.plakyab.data.Detection
import com.golshan.plakyab.data.HistoryStore
import com.golshan.plakyab.data.JalaliDate
import com.golshan.plakyab.data.SettingsStore
import com.golshan.plakyab.export.FileExporter
import com.golshan.plakyab.alpr.AlprEngine
import com.golshan.plakyab.ocr.FrameCropper
import com.golshan.plakyab.ocr.PlateParser
import com.golshan.plakyab.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/** کادر نرمال‌شده‌ی یک پلاک: left, top, right, bottom بین ۰ و ۱ */
data class NormBox(val l: Float, val t: Float, val r: Float, val b: Float)

data class PlateBoxes(val id: Long, val items: List<NormBox>)

/** کادر یک پلاک روی عکس واردشده (مختصات نسبت به کل عکس)؛ read=false یعنی پلاک دیده شد ولی با اطمینان خوانده نشد */
class ImportedBox(val l: Float, val t: Float, val r: Float, val b: Float, val read: Boolean)

/** عکس انتخاب‌شده از گالری به‌همراه کادر پلاک‌هایی که توش پیدا شد */
class ImportedImage(val bitmap: Bitmap, val boxes: List<ImportedBox>, val readCount: Int, val newCount: Int)

/** درخواست نمایش یک پلاک روی نقشه: استان (با «استان » اول) و شهرستان (ممکنه خالی باشه) */
data class MapTarget(val province: String, val city: String)

sealed interface ModelStatus {
    data object Loading : ModelStatus
    data object Ready : ModelStatus
    data class Failed(val message: String) : ModelStatus
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsStore = SettingsStore(app)
    private val historyStore = HistoryStore(app)
    private val scanStats = com.golshan.plakyab.data.ScanStats(app)

    // ---------------- وضعیت قابل‌مشاهده توسط UI ----------------
    private val _modelStatus = MutableStateFlow<ModelStatus>(ModelStatus.Loading)
    val modelStatus: StateFlow<ModelStatus> = _modelStatus.asStateFlow()

    /** نتایج همین نشست (تب دوربین) - جدیدترین بالا */
    private val _detections = MutableStateFlow<List<Detection>>(emptyList())
    val detections: StateFlow<List<Detection>> = _detections.asStateFlow()

    /** همه‌ی سوابق ذخیره‌شده (تب سوابق) */
    private val _history = MutableStateFlow(historyStore.load().map { CityResolver.refresh(it) })
    val history: StateFlow<List<Detection>> = _history.asStateFlow()

    private val _themeMode = MutableStateFlow(settingsStore.themeMode)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _wideScan = MutableStateFlow(settingsStore.wideScan)
    val wideScan: StateFlow<Boolean> = _wideScan.asStateFlow()

    private val _sensitivity = MutableStateFlow(settingsStore.sensitivity)
    val sensitivity: StateFlow<Int> = _sensitivity.asStateFlow()

    private val _vibrate = MutableStateFlow(settingsStore.vibrate)
    val vibrate: StateFlow<Boolean> = _vibrate.asStateFlow()

    /** چراغ قوه‌ی دوربین (فلش) */
    private val _torch = MutableStateFlow(false)
    val torch: StateFlow<Boolean> = _torch.asStateFlow()

    fun setTorch(on: Boolean) { _torch.value = on }

    private val _autoZoom = MutableStateFlow(settingsStore.autoZoom)
    val autoZoom: StateFlow<Boolean> = _autoZoom.asStateFlow()
    private val _autoCycle = MutableStateFlow(settingsStore.autoCycle)
    val autoCycle: StateFlow<Boolean> = _autoCycle.asStateFlow()
    /** پلاکی که زوم خودکار الان روش قفل کرده (برای کادر زرد روی دوربین) */
    private val _zoomTarget = MutableStateFlow<NormBox?>(null)
    val zoomTarget: StateFlow<NormBox?> = _zoomTarget.asStateFlow()

    /** کادر پلاک‌های خوانده‌شده در آخرین فریم (۰..۱ نسبت به بخش دیده‌شده) برای رسم روی دوربین */
    private val _boxes = MutableStateFlow(PlateBoxes(0L, emptyList()))
    val boxes: StateFlow<PlateBoxes> = _boxes.asStateFlow()

    private val _zoom = MutableStateFlow(1f)
    val zoom: StateFlow<Float> = _zoom.asStateFlow()

    private val _processing = MutableStateFlow(false)
    val processing: StateFlow<Boolean> = _processing.asStateFlow()

    /** آخرین پلاک جدید (برای نمایش لیبل شناور روی دوربین) */
    private val _latest = MutableStateFlow<Detection?>(null)
    val latest: StateFlow<Detection?> = _latest.asStateFlow()

    private val _importedImage = MutableStateFlow<ImportedImage?>(null)
    val importedImage: StateFlow<ImportedImage?> = _importedImage.asStateFlow()

    private val _importBusy = MutableStateFlow(false)
    val importBusy: StateFlow<Boolean> = _importBusy.asStateFlow()

    private val _mapTarget = MutableStateFlow<MapTarget?>(null)
    val mapTarget: StateFlow<MapTarget?> = _mapTarget.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    // ---------------- وضعیت داخلی پردازش ----------------
    private val busy = AtomicBoolean(false)
    @Volatile private var lastProcessMs = 0L
    @Volatile private var lastFrame: Bitmap? = null
    private val votes = HashMap<String, Int>()

    @Volatile private var alpr: AlprEngine? = null

    init {
        // موتور تشخیص پلاک (YOLO + CNN روی ONNX Runtime)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                alpr = AlprEngine(app)
                _modelStatus.value = ModelStatus.Ready
                // بعد از آماده شدن: گرم‌کردن موتور و بارگذاری جدول‌ها (تب جستجو و نقشه دیگه معطل نمی‌ماند)
                viewModelScope.launch(Dispatchers.Default) {
                    alpr?.warmUp()
                    try {
                        com.golshan.plakyab.data.CityCodes.entries.size
                        CityResolver.allowedLetters("11")
                        com.golshan.plakyab.ui.screens.CountyData.of(app, "تهران")
                        com.golshan.plakyab.ui.screens.CountyData.info(app, "تهران", "تهران")
                    } catch (_: Throwable) {
                    }
                }
            } catch (e: Throwable) {
                Log.e(TAG, "ALPR engine load failed", e)
                _modelStatus.value = ModelStatus.Failed(
                    "مدل تشخیص لود نشد:\n${e.javaClass.simpleName}: ${e.message}"
                )
            }
        }
    }

    // ---------------- تنظیمات ----------------
    fun setThemeMode(m: ThemeMode) {
        settingsStore.themeMode = m
        _themeMode.value = m
    }

    fun setSensitivity(v: Int) {
        val s = v.coerceIn(0, 100)
        settingsStore.sensitivity = s
        _sensitivity.value = s
    }

    fun setVibrate(on: Boolean) {
        settingsStore.vibrate = on
        _vibrate.value = on
        if (on) buzz()    // نمونه‌ی لرزش
    }

    /** آستانه‌ها از روی حساسیت: ۵۰ = همون مقدار قبلی (۰٫۵)، ۱۰۰ = خیلی حساس، ۰ = خیلی سخت‌گیر */
    private fun detThreshold(s: Int) = 0.9f - 0.008f * s
    private fun readThreshold(s: Int) = 0.8f - 0.006f * s

    private val vibrator: Vibrator? by lazy {
        val ctx = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= 31) ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") ctx.getSystemService(Vibrator::class.java)
    }

    private fun buzz() {
        // دو ضربه‌ی کوتاه؛ یک ضربه‌ی ۷۰ میلی‌ثانیه‌ای روی خیلی از گوشی‌ها حس نمی‌شه
        val v = vibrator ?: return
        try {
            if (!v.hasVibrator()) return
            val timings = longArrayOf(0, 60, 40, 90)
            val effect = if (v.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(timings, intArrayOf(0, 255, 0, 255), -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
            v.vibrate(effect)
        } catch (_: Exception) {
        }
    }

    fun setWideScan(on: Boolean) {
        settingsStore.wideScan = on
        _wideScan.value = on
        if (!on) _boxes.value = PlateBoxes(System.nanoTime(), emptyList())
    }

    /** زوم دستی کاربر (پینچ/دکمه): زوم خودکار چند ثانیه صبر می‌کنه */
    fun setZoom(z: Float) {
        zoomJob?.cancel()
        lastManualMs = System.currentTimeMillis()
        autoBase = null
        _zoom.value = z.coerceIn(MIN_ZOOM, MAX_ZOOM)
    }

    /** هماهنگ‌سازی عدد زوم با محدوده‌ی واقعی دوربین (بدون اثر روی زوم خودکار) */
    fun syncZoom(z: Float) {
        _zoom.value = z.coerceIn(MIN_ZOOM, MAX_ZOOM)
    }

    fun setAutoCycle(on: Boolean) {
        settingsStore.autoCycle = on
        _autoCycle.value = on
        if (!on) _zoomTarget.value = null
    }

    // ---- «منطقه‌ی استراحت» (حالت یکی‌یکی): جلوی زوم تکراری روی همون ماشین ----
    // مختصات در «میدان دید بدون زوم» ذخیره می‌شه تا با عوض شدن زوم هم همون ماشین شناخته بشه.
    private class Zone(val cx: Float, val cy: Float, val until: Long)
    private val zones = ArrayList<Zone>()
    private var lastTargetWorld: FloatArray? = null

    private fun worldX(n: Float, z: Float) = 0.5f + (n - 0.5f) / z

    private fun markZone(cx: Float, cy: Float, now: Long) {
        zones.removeAll { it.until < now }
        zones += Zone(cx, cy, now + ZONE_HOLD_MS)
    }

    private fun markLastTargetZone(now: Long) {
        lastTargetWorld?.let { markZone(it[0], it[1], now) }
        lastTargetWorld = null
    }

    private fun inZone(nb: NormBox, now: Long): Boolean {
        if (zones.isEmpty()) return false
        val z = _zoom.value.coerceAtLeast(1f)
        val wx = worldX((nb.l + nb.r) / 2f, z)
        val wy = worldX((nb.t + nb.b) / 2f, z)
        return zones.any { it.until >= now && Math.abs(it.cx - wx) < ZONE_TOL && Math.abs(it.cy - wy) < ZONE_TOL }
    }

    /** زوم نرم (ease-in-out) به مقدار هدف؛ زوم دستی یا هدف تازه اون رو لغو می‌کنه */
    @Volatile private var zoomJob: Job? = null

    private fun animateZoom(to: Float, ms: Long) {
        zoomJob?.cancel()
        val from = _zoom.value
        val dest = to.coerceIn(MIN_ZOOM, MAX_ZOOM)
        if (Math.abs(dest - from) < 0.01f) return
        zoomJob = viewModelScope.launch {
            val t0 = System.currentTimeMillis()
            while (true) {
                val p = ((System.currentTimeMillis() - t0).toFloat() / ms).coerceIn(0f, 1f)
                _zoom.value = from + (dest - from) * (p * p * (3f - 2f * p))
                if (p >= 1f) break
                delay(16)
            }
        }
    }

    fun setAutoZoom(on: Boolean) {
        settingsStore.autoZoom = on
        _autoZoom.value = on
        if (!on) {
            zoomJob?.cancel()
            _zoomTarget.value = null
            autoBase?.let { _zoom.value = it }
            autoBase = null
        }
    }

    // ---------------- زوم خودکار ----------------
    @Volatile private var lastManualMs = 0L
    @Volatile private var autoBase: Float? = null   // زوم قبل از اولین زوم خودکار
    private var lastPlateSeenMs = 0L

    /**
     * [b] کادر پلاک تشخیص‌داده‌شده در فریم فعلی (یا null). اگه پلاک کوچیکه نرم‌نرم زوم می‌کنه
     * (به‌شرطی که پلاک از کادر بیرون نزنه) و اگه چند ثانیه پلاکی نبود آروم برمی‌گرده.
     */
    private var lastProbe: NormBox? = null
    private var probeHits = 0
    private var autoStartMs = 0L
    private var lastVerifiedMs = 0L
    private var cooldownUntil = 0L

    private fun autoZoomStep(verified: NormBox?, probe: NormBox?, all: List<NormBox>, cycle: Boolean = false) {
        val now = System.currentTimeMillis()
        if (now - lastManualMs < MANUAL_HOLD_MS || now < cooldownUntil) return
        if (cycle && zoomJob?.isActive == true) return   // انیمیشن زوم هنوز تموم نشده
        val z = _zoom.value
        val base = autoBase

        // کاندیدِ بدون تأیید OCR (پلاک کوچیک‌تر از اون که خونده بشه): فقط اگه دو فریم پشت‌هم تقریباً همون‌جا بود
        var probeOk: NormBox? = null
        if (probe != null) {
            val lp = lastProbe
            val same = lp != null &&
                Math.abs((lp.l + lp.r) / 2f - (probe.l + probe.r) / 2f) < 0.1f &&
                Math.abs((lp.t + lp.b) / 2f - (probe.t + probe.b) / 2f) < 0.1f
            probeHits = if (same) probeHits + 1 else 0
            if (probeHits >= 1) probeOk = probe
        } else probeHits = 0
        lastProbe = probe

        if (verified != null) lastVerifiedMs = now
        val b = verified ?: probeOk

        // زوم کردیم ولی هیچ پلاکی خونده نشد → کاندید اشتباه بوده؛ برگرد و چند ثانیه امتحان نکن
        if (verified == null && base != null && now - maxOf(autoStartMs, lastVerifiedMs) > PROBE_TIMEOUT_MS) {
            if (cycle) { animateZoom(base, RETURN_MS); markLastTargetZone(now) } else _zoom.value = base
            autoBase = null
            cooldownUntil = now + (if (cycle) CYCLE_PAUSE_MS else COOLDOWN_MS)
            return
        }
        // حالت یکی‌یکی: زوم کردیم ولی بعد از چند ثانیه هنوز ثبت نشده (نور شب، برق چراغ، خوانش ناپایدار)
        // → برگرد و چند ثانیه این ماشین رو رها کن، نه اینکه دوباره و دوباره زوم کنی
        if (cycle && base != null && now - autoStartMs > CYCLE_ATTEMPT_MS) {
            animateZoom(base, RETURN_MS)
            markLastTargetZone(now)
            autoBase = null
            cooldownUntil = now + CYCLE_PAUSE_MS
            return
        }

        if (b == null) {
            if (cycle) {
                if (base != null && now - lastPlateSeenMs > CYCLE_LOST_MS) {
                    animateZoom(base, RETURN_MS)
                    markLastTargetZone(now)
                    autoBase = null
                }
            } else if (base != null && now - lastPlateSeenMs > LOST_MS) {
                val nz = maxOf(base, z * 0.85f)
                _zoom.value = nz
                if (nz <= base + 0.01f) autoBase = null
            }
            return
        }
        lastPlateSeenMs = now
        if (cycle) {
            val zc = z.coerceAtLeast(1f)
            lastTargetWorld = floatArrayOf(worldX((b.l + b.r) / 2f, zc), worldX((b.t + b.b) / 2f, zc))
        }

        val w = (b.r - b.l).coerceAtLeast(0.01f)
        val h = (b.b - b.t).coerceAtLeast(0.01f)
        val cx = (b.l + b.r) / 2f
        val cy = (b.t + b.b) / 2f
        // بیشترین ضریب زومی که پلاک هنوز داخل کادر می‌مونه (زوم دوربین از مرکز تصویره)
        val kFit = minOf(
            0.5f / (Math.abs(cx - 0.5f) + w / 2f),
            0.5f / (Math.abs(cy - 0.5f) + h / 2f)
        ) * 0.92f

        // چند پلاک هم‌زمان: زوم فقط تا جایی که بقیه‌ی پلاک‌های دیده‌شده هم داخل کادر بمونن (و سقف کمتر)
        var fit = kFit
        for (o in all) {
            val ow = (o.r - o.l).coerceAtLeast(0.01f)
            val oh = (o.b - o.t).coerceAtLeast(0.01f)
            val ocx = (o.l + o.r) / 2f
            val ocy = (o.t + o.b) / 2f
            fit = minOf(
                fit,
                0.5f / (Math.abs(ocx - 0.5f) + ow / 2f) * 0.92f,
                0.5f / (Math.abs(ocy - 0.5f) + oh / 2f) * 0.92f
            )
        }
        if (all.size > 1) fit = minOf(fit, MULTI_MAX_ZOOM_RATIO)

        // حالت یکی‌یکی روی هر پلاکی که هنوز ثبت نشده زوم می‌کنه، حتی اگه نسبتاً بزرگ باشه
        val minW = if (cycle) CYCLE_MIN_W else TARGET_MIN_W
        val tgtW = if (cycle) CYCLE_TARGET_W else TARGET_W
        val maxW = if (cycle) CYCLE_MAX_W else TARGET_MAX_W
        var k = 1f
        if (w < minW) k = minOf(tgtW / w, fit)
        else if (w > maxW && base != null) k = tgtW / w   // فقط اگه خودمون زوم کرده بودیم
        if (k > 0.97f && k < 1.03f) return

        val low = base ?: MIN_ZOOM
        val target = (z * k).coerceIn(low, AUTO_MAX_ZOOM)
        if (Math.abs(target - z) < 0.08f) return
        if (base == null) { autoBase = z; autoStartMs = now }
        if (cycle) animateZoom(target, ZOOM_IN_MS)
        else _zoom.value = z + (target - z) * 0.4f   // نرم، تا پرش نکنه
    }

    // ---------------- چرخه‌ی فریم (روی ترد آنالیز دوربین) ----------------

    /** آیا الان به فریم جدید نیاز داریم؟ (قبل از تبدیل فریم به Bitmap صدا زده می‌شه تا سبک بمونه) */
    fun needsFrame(): Boolean {
        if (busy.get()) return false
        if (_modelStatus.value !is ModelStatus.Ready) return false
        return System.currentTimeMillis() - lastProcessMs >= OFFLINE_INTERVAL_MS
    }

    /** فریم چرخانده‌شده و هم‌جهت با پیش‌نمایش */
    fun handleFrame(frame: Bitmap) {
        if (!busy.compareAndSet(false, true)) return
        _processing.value = true
        try {
            lastFrame = frame
            lastProcessMs = System.currentTimeMillis()
            val ax = alpr ?: return
            val seen = HashSet<String>()   // هر پلاک در یک فریم فقط یک رأی می‌گیره
            scanWithAlpr(ax, frame, _wideScan.value, _autoZoom.value, seen)
        } catch (e: Throwable) {
            Log.e(TAG, "frame processing failed", e)
        } finally {
            busy.set(false)
            _processing.value = false
        }
    }

    /**
     * همه‌ی پلاک‌های فریم رو با YOLO پیدا و با CNN می‌خونه.
     * زوم خودکار روی پلاکِ نزدیک‌تر به مرکز می‌ره، به شرطی که بقیه‌ی پلاک‌ها از کادر بیرون نزنن.
     */
    /** (کادرهای دیده‌شده، کادرهای خوانده‌شده) از ابتدا یا از آخرین صفر کردن */
    fun scanStatsSnapshot(): Pair<Long, Long> = scanStats.snapshot()

    fun resetScanStats() = scanStats.reset()

    private fun scanWithAlpr(ax: AlprEngine, frame: Bitmap, wide: Boolean, auto: Boolean, seen: MutableSet<String>) {
        val vis = FrameCropper.visibleRect(frame)
        val sens = _sensitivity.value
        val detMin = detThreshold(sens)
        val readMin = readThreshold(sens)
        val results = ax.read(frame, detMin)
        val all = ArrayList<NormBox>()
        val found = ArrayList<NormBox>()
        val cycle = auto && _autoCycle.value
        val doneBoxes = ArrayList<NormBox>()   // پلاک‌های ثبت‌شده یا در استراحتِ این فریم (فقط حالت یکی‌یکی)
        val regBoxes = ArrayList<NormBox>()    // پلاک‌هایی که همین فریم تازه ثبت شدن
        val nowMs = System.currentTimeMillis()
        val countBefore = _detections.value.size
        var boxCount = 0
        var readCount = 0
        var verified: NormBox? = null
        var verifiedDist = Float.MAX_VALUE
        var probe: NormBox? = null
        var probeDist = Float.MAX_VALUE
        for (r in results) {
            val b = r.box
            val nb = NormBox(
                (b.x1 - vis[0]) / vis[2], (b.y1 - vis[1]) / vis[3],
                (b.x2 - vis[0]) / vis[2], (b.y2 - vis[1]) / vis[3]
            )
            if (nb.r < 0f || nb.l > 1f || nb.b < 0f || nb.t > 1f) continue   // بیرون از بخش دیده‌شده
            all += nb
            boxCount++
            val dx = (nb.l + nb.r) / 2f - 0.5f
            val dy = (nb.t + nb.b) / 2f - 0.5f
            val dist = dx * dx + dy * dy
            val text = formatAlprText(r.text)
            val ok = text != null && b.score >= detMin && r.textConf >= readMin
            val resting = cycle && inZone(nb, nowMs)   // همین ماشین تازه ثبت شد یا زوم روش ناموفق بود
            if (ok) {
                readCount++
                // بدون «اسکن کامل» فقط پلاک‌های داخل کادر وسط (نوار اسکن) ثبت می‌شن
                val inBand = kotlin.math.abs(dy) <= BAND_HALF_H
                val sizeBefore = _detections.value.size
                val handled = (wide || inBand) &&
                    handleText(text!!, (r.textConf * 100).toInt(), "offline", strict = true, seen = seen)
                if (handled) found += nb
                if (_detections.value.size > sizeBefore) regBoxes += nb
                val key = lastKey
                val done = cycle && handled && key != null && _detections.value.any { it.plate == key }
                if (done || resting) doneBoxes += nb
                else if (dist < verifiedDist) { verified = nb; verifiedDist = dist }
            } else if (resting) doneBoxes += nb
            else if (dist < probeDist) { probe = nb; probeDist = dist }
        }
        scanStats.add(boxCount, readCount)
        if (found.isNotEmpty()) _boxes.value = PlateBoxes(System.nanoTime(), found)
        if (auto) {
            if (cycle) {
                // پلاک‌های ثبت‌شده دیگه هدف زوم نیستن و جلوی زوم رو هم نمی‌گیرن
                val pending = all.filter { it !in doneBoxes }
                _zoomTarget.value = verified ?: probe
                if (_detections.value.size > countBefore) {
                    // یه پلاک تازه ثبت شد: فوری با انیمیشن برگرد تا پلاک بعدی رو بگیریم
                    val base = autoBase
                    if (base != null) { animateZoom(base, RETURN_MS); autoBase = null }
                    // جای همین ماشین رو چند ثانیه استراحت بده؛ حتی اگه از دور پلاک رو یه‌جور دیگه بخونه، دوباره زوم نکنه
                    val zNow = _zoom.value.coerceAtLeast(1f)
                    regBoxes.forEach { markZone(worldX((it.l + it.r) / 2f, zNow), worldX((it.t + it.b) / 2f, zNow), nowMs) }
                    lastTargetWorld = null
                    cooldownUntil = System.currentTimeMillis() + CYCLE_PAUSE_MS
                    lastPlateSeenMs = System.currentTimeMillis()
                } else autoZoomStep(verified, probe, pending, cycle = true)
            } else {
                _zoomTarget.value = null
                autoZoomStep(verified, probe, all)
            }
        } else _zoomTarget.value = null
    }

    /** "12ب34567" (خروجی CNN) ← "12ب345 67" (قالب PlateParser) */
    private fun formatAlprText(t: String): String? {
        val m = ALPR_TEXT_RE.matchEntire(t) ?: return null
        val (a, letter, mid, code) = m.destructured
        val l = when (letter) { "الف", "آ" -> "ا"; else -> letter }
        return "$a$l$mid $code"
    }

    // ---------------- منطق مشترک: استخراج، رأی‌گیری، شهر، ثبت ----------------
    /** true اگه یه پلاک معتبر پیدا شد (حتی اگه تکراری یا هنوز رأی کافی نداشته باشه) */
    @Volatile private var lastKey: String? = null

    private fun handleText(
        raw: String,
        explicitConfidence: Int?,
        source: String,
        strict: Boolean = false,
        seen: MutableSet<String>? = null,
        silent: Boolean = false
    ): Boolean {
        val normalized = PlateParser.normalizeDigits(PlateParser.stripMarkdownArtifacts(raw))
        val info = PlateParser.extract(normalized) ?: return false
        if (strict && !PlateParser.isStrict(info)) return false
        val key = info.full
        lastKey = key
        if (seen != null && !seen.add(key)) return true

        synchronized(votes) {
            if (_detections.value.any { it.plate == key }) return true

            // رأی‌گیری ۲تایی فقط برای اسکن پیوسته‌ی آفلاین؛ اسکن آنلاین دستیه و سهمیه‌اش کمه
            if (source == "offline") {
                val v = (votes[key] ?: 0) + 1
                votes[key] = v
                if (v < 2) return true
                votes.remove(key)
            }
        }

        val city = CityResolver.resolve(info.code, info.letter, info.part1.toIntOrNull()?.takeIf { info.part1.length == 2 })
        var confidence = explicitConfidence ?: 85
        if (city.estimate) confidence = minOf(confidence, 60)

        val detection = Detection(
            plate = key,
            letter = info.letter,
            city = city.city + if (city.estimate) " (تخمینی)" else "",
            province = city.province,
            cityCode = info.code,
            confidence = confidence,
            time = JalaliDate.nowTime(),
            date = JalaliDate.today(),
            source = source,
            accentIndex = _detections.value.size
        )

        _detections.value = listOf(detection) + _detections.value
        _history.value = (listOf(detection) + _history.value).take(HistoryStore.MAX_ITEMS)
        historyStore.save(_history.value)
        _latest.value = detection
        if (!silent && _vibrate.value) buzz()
        return true
    }

    // ---------------- عملیات دکمه‌ها ----------------
    fun clearSession() {
        _detections.value = emptyList()
        synchronized(votes) { votes.clear() }
        _latest.value = null
    }

    /** حذف یک مورد از سوابق (اولین مورد مساوی) */
    fun deleteHistoryItem(d: Detection) {
        val list = _history.value.toMutableList()
        val i = list.indexOf(d)
        if (i < 0) return
        list.removeAt(i)
        _history.value = list
        historyStore.save(list)
    }

    fun clearHistory() {
        _history.value = emptyList()
        historyStore.save(emptyList())
    }

    fun exportCsv(fromHistory: Boolean = false) {
        val items = if (fromHistory) _history.value else _detections.value
        if (items.isEmpty()) {
            say("هیچ پلاکی برای خروجی وجود ندارد.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val where = FileExporter.exportCsv(getApplication(), items.reversed())
                say("ذخیره شد: $where")
            } catch (e: Exception) {
                say("خطا در ذخیره‌ی فایل: ${e.message}")
            }
        }
    }

    fun saveCurrentImage() {
        val bmp = _importedImage.value?.bitmap ?: lastFrame
        if (bmp == null) {
            say("هنوز تصویری از دوربین گرفته نشده.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val where = FileExporter.saveImage(getApplication(), bmp)
                say("تصویر ذخیره شد: $where")
            } catch (e: Exception) {
                say("ذخیره‌ی تصویر ناموفق بود: ${e.message}")
            }
        }
    }

    // ---------------- ورود پلاک از عکس گالری ----------------
    /** عکس انتخاب‌شده رو می‌خونه، همه‌ی پلاک‌هاش رو پیدا می‌کنه و به نتایج اضافه می‌کنه */
    fun importImage(uri: Uri) {
        if (_modelStatus.value !is ModelStatus.Ready) {
            say("مدل تشخیص هنوز آماده نیست؛ چند لحظه بعد دوباره امتحان کن.")
            return
        }
        if (!busy.compareAndSet(false, true)) {
            say("پردازش قبلی هنوز تموم نشده؛ چند لحظه صبر کن.")
            return
        }
        _importBusy.value = true
        _processing.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val bmp = decodeImage(uri)
                val ax = alpr
                if (bmp == null || ax == null) {
                    say("این عکس خونده نشد.")
                    return@launch
                }
                val sens = _sensitivity.value
                val detMin = detThreshold(sens)
                val readMin = readThreshold(sens)
                var lowCount = 0
                // عکس ثابته: با وضوح بالاتر از فریم دوربین پردازش می‌شه تا پلاک‌های ریز هم خونده بشن
                val results = ax.read(bmp, detMin, IMPORT_MAX_SIDE)
                    .sortedWith(compareBy({ it.box.y1 }, { -it.box.x2 }))
                val w = bmp.width.toFloat()
                val h = bmp.height.toFloat()
                val boxes = ArrayList<ImportedBox>()
                val before = _detections.value.size
                var readCount = 0
                val seen = HashSet<String>()
                // آخرین ثبت‌شده بالای لیسته؛ برعکس ثبت می‌کنیم تا اولین پلاک عکس بالا بیاد
                for (r in results.reversed()) {
                    val text = formatAlprText(r.text)
                    // برای عکس گالری فقط آستانه‌ی تشخیص کادر اعمال می‌شه، نه اطمینان خوانش.
                    // اطمینان خوانش کمینه‌ی ۸ رقم/حرفه و برای پلاک درست هم اغلب زیر ۵۰٪ می‌مونه؛
                    // درصد واقعی کنار پلاک نشون داده می‌شه تا کاربر خودش قضاوت کنه.
                    val ok = text != null && r.box.score >= detMin
                    if (ok) {
                        readCount++
                        if (r.textConf < readMin) lowCount++
                        handleText(text!!, (r.textConf * 100).toInt(), "image", strict = true, seen = seen, silent = true)
                    }
                    boxes += ImportedBox(
                        (r.box.x1 / w).coerceIn(0f, 1f), (r.box.y1 / h).coerceIn(0f, 1f),
                        (r.box.x2 / w).coerceIn(0f, 1f), (r.box.y2 / h).coerceIn(0f, 1f), ok
                    )
                }
                scanStats.add(results.size, readCount)
                val added = _detections.value.size - before
                _importedImage.value = ImportedImage(bmp, boxes, readCount, added)
                if (added > 0 && _vibrate.value) buzz()
                say(
                    when {
                        results.isEmpty() -> "پلاکی در این عکس پیدا نشد."
                        readCount == 0 -> "پلاک دیده شد ولی فرمتش با پلاک ایرانی نمی‌خونه؛ عکس واضح‌تری بگیر."
                        added == 0 -> "پلاک‌ها قبلاً در همین فهرست ثبت شده بودن."
                        lowCount > 0 -> PlateParser.toPersianDigits(added) + " پلاک از عکس خونده شد؛ " +
                            PlateParser.toPersianDigits(lowCount) + " مورد اطمینان کمی داره، درصدش رو چک کن."
                        else -> PlateParser.toPersianDigits(added) + " پلاک از عکس خونده شد."
                    }
                )
            } catch (e: Throwable) {
                Log.e(TAG, "image import failed", e)
                say("پردازش عکس ناموفق بود: ${e.message}")
            } finally {
                busy.set(false)
                _importBusy.value = false
                _processing.value = false
            }
        }
    }

    /** برگشت از حالت عکس به دوربین */
    fun closeImportedImage() {
        _importedImage.value = null
    }

    /** عکس رو با جهت درست (EXIF) و حداکثر ۳۰۰۰ پیکسل برای ضلع بزرگ می‌خونه */
    private fun decodeImage(uri: Uri): Bitmap? {
        val cr = getApplication<Application>().contentResolver
        if (Build.VERSION.SDK_INT >= 28) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(cr, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val m = maxOf(info.size.width, info.size.height)
                if (m > IMPORT_DECODE_SIDE) {
                    val k = IMPORT_DECODE_SIDE.toFloat() / m
                    decoder.setTargetSize((info.size.width * k).toInt(), (info.size.height * k).toInt())
                }
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > IMPORT_DECODE_SIDE) sample *= 2
        val raw = cr.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val orientation = try {
            cr.openInputStream(uri)?.use {
                android.media.ExifInterface(it).getAttributeInt(
                    android.media.ExifInterface.TAG_ORIENTATION,
                    android.media.ExifInterface.ORIENTATION_NORMAL
                )
            } ?: android.media.ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            android.media.ExifInterface.ORIENTATION_NORMAL
        }
        val m = Matrix()
        when (orientation) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
            else -> return raw
        }
        return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
    }

    /** «مشاهده روی نقشه»: صفحه‌ی جستجو با استان و شهرستان این پلاک باز می‌شه */
    fun showOnMap(d: Detection) {
        val prov = d.province.substringBefore(" / ").trim()
        if (prov.isBlank() || prov == "نامشخص" || prov == "-") {
            say("استان این پلاک مشخص نیست")
            return
        }
        val full = if (prov.startsWith("استان")) prov else "استان $prov"
        val city = if (d.cityKnown && " / " !in d.cityName) d.cityName else ""
        _mapTarget.value = MapTarget(full, city)
    }

    fun consumeMapTarget() {
        _mapTarget.value = null
    }

    private fun say(text: String) {
        _messages.tryEmit(text)
    }

    override fun onCleared() {
        alpr?.close()
        super.onCleared()
    }

    companion object {
        private const val TAG = "PlakyabVM"
        /** نیمه‌ی ارتفاع نوار اسکن نسبت به بخش دیده‌شده (نوار ۴:۱ روی پیش‌نمایش ۱٫۲:۱) */
        private const val BAND_HALF_H = 0.15f
        /** بزرگ‌ترین ضلع عکس گالری هنگام خوندن / هنگام پردازش */
        private const val IMPORT_DECODE_SIDE = 3000
        private const val IMPORT_MAX_SIDE = 2048
        const val MIN_ZOOM = 1f
        const val MAX_ZOOM = 8f
        const val ZOOM_STEP = 0.5f

        // مثل نسخه‌ی B4A: ۸۵۰ms بین دو تشخیص آفلاین؛ ۶۵ثانیه بین دو درخواست آنلاین
        private const val OFFLINE_INTERVAL_MS = 850L

        // اسکن دور: حداکثر تعداد کاندید در هر فریم و حداقل اطمینان قابل‌قبول برای کاندیدها
        private const val WIDE_CANDIDATES = 5
        private const val WIDE_MIN_CONFIDENCE = 60

        // زوم خودکار: عرض مطلوب پلاک نسبت به عرض کادر، سقف زوم، مکث بعد از زوم دستی و زمان «گم‌شدن پلاک»
        private const val AUTO_CANDIDATES = 3
        private const val AUTO_MAX_ZOOM = 4f
        private const val TARGET_W = 0.30f
        private const val TARGET_MIN_W = 0.16f
        private const val TARGET_MAX_W = 0.55f
        private const val MANUAL_HOLD_MS = 5_000L
        private const val LOST_MS = 4_000L
        private val ALPR_TEXT_RE = Regex("^(\\d{2})(\\D+)(\\d{3})(\\d{2})$")
        private const val MULTI_MAX_ZOOM_RATIO = 1.5f
        private const val PROBE_TIMEOUT_MS = 3_500L
        private const val COOLDOWN_MS = 6_000L
        // حالت «زوم و ثبت یکی‌یکی»
        private const val CYCLE_MIN_W = 0.34f
        private const val CYCLE_TARGET_W = 0.45f
        private const val CYCLE_MAX_W = 0.75f
        private const val ZOOM_IN_MS = 800L
        private const val RETURN_MS = 500L
        private const val CYCLE_PAUSE_MS = 900L
        private const val CYCLE_ATTEMPT_MS = 4_500L   // سقف زمان یک بار زوم روی یک پلاک
        private const val ZONE_HOLD_MS = 12_000L      // مدت استراحت یک ماشین بعد از ثبت یا تلاش ناموفق
        private const val ZONE_TOL = 0.1f
        private const val CYCLE_LOST_MS = 1_200L
    }
}
