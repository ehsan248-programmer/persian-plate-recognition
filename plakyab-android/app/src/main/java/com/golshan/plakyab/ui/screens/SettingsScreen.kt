package com.golshan.plakyab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.golshan.plakyab.ocr.PlateParser
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.golshan.plakyab.MainViewModel
import com.golshan.plakyab.ui.NavIcon
import com.golshan.plakyab.ui.NavIconKind
import com.golshan.plakyab.ui.theme.PlakColors
import com.golshan.plakyab.ui.theme.PlakRadius
import com.golshan.plakyab.ui.theme.ThemeMode

private data class ThemeInfo(val mode: ThemeMode, val icon: NavIconKind)

private val themes = listOf(
    ThemeInfo(ThemeMode.SYSTEM, NavIconKind.Phone),
    ThemeInfo(ThemeMode.LIGHT, NavIconKind.Sun),
    ThemeInfo(ThemeMode.DARK, NavIconKind.Moon)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: MainViewModel) {
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val wideScan by vm.wideScan.collectAsStateWithLifecycle()
    val autoZoom by vm.autoZoom.collectAsStateWithLifecycle()
    val autoCycle by vm.autoCycle.collectAsStateWithLifecycle()
    val sensitivity by vm.sensitivity.collectAsStateWithLifecycle()
    val vibrate by vm.vibrate.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title = "تنظیمات", subtitle = "ظاهر برنامه و رفتار اسکن")

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---------------- ظاهر ----------------
            SectionLabel("ظاهر برنامه")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                themes.forEachIndexed { i, t ->
                    SegmentedButton(
                        selected = t.mode == themeMode,
                        onClick = { vm.setThemeMode(t.mode) },
                        shape = SegmentedButtonDefaults.itemShape(index = i, count = themes.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = PlakColors.Green.copy(alpha = 0.16f),
                            activeContentColor = PlakColors.Green,
                            activeBorderColor = PlakColors.Green,
                            inactiveContainerColor = PlakColors.Card,
                            inactiveContentColor = PlakColors.Muted,
                            inactiveBorderColor = PlakColors.Outline
                        ),
                        icon = { NavIcon(t.icon, LocalContentColor.current, 18.dp) },
                        label = { Text(t.mode.label, style = MaterialTheme.typography.labelMedium, maxLines = 1) }
                    )
                }
            }

            // ---------------- اسکن کامل ----------------
            SectionLabel("اسکن")

            // ---------------- حساسیت تشخیص ----------------
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "حساسیت تشخیص",
                        color = PlakColors.Text,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "\u2066" + PlateParser.toPersianDigits(sensitivity) + "\u2069",
                        color = PlakColors.Green,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(PlakColors.Green.copy(alpha = 0.14f))
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "بیشتر: پلاک‌های دور و کوچک هم پیدا می‌شوند (احتمال خطا بیشتر)",
                    color = PlakColors.Muted,
                    style = MaterialTheme.typography.labelSmall,
                    lineHeight = 17.sp
                )
                // اسلایدر راست‌به‌چپ مثل بقیه‌ی رابط: «کم» سمت راست، «زیاد» سمت چپ
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column {
                        Slider(
                            value = sensitivity.toFloat(),
                            onValueChange = { vm.setSensitivity(it.toInt()) },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = PlakColors.Green,
                                activeTrackColor = PlakColors.Green,
                                inactiveTrackColor = PlakColors.Outline
                            )
                        )
                        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("کم", color = PlakColors.Muted, style = MaterialTheme.typography.labelSmall)
                            Text("زیاد", color = PlakColors.Muted, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // ---------------- لرزش ----------------
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(NavIconKind.Bolt, if (vibrate) PlakColors.Green else PlakColors.Muted)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("لرزش هنگام ثبت پلاک", color = PlakColors.Text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "با هر پلاک تازه که ثبت می‌شه، گوشی کوتاه می‌لرزه.",
                            color = PlakColors.Muted,
                            style = MaterialTheme.typography.labelSmall,
                            lineHeight = 17.sp
                        )
                    }
                    Switch(
                        checked = vibrate,
                        onCheckedChange = { vm.setVibrate(it) },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = PlakColors.Green,
                            checkedThumbColor = PlakColors.OnAccent
                        )
                    )
                }
            }
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(NavIconKind.Search, if (wideScan) PlakColors.Green else PlakColors.Muted)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("اسکن کامل تصویر", color = PlakColors.Text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "همه‌ی پلاک‌های کادر (دور، کج یا چند پلاک هم‌زمان) پیدا و خونده می‌شن. مصرف باتری و پردازش کمی بیشتر می‌شه.",
                            color = PlakColors.Muted,
                            style = MaterialTheme.typography.labelSmall,
                            lineHeight = 17.sp
                        )
                    }
                    Switch(
                        checked = wideScan,
                        onCheckedChange = { vm.setWideScan(it) },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = PlakColors.Green,
                            checkedThumbColor = PlakColors.OnAccent
                        )
                    )
                }
            }

            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(NavIconKind.Plus, if (autoZoom) PlakColors.Green else PlakColors.Muted)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("زوم خودکار روی پلاک", color = PlakColors.Text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "وقتی پلاک کوچیک یا دور باشه، دوربین به‌آرومی (تا ۴ برابر) روی اون زوم می‌کنه. با زوم دستی، چند ثانیه متوقف می‌شه.",
                            color = PlakColors.Muted,
                            style = MaterialTheme.typography.labelSmall,
                            lineHeight = 17.sp
                        )
                    }
                    Switch(
                        checked = autoZoom,
                        onCheckedChange = { vm.setAutoZoom(it) },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = PlakColors.Green,
                            checkedThumbColor = PlakColors.OnAccent
                        )
                    )
                }
            }

            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(NavIconKind.Plus, if (autoZoom && autoCycle) PlakColors.Green else PlakColors.Muted)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("زوم و ثبت پلاک‌ها یکی‌یکی", color = PlakColors.Text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (autoZoom) "دوربین روی هر پلاک زوم می‌کنه، می‌خونه و ثبتش می‌کنه، بعد فوری برمی‌گرده و می‌ره سراغ پلاک بعدی. بهتره برای ماشین‌های ایستاده یا آهسته."
                            else "اول «زوم خودکار روی پلاک» رو روشن کن.",
                            color = PlakColors.Muted,
                            style = MaterialTheme.typography.labelSmall,
                            lineHeight = 17.sp
                        )
                    }
                    Switch(
                        checked = autoCycle,
                        enabled = autoZoom,
                        onCheckedChange = { vm.setAutoCycle(it) },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = PlakColors.Green,
                            checkedThumbColor = PlakColors.OnAccent
                        )
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
