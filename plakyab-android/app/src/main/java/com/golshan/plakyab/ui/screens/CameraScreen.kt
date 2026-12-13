package com.golshan.plakyab.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import com.golshan.plakyab.ImportedImage
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.golshan.plakyab.AppInfo
import com.golshan.plakyab.MainViewModel
import com.golshan.plakyab.ModelStatus
import com.golshan.plakyab.data.Detection
import com.golshan.plakyab.ocr.FrameCropper
import com.golshan.plakyab.ocr.PlateParser
import com.golshan.plakyab.ui.NavIcon
import com.golshan.plakyab.ui.NavIconKind
import com.golshan.plakyab.ui.theme.PlakColors
import com.golshan.plakyab.ui.theme.PlakOverlay
import com.golshan.plakyab.ui.theme.PlakRadius
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

@Composable
fun CameraScreen(vm: MainViewModel) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasPermission = it
    }
    LaunchedEffect(Unit) {
        if (!hasPermission) launcher.launch(Manifest.permission.CAMERA)
    }

    val detections by vm.detections.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf<Detection?>(null) }

    // ورود پلاک از عکس گالری (انتخاب‌گر سیستمی؛ بدون نیاز به مجوز)
    val imported by vm.importedImage.collectAsStateWithLifecycle()
    val importBusy by vm.importBusy.collectAsStateWithLifecycle()
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.importImage(uri)
    }
    val openGallery = {
        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    // جدیدترین پلاک همیشه بالاست؛ چون لیست کلید داره، بدون این خط اسکرول روی آیتم قبلی می‌مونه
    // و پلاک جدید بالای صفحه‌ی دیده‌شده قایم می‌شد
    val listState = rememberLazyListState()
    LaunchedEffect(detections.firstOrNull()?.plate) {
        if (detections.isNotEmpty()) listState.animateScrollToItem(0)
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = AppInfo.NAME,
            subtitle = "تشخیص هوشمند پلاک",
            showLogo = true
        )

        // ---------------- پیش‌نمایش دوربین ----------------
        val previewShape = RoundedCornerShape(CardRadius)
        Box(
            Modifier
                .padding(horizontal = ScreenPadding)
                .fillMaxWidth()
                .aspectRatio(FrameCropper.PREVIEW_ASPECT)
                .clip(previewShape)
                .background(Color.Black)
                .border(1.dp, PlakColors.Outline, previewShape)
        ) {
            val img = imported
            if (img != null) {
                // حالت عکس: دوربین بسته می‌شه (CameraPreview از composition خارج می‌شه) و عکس جاش نشون داده می‌شه
                ImportedImageView(img, importBusy)
            } else if (hasPermission) {
                // با خروج از تب، composable حذف می‌شه و DisposableEffect دوربین رو آزاد می‌کنه؛
                // با برگشتن دوباره bind می‌شه (باگ «روی لود موندن» نسخه‌ی B4A اینجا وجود نداره)
                CameraPreview(vm)
            } else {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "برای تشخیص پلاک، دسترسی به دوربین لازمه",
                        color = PlakOverlay.OnScrim,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.size(12.dp))
                    Button(
                        onClick = { launcher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PlakColors.Green,
                            contentColor = PlakColors.OnAccent
                        )
                    ) { Text("اجازه‌ی دسترسی") }
                    Spacer(Modifier.size(6.dp))
                    TextButton(onClick = openGallery) { Text("یا عکسی از گالری انتخاب کن", color = PlakOverlay.OnScrim) }
                }
            }
            if (img == null) ScanOverlay(vm)
            // حاشیه‌ی ۱۸ دیپی تا به گوشه‌های سبز کادر نچسبن
            if (img != null) {
                Box(Modifier.align(Alignment.TopStart).padding(18.dp)) {
                    RoundBtn(NavIconKind.Camera, "بازگشت به دوربین", primary = true) { vm.closeImportedImage() }
                }
            } else {
                StatusIndicator(vm, Modifier.align(Alignment.TopStart).padding(18.dp))
            }
            // ذخیره‌ی تصویر: هم‌شکل بقیه‌ی دکمه‌های دوربین، قرینه‌ی چیپ وضعیت
            Box(Modifier.align(Alignment.TopEnd).padding(18.dp)) {
                RoundBtn(NavIconKind.Save, "ذخیره تصویر") { vm.saveCurrentImage() }
            }
            LatestPlateFlash(vm, Modifier.align(Alignment.TopCenter).padding(top = 48.dp))
            if (img != null) {
                ImportedControls(img, onPickAnother = openGallery, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp))
            } else {
                CameraControls(vm, onPickImage = openGallery, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp))
            }
        }

        ModelErrorBanner(vm)

        // ---------------- پنل نتایج (گوشه‌گرد مثل دوربین) ----------------
        val panelShape = RoundedCornerShape(CardRadius)
        val hintContext = androidx.compose.ui.platform.LocalContext.current
        val hintStore = remember { com.golshan.plakyab.data.SettingsStore(hintContext) }
        var hintSeen by remember { mutableStateOf(hintStore.cardHintSeen) }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 24.dp)
                .clip(panelShape)
                .background(PlakColors.Card)
                .border(1.dp, PlakColors.Outline, panelShape)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("نتایج شناسایی", color = PlakColors.Text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        if (detections.isEmpty()) "۰ پلاک شناسایی شده" else PlateParser.toPersianDigits(detections.size) + " پلاک شناسایی شد",
                        color = if (detections.isEmpty()) PlakColors.Muted else PlakColors.Green,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
                RoundAction(NavIconKind.Export, PlakColors.Green, "خروجی اکسل") { vm.exportCsv() }
                Spacer(Modifier.width(8.dp))
                RoundAction(NavIconKind.Trash, PlakColors.Red, "پاک کردن") { vm.clearSession() }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(PlakColors.Outline.copy(alpha = 0.6f)))

            // راهنمای یک‌باره: بعد از اولین لمس روی یک کارت برای همیشه ناپدید می‌شه
            if (detections.isNotEmpty() && !hintSeen) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavIcon(NavIconKind.Pin, PlakColors.Green, 16.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "برای جزئیات و دیدن روی نقشه، روی پلاک بزن",
                        color = PlakColors.Muted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            if (detections.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        NavIconKind.Camera,
                        "هنوز پلاکی شناسایی نشده",
                        "پلاک رو توی کادر سبز بگیر یا عکسی از گالری انتخاب کن؛ نتیجه همین‌جا میاد"
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(detections, key = { it.plate }) { d ->
                        PlateCard(d, onClick = {
                            if (!hintSeen) { hintSeen = true; hintStore.cardHintSeen = true }
                            selected = d
                        })
                    }
                }
            }
        }
    }

    selected?.let { DetailSheet(it, onShowOnMap = { vm.showOnMap(it) }, onDismiss = { selected = null }) }
}

