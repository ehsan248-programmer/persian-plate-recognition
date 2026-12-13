package com.golshan.plakyab.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golshan.plakyab.AppInfo
import com.golshan.plakyab.R
import com.golshan.plakyab.data.Detection
import com.golshan.plakyab.ocr.PlateParser
import com.golshan.plakyab.ui.NavIcon
import com.golshan.plakyab.ui.NavIconKind
import com.golshan.plakyab.ui.theme.PlakColors
import com.golshan.plakyab.ui.theme.PlakRadius

private const val LRM = "‎"

/** رشته‌ی ساعت/تاریخ با ارقام فارسی که BIDI بهم‌ریختش نکنه */
private fun ltrDigits(s: String) = LRM + PlateParser.toPersianDigits(s) + LRM

// =====================================================================
//  سیستم طراحی مشترک: همه‌ی صفحه‌ها فقط از همین اجزا ساخته می‌شن
// =====================================================================

/** فاصله‌ی افقی استاندارد صفحه‌ها */
val ScreenPadding = 16.dp

/** شعاع گوشه‌ی استاندارد کارت‌ها (بزرگ‌ترین اندازه‌ی گوشه در اپ) */
val CardRadius = PlakRadius.Large

/** هدر یکسان بالای همه‌ی صفحه‌ها: عنوان + زیرعنوان (+ لوگو) + اکشن‌ها */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showLogo: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = ScreenPadding, end = ScreenPadding, top = 10.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showLogo) {
            Image(
                painter = painterResource(R.drawable.plate_icon),
                contentDescription = AppInfo.NAME,
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(PlakRadius.Small))
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = PlakColors.Text,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            if (subtitle != null) {
                Text(subtitle, color = PlakColors.Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
        }
        actions()
    }
}

/** کارت استاندارد: پس‌زمینه‌ی کارت + حاشیه‌ی ظریف */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    borderColor: Color = PlakColors.Outline,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(CardRadius)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PlakColors.Card)
            .border(1.dp, borderColor, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content
    )
}

/** عنوان بخش داخل صفحه */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = PlakColors.Muted,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(horizontal = 4.dp)
    )
}

/** مربع گرد با آیکون داخلش (رنگ ملایم) */
@Composable
fun IconBadge(kind: NavIconKind, tint: Color, modifier: Modifier = Modifier, box: Dp = 40.dp, icon: Dp = 21.dp) {
    Box(
        modifier
            .size(box)
            .clip(RoundedCornerShape(box * 0.3f))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) { NavIcon(kind, tint, icon) }
}

/** دکمه‌ی آیکونی گرد (برای هدر): IconButton ماتریال با ناحیه‌ی لمس ۴۸dp */
@Composable
fun HeaderIconButton(
    kind: NavIconKind,
    tint: Color,
    contentDescription: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.padding(start = 4.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = PlakColors.Card,
            contentColor = tint,
            disabledContainerColor = PlakColors.Card,
            disabledContentColor = tint.copy(alpha = 0.35f)
        )
    ) { NavIcon(kind, LocalContentColor.current, 20.dp, contentDescription) }
}

