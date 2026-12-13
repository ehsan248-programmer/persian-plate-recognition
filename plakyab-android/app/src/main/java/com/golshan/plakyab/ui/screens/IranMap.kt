package com.golshan.plakyab.ui.screens

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.graphics.RectF
import android.graphics.Region
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.input.pointer.pointerInput

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.sp
import com.golshan.plakyab.ui.theme.PlakRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.golshan.plakyab.ui.NavIcon
import com.golshan.plakyab.ui.NavIconKind
import com.golshan.plakyab.ui.theme.PlakColors

/** «استان تهران» -> {تهران}؛ «استان تهران / البرز» -> {تهران، البرز} (نتیجه‌ی چنداستانی) */
internal fun provinceKeys(p: String?): Set<String> =
    p?.removePrefix("استان")
        ?.split("/")
        ?.map { it.trim().removePrefix("استان").trim() }
        ?.filter { it.isNotEmpty() }
        ?.toSet()
        ?: emptySet()

/** کارت نقشه: بالا خلاصه‌ی نتیجه، پایین نقشه با استان(های) روشن‌شده */
@Composable
fun IranMapCard(
    province: String?,
    cityText: String?,
    modifier: Modifier = Modifier,
    highlightCounty: String? = null,
    onProvinceTap: ((String) -> Unit)? = null,
    onCountyTap: ((String) -> Unit)? = null,
    onReset: (() -> Unit)? = null
) {
    val keys = provinceKeys(province)
    val mapContext = androidx.compose.ui.platform.LocalContext.current
    val counties = remember(province, cityText, highlightCounty) {
        val m = CountyData.match(mapContext, keys, cityText)
        if (highlightCounty.isNullOrBlank()) m else m + highlightCounty
    }
    val interactive = onProvinceTap != null
    val active = keys.any { it in IRAN_PROVINCE_PATHS }

    val shape = RoundedCornerShape(PlakRadius.Large)
    val tint = if (active) PlakColors.Green else PlakColors.Muted
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(tint.copy(alpha = if (active) 0.14f else 0.06f), PlakColors.Card)))
            .border(1.dp, Brush.verticalGradient(listOf(tint.copy(alpha = 0.55f), PlakColors.Outline)), shape)
            .padding(if (interactive) 10.dp else 16.dp)
    ) {
        androidx.compose.animation.AnimatedVisibility(visible = active && !interactive) {
            Column {
                val estimate = cityText?.endsWith("(تخمینی)") == true
                val city = cityText?.removeSuffix("(تخمینی)")?.trim()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(NavIconKind.Pin, PlakColors.Green, box = 40.dp, icon = 22.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            province ?: "",
                            color = PlakColors.Text,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2
                        )
                        if (!city.isNullOrBlank()) {
                            Text(
                                city,
                                color = PlakColors.Green,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2
                            )
                        }
                    }
                    if (estimate) {
                        Text(
                            "تخمینی",
                            color = PlakColors.Yellow,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(PlakColors.Yellow.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.alpha(androidx.compose.animation.core.animateFloatAsState(if (active) 1f else 0.5f, label = "mapAlpha").value)) {
                ProvinceMap(keys, counties, onProvinceTap, onCountyTap)
            }
            if (!active && !interactive) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(PlakColors.Card)
                        .border(1.dp, PlakColors.Outline, RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavIcon(NavIconKind.Search, PlakColors.Muted, 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("کد شهر رو وارد کن تا استانش روشن بشه", color = PlakColors.Text, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        if (interactive) {
            MapHintRow(
                text = if (!active) "روی استان بزن؛ با دو انگشت زوم کن"
                else "روی شهرستان بزن؛ نقشه رو بکش یا با دو انگشت زوم کن",
                showReset = active && onReset != null,
                onReset = { onReset?.invoke() }
            )
        }
    }
}

/** نقشه‌ی واقعی استان‌ها؛ استان انتخاب‌شده بزرگ می‌شه و شهرستان(های) نتیجه سبز روشن می‌شن. */
private fun parseProvincePaths(): Map<String, List<Path>> =
    IRAN_PROVINCE_PATHS.mapValues { (_, polys) -> polys.map(::polyToPath) }

internal fun polyToPath(poly: String): Path = Path().apply {
    poly.split(' ').forEachIndexed { i, pt ->
        val (x, y) = pt.split(',')
        if (i == 0) moveTo(x.toFloat(), y.toFloat()) else lineTo(x.toFloat(), y.toFloat())
    }
    close()
}

/** شهرستان‌های هر استان (از فایل assets)، و اتصال «نام شهر در جدول پلاک» ← شهرستان‌ها */
object CountyData {
    class County(val province: String, val name: String, val paths: List<Path>)

    /** اطلاعات ثابت شهرستان (آفلاین): مرکز و جمعیت از Wikidata (CC0)، همجوارها از مرزهای همین نقشه */
    class Info(
        val province: String,
        val name: String,
        val capital: String,
        val population: Int?,
        val censusYear: Int?,        // سال شمسی سرشماری
        val neighbors: List<Pair<String, String>>   // (استان، شهرستان)
    )

    private var infos: Map<String, Info>? = null

    private fun infoKey(province: String, county: String) = norm(province) + "|" + norm(county)

    @Synchronized
    fun info(context: android.content.Context, province: String, county: String): Info? {
        if (infos == null) {
            val m = HashMap<String, Info>()
            context.assets.open("iran_county_info.txt").bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    val p = line.split('\t')
                    if (p.size >= 6) {
                        val nbs = if (p[5].isBlank()) emptyList() else p[5].split(';').mapNotNull {
                            val x = it.split('|'); if (x.size == 2) x[0] to x[1] else null
                        }
                        m[infoKey(p[0], p[1])] = Info(p[0], p[1], p[2], p[3].toIntOrNull(), p[4].toIntOrNull(), nbs)
                    }
                }
            }
            infos = m
        }
        return infos?.get(infoKey(province, county))
    }

    private var counties: Map<String, List<County>>? = null          // استان -> شهرستان‌ها
    private var cityLinks: Map<String, List<Pair<String, String>>>? = null   // شهر(نرمال) -> (استان، شهرستان)

    fun norm(t: String): String =
        t.replace("ي", "ی").replace("ك", "ک").replace("\u200c", "").replace("(تخمینی)", "")
            .replace(Regex("\\s+"), "").trim()

    @Synchronized
    private fun ensure(context: android.content.Context) {
        if (counties != null) return
        val byProv = HashMap<String, MutableList<County>>()
        context.assets.open("iran_counties.txt").bufferedReader().useLines { lines ->
            lines.forEach { line ->
                val p = line.split('\t')
                if (p.size == 3) byProv.getOrPut(p[0]) { ArrayList() }.add(County(p[0], p[1], p[2].split(';').map(::polyToPath)))
            }
        }
        val links = HashMap<String, MutableList<Pair<String, String>>>()
        context.assets.open("iran_city_counties.txt").bufferedReader().useLines { lines ->
            lines.forEach { line ->
                val p = line.split('\t')
                if (p.size == 3) links.getOrPut(p[0]) { ArrayList() }.add(p[1] to p[2])
            }
        }
        counties = byProv
        cityLinks = links
    }

    fun of(context: android.content.Context, province: String): List<County> {
        ensure(context)
        return counties?.get(province).orEmpty()
    }

    /** شهرستان‌های مربوط به نتیجه؛ خالی یعنی تطبیق پیدا نشد (فقط استان روشن می‌شه) */
    fun match(context: android.content.Context, provinces: Set<String>, cityText: String?): Set<String> {
        if (cityText.isNullOrBlank() || provinces.isEmpty()) return emptySet()
        ensure(context)
        val out = HashSet<String>()
        cityText.split("/").forEach { part ->
            cityLinks?.get(norm(part))?.forEach { (prov, county) -> if (prov in provinces) out += county }
        }
        return out
    }
}

@Composable
private fun ProvinceMap(
    selected: Set<String>,
    countyNames: Set<String>,
    onProvinceTap: ((String) -> Unit)? = null,
    onCountyTap: ((String) -> Unit)? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val paths = remember { parseProvincePaths() }
    val countyList = remember(selected) { selected.flatMap { CountyData.of(context, it) } }
    val base = PlakColors.CardHigh
    val line = PlakColors.Muted.copy(alpha = 0.45f)
    val hi = PlakColors.Green

    // محدوده‌ی دیده‌شده: کل ایران، یا استان(های) انتخاب‌شده با کمی حاشیه
    val target = remember(selected, paths) {
        val rects = selected.flatMap { paths[it].orEmpty() }.map { it.getBounds() }
        if (rects.isEmpty()) {
            floatArrayOf(0f, 0f, IRAN_MAP_W)
        } else {
            val l = rects.minOf { it.left }; val t = rects.minOf { it.top }
            val r = rects.maxOf { it.right }; val b = rects.maxOf { it.bottom }
            val aspect = IRAN_MAP_W / IRAN_MAP_H
            val w = maxOf((r - l) * 1.25f, (b - t) * 1.25f * aspect, IRAN_MAP_W * 0.18f).coerceAtMost(IRAN_MAP_W)
            val h = w / aspect
            val x = ((l + r) / 2f - w / 2f).coerceIn(0f, IRAN_MAP_W - w)
            val y = ((t + b) / 2f - h / 2f).coerceIn(0f, IRAN_MAP_H - h)
            floatArrayOf(x, y, w)
        }
    }
    val spec = androidx.compose.animation.core.tween<Float>(650, easing = androidx.compose.animation.core.FastOutSlowInEasing)
    val vx by androidx.compose.animation.core.animateFloatAsState(target[0], spec, label = "mapX")
    val vy by androidx.compose.animation.core.animateFloatAsState(target[1], spec, label = "mapY")
    val vw by androidx.compose.animation.core.animateFloatAsState(target[2], spec, label = "mapW")
    val zoomed = selected.isNotEmpty()
    val canTap = onProvinceTap != null || onCountyTap != null
    val provRegions = remember(paths) { paths.mapValues { it.value.toRegions() } }
    val countyRegions = remember(countyList) { countyList.map { it to it.paths.toRegions() } }
    // ---- زوم و جابه‌جایی با انگشت (فقط در نقشه‌ی لمسی) ----
    // userW = پهنای دیده‌شده (واحد نقشه)؛ userCx/Cy = مرکز دیده‌شده. با عوض‌شدن انتخاب، به نمای خودکار برمی‌گرده.
    var userActive by remember(selected) { mutableStateOf(false) }
    var userW by remember(selected) { mutableStateOf(IRAN_MAP_W) }
    var userCx by remember(selected) { mutableStateOf(0f) }
    var userCy by remember(selected) { mutableStateOf(0f) }
    val aspect = IRAN_MAP_W / IRAN_MAP_H
    val ew = if (userActive) userW else vw
    val eh = ew / aspect
    val ecx = if (userActive) userCx else vx + vw / 2f
    val ecy = if (userActive) userCy else vy + (vw / aspect) / 2f
    val ex = (ecx - ew / 2f).coerceIn(0f, (IRAN_MAP_W - ew).coerceAtLeast(0f))
    val ey = (ecy - eh / 2f).coerceIn(0f, (IRAN_MAP_H - eh).coerceAtLeast(0f))
    // نمای فعلی (برای گسچرها) و نمای پایه (برای تشخیص «زوم بیشتر از حالت خودکار»)
    val view = remember { FloatArray(3) }
    view[0] = ex; view[1] = ey; view[2] = ew
    val baseView = remember { FloatArray(3) }
    baseView[0] = vx; baseView[1] = vy; baseView[2] = vw

    val tapModifier = if (!canTap) Modifier else Modifier.pointerInput(selected, countyRegions) {
        detectTapGestures { off ->
            val sc = size.width / view[2]
            val mx = (view[0] + off.x / sc).toInt()
            val my = (view[1] + off.y / sc).toInt()
            val county = findCountyAt(countyRegions, mx, my)
            if (county != null) {
                onCountyTap?.invoke(county)
            } else {
                val prov = findProvinceAt(provRegions, mx, my)
                if (prov != null) onProvinceTap?.invoke(prov)
            }
        }
    }
    val gestureModifier = if (!canTap) Modifier else Modifier.pointerInput(selected) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            var pastSlop = false
            var movedPan = Offset.Zero
            var movedZoom = 1f
            do {
                val event = awaitPointerEvent()
                val fingers = event.changes.count { it.pressed }
                val zoom = event.calculateZoom()
                val pan = event.calculatePan()
                val centroid = event.calculateCentroid(useCurrent = false)
                if (!pastSlop) {
                    movedPan += pan
                    movedZoom *= zoom
                    if (movedPan.getDistance() > viewConfiguration.touchSlop || kotlin.math.abs(movedZoom - 1f) > 0.04f) pastSlop = true
                }
                // نقشه‌ی کامل ایران جابه‌جا نمی‌شه و کشیدن با یک انگشت صفحه رو اسکرول می‌کنه؛
                // به‌محض زوم (انتخاب استان یا زوم با دو انگشت) یک انگشت هم نقشه رو جابه‌جا می‌کنه
                val canMove = fingers >= 2 || view[2] < IRAN_MAP_W * 0.97f
                if (pastSlop && canMove && centroid != Offset.Unspecified && (zoom != 1f || pan != Offset.Zero)) {
                    val sc = size.width / view[2]
                    val mapX = view[0] + centroid.x / sc
                    val mapY = view[1] + centroid.y / sc
                    val nw = (view[2] / zoom).coerceIn(IRAN_MAP_W * 0.06f, IRAN_MAP_W)
                    val nh = nw / aspect
                    val nsc = size.width / nw
                    val nx = (mapX - centroid.x / nsc - pan.x / nsc).coerceIn(0f, (IRAN_MAP_W - nw).coerceAtLeast(0f))
                    val ny = (mapY - centroid.y / nsc - pan.y / nsc).coerceIn(0f, (IRAN_MAP_H - nh).coerceAtLeast(0f))
                    userW = nw
                    userCx = nx + nw / 2f
                    userCy = ny + nh / 2f
                    userActive = true
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            } while (event.changes.any { it.pressed })
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PlakRadius.Medium))
            .background(PlakColors.Bg.copy(alpha = 0.45f))
            .border(1.dp, PlakColors.Outline.copy(alpha = 0.3f), RoundedCornerShape(PlakRadius.Medium))
            .padding(12.dp)
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .aspectRatio(IRAN_MAP_W / IRAN_MAP_H)
                .clip(RoundedCornerShape(PlakRadius.Small))
                .then(gestureModifier)
                .then(tapModifier)
        ) {
            val sc = size.width / ew
            withTransform({
                translate(-ex * sc, -ey * sc)
                scale(sc, sc, pivot = Offset.Zero)
            }) {
                val stroke = 1.0f / sc
                paths.forEach { (name, list) ->
                    if (name !in selected) list.forEach {
                        drawPath(it, base.copy(alpha = if (zoomed) 0.55f else 1f))
                        drawPath(it, line, style = Stroke(stroke))
                    }
                }
                if (countyList.isNotEmpty()) {
                    // نمای شهرستان: استان انتخاب‌شده با مرز شهرستان‌ها، شهرستان(های) نتیجه سبز
                    val hit = countyList.filter { it.name in countyNames }
                    val anyHit = hit.isNotEmpty()
                    countyList.forEach { c ->
                        val on = c.name in countyNames
                        c.paths.forEach {
                            drawPath(it, if (on) hi.copy(alpha = 0.9f) else if (anyHit) base else hi.copy(alpha = 0.45f))
                            drawPath(it, if (on) hi else line, style = Stroke(if (on) stroke * 1.6f else stroke * 0.8f))
                        }
                    }
                    // دور استان یک خط پررنگ‌تر
                    selected.forEach { p -> paths[p]?.forEach { drawPath(it, hi.copy(alpha = 0.9f), style = Stroke(stroke * 1.8f)) } }
                } else {
                    paths.forEach { (name, list) ->
                        if (name in selected) list.forEach {
                            drawPath(it, hi.copy(alpha = 0.28f), style = Stroke(stroke * 9f))
                            drawPath(it, hi)
                        }
                    }
                }
            }
        }
        Text(
            "نقشه: Emad Asefi",
            color = PlakColors.Muted.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            modifier = Modifier.align(Alignment.BottomStart).padding(4.dp)
        )
    }
}

