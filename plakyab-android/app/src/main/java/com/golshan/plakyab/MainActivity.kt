package com.golshan.plakyab

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.golshan.plakyab.ui.PlakyabApp
import com.golshan.plakyab.ui.theme.PlakyabTheme
import com.golshan.plakyab.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // پس‌زمینه‌ی پنجره با تم انتخاب‌شده‌ی کاربر یکی باشه تا هنگام باز شدن پرش رنگ دیده نشه
        val savedMode = com.golshan.plakyab.data.SettingsStore(applicationContext).themeMode
        val sysDark = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val startDark = when (savedMode) {
            ThemeMode.SYSTEM -> sysDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        window.setBackgroundDrawable(
            android.graphics.drawable.ColorDrawable(if (startDark) 0xFF0B1120.toInt() else 0xFFF2F5FA.toInt())
        )
        enableEdgeToEdge()
        setContent {
            val mode by vm.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val dark = when (mode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // رنگ آیکون‌های نوار وضعیت/ناوبری با تم برنامه (نه تم سیستم) هماهنگ بشه
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                )
                onDispose { }
            }

            PlakyabTheme(dark = dark) {
                PlakyabApp(vm)
            }
        }
    }
}
