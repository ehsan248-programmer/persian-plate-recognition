package com.golshan.plakyab.data

import android.content.Context
import com.golshan.plakyab.ui.theme.ThemeMode

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("plakyab_settings", Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = ThemeMode.fromKey(prefs.getString("theme", "dark"))
        set(v) = prefs.edit().putString("theme", v.key).apply()

    /** اسکن کل تصویر برای پلاک‌های دور و چند پلاک هم‌زمان */
    var wideScan: Boolean
        get() = prefs.getBoolean("wide_scan", true)
        set(v) = prefs.edit().putBoolean("wide_scan", v).apply()

    /** کاربر حداقل یک بار روی کارت پلاک زده؛ راهنمای «برای جزئیات بزن» دیگه نشون داده نمی‌شه */
    var cardHintSeen: Boolean
        get() = prefs.getBoolean("card_hint_seen", false)
        set(v) = prefs.edit().putBoolean("card_hint_seen", v).apply()

    /** کاربر هشدار ایمنی (ممنوعیت استفاده هنگام رانندگی) را دیده و تأیید کرده */
    var safetyAccepted: Boolean
        get() = prefs.getBoolean("safety_accepted", false)
        set(v) = prefs.edit().putBoolean("safety_accepted", v).apply()

    /** حساسیت تشخیص ۰ تا ۱۰۰ (پیش‌فرض ۵۰): بیشتر = پلاک‌های دور و کوچک هم ثبت می‌شن، با احتمال خطای بیشتر */
    var sensitivity: Int
        get() = prefs.getInt("sensitivity", 50).coerceIn(0, 100)
        set(v) = prefs.edit().putInt("sensitivity", v.coerceIn(0, 100)).apply()

    /** لرزش هنگام ثبت پلاک */
    var vibrate: Boolean
        get() = prefs.getBoolean("vibrate", true)
        set(v) = prefs.edit().putBoolean("vibrate", v).apply()

    /** زوم خودکار روی پلاک‌های کوچک و دور */
    /** زوم و ثبت پلاک‌ها یکی‌یکی: بعد از هر ثبت فوری برمی‌گرده و می‌ره سراغ پلاک بعدی */
    var autoCycle: Boolean
        get() = prefs.getBoolean("auto_cycle", false)
        set(v) = prefs.edit().putBoolean("auto_cycle", v).apply()

    var autoZoom: Boolean
        get() = prefs.getBoolean("auto_zoom", true)
        set(v) = prefs.edit().putBoolean("auto_zoom", v).apply()
}