/** دکمه‌ی اکشن با آیکون و متن: OutlinedButton ماتریال */
@Composable
fun ActionButton(kind: NavIconKind, text: String, modifier: Modifier = Modifier, tint: Color = PlakColors.Text, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(PlakRadius.Medium),
        border = BorderStroke(1.dp, PlakColors.Outline),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = PlakColors.Card, contentColor = PlakColors.Text),
        contentPadding = PaddingValues(horizontal = 8.dp)
    ) {
        NavIcon(kind, tint, 18.dp)
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

/** دکمه‌ی اصلی تمام‌عرض */
@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, icon: NavIconKind? = null, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(PlakRadius.Medium),
        colors = ButtonDefaults.buttonColors(
            containerColor = PlakColors.Green,
            contentColor = PlakColors.OnAccent,
            disabledContainerColor = PlakColors.CardHigh,
            disabledContentColor = PlakColors.Muted
        )
    ) {
        if (icon != null) {
            NavIcon(icon, if (enabled) PlakColors.OnAccent else PlakColors.Muted, 20.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
    }
}

/** حالت خالی یکسان برای لیست‌ها */
@Composable
fun EmptyState(kind: NavIconKind, title: String, desc: String? = null, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconBadge(kind, PlakColors.Muted, box = 56.dp, icon = 28.dp)
        Text(title, color = PlakColors.Text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        if (desc != null) {
            Text(desc, color = PlakColors.Muted, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, lineHeight = 18.sp)
        }
    }
}

/** کاشی اطلاعات: برچسب کوچک + مقدار */
@Composable
fun InfoTile(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = PlakColors.Text) {
    Column(
        modifier
            .clip(RoundedCornerShape(PlakRadius.Medium))
            .background(PlakColors.CardHigh)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, color = PlakColors.Muted, style = MaterialTheme.typography.labelSmall)
        Text(
            value,
            color = valueColor,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// =====================================================================
//  کارت پلاک (نتایج + سوابق)
// =====================================================================

/** رنگ وضعیت نتیجه: سبز = قطعی، زرد = تخمینی یا اطمینان پایین (قرمز فقط برای خطاست) */
@Composable
fun statusColor(d: Detection): Color =
    if (d.isEstimate || d.confidence < 70) PlakColors.Yellow else PlakColors.Green

/** پلاک واقعی + درصد اطمینان؛ زیرش شهرستان، استان و زمان */
@Composable
fun PlateCard(d: Detection, onClick: () -> Unit, showDate: Boolean = false, onDelete: (() -> Unit)? = null) {
    val accent = statusColor(d)
    AppCard(onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlateView(PlateParts.from(d), Modifier.width(176.dp), height = 42.dp)
            Spacer(Modifier.weight(1f))
            ConfidenceBadge(d.confidence, accent)
            Spacer(Modifier.width(4.dp))
            // نشانه‌ی «قابل لمس»: با لمس کارت، جزئیات و «مشاهده روی نقشه» باز می‌شه
            NavIcon(NavIconKind.Chevron, PlakColors.Muted, 20.dp)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(NavIconKind.Pin, accent, box = 34.dp, icon = 18.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    d.cityLabel,
                    color = if (d.cityKnown) PlakColors.Text else PlakColors.Muted,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val type = com.golshan.plakyab.data.PlateType.fromLetter(d.letter)
                Text(
                    buildString {
                        append(d.province)
                        if (!type.isPrivate) append(" · ").append(type.label)
                        if (com.golshan.plakyab.data.PlateCheck.isSuspicious(d)) append(" · ناهماهنگ")
                    },
                    color = PlakColors.Muted,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            val whenText = if (showDate && d.date.isNotEmpty()) "${d.date}  ${d.time}" else d.time
            Text(ltrDigits(whenText), color = PlakColors.Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            if (onDelete != null) {
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(PlakColors.Red.copy(alpha = 0.12f))
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) { NavIcon(NavIconKind.Trash, PlakColors.Red, 18.dp, "حذف این مورد") }
            }
        }
    }
}

@Composable
fun ConfidenceBadge(confidence: Int, color: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(PlakRadius.Small))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            "اطمینان تشخیص " + "\u2066" + PlateParser.toPersianDigits(confidence) + "٪" + "\u2069",
            color = color,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
    }
}

/** کاشی کوچک اطلاعات برای شیت جزئیات: برچسب ریز بالا، مقدار پایین */
@Composable
private fun MiniTile(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = PlakColors.Text) {
    Column(
        modifier
            .clip(RoundedCornerShape(PlakRadius.Medium))
            .background(PlakColors.CardHigh)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(label, color = PlakColors.Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        Text(
            value,
            color = valueColor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** شیت جزئیات: پلاک، شهرستان و استان، چند کاشی کوچک و یک ردیف دکمه‌ی جمع‌وجور */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailSheet(
    d: Detection,
    onDelete: (() -> Unit)? = null,
    onShowOnMap: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val accent = statusColor(d)
    val type = com.golshan.plakyab.data.PlateType.fromLetter(d.letter)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = PlakColors.Bg
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PlateView(PlateParts.from(d), Modifier.fillMaxWidth(0.86f), height = 62.dp)

            // سرتیتر: شهرستان (درشت) و زیرش استان و نوع پلاک
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    d.cityLabel,
                    color = if (d.cityKnown) accent else PlakColors.Muted,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    buildString {
                        append(d.province)
                        if (!type.isPrivate) append(" · ").append(type.label)
                    },
                    color = PlakColors.Muted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniTile("کد شهر", PlateParser.toPersianDigits(d.cityCode), Modifier.weight(1f))
                MiniTile("نوع پلاک", type.label, Modifier.weight(1f))
                MiniTile("رقم آخر", com.golshan.plakyab.data.PlateCheck.parity(d) ?: "-", Modifier.weight(1f))
            }
            // دقت زیر «کد شهر» هم‌عرضه و زمان دو ستون بعدی رو می‌گیره
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                val col = (maxWidth - 16.dp) / 3
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniTile(
                        "اطمینان تشخیص",
                        "\u2066" + PlateParser.toPersianDigits(d.confidence) + "٪\u2069",
                        Modifier.width(col),
                        valueColor = accent
                    )
                    MiniTile(
                        "زمان",
                        ltrDigits(if (d.date.isNotEmpty()) "${d.date}  ${d.time}" else d.time),
                        Modifier.width(col * 2 + 8.dp)
                    )
                }
            }

            if (com.golshan.plakyab.data.PlateCheck.isSuspicious(d)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(PlakRadius.Medium))
                        .background(PlakColors.Yellow.copy(alpha = 0.10f))
                        .border(1.dp, PlakColors.Yellow.copy(alpha = 0.35f), RoundedCornerShape(PlakRadius.Medium))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavIcon(NavIconKind.Warning, PlakColors.Yellow, 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "حرف این پلاک با کد شهرش نمی‌خونه؛ احتمالاً یکی از اجزا اشتباه خونده شده.",
                        color = PlakColors.Muted,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // ردیف دکمه‌ها: اصلی (نقشه یا بستن) + حذف کوچک
            Row(
                Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val main = RoundedCornerShape(PlakRadius.Medium)
                Row(
                    Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(main)
                        .background(PlakColors.Green)
                        .clickable {
                            if (onShowOnMap != null) onShowOnMap()
                            onDismiss()
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onShowOnMap != null) {
                        NavIcon(NavIconKind.Pin, PlakColors.OnAccent, 20.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (onShowOnMap != null) "مشاهده روی نقشه" else "بستن",
                        color = PlakColors.OnAccent,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (onDelete != null) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(main)
                            .background(PlakColors.Red.copy(alpha = 0.12f))
                            .border(1.dp, PlakColors.Red.copy(alpha = 0.45f), main)
                            .clickable { onDelete(); onDismiss() },
                        contentAlignment = Alignment.Center
                    ) { NavIcon(NavIconKind.Trash, PlakColors.Red, 22.dp, "حذف از سوابق") }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
