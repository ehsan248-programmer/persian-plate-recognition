package com.golshan.plakyab.data

data class CityResult(val city: String, val province: String, val estimate: Boolean)

/** معادل GetCityForPlate در نسخه‌ی B4A (با پشتیبانی از نتیجه‌ی چندگزینه‌ای) */
object CityResolver {

    /**
     * حروفی که برای این کد در جدول شهرستان دارن. اگه کد یه شهرستان پیش‌فرض برای «همه‌ی حروف» داشته باشه
     * (یا هیچ حرف مشخصی نداشته باشه) null برمی‌گرده یعنی محدودیتی نیست.
     */
    fun allowedLetters(code: String): Set<String>? {
        val list = CityCodes.entries.filter { it.code == code }
        val specific = list.filter { it.letters != "*" }
        if (specific.isEmpty()) return null
        if (list.any { it.letters == "*" && it.city != NO_CITY }) return null
        return specific.flatMap { e -> e.letters.map { it.toString() } }.toSet()
    }

    /** حداکثر تعداد شهرستان محتمل که در یک نتیجه‌ی چندگزینه‌ای نشان داده می‌شود */
    private const val MAX_CANDIDATES = 3
    private const val SEP = " / "
    private const val NO_CITY = "-"

    private val byCode: Map<String, List<CityEntry>> by lazy {
        CityCodes.entries.groupBy { it.code }
    }

    /**
     * تشخیص شهر بر اساس (کد، حرف، شماره):
     *  ۱) ورودی‌هایی که حرفشان در letters باشد؛ اگه [number] (دو رقم اول پلاک) داده شده باشه و بازه‌ی بعضی
     *     ورودی‌ها داشته باشن، فقط ورودی‌هایی می‌مونن که شماره تو بازه‌شون باشه (اگه هیچ‌کدام نبود همه‌ی ورودی‌های حرف)؛
     *  ۲) اگه نبود ورودی‌های "*" (پیش‌فرض کد)؛
     *  ۳) اگه اونم نبود اولین ورودی به‌عنوان تخمین.
     * اگه چند شهرستان/استان با هم جور باشن (مثل کد ۲۴ حرف ه، یا کد ۳۲ بدون حرف)،
     * همه‌ی گزینه‌های محتمل (تا سقف MAX_CANDIDATES) با " / " و به‌صورت تخمینی برمی‌گردن.
     */
    fun resolve(code: String, letter: String, number: Int? = null): CityResult {
        val entries = byCode[code] ?: return CityResult("نامشخص", "نامشخص", false)

        val hasLetter = letter.isNotEmpty() && letter != "*"
        var picked: List<CityEntry> = emptyList()
        if (hasLetter) {
            val byLetter = entries.filter { it.letters != "*" && it.letters.contains(letter) }
            picked = if (number != null) {
                byLetter.filter { number in it.minNo..it.maxNo }.ifEmpty { byLetter }
            } else byLetter
        }
        if (picked.isEmpty()) {
            picked = entries.filter { it.letters == "*" }
        }
        if (picked.isEmpty()) {
            val first = entries.firstOrNull() ?: return CityResult("نامشخص", "نامشخص", false)
            return CityResult(first.city, first.province, true)
        }
        return combine(picked)
    }

    /** ادغام ورودی‌های جور شده؛ فقط وقتی یکتا نباشن «تخمینی» می‌شه */
    private fun combine(list: List<CityEntry>): CityResult {
        val pairs = list.map { it.city to it.province }.distinct()
        if (pairs.size == 1) return CityResult(pairs[0].first, pairs[0].second, false)

        val cities = pairs.map { it.first }.distinct()
        val cityText = if (cities.size == 1) {
            cities[0]
        } else {
            cities.take(MAX_CANDIDATES).joinToString(SEP) + if (cities.size > MAX_CANDIDATES) " …" else ""
        }

        val provinces = pairs.map { it.second }.distinct()
        val provinceText = if (provinces.size == 1) {
            provinces[0]
        } else {
            "استان " + provinces.joinToString(SEP) { it.removePrefix("استان ") }
        }
        return CityResult(cityText, provinceText, true)
    }

    private val PLATE_RE = Regex("^(\\d+)(\\D)(\\d+)\\s+(\\d+)$")

    /** تشخیص دوباره‌ی شهر و استان یک پلاک ذخیره‌شده با جدول فعلی (برای سوابقی که با جدول قدیمی ثبت شدن) */
    fun refresh(d: Detection): Detection {
        val m = PLATE_RE.find(d.plate) ?: return d
        val p1 = m.groupValues[1]
        val r = resolve(m.groupValues[4], m.groupValues[2], if (p1.length == 2) p1.toIntOrNull() else null)
        val city = r.city + if (r.estimate) " (تخمینی)" else ""
        return if (city == d.city && r.province == d.province) d else d.copy(city = city, province = r.province)
    }
}