/** اگه مدل لود نشد، متن کامل خطا (قابل انتخاب/کپی) زیر پیش‌نمایش نشون داده می‌شه */
@Composable
private fun ModelErrorBanner(vm: MainViewModel) {
    val status by vm.modelStatus.collectAsStateWithLifecycle()
    val failed = status as? ModelStatus.Failed ?: return
    androidx.compose.foundation.text.selection.SelectionContainer {
        Text(
            failed.message,
            color = PlakColors.Red,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .padding(horizontal = ScreenPadding, vertical = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(PlakRadius.Medium))
                .background(PlakColors.Red.copy(alpha = 0.12f))
                .padding(10.dp)
        )
    }
}

// =====================================================================
//  CameraX: پیش‌نمایش + آنالیز فریم
// =====================================================================
@Composable
private fun CameraPreview(vm: MainViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val zoom by vm.zoom.collectAsStateWithLifecycle()
    var camera by remember { mutableStateOf<Camera?>(null) }
    val currentVm by rememberUpdatedState(vm)

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(lifecycleOwner) {
        val executor = Executors.newSingleThreadExecutor()
        val providerFuture = ProcessCameraProvider.getInstance(context)

        providerFuture.addListener({
            val provider = providerFuture.get()

            val resolution = ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .build()

            val preview = Preview.Builder()
                .setResolutionSelector(resolution)
                .build()
                .also { it.setSurfaceProvider(previewView.surfaceProvider) }

            // رزولوشن بالاتر برای تحلیل: پلاک دور پیکسل بیشتری داشته باشه
            val analysisResolution = ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .setResolutionStrategy(
                    ResolutionStrategy(
                        android.util.Size(1920, 1440),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                    )
                )
                .build()

            val analysis = ImageAnalysis.Builder()
                .setResolutionSelector(analysisResolution)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()

            analysis.setAnalyzer(executor) { proxy ->
                try {
                    if (currentVm.needsFrame()) {
                        val bmp: Bitmap = FrameCropper.rotate(
                            proxy.toBitmap(),
                            proxy.imageInfo.rotationDegrees
                        )
                        currentVm.handleFrame(bmp)
                    }
                } catch (_: Throwable) {
                } finally {
                    proxy.close()
                }
            }

            try {
                provider.unbindAll()
                camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            } catch (_: Exception) {
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            camera = null
            try {
                if (providerFuture.isDone) providerFuture.get().unbindAll()
            } catch (_: Exception) {
            }
            executor.shutdown()
        }
    }

    // چراغ قوه (فلش)
    val torch by vm.torch.collectAsStateWithLifecycle()
    LaunchedEffect(torch, camera) {
        val cam = camera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) {
            try { cam.cameraControl.enableTorch(torch) } catch (_: Exception) {}
        } else if (torch) {
            currentVm.setTorch(false)
        }
    }

    // زوم واقعی دوربین (روی پیش‌نمایش و تصویر OCR هر دو اثر می‌ذاره)
    LaunchedEffect(zoom, camera) {
        val cam = camera ?: return@LaunchedEffect
        val state = cam.cameraInfo.zoomState.value
        val ratio = if (state != null) zoom.coerceIn(state.minZoomRatio, state.maxZoomRatio) else zoom
        cam.cameraControl.setZoomRatio(ratio)
        // اگه گوشی زوم کمتری از مقدار خواسته‌شده پشتیبانی می‌کنه، عدد نمایشی هم همون بشه
        if (ratio != zoom) currentVm.syncZoom(ratio)
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier
            .fillMaxSize()
            // زوم با دو انگشت
            .pointerInput(Unit) {
                detectTransformGestures { _, _, zoomChange, _ ->
                    if (zoomChange != 1f) currentVm.setZoom(currentVm.zoom.value * zoomChange)
                }
            }
            // فوکوس و نورسنجی با لمس
            .pointerInput(camera) {
                detectTapGestures { offset ->
                    val cam = camera ?: return@detectTapGestures
                    try {
                        val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                        cam.cameraControl.startFocusAndMetering(FocusMeteringAction.Builder(point).build())
                    } catch (_: Exception) {
                    }
                }
            }
    )
}

// =====================================================================
//  کادر اسکن: دقیقاً همون ناحیه‌ای که OCR می‌خونه (FrameCropper.cropBand)
// =====================================================================
@Composable
private fun ScanOverlay(vm: MainViewModel) {
    val wide by vm.wideScan.collectAsStateWithLifecycle()
    val boxes by vm.boxes.collectAsStateWithLifecycle()
    val zoomTarget by vm.zoomTarget.collectAsStateWithLifecycle()
    val frameColor = PlakColors.Green
    val targetColor = PlakColors.Yellow

    // کادرهای پلاک‌های خوانده‌شده بعد از ۱٫۵ ثانیه محو می‌شن
    var showBoxes by remember { mutableStateOf(false) }
    LaunchedEffect(boxes.id) {
        if (boxes.items.isNotEmpty()) {
            showBoxes = true
            delay(1500)
            showBoxes = false
        }
    }

    Canvas(Modifier.fillMaxSize()) {
        val stroke = 3.dp.toPx()
        if (wide) {
            // اسکن کل تصویر: چهار گوشه‌ی کادر
            val m = 14.dp.toPx()
            val l = 26.dp.toPx()
            val st = Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            fun corner(x: Float, y: Float, dx: Float, dy: Float) {
                drawLine(frameColor, Offset(x, y), Offset(x + dx * l, y), stroke, cap = st.cap)
                drawLine(frameColor, Offset(x, y), Offset(x, y + dy * l), stroke, cap = st.cap)
            }
            corner(m, m, 1f, 1f)
            corner(size.width - m, m, -1f, 1f)
            corner(m, size.height - m, 1f, -1f)
            corner(size.width - m, size.height - m, -1f, -1f)
        } else {
            val bandH = size.width / FrameCropper.BAND_ASPECT
            val top = (size.height - bandH) / 2f
            val dim = PlakOverlay.Dim

            // تیره‌کردن بالا و پایین کادر
            drawRect(dim, Offset.Zero, Size(size.width, top))
            drawRect(dim, Offset(0f, top + bandH), Size(size.width, size.height - top - bandH))

            // کادر
            drawRoundRect(
                color = frameColor,
                topLeft = Offset(stroke / 2, top),
                size = Size(size.width - stroke, bandH),
                cornerRadius = CornerRadius(14.dp.toPx()),
                style = Stroke(width = stroke)
            )
        }

        // قفل زوم خودکار روی پلاک هدف (حالت زوم و ثبت یکی‌یکی)
        zoomTarget?.let { t ->
            drawRoundRect(
                color = targetColor,
                topLeft = Offset(t.l * size.width, t.t * size.height),
                size = Size((t.r - t.l) * size.width, (t.b - t.t) * size.height),
                cornerRadius = CornerRadius(6.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        if (showBoxes) {
            boxes.items.forEach { b ->
                drawRoundRect(
                    color = frameColor,
                    topLeft = Offset(b.l * size.width, b.t * size.height),
                    size = Size((b.r - b.l) * size.width, (b.b - b.t) * size.height),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}

/**
 * نشانگر وضعیت: به‌جای متن «آماده / در حال پردازش»، یک کاشی هم‌شکل بقیه‌ی دکمه‌های دوربین.
 * آماده = حلقه‌ی سبز با تپش آرام، پردازش = کمان آبی چرخان، بارگذاری مدل = کمان زرد چرخان.
 * فقط خطا متن می‌گیره، چون باید خونده بشه.
 */
@Composable
private fun StatusIndicator(vm: MainViewModel, modifier: Modifier) {
    val status by vm.modelStatus.collectAsStateWithLifecycle()
    val processing by vm.processing.collectAsStateWithLifecycle()

    if (status is ModelStatus.Failed) {
        StatusChip(vm, modifier)
        return
    }
    val loading = status is ModelStatus.Loading
    val busy = loading || processing
    val color = if (loading) PlakColors.Yellow else if (processing) PlakColors.Blue else PlakColors.Green
    val label = if (loading) "در حال بارگذاری مدل" else if (processing) "در حال پردازش" else "آماده"

    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "status")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "spin"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(1500, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier
            .size(38.dp)
            .clip(RoundedCornerShape(PlakRadius.Small))
            .background(PlakOverlay.Scrim)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(22.dp)) {
            val sw = 2.5.dp.toPx()
            val topLeft = Offset(sw / 2, sw / 2)
            val arcSize = androidx.compose.ui.geometry.Size(size.width - sw, size.height - sw)
            if (busy) {
                drawArc(color.copy(alpha = 0.25f), 0f, 360f, false, topLeft, arcSize, style = Stroke(sw))
                drawArc(
                    color, spin, 110f, false, topLeft, arcSize,
                    style = Stroke(sw, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
            } else {
                drawArc(color.copy(alpha = pulse), 0f, 360f, false, topLeft, arcSize, style = Stroke(sw))
                drawCircle(color, radius = 3.5.dp.toPx())
            }
        }
    }
}

@Composable
private fun StatusChip(vm: MainViewModel, modifier: Modifier) {
    val status by vm.modelStatus.collectAsStateWithLifecycle()
    val processing by vm.processing.collectAsStateWithLifecycle()

    val (text, color) = when (val s = status) {
        is ModelStatus.Loading -> "در حال بارگذاری مدل..." to PlakColors.Yellow
        is ModelStatus.Failed -> s.message to PlakColors.Red
        is ModelStatus.Ready -> if (processing) "در حال پردازش..." to PlakColors.Blue else "آماده" to PlakColors.Green
    }
    Row(
        modifier
            .clip(RoundedCornerShape(PlakRadius.Large))
            .background(PlakOverlay.ScrimStrong)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(text, color = PlakOverlay.OnScrim, style = MaterialTheme.typography.labelSmall, maxLines = 2)
    }
}

/** لیبل شناور شهر بعد از هر پلاک جدید (۲٫۵ ثانیه) */
@Composable
private fun LatestPlateFlash(vm: MainViewModel, modifier: Modifier) {
    val latest by vm.latest.collectAsStateWithLifecycle()
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(latest) {
        if (latest != null) {
            visible = true
            delay(2500)
            visible = false
        }
    }
    val d = latest
    if (visible && d != null) {
        val accent = statusColor(d)
        Row(
            modifier
                .clip(RoundedCornerShape(PlakRadius.Large))
                .background(accent)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (d.cityKnown) d.cityName + " • " + d.province else d.province,
                color = if (PlakColors.IsDark) Color.Black else Color.White,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

/** فلش، زوم (－ ۱٫۰x ＋)، انتخاب عکس از گالری و کلید اسکن کامل */
@Composable
private fun CameraControls(vm: MainViewModel, onPickImage: () -> Unit, modifier: Modifier) {
    val zoom by vm.zoom.collectAsStateWithLifecycle()
    val torch by vm.torch.collectAsStateWithLifecycle()
    // روی گوشی‌های باریک، «اسکن کامل» فقط آیکون می‌شه تا ردیف از کادر بیرون نزنه
    val narrow = LocalConfiguration.current.screenWidthDp < 380

    // چیدمان راست‌به‌چپ: اولین فرزند سمت راسته
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        RoundBtn(NavIconKind.Bolt, if (torch) "خاموش کردن فلش" else "روشن کردن فلش", primary = torch) { vm.setTorch(!torch) }
        Spacer(Modifier.width(6.dp))
        RoundBtn(NavIconKind.Plus, "بزرگ‌نمایی") { vm.setZoom(zoom + MainViewModel.ZOOM_STEP) }
        Box(
            Modifier
                .padding(horizontal = 4.dp)
                .clip(RoundedCornerShape(PlakRadius.Small))
                .background(PlakOverlay.Scrim)
                .padding(horizontal = if (narrow) 7.dp else 10.dp, vertical = 10.dp)
        ) {
            Text(
                PlateParser.toPersianDigits(String.format(java.util.Locale.US, "%.1f", zoom)) + "x",
                color = PlakOverlay.OnScrim,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
        }
        RoundBtn(NavIconKind.Minus, "کوچک‌نمایی") { vm.setZoom(zoom - MainViewModel.ZOOM_STEP) }
        Spacer(Modifier.width(6.dp))
        RoundBtn(NavIconKind.Photo, "انتخاب عکس از گالری", onClick = onPickImage)
        Spacer(Modifier.width(6.dp))
        WideToggle(vm, compact = narrow)
    }
}

/** پایین حالت عکس: انتخاب عکس دیگر + خلاصه‌ی نتیجه */
@Composable
private fun ImportedControls(img: ImportedImage, onPickAnother: () -> Unit, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        RoundBtn(NavIconKind.Photo, "انتخاب عکس دیگر", onClick = onPickAnother)
        Spacer(Modifier.width(8.dp))
        val text = if (img.boxes.isEmpty()) "پلاکی پیدا نشد"
        else PlateParser.toPersianDigits(img.readCount) + " از " + PlateParser.toPersianDigits(img.boxes.size) + " پلاک خوانده شد"
        Box(
            Modifier
                .height(38.dp)
                .clip(RoundedCornerShape(PlakRadius.Small))
                .background(PlakOverlay.Scrim)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "\u2067" + text + "\u2069",
                color = PlakOverlay.OnScrim,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

/** عکس انتخاب‌شده (کامل و بدون برش) با کادر پلاک‌های پیدا‌شده؛ سبز = خوانده شد، زرد = دیده شد ولی خوانده نشد */
@Composable
private fun ImportedImageView(img: ImportedImage, busy: Boolean) {
    val bitmap = remember(img.bitmap) { img.bitmap.asImageBitmap() }
    // رنگ‌های تم فقط داخل composable خونده می‌شن، نه داخل بلوک رسم Canvas
    val okColor = PlakColors.Green
    val missColor = PlakColors.Yellow
    Box(Modifier.fillMaxSize()) {
        Image(
            bitmap = bitmap,
            contentDescription = "عکس انتخاب‌شده از گالری",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        Canvas(Modifier.fillMaxSize()) {
            val bw = img.bitmap.width.toFloat()
            val bh = img.bitmap.height.toFloat()
            val k = minOf(size.width / bw, size.height / bh)
            val dw = bw * k
            val dh = bh * k
            val ox = (size.width - dw) / 2f
            val oy = (size.height - dh) / 2f
            img.boxes.forEach { b ->
                drawRoundRect(
                    color = if (b.read) okColor else missColor,
                    topLeft = Offset(ox + b.l * dw, oy + b.t * dh),
                    size = Size((b.r - b.l) * dw, (b.b - b.t) * dh),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }
        if (busy) {
            Box(Modifier.fillMaxSize().background(PlakOverlay.Dim), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator(color = PlakColors.Green)
            }
        }
    }
}

@Composable
private fun RoundBtn(
    kind: NavIconKind,
    contentDescription: String,
    size: androidx.compose.ui.unit.Dp = 38.dp,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(PlakRadius.Small))
            .background(if (primary) PlakColors.Green else PlakOverlay.Scrim)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { NavIcon(kind, if (primary) PlakColors.OnAccent else PlakOverlay.OnScrim, 20.dp, contentDescription) }
}

/** کلید «اسکن کامل»: کل تصویر برای پلاک‌های دور و چند پلاک هم‌زمان اسکن بشه */
@Composable
private fun WideToggle(vm: MainViewModel, compact: Boolean = false) {
    val wide by vm.wideScan.collectAsStateWithLifecycle()
    val bg = if (wide) PlakColors.Green else PlakOverlay.Scrim
    val fg = if (wide) PlakColors.OnAccent else PlakOverlay.OnScrim
    Row(
        Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(PlakRadius.Small))
            .background(bg)
            .clickable { vm.setWideScan(!wide) }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavIcon(NavIconKind.Search, fg, 18.dp, if (compact) "اسکن کامل" else null)
        if (!compact) {
            Spacer(Modifier.width(6.dp))
            Text("اسکن کامل", color = fg, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

/** دکمه‌ی کوچک آیکونی و رنگی برای عملیات پنل نتایج */
@Composable
private fun RoundAction(kind: NavIconKind, tint: Color, label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .size(40.dp)
            .clip(shape)
            .background(tint.copy(alpha = 0.16f))
            .border(1.dp, tint.copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        NavIcon(kind, tint, 20.dp)
    }
}
