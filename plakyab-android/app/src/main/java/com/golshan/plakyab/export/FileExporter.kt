package com.golshan.plakyab.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.golshan.plakyab.data.Detection
import com.golshan.plakyab.ocr.PlateParser
import java.io.File

/** خروجی CSV (با BOM تا اکسل فارسی رو درست بخونه) و ذخیره‌ی تصویر */
object FileExporter {

    fun exportCsv(context: Context, items: List<Detection>): String {
        val sb = StringBuilder("\uFEFF")
        sb.append("پلاک,شهرستان,استان,اطمینان,تاریخ,زمان\n")
        for (d in items) {
            sb.append(csv(PlateParser.toPersianDigits(d.plate))).append(',')
            sb.append(csv(d.cityLabel)).append(',')
            sb.append(csv(d.province)).append(',')
            sb.append(d.confidence).append(',')
            sb.append(csv(d.date)).append(',')
            sb.append(csv(d.time)).append('\n')
        }
        val bytes = sb.toString().toByteArray(Charsets.UTF_8)
        val name = "plakshenas_${System.currentTimeMillis()}.csv"

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("ساخت فایل ناموفق بود")
            context.contentResolver.openOutputStream(uri)!!.use { it.write(bytes) }
            "Downloads/$name"
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            File(dir, name).writeBytes(bytes)
            File(dir, name).absolutePath
        }
    }

    fun saveImage(context: Context, bmp: Bitmap): String {
        val name = "plakshenas_${System.currentTimeMillis()}.jpg"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Plakshenas")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("ساخت فایل ناموفق بود")
            context.contentResolver.openOutputStream(uri)!!.use {
                bmp.compress(Bitmap.CompressFormat.JPEG, 92, it)
            }
            "Pictures/Plakshenas/$name"
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
            val f = File(dir, name)
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            f.absolutePath
        }
    }

    private fun csv(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
}
