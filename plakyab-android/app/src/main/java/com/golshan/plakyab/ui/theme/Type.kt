package com.golshan.plakyab.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.golshan.plakyab.R

/** فونت وزیرمتن (فایل‌های TTF در res/font) */
val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

private fun style(size: Int, line: Int, weight: FontWeight) = TextStyle(
    fontFamily = Vazirmatn,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = weight
)

/**
 * مقیاس تایپوگرافی اپ (کمترین اندازه ۱۱sp):
 *  headlineSmall 24 | titleLarge 22 (عنوان صفحه) | titleMedium 16 (عنوان بخش)
 *  titleSmall 14 (عنوان کارت/مقدار) | bodyMedium 13 | bodySmall 12 | labelMedium 12 | labelSmall 11 (توضیح کوچک)
 */
val PlakTypography = Typography(
    displaySmall = style(26, 34, FontWeight.Bold),
    headlineSmall = style(24, 32, FontWeight.Bold),
    titleLarge = style(22, 30, FontWeight.Bold),
    titleMedium = style(16, 24, FontWeight.Bold),
    titleSmall = style(14, 22, FontWeight.Bold),
    bodyLarge = style(15, 24, FontWeight.Normal),
    bodyMedium = style(13, 21, FontWeight.Normal),
    bodySmall = style(12, 19, FontWeight.Normal),
    labelLarge = style(14, 20, FontWeight.Medium),
    labelMedium = style(12, 18, FontWeight.Medium),
    labelSmall = style(11, 16, FontWeight.Normal)
)
