package com.golshan.plakyab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.golshan.plakyab.MainViewModel
import com.golshan.plakyab.data.Detection
import com.golshan.plakyab.ocr.PlateParser
import com.golshan.plakyab.ui.NavIcon
import com.golshan.plakyab.ui.NavIconKind
import com.golshan.plakyab.ui.theme.PlakColors
import kotlinx.coroutines.launch

@Composable
fun HistoryScreen(vm: MainViewModel) {
    val history by vm.history.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf<Detection?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "سوابق",
            subtitle = PlateParser.toPersianDigits(history.size) + " پلاک ثبت‌شده",
            actions = {
                HeaderIconButton(NavIconKind.Chart, PlakColors.Green, "آمار سوابق", enabled = history.isNotEmpty()) {
                    showStats = true
                }
                HeaderIconButton(NavIconKind.Export, PlakColors.Blue, "خروجی اکسل", enabled = history.isNotEmpty()) {
                    vm.exportCsv(fromHistory = true)
                }
                HeaderIconButton(NavIconKind.Trash, PlakColors.Red, "پاک کردن همه‌ی سوابق", enabled = history.isNotEmpty()) {
                    confirmClear = true
                }
            }
        )

        if (history.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyState(
                    NavIconKind.History,
                    "هنوز پلاکی شناسایی نشده",
                    "پلاک‌هایی که اسکن کنی اینجا ذخیره می‌شن"
                )
            }
        } else {
            val listState = rememberLazyListState()
            val scope = rememberCoroutineScope()
            val canScrollMore by remember { derivedStateOf { listState.canScrollForward } }
            val scrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 2 } }
            val barColor = PlakColors.Muted
            val bgColor = PlakColors.Bg

            Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            drawContent()
                            // نوار اسکرول باریک کنار صفحه (فقط وقتی لیست بلند باشه)
                            val total = listState.layoutInfo.totalItemsCount
                            val visible = listState.layoutInfo.visibleItemsInfo.size
                            if (total > visible && visible > 0) {
                                val trackH = size.height
                                val thumbH = (trackH * visible / total).coerceAtLeast(36.dp.toPx())
                                val first = listState.firstVisibleItemIndex
                                val maxFirst = (total - visible).coerceAtLeast(1)
                                val y = (trackH - thumbH) * (first.toFloat() / maxFirst).coerceIn(0f, 1f)
                                drawRoundRect(
                                    color = barColor.copy(alpha = 0.55f),
                                    topLeft = Offset(size.width - 4.dp.toPx(), y),
                                    size = Size(3.dp.toPx(), thumbH),
                                    cornerRadius = CornerRadius(2.dp.toPx())
                                )
                            }
                        },
                    state = listState,
                    contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 4.dp, bottom = 72.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // کلید نمی‌ذاریم چون یه پلاک ممکنه در نشست‌های مختلف چند بار ثبت شده باشه
                    itemsIndexed(history) { _, d ->
                        PlateCard(d, onClick = { selected = d }, showDate = true, onDelete = { vm.deleteHistoryItem(d) })
                    }
                }

                // محو شدن پایین لیست: یعنی «ادامه دارد»
                if (canScrollMore) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .height(56.dp)
                            .background(Brush.verticalGradient(listOf(bgColor.copy(alpha = 0f), bgColor)))
                    )
                }

                // شمارنده‌ی موقعیت: «۵ از ۴۰»
                Row(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = ScreenPadding, bottom = 12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(PlakColors.CardHigh)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val last = (listState.firstVisibleItemIndex + listState.layoutInfo.visibleItemsInfo.size)
                        .coerceIn(1, history.size)
                    Text(
                        "\u2067" + PlateParser.toPersianDigits(last) + " از " + PlateParser.toPersianDigits(history.size) + "\u2069",
                        color = PlakColors.Muted,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                // برگشت به بالا
                if (scrolled) {
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = ScreenPadding, bottom = 8.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(PlakColors.Green)
                            .clickable { scope.launch { listState.animateScrollToItem(0) } },
                        contentAlignment = Alignment.Center
                    ) { NavIcon(NavIconKind.ArrowUp, PlakColors.OnAccent, 22.dp, "برگشت به بالا") }
                }
            }
        }
    }

    selected?.let { d ->
        DetailSheet(d, onDelete = { vm.deleteHistoryItem(d) }, onShowOnMap = { vm.showOnMap(d) }, onDismiss = { selected = null })
    }

    if (showStats) {
        var scan by remember { mutableStateOf(vm.scanStatsSnapshot()) }
        StatsSheet(
            history = history,
            scanBoxes = scan.first,
            scanReads = scan.second,
            onResetScan = { vm.resetScanStats(); scan = 0L to 0L },
            onOpenItem = { d -> showStats = false; selected = d },
            onDismiss = { showStats = false }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = PlakColors.Card,
            title = { Text("پاک کردن همه‌ی سوابق؟", color = PlakColors.Text, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    PlateParser.toPersianDigits(history.size) + " پلاک ثبت‌شده برای همیشه حذف می‌شه.",
                    color = PlakColors.Muted
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.clearHistory(); confirmClear = false }) {
                    Text("پاک کن", color = PlakColors.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("انصراف", color = PlakColors.Muted) }
            }
        )
    }
}

