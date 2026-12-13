package com.golshan.plakyab.data

/** بررسی‌های ساده و آفلاین روی نتیجه‌ی پلاک */
object PlateCheck {
    /**
     * «مشکوک»: پلاک شخصی که حرفش در جدول برای کد شهرش وجود نداره؛ معمولاً یعنی یکی از اجزا اشتباه خونده شده.
     * (پلاک‌های دولتی، تاکسی و ... ازین بررسی معاف‌اند)
     */
    fun isSuspicious(d: Detection): Boolean {
        if (!PlateType.fromLetter(d.letter).isPrivate) return false
        val allowed = CityResolver.allowedLetters(d.cityCode) ?: return false
        return d.letter !in allowed
    }

    /** زوج/فرد بودن از روی رقم آخر بخش شماره‌ی پلاک؛ null اگه رقمی پیدا نشه */
    fun parity(d: Detection): String? {
        val m = Regex("^(\\d+)\\D(\\d+)").find(d.plate) ?: return null
        val last = m.groupValues[2].lastOrNull() ?: return null
        return if ((last - '0') % 2 == 0) "زوج" else "فرد"
    }
}
