package com.golshan.plakyab.ocr

/** نتیجه‌ی استخراج پلاک از متن خام OCR */
data class PlateInfo(
    val part1: String,
    val letter: String,
    val part3: String,
    val code: String
) {
    /** کلید یکتا، مثل "12ب345 11" */
    val full: String get() = "$part1$letter$part3 $code"
}

object PlateParser {

    private const val LETTERS = "الفبپتثجحدذرزسشصضطظعغفقکگلمنوهی"

    // p1 (۲ یا ۳ رقم) + حرف + p3 (۳ یا ۴ رقم) + [غیررقم تا ۱۵ کاراکتر] + کد دقیقاً ۲ رقم
    private val PLATE_REGEX = Regex("(\\d{2,3})\\s*([$LETTERS])\\s*(\\d{3,4})[^\\d]{0,15}(\\d{2})")

    private val PERSIAN_DIGITS = "۰۱۲۳۴۵۶۷۸۹"
    private val ARABIC_DIGITS = "٠١٢٣٤٥٦٧٨٩"

    fun stripMarkdownArtifacts(text: String): String =
        text.replace("|", " ")
            .replace("`", " ")
            .replace("---", " ")
            .replace("\n", " ")
            .replace("\r", " ")

    /** ارقام فارسی/عربی -> انگلیسی */
    fun normalizeDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            val p = PERSIAN_DIGITS.indexOf(ch)
            val a = ARABIC_DIGITS.indexOf(ch)
            when {
                p >= 0 -> sb.append(('0' + p))
                a >= 0 -> sb.append(('0' + a))
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun extract(normalizedText: String): PlateInfo? {
        val m = PLATE_REGEX.find(normalizedText) ?: return null
        return PlateInfo(
            part1 = m.groupValues[1],
            letter = m.groupValues[2],
            part3 = m.groupValues[3],
            code = m.groupValues[4]
        )
    }

    /** ساختار کامل پلاک ایران: ۲ رقم + حرف + ۳ رقم + کد ۲ رقمی (برای کاندیدهای اسکن دور) */
    fun isStrict(info: PlateInfo): Boolean = info.part1.length == 2 && info.part3.length == 3

    fun toPersianDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '0'..'9') sb.append(PERSIAN_DIGITS[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun toPersianDigits(n: Int): String = toPersianDigits(n.toString())

    private const val LRM = '\u200E'

    /**
     * برای نمایش: ارقام فارسی + علامت جهت چپ‌به‌راست (LRM) دور هر دسته رقم،
     * تا موتور BIDI اندروید ترتیب بصری پلاک رو به‌هم نریزه.
     */
    fun formatForDisplay(plate: String): String {
        val fa = toPersianDigits(plate)
        val digits = PERSIAN_DIGITS
        val sb = StringBuilder()
        var i = 0
        while (i < fa.length) {
            val ch = fa[i]
            if (digits.indexOf(ch) >= 0) {
                val start = i
                while (i < fa.length && digits.indexOf(fa[i]) >= 0) i++
                sb.append(LRM).append(fa, start, i).append(LRM)
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }
}
