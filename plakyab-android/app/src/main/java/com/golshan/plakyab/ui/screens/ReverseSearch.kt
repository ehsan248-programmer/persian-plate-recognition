package com.golshan.plakyab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golshan.plakyab.data.CityCodes
import com.golshan.plakyab.ocr.PlateParser
import com.golshan.plakyab.ui.NavIcon
import com.golshan.plakyab.ui.NavIconKind
import com.golshan.plakyab.ui.theme.PlakColors
import com.golshan.plakyab.ui.theme.PlakRadius

private const val ALL = ""

/** جستجوی معکوس: استان (و در صورت تمایل شهرستان) رو انتخاب کن تا کدهای پلاکش بیاد */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReverseSearchContent(
    target: com.golshan.plakyab.MapTarget? = null,
    onTargetUsed: () -> Unit = {},
    history: List<com.golshan.plakyab.data.Detection> = emptyList()
) {
    val provinces = remember {
        CityCodes.entries.map { it.province }.distinct().sorted()
    }
    var province by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf(ALL) }
    var showPicker by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var county by rememberSaveable { mutableStateOf("") }

    // «مشاهده روی نقشه» از یک پلاک: استان و (در صورت وجود) شهرستانش انتخاب می‌شه
    LaunchedEffect(target) {
        val t = target
        if (t != null) {
            if (t.province in provinces) {
                val cs = CityCodes.entries.filter { it.province == t.province }.map { it.city }.filter { it != "-" }.distinct()
                province = t.province
                city = if (t.city.isNotEmpty() && t.city in cs) t.city else ALL
                county = ""
            }
            onTargetUsed()
        }
    }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val provKey = province.removePrefix("استان").trim()

    val provEntries = remember(province) { CityCodes.entries.filter { it.province == province } }
    val cities = remember(province) {
        provEntries.map { it.city }.filter { it != "-" }.distinct()
    }
    val countyEntries = remember(province, county) {
        if (county.isEmpty()) emptyList()
        else provEntries.filter { it.city != "-" && county in CountyData.match(ctx, setOf(provKey), it.city) }
    }
    // شهرستانی که با نقشه انتخاب شده ولی کد جداگانه ندارد: کدهای عمومی استان نشان داده می‌شود
    val countyHasNoCodes = county.isNotEmpty() && countyEntries.isEmpty()
    val shown = remember(province, city, county, countyEntries) {
        when {
            county.isNotEmpty() ->
                if (countyEntries.isEmpty()) provEntries.filter { it.city == "-" } else countyEntries
            city == ALL -> provEntries
            else -> provEntries.filter { it.city == city }
        }
    }

    // استان و شهرستان در یک ردیف (جمع‌وجور)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CompactPicker(
            label = "استان",
            value = if (province.isEmpty()) "انتخاب کن" else province.removePrefix("استان").trim(),
            active = province.isNotEmpty(),
            enabled = true,
            modifier = Modifier.weight(1f),
            onClick = { showPicker = true }
        )
        CompactPicker(
            label = "شهرستان",
            value = when {
                province.isEmpty() || cities.size <= 1 -> "—"
                county.isNotEmpty() -> county
                city == ALL -> "همه"
                else -> city
            },
            active = county.isNotEmpty() || city != ALL,
            enabled = province.isNotEmpty() && cities.size > 1,
            modifier = Modifier.weight(1f),
            onClick = { showCityPicker = true }
        )
    }


    // نقشه‌ی لمسی: روی استان بزن تا زوم شود، بعد روی شهرستان بزن تا کدهایش بیاید
    IranMapCard(
        province = province.ifEmpty { null },
        cityText = if (province.isEmpty() || city == ALL) null else city,
        highlightCounty = county.ifEmpty { null },
        onProvinceTap = { key ->
            val name = "استان $key"
            if (name != province && name in provinces) {
                province = name; city = ALL; county = ""
            }
        },
        onCountyTap = { name -> county = name; city = ALL },
        onReset = { province = ""; city = ALL; county = "" }
    )

    if (province.isNotEmpty()) {
        SectionLabel(
            when {
                countyHasNoCodes -> "کد پلاک‌های $county (بدون کد جدا؛ کدهای استان)"
                county.isNotEmpty() -> "کد پلاک‌های $county"
                else -> "کد پلاک‌ها"
            }
        )
        shown.groupBy { it.city }.forEach { (c, list) ->
            AppCard(padding = 14.dp) {
                Text(
                    if (c == "-") "سایر شهرستان‌ها (فقط استان مشخصه)" else c,
                    color = PlakColors.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    list.forEach { e ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            MiniPlate(PlateParser.toPersianDigits(e.code), e.letters)
                            if (e.hasRange) {
                                Text(
                                    rangeLabel(e),
                                    color = PlakColors.Muted,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // شهرستان مؤثر: انتخاب مستقیم یا تنها شهرستانِ مربوط به شهر انتخاب‌شده
    val effCounty = remember(province, city, county) {
        if (county.isNotEmpty()) county
        else if (province.isNotEmpty() && city != ALL) CountyData.match(ctx, setOf(provKey), city).singleOrNull().orEmpty()
        else ""
    }
    if (province.isNotEmpty() && effCounty.isNotEmpty()) {
        CountyInfoCard(
            provKey = provKey,
            county = effCounty,
            history = history,
            onNeighbor = { p, c ->
                val full = "استان $p"
                if (full in provinces) { province = full; city = ALL; county = c }
            }
        )
    }

    if (showPicker) {
        PickerSheet(
            title = "انتخاب استان",
            items = provinces.map { it to it },
            selected = province,
            onPick = { province = it; city = ALL; county = ""; showPicker = false },
            onDismiss = { showPicker = false }
        )
    }
    if (showCityPicker) {
        PickerSheet(
            title = "انتخاب شهرستان",
            items = listOf(ALL to "همه‌ی شهرستان‌ها") + cities.map { it to it },
            selected = city,
            onPick = { city = it; county = ""; showCityPicker = false },
            onDismiss = { showCityPicker = false }
        )
    }
}

/** کارت اطلاعات آفلاین شهرستان: مرکز، جمعیت، تعداد پلاک دیده‌شده و شهرستان‌های همجوار */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CountyInfoCard(
    provKey: String,
    county: String,
    history: List<com.golshan.plakyab.data.Detection>,
    onNeighbor: (String, String) -> Unit
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val info = remember(provKey, county) { CountyData.info(ctx, provKey, county) }
    val seen = remember(history, provKey, county) {
        history.count { d ->
            provinceKeys(d.province).contains(provKey) && county in CountyData.match(ctx, setOf(provKey), d.city)
        }
    }
    fun fa(n: Int) = PlateParser.toPersianDigits(String.format(java.util.Locale.US, "%,d", n).replace(",", "٬"))
    AppCard(padding = 14.dp) {
        Text("درباره‌ی شهرستان $county", color = PlakColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        val rows = ArrayList<Pair<String, String>>()
        if (info != null && info.capital.isNotBlank()) rows += "مرکز" to info.capital
        if (info?.population != null) {
            val y = info.censusYear?.let { " (سرشماری " + PlateParser.toPersianDigits(it) + ")" }.orEmpty()
            rows += "جمعیت" to fa(info.population) + " نفر" + y
        }
        rows += "پلاک‌های دیده‌شده" to if (seen == 0) "هنوز پلاکی از اینجا ثبت نشده" else PlateParser.toPersianDigits(seen)
        rows.forEach { (k, v) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(k, color = PlakColors.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(110.dp))
                Text(v, color = PlakColors.Text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
        }
        if (info != null && info.population == null && info.capital.isBlank()) {
            Text(
                "جمعیت و مرکز این شهرستان در منبع داده ثبت نشده.",
                color = PlakColors.Muted,
                style = MaterialTheme.typography.labelSmall
            )
        }
        val nbs = info?.neighbors.orEmpty()
        if (nbs.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("شهرستان‌های همجوار", color = PlakColors.Muted, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                nbs.forEach { (p, c) ->
                    Text(
                        if (p == provKey) c else "$c ($p)",
                        color = PlakColors.Green,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(PlakColors.Green.copy(alpha = 0.12f))
                            .clickable { onNeighbor(p, c) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

/** توضیح بازه‌ی شماره‌ی پلاک؛ شماره‌ی ۱۱ شروع همه‌ی سری‌هاست و جزو محدودیت حساب نمی‌شه */
private fun rangeLabel(e: com.golshan.plakyab.data.CityEntry): String {
    val lo = e.minNo > 11
    val hi = e.maxNo < 99
    fun f(n: Int) = PlateParser.toPersianDigits(n.toString())
    return when {
        lo && hi -> "شماره‌ی ${f(e.minNo)} تا ${f(e.maxNo)}"
        lo -> "از شماره‌ی ${f(e.minNo)}"
        else -> "تا شماره‌ی ${f(e.maxNo)}"
    }
}

/** پلاک کوچک شبیه پلاک واقعی: کد شهر سمت راست، حروف، و نوار آبی سمت چپ */
@Composable
private fun MiniPlate(code: String, letters: String) {
    val ink = Color(0xFF111111)
    val shape = RoundedCornerShape(7.dp)
    Row(
        Modifier
            .height(38.dp)
            .clip(shape)
            .background(Color.White)
            .border(1.5.dp, ink, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(52.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Text(code, color = ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.width(1.5.dp).fillMaxHeight().background(ink))
        Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(
                if (letters == "*") "همه" else letters.toList().joinToString(" "),
                color = if (letters == "*") Color(0xFF777777) else ink,
                fontSize = if (letters == "*") 12.sp else 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        Box(Modifier.width(14.dp).fillMaxHeight().background(Color(0xFF1F3F9F)), contentAlignment = Alignment.Center) {
            Text("IR", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickerSheet(
    title: String,
    items: List<Pair<String, String>>,
    selected: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = PlakColors.Card
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, color = PlakColors.Text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(4.dp))
            items.forEach { (p, label) ->
                val sel = p == selected
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(PlakRadius.Medium))
                        .background(if (sel) PlakColors.Green.copy(alpha = 0.16f) else PlakColors.CardHigh)
                        .clickable { onPick(p) }
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                ) {
                    Text(
                        label,
                        color = if (sel) PlakColors.Green else PlakColors.Text,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** کمبوباکس کوچک: برچسب کوچک بالا، مقدار پایین، فلش سمت چپ */
@Composable
private fun CompactPicker(
    label: String,
    value: String,
    active: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(PlakRadius.Medium)
    val border = if (active) PlakColors.Green.copy(alpha = 0.7f) else PlakColors.Outline
    Row(
        modifier
            .clip(shape)
            .background(PlakColors.Card)
            .border(1.dp, border, shape)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = PlakColors.Muted, style = MaterialTheme.typography.labelSmall)
            Text(
                value,
                color = if (!enabled) PlakColors.Muted else if (active) PlakColors.Green else PlakColors.Text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        if (enabled) NavIcon(NavIconKind.Search, PlakColors.Muted, 18.dp)
    }
}
