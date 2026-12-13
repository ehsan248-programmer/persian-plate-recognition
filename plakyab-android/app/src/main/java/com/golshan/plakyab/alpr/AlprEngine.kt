package com.golshan.plakyab.alpr

import android.content.Context
import android.graphics.Bitmap
import ai.onnxruntime.OrtEnvironment

/**
 * موتور تشخیص همه‌ی پلاک‌های تصویر: تشخیص YOLO + خواندن با CNN (روی ONNX Runtime، کاملاً آفلاین).
 * مدل‌ها و منطق از پروژه‌ی متن‌باز persian-plate-recognition (AGPL-3.0) گرفته شده.
 */
class AlprEngine(ctx: Context) : AutoCloseable {
    private val engine: PlateEngine
    /** بزرگ‌ترین ضلع فریم قبل از پردازش (برای سرعت) */
    private val maxSide = 1280

    init {
        val a = ctx.applicationContext.assets
        val cfg = PlateConfig(
            imgsz = 640,
            conf = 0.55f,
            cropPadding = 0.05f,
            letters = LETTERS,
            latin = LATIN
        )
        // خواندن دو فایل مدل هم‌زمان
        val recFuture = java.util.concurrent.CompletableFuture.supplyAsync { a.open("lpr_mobile.onnx").use { it.readBytes() } }
        val det = a.open("lpd_mobile.onnx").use { it.readBytes() }
        val rec = recFuture.get()
        val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        engine = PlateEngine(OrtEnvironment.getEnvironment(), det, rec, cfg, threads = threads)
    }

    /** خروجی: پلاک‌ها با مختصات نسبت به همین بیت‌مپ ورودی */
    fun read(frame: Bitmap, detConf: Float = DETECT_CONF, maxSideOverride: Int = maxSide): List<PlateResult> {
        val scale = minOf(1f, maxSideOverride.toFloat() / maxOf(frame.width, frame.height))
        val bmp = if (scale < 1f)
            Bitmap.createScaledBitmap(frame, (frame.width * scale).toInt(), (frame.height * scale).toInt(), true)
        else frame
        val px = IntArray(bmp.width * bmp.height)
        bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        val w = bmp.width; val h = bmp.height
        if (bmp !== frame) bmp.recycle()
        // آستانه‌ی پایین: پلاک‌های دور و کوچیک هم پیدا بشن (برای زوم)؛ ثبت فقط با اطمینان بالا
        val res = engine.read(RgbImage(w, h, px), conf = minOf(detConf, DETECT_CONF))
        if (scale >= 1f) return res
        val inv = 1f / scale
        return res.map {
            it.copy(box = PlateBox(it.box.x1 * inv, it.box.y1 * inv, it.box.x2 * inv, it.box.y2 * inv, it.box.score))
        }
    }

    /** یک تشخیص آزمایشی روی تصویر خالی: اولین فریم واقعی دیگه کند نمی‌شه (تخصیص حافظه و راه‌اندازی کرنل‌ها) */
    fun warmUp() {
        try {
            engine.read(RgbImage.filled(640, 480, 114), conf = 0.9f)
        } catch (_: Throwable) {
        }
    }

    override fun close() = engine.close()

    companion object {
        const val DETECT_CONF = 0.15f
        private val LETTERS = listOf("الف", "آ", "ب", "پ", "ت", "ث", "ج", "د", "ز", "ژ", "س", "ش", "ص", "ط", "ع", "ق", "ل", "م", "ن", "و", "ه", "ی")
        private val LATIN = listOf("Alef", "A", "B", "P", "T", "Se", "J", "D", "Z", "Zh", "S", "Sh", "Sad", "Ta", "Ein", "Gh", "L", "M", "N", "V", "H", "Y")
    }
}
