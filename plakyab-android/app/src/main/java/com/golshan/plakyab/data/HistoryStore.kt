package com.golshan.plakyab.data

import android.content.Context
import org.json.JSONArray
import java.io.File

/** ذخیره‌ی سوابق روی حافظه‌ی خصوصی اپ (history.json) */
class HistoryStore(context: Context) {

    private val file = File(context.filesDir, "history.json")

    fun load(): List<Detection> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            List(arr.length()) { Detection.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(items: List<Detection>) {
        try {
            val arr = JSONArray()
            items.forEach { arr.put(it.toJson()) }
            file.writeText(arr.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    companion object {
        const val MAX_ITEMS = 500
    }
}