private fun topCounts(items: List<String>, n: Int): List<Pair<String, Int>> =
    items.groupingBy { it }.eachCount().entries
        .sortedByDescending { it.value }.take(n).map { it.key to it.value }

private fun typeColor(t: com.golshan.plakyab.data.PlateType): androidx.compose.ui.graphics.Color = when (t) {
    com.golshan.plakyab.data.PlateType.Private -> androidx.compose.ui.graphics.Color(0xFFB0BEC5)
    com.golshan.plakyab.data.PlateType.Government -> androidx.compose.ui.graphics.Color(0xFFE53935)
    com.golshan.plakyab.data.PlateType.Taxi -> androidx.compose.ui.graphics.Color(0xFFF9C80E)
    com.golshan.plakyab.data.PlateType.Public -> androidx.compose.ui.graphics.Color(0xFFFF9800)
    com.golshan.plakyab.data.PlateType.Police -> androidx.compose.ui.graphics.Color(0xFF2E8B57)
    com.golshan.plakyab.data.PlateType.Sepah -> androidx.compose.ui.graphics.Color(0xFF00897B)
    com.golshan.plakyab.data.PlateType.Army -> androidx.compose.ui.graphics.Color(0xFFC8A27A)
    com.golshan.plakyab.data.PlateType.Defense -> androidx.compose.ui.graphics.Color(0xFF4FA3D9)
    com.golshan.plakyab.data.PlateType.Special -> androidx.compose.ui.graphics.Color(0xFF9575CD)
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun StatsSheet(
    history: List<Detection>,
    scanBoxes: Long,
    scanReads: Long,
    onResetScan: () -> Unit,
    onOpenItem: (Detection) -> Unit,
    onDismiss: () -> Unit
) {
    val fa = { n: Int -> PlateParser.toPersianDigits(n) }
    val unique = history.map { it.plate }.distinct().size
    val avgConf = if (history.isEmpty()) 0 else history.sumOf { it.confidence } / history.size
    val suspicious = history.count { com.golshan.plakyab.data.PlateCheck.isSuspicious(it) }

    // ثبت در روزهای اخیر (۱۴ روز آخری که ثبت داشتی)
    val byDay = history.groupingBy { it.date }.eachCount().toSortedMap().entries.toList().takeLast(14)
    val dayValues = byDay.map { it.value }
    val dayLabels = byDay.map { PlateParser.toPersianDigits(it.key.drop(5)) }

    // استان‌ها و شهرهای دیده‌شده
    val provCounts = history.map { it.province.substringBefore(" / ").removePrefix("استان").trim() }
        .filter { it in IRAN_PROVINCE_NAMES }
        .groupingBy { it }.eachCount()
    val tableCities = remember { com.golshan.plakyab.data.CityCodes.entries.map { it.city }.filter { it != "-" }.toSet() }
    val seenCities = history.filter { it.cityKnown }.map { it.cityName }.filter { it in tableCities }.distinct().size

    // پلاک‌های نیازمند بررسی: ناهماهنگ یا کم‌دقت
    val review = history.filter { com.golshan.plakyab.data.PlateCheck.isSuspicious(it) || it.confidence < 60 }
        .sortedBy { it.confidence }.take(5)

    // دقت خواندن (توزیع)
    val confBuckets = intArrayOf(
        history.count { it.confidence < 60 },
        history.count { it.confidence in 60..69 },
        history.count { it.confidence in 70..79 },
        history.count { it.confidence in 80..89 },
        history.count { it.confidence >= 90 }
    )

    val types = history.groupingBy { com.golshan.plakyab.data.PlateType.fromLetter(it.letter) }.eachCount()
        .entries.sortedByDescending { it.value }
    val typeSlices = types.map { DonutSlice(it.key.label, it.value, typeColor(it.key)) }
    val provinces = topCounts(history.map { it.province }.filter { it != "نامشخص" && " / " !in it && it.isNotBlank() && it != "-" }, 5)
    val cities = topCounts(history.filter { it.cityKnown && " / " !in it.cityName }.map { it.cityName }, 5)
    val repeated = history.groupingBy { it.plate }.eachCount().entries.filter { it.value > 1 }
        .sortedByDescending { it.value }.take(3)

    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = PlakColors.Bg
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("آمار و نمودار", color = PlakColors.Text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            // خلاصه
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoTile("کل ثبت‌ها", fa(history.size), Modifier.weight(1f))
                InfoTile("پلاک‌های متفاوت", fa(unique), Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoTile("میانگین اطمینان", fa(avgConf) + "٪", Modifier.weight(1f), valueColor = PlakColors.Green)
                InfoTile(
                    "پلاک‌های ناهماهنگ",
                    fa(suspicious),
                    Modifier.weight(1f),
                    valueColor = if (suspicious > 0) PlakColors.Yellow else PlakColors.Text
                )
            }

            // نقشه‌ی استان‌ها و شهرهای دیده‌شده: بالاتر از نمودارها، درست بعد از خلاصه
            if (history.isNotEmpty()) {
                ChartCard("استان‌ها و شهرهای دیده‌شده", "هر چه شهرستان پررنگ‌تر، پلاک بیشتری از آن ثبت شده؛ اگه شهرستان مشخص نبود کل استان کم‌رنگ می‌شه") {
                    SeenProvincesMap(history)
                    Spacer(Modifier.height(14.dp))
                    ProgressRow("استان", provCounts.size, IRAN_PROVINCE_NAMES.size, PlakColors.Green)
                    Spacer(Modifier.height(10.dp))
                    ProgressRow("شهر (از جدول)", seenCities, tableCities.size, PlakColors.Blue)
                }
            }

            // نرخ خواندن
            ChartCard(
                "نرخ خواندن",
                "از کادرهایی که دوربین یا عکس‌های گالری پلاک دیدن، چند تا با اطمینان خوانده شد"
            ) {
                val rate = if (scanBoxes <= 0L) 0 else Math.round(100f * scanReads / scanBoxes)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DonutChart(
                        slices = listOf(
                            DonutSlice("خوانده شد", scanReads.toInt(), PlakColors.Green),
                            DonutSlice("خوانده نشد", (scanBoxes - scanReads).toInt().coerceAtLeast(0), PlakColors.CardHigh)
                        ),
                        centerTop = if (scanBoxes <= 0L) "—" else fa(rate) + "٪",
                        centerBottom = "خواندن موفق",
                        diameter = 112.dp
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("کادر پلاک دیده‌شده: " + fa(scanBoxes.toInt()), color = PlakColors.Text, style = MaterialTheme.typography.bodySmall)
                        Text("کادر خوانده‌شده: " + fa(scanReads.toInt()), color = PlakColors.Green, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "شمارش بر اساس کادر هر فریم است؛ یک پلاک ممکنه چند بار شمرده بشه.",
                            color = PlakColors.Muted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                if (scanBoxes > 0L) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = onResetScan) { Text("صفر کردن این شمارنده", color = PlakColors.Muted) }
                }
            }

            if (history.isNotEmpty()) {
                ChartCard("ثبت در روزهای اخیر", "تعداد پلاک ثبت‌شده در هر روز (آخرین روزهای دارای ثبت)") {
                    BarChart(dayValues, dayLabels, PlakColors.Green, labelEvery = if (dayValues.size > 7) 3 else 1)
                }
                ChartCard("اطمینان خواندن", "هر ثبت با چند درصد اطمینان خوانده شده") {
                    BarChart(
                        confBuckets.toList(),
                        listOf("زیر ۶۰", "۶۰ تا ۶۹", "۷۰ تا ۷۹", "۸۰ تا ۸۹", "۹۰ به بالا"),
                        PlakColors.Yellow,
                        barAreaHeight = 90.dp
                    )
                }
                if (typeSlices.isNotEmpty()) {
                    ChartCard("نوع پلاک‌ها", "سهم هر نوع از کل ثبت‌ها") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DonutChart(typeSlices, fa(history.size), "ثبت", diameter = 112.dp)
                            Spacer(Modifier.width(16.dp))
                            DonutLegend(typeSlices, Modifier.weight(1f))
                        }
                    }
                }
                if (provinces.isNotEmpty()) {
                    ChartCard("پرتکرارترین استان‌ها") { HBarList(provinces, PlakColors.Green) }
                }
                if (cities.isNotEmpty()) {
                    ChartCard("پرتکرارترین شهرها") { HBarList(cities, PlakColors.Blue) }
                }
                if (review.isNotEmpty()) {
                    SectionLabel("نیازمند بررسی", Modifier.fillMaxWidth())
                    Text(
                        "پلاک‌های ناهماهنگ یا با اطمینان کمتر از ۶۰٪؛ برای اصلاح یا حذف، رویشان بزن",
                        color = PlakColors.Muted,
                        style = MaterialTheme.typography.labelSmall
                    )
                    review.forEach { d -> PlateCard(d, onClick = { onOpenItem(d) }, showDate = true) }
                }
                StatList(
                    "پلاک‌های تکراری",
                    repeated.map { (PlateParser.toPersianDigits(it.key)) to it.value },
                    fa
                )
            } else {
                Text(
                    "هنوز پلاکی ثبت نشده؛ بعد از چند ثبت، نمودارها اینجا پر می‌شن.",
                    color = PlakColors.Muted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatList(title: String, rows: List<Pair<String, Int>>, fa: (Int) -> String) {
    if (rows.isEmpty()) return
    SectionLabel(title, Modifier.fillMaxWidth())
    AppCard(padding = 12.dp) {
        rows.forEachIndexed { i, (name, count) ->
            if (i > 0) Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, color = PlakColors.Text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1)
                Text(
                    "\u2066" + fa(count) + " بار\u2069",
                    color = PlakColors.Green,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
