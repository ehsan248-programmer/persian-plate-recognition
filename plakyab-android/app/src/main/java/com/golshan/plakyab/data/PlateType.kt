package com.golshan.plakyab.data

/**
 * نوع پلاک بر اساس حرف وسط (و رنگ استاندارد زمینه‌ی همان نوع).
 * منبع: فهرست عمومی انواع پلاک ایران (ویکی‌پدیا / رسانه‌های خودرو).
 * bg/fg رنگ زمینه و رنگ نوشته‌ی پلاک، به‌صورت ARGB.
 */
enum class PlateType(val label: String, val bg: Long, val fg: Long, val isPrivate: Boolean = false) {
    Private("شخصی", 0xFFFFFFFF, 0xFF111111, true),
    Government("دولتی", 0xFFC62828, 0xFFFFFFFF),
    Taxi("تاکسی", 0xFFF9C80E, 0xFF111111),
    Public("حمل‌ونقل عمومی", 0xFFF9C80E, 0xFF111111),
    Police("انتظامی", 0xFF1B5E3A, 0xFFFFFFFF),
    Sepah("سپاه", 0xFF1B5E3A, 0xFFFFFFFF),
    Army("ارتش", 0xFFC8A27A, 0xFF111111),
    Defense("وزارت دفاع", 0xFF4FA3D9, 0xFFFFFFFF),
    Special("ویژه (معلولان و ایثارگران)", 0xFFFFFFFF, 0xFF111111);

    companion object {
        /** letter: حرف پلاک؛ «ا» و «الف» هر دو دولتی‌اند */
        fun fromLetter(letter: String): PlateType = when (letter) {
            "ا", "الف" -> Government
            "ت" -> Taxi
            "ع" -> Public
            "پ" -> Police
            "ث" -> Sepah
            "ش" -> Army
            "ز" -> Defense
            "ژ" -> Special
            else -> Private
        }
    }
}
