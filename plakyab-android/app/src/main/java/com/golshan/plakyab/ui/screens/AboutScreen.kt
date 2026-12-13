package com.golshan.plakyab.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golshan.plakyab.AppInfo
import com.golshan.plakyab.R
import com.golshan.plakyab.ocr.PlateParser
import com.golshan.plakyab.ui.NavIcon
import com.golshan.plakyab.ui.NavIconKind
import com.golshan.plakyab.ui.theme.PlakColors
import com.golshan.plakyab.ui.theme.PlakRadius

private data class Feature(val icon: NavIconKind, val title: String, val desc: String, val tint: @Composable () -> Color)

private data class SourceItem(
    val icon: NavIconKind,
    val title: String,
    val value: String,
    val url: String? = null
)

private val features = listOf(
    Feature(NavIconKind.Chip, "هوش مصنوعی روی گوشی", "پلاک‌ها رو خود دستگاه می‌خونه") { PlakColors.Green },
    Feature(NavIconKind.Lock, "کاملاً آفلاین", "بدون اینترنت و بدون ارسال تصویر") { PlakColors.Blue },
    Feature(NavIconKind.Camera, "چند پلاک هم‌زمان", "همه‌ی پلاک‌های تصویر یک‌جا") { PlakColors.Yellow },
    Feature(NavIconKind.Pin, "شهرستان و استان", "از روی کد و حرف پلاک") { PlakColors.Red }
)

private val sources = listOf(
    SourceItem(NavIconKind.License, "مجوز برنامه", "AGPL-3.0 · متن‌باز و رایگان", AppInfo.LICENSE_URL),
    SourceItem(NavIconKind.Code, "موتور تشخیص پلاک", "persian-plate-recognition", AppInfo.REPO_URL),
    SourceItem(NavIconKind.Pin, "نقشه‌ی استان‌ها", "طراح: Emad Asefi · IRAN-MAP-SVG · MIT", AppInfo.MAP_URL),
    SourceItem(NavIconKind.Pin, "اطلاعات شهرستان‌ها", "مرکز و جمعیت: Wikidata · CC0", AppInfo.WIKIDATA_URL),
    SourceItem(NavIconKind.Font, "فونت", "وزیرمتن · SIL OFL", AppInfo.FONT_URL),
    SourceItem(NavIconKind.Eye, "آیکون‌ها", "Material Icons · Apache 2.0"),
    SourceItem(NavIconKind.Chip, "اجرای مدل", "ONNX Runtime · MIT"),
    SourceItem(NavIconKind.Phone, "رابط و دوربین", "Jetpack Compose و CameraX · Apache 2.0")
)

private fun openUrl(context: android.content.Context, url: String) {
    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) {}
}