/** نوار راهنمای زیر نقشه + دکمه‌ی «کل ایران» */
@Composable
private fun MapHintRow(text: String, showReset: Boolean, onReset: () -> Unit) {
    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text,
            color = PlakColors.Muted,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.weight(1f)
        )
        if (showReset) {
            Text(
                "کل ایران",
                color = PlakColors.Green,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(PlakColors.Green.copy(alpha = 0.14f))
                    .clickable { onReset() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

/** ناحیه‌های قابل‌لمس (برای تشخیص اینکه کاربر روی کدام استان/شهرستان زده) */
private fun List<Path>.toRegions(): List<Region> = map { p ->
    val ap = p.asAndroidPath()
    val b = RectF()
    ap.computeBounds(b, true)
    val clip = Region(
        b.left.toInt() - 1, b.top.toInt() - 1,
        b.right.toInt() + 1, b.bottom.toInt() + 1
    )
    Region().also { it.setPath(ap, clip) }
}

private fun regionsHit(list: List<Region>, x: Int, y: Int): Boolean = list.any { it.contains(x, y) }

private fun findProvinceAt(map: Map<String, List<Region>>, x: Int, y: Int): String? =
    map.entries.firstOrNull { regionsHit(it.value, x, y) }?.key

private fun findCountyAt(list: List<Pair<CountyData.County, List<Region>>>, x: Int, y: Int): String? =
    list.firstOrNull { regionsHit(it.second, x, y) }?.first?.name

/** تعداد استان‌های نقشه (۳۱) و نام‌هاشون؛ برای آمار «استان‌های دیده‌شده» */
val IRAN_PROVINCE_NAMES: Set<String> get() = IRAN_PROVINCE_PATHS.keys

/**
 * نقشه‌ی غیرلمسی آمار در سطح شهرستان: هر شهرستان به نسبت تعداد پلاک ثبت‌شده‌اش سبز می‌شه.
 * پلاک‌هایی که شهرستانشون مشخص نیست (فقط استان) همه‌ی شهرستان‌های اون استان رو کم‌رنگ روشن می‌کنن.
 */
@Composable
fun SeenProvincesMap(history: List<com.golshan.plakyab.data.Detection>, modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val provincePaths = remember { parseProvincePaths() }
    val allCounties = remember { IRAN_PROVINCE_NAMES.flatMap { CountyData.of(context, it) } }
    val counts = remember(history) {
        val county = HashMap<String, Int>()      // «استان|شهرستان» -> تعداد
        val provOnly = HashMap<String, Int>()    // استان -> تعداد پلاک‌های بدون شهرستان مشخص
        history.forEach { d ->
            val prov = provinceKeys(d.province).firstOrNull { it in IRAN_PROVINCE_NAMES } ?: return@forEach
            val matched = CountyData.match(context, setOf(prov), d.city)
            if (matched.isEmpty()) provOnly[prov] = (provOnly[prov] ?: 0) + 1
            else matched.forEach { c -> county["$prov|$c"] = (county["$prov|$c"] ?: 0) + 1 }
        }
        county to provOnly
    }
    val countyCounts = counts.first
    val provOnly = counts.second
    val maxC = (countyCounts.values.maxOrNull() ?: 0).coerceAtLeast(1)
    val base = PlakColors.CardHigh
    val countyLine = PlakColors.Muted.copy(alpha = 0.30f)
    val provLine = PlakColors.Muted.copy(alpha = 0.60f)
    val hi = PlakColors.Green
    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio(IRAN_MAP_W / IRAN_MAP_H)
    ) {
        val sc = size.width / IRAN_MAP_W
        withTransform({ scale(sc, sc, pivot = Offset.Zero) }) {
            allCounties.forEach { c ->
                val n = countyCounts["${c.province}|${c.name}"] ?: 0
                val provN = provOnly[c.province] ?: 0
                c.paths.forEach {
                    drawPath(it, base)
                    if (n > 0) drawPath(it, hi.copy(alpha = 0.30f + 0.70f * (n.toFloat() / maxC)))
                    else if (provN > 0) drawPath(it, hi.copy(alpha = 0.14f))
                    drawPath(it, countyLine, style = Stroke(0.6f / sc))
                }
            }
            // مرز استان‌ها روی شهرستان‌ها، کمی ضخیم‌تر
            provincePaths.values.forEach { list -> list.forEach { drawPath(it, provLine, style = Stroke(1.3f / sc)) } }
        }
    }
}
