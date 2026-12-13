package com.golshan.plakyab.data

import android.content.Context

/**
 * شمارنده‌ی عمر برنامه برای «نرخ خواندن»:
 * boxes = تعداد کادرهای پلاکی که تشخیص‌دهنده دیده، reads = تعداد کادرهایی که متنشان معتبر خوانده شد.
 * شمارش براساس کادرِ هر فریم است، پس یک پلاک ممکنه چند بار شمرده بشه؛ برای نسبت‌گیری مفیده، نه برای شمردن ماشین‌ها.
 */
class ScanStats(context: Context) {
    private val prefs = context.getSharedPreferences("plakyab_stats", Context.MODE_PRIVATE)
    private var boxes = prefs.getLong("boxes", 0L)
    private var reads = prefs.getLong("reads", 0L)
    private var sinceSave = 0

    @Synchronized
    fun add(b: Int, r: Int) {
        if (b <= 0) return
        boxes += b
        reads += r
        if (++sinceSave >= 10) save()
    }

    @Synchronized
    fun snapshot(): Pair<Long, Long> {
        save()
        return boxes to reads
    }

    @Synchronized
    fun reset() {
        boxes = 0L
        reads = 0L
        save()
    }

    private fun save() {
        sinceSave = 0
        prefs.edit().putLong("boxes", boxes).putLong("reads", reads).apply()
    }
}