@Composable
fun AboutScreen() {
    val context = LocalContext.current

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title = "درباره", subtitle = "اطلاعات برنامه و سازنده", showLogo = false)

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ---------------- هیرو ----------------
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(CardRadius))
                    .background(
                        Brush.verticalGradient(
                            listOf(PlakColors.Green.copy(alpha = 0.20f), PlakColors.Card)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.plate_icon),
                    contentDescription = AppInfo.NAME,
                    modifier = Modifier
                        .size(88.dp)
                        .shadow(14.dp, RoundedCornerShape(PlakRadius.Large))
                        .clip(RoundedCornerShape(PlakRadius.Large))
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    AppInfo.FULL_NAME,
                    color = PlakColors.Text,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    AppInfo.TAGLINE,
                    color = PlakColors.Muted,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("نسخه " + "⁦" + PlateParser.toPersianDigits(AppInfo.VERSION) + "⁩", PlakColors.Green)
                    Chip("متن‌باز", PlakColors.Blue)
                    Chip("رایگان", PlakColors.Yellow)
                }
            }

            // ---------------- هشدار ایمنی ----------------
            AccuracyNote("هشدار ایمنی", AppInfo.SAFETY_TEXT, PlakColors.Red, NavIconKind.Warning)

            // ---------------- ویژگی‌ها (۲×۲) ----------------
            features.chunked(2).forEach { pair ->
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { f ->
                        AppCard(Modifier.weight(1f).fillMaxHeight(), padding = 14.dp) {
                            IconBadge(f.icon, f.tint(), box = 38.dp, icon = 20.dp)
                            Spacer(Modifier.height(10.dp))
                            Text(f.title, color = PlakColors.Text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(f.desc, color = PlakColors.Muted, style = MaterialTheme.typography.labelSmall, lineHeight = 16.sp)
                        }
                    }
                }
            }

            // ---------------- نکته‌ی دقت ----------------
            AccuracyNote("دقت نتیجه‌ها", "پلاک دور، تار یا کج ممکنه اشتباه خونده بشه. جدول شهرها هم ممکنه کامل نباشه.", PlakColors.Yellow, NavIconKind.Warning)

            // ---------------- سازنده ----------------
            SectionLabel("سازنده", Modifier.fillMaxWidth())
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(PlakColors.Green.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        NavIcon(NavIconKind.Code, PlakColors.Green, 26.dp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(AppInfo.DEVELOPER_NAME, color = PlakColors.Text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(AppInfo.DEVELOPER_ROLE, color = PlakColors.Muted, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(14.dp))
                ActionButton(
                    kind = NavIconKind.Mail,
                    text = AppInfo.CONTACT_EMAIL,
                    modifier = Modifier.fillMaxWidth(),
                    tint = PlakColors.Blue
                ) {
                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${AppInfo.CONTACT_EMAIL}"))
                        .putExtra(Intent.EXTRA_SUBJECT, "پیشنهاد/گزارش برای ${AppInfo.FULL_NAME}")
                    try { context.startActivity(intent) } catch (_: Exception) {}
                }
            }

            // ---------------- سازندگان موتور و نقشه ----------------
            SectionLabel("سازندگان موتور و نقشه", Modifier.fillMaxWidth())
            AppCard(padding = 0.dp) {
                CreditPerson(NavIconKind.Chip, "سازنده‌ی موتور تشخیص پلاک", AppInfo.ENGINE_AUTHOR, AppInfo.ENGINE_AUTHOR_EMAIL, context)
                HorizontalDivider(color = PlakColors.Outline, modifier = Modifier.padding(horizontal = 14.dp))
                CreditPerson(NavIconKind.Pin, "طراح نقشه‌ی ایران", AppInfo.MAP_AUTHOR, AppInfo.MAP_AUTHOR_EMAIL, context)
            }

            // ---------------- مجوز و منابع (تیتروار) ----------------
            SectionLabel("مجوز و منابع", Modifier.fillMaxWidth())
            AppCard(padding = 0.dp) {
                val rows = if (AppInfo.SOURCE_URL.isBlank()) sources
                else listOf(SourceItem(NavIconKind.Code, "سورس این برنامه", "GitHub · AGPL-3.0", AppInfo.SOURCE_URL)) + sources
                rows.forEachIndexed { i, s ->
                    if (i > 0) HorizontalDivider(color = PlakColors.Outline, modifier = Modifier.padding(horizontal = 14.dp))
                    SourceRow(s) { s.url?.let { openUrl(context, it) } }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AccuracyNote(title: String, text: String, tint: Color, icon: NavIconKind) {
    AppCard(padding = 14.dp, borderColor = tint.copy(alpha = 0.45f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, tint, box = 38.dp, icon = 20.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = PlakColors.Text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text(
                    text,
                    color = PlakColors.Muted,
                    style = MaterialTheme.typography.labelSmall,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun Chip(text: String, color: Color) {
    Text(
        text,
        color = color,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    )
}

@Composable
private fun SourceRow(item: SourceItem, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (item.url != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(item.icon, PlakColors.Green, box = 36.dp, icon = 19.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(item.title, color = PlakColors.Text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Text(
                item.value,
                color = PlakColors.Muted,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (item.url != null) {
            com.golshan.plakyab.ui.NavIcon(NavIconKind.OpenNew, PlakColors.Blue, 18.dp)
        }
    }
}

/** یک ردیف سازنده: دایره‌ی حرف اول، نام، نقش و ایمیل؛ با لمس، برنامه‌ی ایمیل باز می‌شود */
@Composable
private fun CreditPerson(icon: NavIconKind, role: String, name: String, email: String, context: android.content.Context) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable {
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email"))
                try { context.startActivity(intent) } catch (_: Exception) {}
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(PlakColors.Blue.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            NavIcon(icon, PlakColors.Blue, 22.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(role, color = PlakColors.Muted, style = MaterialTheme.typography.labelSmall)
            Text(name, color = PlakColors.Text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Text("\u2066" + email + "\u2069", color = PlakColors.Blue, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
        NavIcon(NavIconKind.Mail, PlakColors.Blue, 20.dp)
    }
}
