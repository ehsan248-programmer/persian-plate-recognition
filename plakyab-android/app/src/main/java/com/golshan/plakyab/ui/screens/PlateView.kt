package com.golshan.plakyab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golshan.plakyab.data.Detection
import com.golshan.plakyab.ocr.PlateParser
import com.golshan.plakyab.ui.theme.PlakColors

private val Ink = Color(0xFF15181D)
private val PlateBlue = Color(0xFF123C9C)

/** پلاک شیء فیزیکیه و ابعادش با فونت پیش‌فرض تنظیم شده؛ از فونت اپ مستقله */
private val PlateFont = FontFamily.Default

/** اجزای یک پلاک: دو رقم + حرف + سه رقم | کد شهر */
data class PlateParts(val p1: String, val letter: String, val p3: String, val code: String) {
    companion object {
        private val REGEX = Regex("^(\\d+)(\\D)(\\d+)\\s+(\\d+)$")

        fun from(d: Detection): PlateParts {
            val m = REGEX.find(d.plate)
            return if (m != null) {
                PlateParts(m.groupValues[1], m.groupValues[2], m.groupValues[3], m.groupValues[4])
            } else {
                PlateParts("", d.letter, "", d.cityCode)
            }
        }
    }
}

/** «ا» روی پلاک‌ها به‌صورت «الف» نوشته می‌شه */
fun letterLabel(letter: String): String = if (letter == "ا") "الف" else letter

// ======================================================================
//  قاب پلاک: نوار آبی I.R.IRAN | بخش اصلی | خط جداکننده | کد شهر
//  همیشه چپ‌به‌راست (مثل پلاک واقعی)، مستقل از جهت اپ
// ======================================================================
@Composable
fun PlateFrame(
    modifier: Modifier = Modifier,
    height: Dp,
    bg: Color = Color.White,
    ink: Color = Ink,
    main: @Composable RowScope.(TextUnit) -> Unit,
    code: @Composable BoxScope.(TextUnit) -> Unit
) {
    val u: TextUnit = with(LocalDensity.current) { height.toSp() }
    val shape = RoundedCornerShape(height * 0.16f)
    val line = maxOf(1.5.dp, height * 0.035f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier
                .height(height)
                .clip(shape)
                .background(bg)
                .border(line, ink, shape)
        ) {
            BlueStrip(height, u)
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = height * 0.05f),
                verticalAlignment = Alignment.CenterVertically
            ) { main(u) }
            Box(Modifier.width(line).fillMaxHeight().background(ink))
            Box(
                Modifier.width(height * 0.95f).fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) { code(u) }
        }
    }
}

@Composable
private fun BlueStrip(height: Dp, u: TextUnit) {
    Column(
        Modifier.width(height * 0.42f).fillMaxHeight().background(PlateBlue),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Column(Modifier.width(height * 0.26f).height(height * 0.18f)) {
            Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF239F40)))
            Box(Modifier.weight(1f).fillMaxWidth().background(Color.White))
            Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFFDA0000)))
        }
        Spacer(Modifier.height(height * 0.06f))
        Text(
            "I.R.\nIRAN",
            color = Color.White,
            fontFamily = PlateFont,
            fontSize = u * 0.12f,
            lineHeight = u * 0.14f,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            softWrap = false
        )
    }
}

// ======================================================================
//  نمایش ثابت پلاک (کارت‌ها، جزئیات، نتیجه‌ی جستجو)
// ======================================================================
@Composable
fun PlateView(parts: PlateParts, modifier: Modifier = Modifier, height: Dp = 40.dp) {
    val type = com.golshan.plakyab.data.PlateType.fromLetter(parts.letter)
    val fg = Color(type.fg)
    PlateFrame(
        modifier = modifier,
        height = height,
        bg = Color(type.bg),
        ink = fg,
        main = { u ->
            PlateText(PlateParser.toPersianDigits(parts.p1), u, Modifier.weight(1.1f), fg)
            PlateText(letterLabel(parts.letter), u * 0.92f, Modifier.weight(1f), fg)
            PlateText(PlateParser.toPersianDigits(parts.p3), u, Modifier.weight(1.6f), fg)
        },
        code = { u ->
            // کلمه‌ی «ایران» از پلاک حذف شده؛ فقط کد شهر
            PlateText(PlateParser.toPersianDigits(parts.code), u * 1.05f, Modifier, fg)
        }
    )
}

@Composable
private fun PlateText(text: String, u: TextUnit, modifier: Modifier, color: Color = Ink) {
    Text(
        text,
        modifier = modifier,
        color = color,
        fontFamily = PlateFont,
        fontSize = u * 0.5f,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false
    )
}

