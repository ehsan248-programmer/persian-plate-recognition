package com.golshan.plakyab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.golshan.plakyab.MainViewModel
import com.golshan.plakyab.ui.screens.AboutScreen
import com.golshan.plakyab.ui.screens.CameraScreen
import com.golshan.plakyab.ui.screens.HistoryScreen
import com.golshan.plakyab.ui.screens.ManualSearchScreen
import com.golshan.plakyab.ui.screens.SettingsScreen
import com.golshan.plakyab.ui.theme.PlakColors
import com.golshan.plakyab.ui.theme.PlakRadius

// شماره‌ی تب‌ها
private const val TAB_CAMERA = 0
private const val TAB_SEARCH = 1
private const val TAB_HISTORY = 2
private const val TAB_SETTINGS = 3
private const val TAB_ABOUT = 4

private val BAR_HEIGHT = 66.dp
private val BAR_AREA = 96.dp   // ارتفاع کل ناحیه‌ی نوار (با برآمدگی دکمه‌ی وسط)

@Composable
fun PlakyabApp(vm: MainViewModel) {
    // کل اپ راست‌به‌چپ
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        var tab by rememberSaveable { mutableIntStateOf(TAB_CAMERA) }
        val mapTarget by vm.mapTarget.collectAsStateWithLifecycle()
        // «مشاهده روی نقشه» از هر صفحه‌ای: برو به تب جستجو
        androidx.compose.runtime.LaunchedEffect(mapTarget) { if (mapTarget != null) tab = TAB_SEARCH }
        val snackbar = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()

        // هشدار ایمنی: بار اول باید تأیید بشه
        val appContext = androidx.compose.ui.platform.LocalContext.current
        val settings = remember { com.golshan.plakyab.data.SettingsStore(appContext) }
        var showSafety by remember { androidx.compose.runtime.mutableStateOf(!settings.safetyAccepted) }
        if (showSafety) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = {},
                containerColor = PlakColors.Card,
                title = { Text("هشدار ایمنی", color = PlakColors.Red, fontWeight = FontWeight.Bold) },
                text = { Text(com.golshan.plakyab.AppInfo.SAFETY_TEXT, color = PlakColors.Text) },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        settings.safetyAccepted = true
                        showSafety = false
                    }) { Text("متوجه شدم", color = PlakColors.Green, fontWeight = FontWeight.Bold) }
                }
            )
        }

        // پیام‌ها به‌صورت Snackbar (پشت‌سرهم صف می‌شن)
        LaunchedEffect(Unit) {
            vm.messages.collect { msg -> scope.launch { snackbar.showSnackbar(msg) } }
        }

        Box(Modifier.fillMaxSize().background(PlakColors.Bg)) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) {
                        TAB_CAMERA -> CameraScreen(vm)
                        TAB_SEARCH -> ManualSearchScreen(vm)
                        TAB_HISTORY -> HistoryScreen(vm)
                        TAB_SETTINGS -> SettingsScreen(vm)
                        else -> AboutScreen()
                    }
                }
                // جا برای نوار شناور
                Spacer(Modifier.navigationBarsPadding().height(BAR_AREA - 14.dp))
            }

            FloatingNavBar(
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            SnackbarHost(
                hostState = snackbar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = BAR_AREA + 4.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(PlakRadius.Medium),
                    containerColor = PlakColors.CardHigh,
                    contentColor = PlakColors.Text,
                    actionColor = PlakColors.Green
                )
            }
        }
    }
}

/**
 * نوار پایین شناور با دکمه‌ی برجسته‌ی دوربین در وسط.
 * در حالت RTL ترتیب از راست: سوابق، جستجو، [دوربین]، تنظیمات، درباره
 */
@Composable
private fun FloatingNavBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 6.dp)
            .height(BAR_AREA)
    ) {
        // بدنه‌ی نوار
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp)
                .fillMaxWidth()
                .height(BAR_HEIGHT)
                .shadow(12.dp, RoundedCornerShape(PlakRadius.Large))
                .clip(RoundedCornerShape(PlakRadius.Large))
                .background(PlakColors.NavBar)
                .border(1.dp, PlakColors.Outline, RoundedCornerShape(PlakRadius.Large))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem("سوابق", NavIconKind.History, selected == TAB_HISTORY, Modifier.weight(1f)) { onSelect(TAB_HISTORY) }
            NavItem("جستجو", NavIconKind.Search, selected == TAB_SEARCH, Modifier.weight(1f)) { onSelect(TAB_SEARCH) }
            Spacer(Modifier.width(84.dp))
            NavItem("تنظیمات", NavIconKind.Settings, selected == TAB_SETTINGS, Modifier.weight(1f)) { onSelect(TAB_SETTINGS) }
            NavItem("درباره", NavIconKind.Info, selected == TAB_ABOUT, Modifier.weight(1f)) { onSelect(TAB_ABOUT) }
        }

        // حلقه‌ی تیره‌ی دور دکمه‌ی وسط (ایجاد فرورفتگی در نوار)
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .size(84.dp)
                .clip(CircleShape)
                .background(PlakColors.Bg)
        )
        // دکمه‌ی دوربین (هم‌رنگ دکمه‌های اصلی اپ)
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = 9.dp)
                .size(66.dp)
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(PlakColors.Green)
                .then(
                    if (selected == TAB_CAMERA) Modifier.border(2.dp, PlakColors.OnAccent.copy(alpha = 0.45f), CircleShape)
                    else Modifier
                )
                .clickable { onSelect(TAB_CAMERA) },
            contentAlignment = Alignment.Center
        ) {
            NavIcon(NavIconKind.Camera, PlakColors.OnAccent, 30.dp, "دوربین", filled = selected == TAB_CAMERA)
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    kind: NavIconKind,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val color = if (selected) PlakColors.Green else PlakColors.Muted
    Column(
        modifier
            .height(BAR_HEIGHT)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // نشانگر انتخاب (pill) پشت آیکون؛ آیکون انتخاب‌شده توپر می‌شه
        Box(
            Modifier
                .width(56.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(if (selected) PlakColors.Green.copy(alpha = 0.16f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            NavIcon(kind, color, 24.dp, filled = selected)
        }
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
