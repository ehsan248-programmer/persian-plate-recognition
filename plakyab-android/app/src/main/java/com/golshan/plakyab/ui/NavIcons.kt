package com.golshan.plakyab.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.golshan.plakyab.R

/**
 * آیکون‌های اپ: Material Icons (Apache 2.0) به‌صورت VectorDrawable در res/drawable (ic_*.xml).
 * همه روی شبکه‌ی ۲۴×۲۴ و با یک سبک (Outlined)؛ برای تب‌های انتخاب‌شده نسخه‌ی توپر (filled) دارن.
 */
enum class NavIconKind(@DrawableRes val res: Int, @DrawableRes val filledRes: Int = res) {
    // نوار پایین (با نسخه‌ی توپر برای حالت انتخاب‌شده)
    History(R.drawable.ic_history, R.drawable.ic_history_filled),
    Search(R.drawable.ic_search, R.drawable.ic_search_filled),
    Settings(R.drawable.ic_settings, R.drawable.ic_settings_filled),
    Info(R.drawable.ic_info, R.drawable.ic_info_filled),
    Camera(R.drawable.ic_camera_nav, R.drawable.ic_camera_nav),

    // اکشن‌ها
    Trash(R.drawable.ic_delete),
    Export(R.drawable.ic_export),
    Photo(R.drawable.ic_photo),
    Save(R.drawable.ic_save),
    Plus(R.drawable.ic_add),
    Minus(R.drawable.ic_remove),
    Eye(R.drawable.ic_visibility),
    EyeOff(R.drawable.ic_visibility_off),
    Check(R.drawable.ic_check),
    Chart(R.drawable.ic_chart),
    ArrowUp(R.drawable.ic_arrow_up),
    OpenNew(R.drawable.ic_open_new),
    Chevron(R.drawable.ic_chevron_left),

    // اطلاعات
    Mail(R.drawable.ic_mail),
    Lock(R.drawable.ic_lock),
    Pin(R.drawable.ic_pin),
    Chip(R.drawable.ic_chip),
    Warning(R.drawable.ic_warning),
    Globe(R.drawable.ic_globe),
    Cloud(R.drawable.ic_cloud),
    Bolt(R.drawable.ic_bolt),
    Code(R.drawable.ic_code),
    License(R.drawable.ic_license),
    Font(R.drawable.ic_font),
    Person(R.drawable.ic_person),

    // تم
    Sun(R.drawable.ic_sun),
    Moon(R.drawable.ic_moon),
    Phone(R.drawable.ic_phone)
}

/**
 * آیکون یکدست اپ.
 * contentDescription: برای آیکون‌های تنها (بدون متن کنارشون) حتماً بده؛ برای تزئینی null بمونه.
 */
@Composable
fun NavIcon(
    kind: NavIconKind,
    color: Color,
    size: Dp = 24.dp,
    contentDescription: String? = null,
    filled: Boolean = false
) {
    Icon(
        painter = painterResource(if (filled) kind.filledRes else kind.res),
        contentDescription = contentDescription,
        tint = color,
        modifier = Modifier.size(size)
    )
}