// ======================================================================
//  ورود پلاک توسط کاربر (عین پلاک واقعی)
// ======================================================================
private val PersianDigitsTransformation = VisualTransformation { text ->
    TransformedText(AnnotatedString(PlateParser.toPersianDigits(text.text)), OffsetMapping.Identity)
}

@Composable
private fun DigitField(
    value: String,
    onValueChange: (String) -> Unit,
    maxLen: Int,
    u: TextUnit,
    modifier: Modifier,
    focusRequester: FocusRequester
) {
    BasicTextField(
        value = value,
        onValueChange = { raw ->
            onValueChange(PlateParser.normalizeDigits(raw).filter { it.isDigit() }.take(maxLen))
        },
        singleLine = true,
        textStyle = TextStyle(
            color = Ink,
            fontFamily = PlateFont,
            fontSize = u * 0.5f,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        visualTransformation = PersianDigitsTransformation,
        cursorBrush = SolidColor(PlateBlue),
        modifier = modifier.focusRequester(focusRequester),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.Center) {
                if (value.isEmpty()) {
                    Text(
                        PlateParser.toPersianDigits("0".repeat(maxLen)),
                        color = Color(0x26000000),
                        fontFamily = PlateFont,
                        fontSize = u * 0.5f,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
                inner()
            }
        }
    )
}

@Composable
fun PlateInput(
    p1: String, onP1: (String) -> Unit,
    letter: String, onLetterClick: () -> Unit,
    p3: String, onP3: (String) -> Unit,
    code: String, onCode: (String) -> Unit,
    fr1: FocusRequester, fr3: FocusRequester, frCode: FocusRequester,
    modifier: Modifier = Modifier,
    height: Dp = 76.dp
) {
    PlateFrame(
        modifier = modifier,
        height = height,
        main = { u ->
            DigitField(p1, onP1, 2, u, Modifier.weight(1.1f), fr1)

            // انتخاب حرف (اختیاری)
            Box(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 3.dp)
                    .fillMaxHeight(0.78f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (letter.isEmpty()) Color(0x14000000) else Color.Transparent)
                    .clickable(onClick = onLetterClick),
                contentAlignment = Alignment.Center
            ) {
                if (letter.isEmpty()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("▼", color = PlateBlue, fontFamily = PlateFont, fontSize = u * 0.16f)
                        Text("حرف", color = Color(0x99000000), fontFamily = PlateFont, fontSize = u * 0.17f, maxLines = 1)
                    }
                } else {
                    PlateText(letterLabel(letter), u * 0.92f, Modifier)
                }
            }

            DigitField(p3, onP3, 3, u, Modifier.weight(1.6f), fr3)
        },
        code = { u ->
            DigitField(code, onCode, 2, u * 1.05f, Modifier.width(height * 0.8f), frCode)
        }
    )
}

// ======================================================================
//  انتخاب حرف پلاک
// ======================================================================
private val PLATE_LETTERS = listOf(
    "الف" to "ا", "ب" to "ب", "پ" to "پ", "ت" to "ت", "ث" to "ث", "ج" to "ج",
    "د" to "د", "ز" to "ز", "س" to "س", "ش" to "ش", "ص" to "ص", "ط" to "ط",
    "ع" to "ع", "ف" to "ف", "ق" to "ق", "ک" to "ک", "گ" to "گ", "ل" to "ل",
    "م" to "م", "ن" to "ن", "و" to "و", "ه" to "ه", "ی" to "ی", "ژ" to "ژ"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LetterPickerSheet(
    selected: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
    enabledLetters: Set<String>? = null
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = PlakColors.Card
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("حرف پلاک (اختیاری)", color = PlakColors.Text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
            Text(
                if (enabledLetters == null) "حرف فقط برای تشخیص دقیق‌تر شهر در بعضی استان‌ها (مثل خراسان) لازمه."
                else "برای این کد فقط حروف فعال شهرستان مشخص دارن؛ بقیه رو می‌شه با «بدون حرف» جستجو کرد.",
                color = PlakColors.Muted,
                style = MaterialTheme.typography.labelSmall
            )
            PLATE_LETTERS.chunked(6).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (label, value) ->
                        val sel = value == selected
                        val enabled = enabledLetters == null || value in enabledLetters
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .alpha(if (enabled) 1f else 0.28f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) PlakColors.Green else PlakColors.CardHigh)
                                .clickable(enabled = enabled) { onPick(value) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                color = if (sel) PlakColors.OnAccent else PlakColors.Text,
                                fontSize = if (label.length > 1) 13.sp else 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            TextButton(onClick = { onPick("") }, modifier = Modifier.fillMaxWidth()) {
                Text("بدون حرف", color = PlakColors.Muted)
            }
        }
    }
}
