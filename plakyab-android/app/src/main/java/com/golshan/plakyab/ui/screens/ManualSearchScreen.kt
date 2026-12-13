package com.golshan.plakyab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.golshan.plakyab.MainViewModel
import com.golshan.plakyab.data.CityResolver
import com.golshan.plakyab.ui.NavIcon
import com.golshan.plakyab.ui.NavIconKind
import com.golshan.plakyab.ui.theme.PlakColors
import com.golshan.plakyab.ui.theme.PlakRadius

private data class SearchResult(
    val parts: PlateParts,
    val city: String,
    val province: String,
    val estimate: Boolean
)

@Composable
fun ManualSearchScreen(vm: MainViewModel) {
    val mapTarget by vm.mapTarget.collectAsStateWithLifecycle()
    var p1 by rememberSaveable { mutableStateOf("") }
    var letter by rememberSaveable { mutableStateOf("") }
    var p3 by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var showPicker by remember { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(0) }
    var result by remember { mutableStateOf<SearchResult?>(null) }

    val fr1 = remember { FocusRequester() }
    val fr3 = remember { FocusRequester() }
    val frCode = remember { FocusRequester() }
    val focus = LocalFocusManager.current

    // جستجوی خودکار: به محض کامل شدن کد شهر (دو رقم) نتیجه میاد
    val allowed = remember(code) { if (code.length == 2) CityResolver.allowedLetters(code) else null }
    // اگه با عوض شدن کد، حرفِ انتخاب‌شده دیگه معتبر نیست، پاک بشه
    LaunchedEffect(allowed) {
        if (letter.isNotEmpty() && allowed != null && letter !in allowed) letter = ""
    }

    LaunchedEffect(mapTarget) { if (mapTarget != null) tab = 1 }

    LaunchedEffect(p1, letter, p3, code) {
        if (code.length == 2) {
            val r = CityResolver.resolve(code, letter.ifEmpty { "*" }, if (p1.length == 2) p1.toIntOrNull() else null)
            result = SearchResult(PlateParts(p1, letter, p3, code), r.city, r.province, r.estimate)
        } else {
            result = null
        }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title = "جستجوی پلاک", subtitle = if (tab == 0) "شهر و استان رو از روی کد پلاک پیدا کن" else "کد پلاک‌ها رو از روی استان، شهر یا نقشه ببین")

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("از روی پلاک" to NavIconKind.Search, "استان، شهر و نقشه" to NavIconKind.Pin).forEachIndexed { i, (label, icon) ->
                    SegmentedButton(
                        selected = tab == i,
                        onClick = { tab = i },
                        shape = SegmentedButtonDefaults.itemShape(index = i, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = PlakColors.Green.copy(alpha = 0.16f),
                            activeContentColor = PlakColors.Green,
                            activeBorderColor = PlakColors.Green,
                            inactiveContainerColor = PlakColors.Card,
                            inactiveContentColor = PlakColors.Muted,
                            inactiveBorderColor = PlakColors.Outline
                        ),
                        icon = { NavIcon(icon, LocalContentColor.current, 18.dp) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) }
                    )
                }
            }

            if (tab == 1) {
                val historyForMap by vm.history.collectAsStateWithLifecycle()
                ReverseSearchContent(mapTarget, onTargetUsed = { vm.consumeMapTarget() }, history = historyForMap)
            } else {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(NavIconKind.Search, PlakColors.Green)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("پلاک رو وارد کن", color = PlakColors.Text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "فقط دو رقم سمت راست (کد شهر) لازمه؛ حرف اختیاریه.",
                            color = PlakColors.Muted,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                PlateInput(
                    p1 = p1,
                    onP1 = { p1 = it; if (it.length == 2) fr3.requestFocus() },
                    letter = letter,
                    onLetterClick = { showPicker = true },
                    p3 = p3,
                    onP3 = { p3 = it; if (it.length == 3) frCode.requestFocus() },
                    code = code,
                    onCode = { code = it; if (it.length == 2) focus.clearFocus() },
                    fr1 = fr1, fr3 = fr3, frCode = frCode,
                    modifier = Modifier.fillMaxWidth(),
                    height = 56.dp
                )
            }

            // ---------------- نقشه‌ی استان‌ها (زیر صفحه) ----------------
            val shown = result
            IranMapCard(
                province = shown?.province,
                cityText = shown?.let {
                    val known = it.city != "-" && it.city != "نامشخص"
                    if (known) it.city + if (it.estimate) " (تخمینی)" else "" else "شهرستان نامشخص"
                }
            )
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showPicker) {
        LetterPickerSheet(
            selected = letter,
            onPick = { letter = it; showPicker = false },
            onDismiss = { showPicker = false },
            enabledLetters = allowed
        )
    }
}
