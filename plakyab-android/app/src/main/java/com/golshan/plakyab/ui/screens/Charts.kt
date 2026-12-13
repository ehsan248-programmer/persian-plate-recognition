package com.golshan.plakyab.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golshan.plakyab.ocr.PlateParser
import com.golshan.plakyab.ui.theme.PlakColors

/** یک تکه‌ی نمودار حلقه‌ای */
class DonutSlice(val label: String, val value: Int, val color: Color)

/** نمودار حلقه‌ای با متن وسط؛ برای «سهم هر نوع» و «نرخ خواندن» */
@Composable
fun DonutChart(
    slices: List<DonutSlice>,
    centerTop: String,
    centerBottom: String,
    modifier: Modifier = Modifier,
    diameter: Dp = 120.dp
) {
    val total = slices.sumOf { it.value }.coerceAtLeast(1)
    val parts = slices.count { it.value > 0 }
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = this.size.minDimension * 0.17f
            val arc = Size(this.size.width - stroke, this.size.height - stroke)
            var start = -90f
            slices.forEach { s ->
                if (s.value > 0) {
                    val sweep = 360f * s.value / total
                    val gap = if (parts > 1) 2.5f else 0f
                    drawArc(
                        color = s.color,
                        startAngle = start + gap / 2f,
                        sweepAngle = (sweep - gap).coerceAtLeast(0.5f),
                        useCenter = false,
                        topLeft = Offset(stroke / 2f, stroke / 2f),
                        size = arc,
                        style = Stroke(width = stroke)
                    )
                    start += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerTop, color = PlakColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (centerBottom.isNotEmpty()) {
                Text(centerBottom, color = PlakColors.Muted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** راهنمای رنگ کنار نمودار حلقه‌ای: نقطه‌ی رنگی، نام، تعداد و درصد */
@Composable
fun DonutLegend(slices: List<DonutSlice>, modifier: Modifier = Modifier) {
    val total = slices.sumOf { it.value }.coerceAtLeast(1)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        slices.filter { it.value > 0 }.forEach { s ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(s.color))
                Spacer(Modifier.width(8.dp))
                Text(
                    s.label,
                    color = PlakColors.Text,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                Text(
                    PlateParser.toPersianDigits(s.value) + " · " +
                        PlateParser.toPersianDigits(Math.round(100f * s.value / total)) + "٪",
                    color = PlakColors.Muted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

/**
 * نمودار میله‌ای ساده با عدد بالای هر میله و برچسب پایین (راست‌به‌چپ؛ اولی سمت راست).
 * برچسب‌ها فقط هر چند تا یکی نشون داده می‌شن تا به هم نچسبن.
 */
@Composable
fun BarChart(
    values: List<Int>,
    labels: List<String>,
    color: Color,
    modifier: Modifier = Modifier,
    barAreaHeight: Dp = 110.dp,
    showValues: Boolean = true,
    labelEvery: Int = 1
) {
    val maxV = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            values.forEachIndexed { i, v ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.fillMaxWidth().height(barAreaHeight), contentAlignment = Alignment.BottomCenter) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (showValues && v > 0) {
                                Text(
                                    PlateParser.toPersianDigits(v),
                                    color = PlakColors.Muted,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    modifier = Modifier.wrapContentWidth(unbounded = true)
                                )
                            }
                            val h = if (v <= 0) 2.dp else (barAreaHeight - 16.dp) * (v.toFloat() / maxV)
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(h.coerceAtLeast(2.dp))
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(if (v == maxV && v > 0) color else color.copy(alpha = 0.55f))
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (i % labelEvery == 0) labels.getOrElse(i) { "" } else "",
                        color = PlakColors.Muted,
                        fontSize = 9.sp,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.wrapContentWidth(unbounded = true)
                    )
                }
            }
        }
    }
}

/** فهرست میله‌ای افقی (برای استان‌ها و شهرها) */
@Composable
fun HBarList(rows: List<Pair<String, Int>>, color: Color, modifier: Modifier = Modifier) {
    val maxV = (rows.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { (name, count) ->
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        color = PlakColors.Text,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 1
                    )
                    Text(
                        "⁦" + PlateParser.toPersianDigits(count) + "⁩",
                        color = color,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(5.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(PlakColors.CardHigh)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(count.toFloat() / maxV)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }
        }
    }
}

/** کارت نمودار: عنوان + توضیح کوتاه + محتوا */
@Composable
fun ChartCard(title: String, subtitle: String? = null, content: @Composable () -> Unit) {
    AppCard(padding = 14.dp) {
        Text(title, color = PlakColors.Text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        if (subtitle != null) {
            Text(subtitle, color = PlakColors.Muted, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

/** ردیف پیشرفت: «برچسب ... X از Y» با نوار */
@Composable
fun ProgressRow(label: String, value: Int, total: Int, color: Color, modifier: Modifier = Modifier) {
    val frac = if (total <= 0) 0f else (value.toFloat() / total).coerceIn(0f, 1f)
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = PlakColors.Text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Text(
                "\u2067" + PlateParser.toPersianDigits(value) + " از " + PlateParser.toPersianDigits(total) + "\u2069",
                color = color,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(5.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(PlakColors.CardHigh)) {
            Box(Modifier.fillMaxWidth(frac).fillMaxHeight().clip(CircleShape).background(color))
        }
    }
}
