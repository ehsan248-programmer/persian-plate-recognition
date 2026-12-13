package com.golshan.plakyab.data

import org.json.JSONObject

/** یک پلاک شناسایی‌شده */
data class Detection(
    val plate: String,        // کلید یکتا: مثل "12ب345 11" (ارقام انگلیسی)
    val letter: String,
    val city: String,         // ممکنه "(تخمینی)" داشته باشه
    val province: String,
    val cityCode: String,
    val confidence: Int,      // ۰..۱۰۰
    val time: String,         // HH:mm:ss
    val date: String,         // تاریخ شمسی yyyy/MM/dd
    val source: String,       // offline | online
    val accentIndex: Int
) {
    /** نام شهر بدون برچسب «تخمینی» */
    val cityName: String get() = city.removeSuffix(" (تخمینی)")

    val isEstimate: Boolean get() = city.endsWith(" (تخمینی)")

    /** در جدول، بعضی کدها فقط استان دارن و شهرشون «-» ثبت شده */
    val cityKnown: Boolean get() = cityName.isNotBlank() && cityName != "-" && cityName != "نامشخص"

    /** متن آماده‌ی نمایش برای شهر/شهرستان */
    val cityLabel: String
        get() = if (cityKnown) city else "شهرستان نامشخص"

    fun toJson(): JSONObject = JSONObject().apply {
        put("plate", plate)
        put("letter", letter)
        put("city", city)
        put("province", province)
        put("cityCode", cityCode)
        put("confidence", confidence)
        put("time", time)
        put("date", date)
        put("source", source)
        put("accentIndex", accentIndex)
    }

    companion object {
        fun fromJson(o: JSONObject) = Detection(
            plate = o.optString("plate"),
            letter = o.optString("letter"),
            city = o.optString("city"),
            province = o.optString("province"),
            cityCode = o.optString("cityCode"),
            confidence = o.optInt("confidence"),
            time = o.optString("time"),
            date = o.optString("date"),
            source = o.optString("source", "offline"),
            accentIndex = o.optInt("accentIndex")
        )
    }
}
