package com.golshan.plakyab.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp

/** مجموعه‌رنگ کامل یک تم */
data class Palette(
    val dark: Boolean,
    val bg: Color,
    val card: Color,
    val cardHigh: Color,
    val navBar: Color,
    val outline: Color,
    val text: Color,
    val muted: Color,
    val green: Color,
    val blue: Color,
    val yellow: Color,
    val purple: Color,
    val red: Color,
    val onAccent: Color
)

val DarkPalette = Palette(
    dark = true,
    bg = Color(0xFF0B1120),
    card = Color(0xFF141B2E),
    cardHigh = Color(0xFF1B2540),
    navBar = Color(0xFF18233D),
    outline = Color(0x14FFFFFF),
    text = Color(0xFFF5F7FA),
    muted = Color(0xFF8A94A6),
    green = Color(0xFF22C55E),
    blue = Color(0xFF3B82F6),
    yellow = Color(0xFFF5B92A),
    purple = Color(0xFFA855F7),
    red = Color(0xFFEF4444),
    onAccent = Color(0xFF04210F)
)

val LightPalette = Palette(
    dark = false,
    bg = Color(0xFFF2F5FA),
    card = Color(0xFFFFFFFF),
    cardHigh = Color(0xFFE8EDF6),
    navBar = Color(0xFFFFFFFF),
    outline = Color(0x1A0F172A),
    text = Color(0xFF0F172A),
    muted = Color(0xFF5B6678),
    green = Color(0xFF15803D),
    blue = Color(0xFF2563EB),
    yellow = Color(0xFFB45309),
    purple = Color(0xFF7E22CE),
    red = Color(0xFFDC2626),
    onAccent = Color(0xFFFFFFFF)
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

/** دسترسی کوتاه به رنگ‌های تم فعلی: PlakColors.Bg، PlakColors.Card، ... (فقط داخل Composable) */
object PlakColors {
    val Bg: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.bg
    val Card: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.card
    val CardHigh: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.cardHigh
    val NavBar: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.navBar
    val Outline: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.outline
    val Text: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.text
    val Muted: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.muted
    val Green: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.green
    val Blue: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.blue
    val Yellow: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.yellow
    val Purple: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.purple
    val Red: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.red
    val OnAccent: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.onAccent
    val IsDark: Boolean @Composable @ReadOnlyComposable get() = LocalPalette.current.dark
}

/** انتخاب کاربر برای تم اپ */
enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "خودکار"),
    LIGHT("light", "روشن"),
    DARK("dark", "تیره");

    companion object {
        fun fromKey(k: String?) = entries.firstOrNull { it.key == k } ?: DARK
    }
}

/** شعاع گوشه‌ها: فقط این سه اندازه در کل اپ (کوچک: دکمه/تگ، متوسط: دکمه/ورودی/کاشی، بزرگ: کارت/پیش‌نمایش/نوار) */
object PlakRadius {
    val Small = 12.dp
    val Medium = 16.dp
    val Large = 24.dp
}

val PlakShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(PlakRadius.Small),
    medium = RoundedCornerShape(PlakRadius.Medium),
    large = RoundedCornerShape(PlakRadius.Large),
    extraLarge = RoundedCornerShape(28.dp)
)

/** لایه‌های نیمه‌شفاف روی تصویر دوربین (مستقل از تم روشن/تیره) */
object PlakOverlay {
    val Dim = Color(0x88000000)       // تیره‌کردن بالا و پایین کادر اسکن
    val Scrim = Color(0x99000000)     // پس‌زمینه‌ی دکمه‌ها و برچسب‌ها روی دوربین
    val ScrimStrong = Color(0xAA000000)
    val OnScrim = Color.White
}

private fun Palette.toColorScheme(): ColorScheme {
    // رنگ‌های «ظرف» = رنگ تأکید کم‌رنگ روی سطح کارت
    fun container(c: Color) = c.copy(alpha = if (dark) 0.22f else 0.14f).compositeOver(card)
    val primaryContainer = container(green)
    val secondaryContainer = container(blue)
    val tertiaryContainer = container(yellow)
    val errorContainer = container(red)
    return if (dark) {
        darkColorScheme(
            primary = green, onPrimary = onAccent, primaryContainer = primaryContainer, onPrimaryContainer = green,
            secondary = blue, onSecondary = Color.White, secondaryContainer = secondaryContainer, onSecondaryContainer = blue,
            tertiary = yellow, onTertiary = Color.Black, tertiaryContainer = tertiaryContainer, onTertiaryContainer = yellow,
            error = red, onError = Color.White, errorContainer = errorContainer, onErrorContainer = red,
            background = bg, onBackground = text,
            surface = card, onSurface = text, surfaceVariant = cardHigh, onSurfaceVariant = muted,
            surfaceTint = green,
            surfaceContainerLowest = bg, surfaceContainerLow = card, surfaceContainer = card,
            surfaceContainerHigh = cardHigh, surfaceContainerHighest = cardHigh,
            outline = muted, outlineVariant = outline.compositeOver(card)
        )
    } else {
        lightColorScheme(
            primary = green, onPrimary = onAccent, primaryContainer = primaryContainer, onPrimaryContainer = green,
            secondary = blue, onSecondary = Color.White, secondaryContainer = secondaryContainer, onSecondaryContainer = blue,
            tertiary = yellow, onTertiary = Color.White, tertiaryContainer = tertiaryContainer, onTertiaryContainer = yellow,
            error = red, onError = Color.White, errorContainer = errorContainer, onErrorContainer = red,
            background = bg, onBackground = text,
            surface = card, onSurface = text, surfaceVariant = cardHigh, onSurfaceVariant = muted,
            surfaceTint = green,
            surfaceContainerLowest = card, surfaceContainerLow = card, surfaceContainer = card,
            surfaceContainerHigh = cardHigh, surfaceContainerHighest = cardHigh,
            outline = muted, outlineVariant = outline.compositeOver(card)
        )
    }
}

@Composable
fun PlakyabTheme(dark: Boolean, content: @Composable () -> Unit) {
    val p = if (dark) DarkPalette else LightPalette
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(
            colorScheme = p.toColorScheme(),
            typography = PlakTypography,
            shapes = PlakShapes
        ) {
            ProvideTextStyle(PlakTypography.bodyMedium, content = content)
        }
    }
}
