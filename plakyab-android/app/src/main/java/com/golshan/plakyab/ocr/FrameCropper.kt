package com.golshan.plakyab.ocr

import android.graphics.Bitmap
import android.graphics.Matrix

/**
 * ناحیه‌ی اسکن: نوار وسط تصویرِ *دیده‌شده* در پیش‌نمایش، با عرض کامل و نسبت ۴:۱
 * (نسبت تقریبی پلاک ایران). کادر روی صفحه (ScanOverlay) دقیقاً همین ناحیه رو نشون می‌ده.
 */
object FrameCropper {

    /** نسبت عرض به ارتفاع نوار اسکن */
    const val BAND_ASPECT = 4f

    /** نسبت عرض به ارتفاع کادر پیش‌نمایش روی صفحه */
    const val PREVIEW_ASPECT = 1.2f

    fun rotate(src: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return src
        val m = Matrix().apply { postRotate(degrees.toFloat()) }
        val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
        if (rotated !== src) src.recycle()
        return rotated
    }

    /** بخش دیده‌شده‌ی فریم در پیش‌نمایش (FILL_CENTER): [left, top, width, height] */
    fun visibleRect(frame: Bitmap): IntArray {
        val fw = frame.width.toFloat()
        val fh = frame.height.toFloat()
        val visW: Float
        val visH: Float
        if (fw / fh > PREVIEW_ASPECT) {
            visH = fh
            visW = fh * PREVIEW_ASPECT
        } else {
            visW = fw
            visH = fw / PREVIEW_ASPECT
        }
        val left = ((fw - visW) / 2f).toInt().coerceAtLeast(0)
        val top = ((fh - visH) / 2f).toInt().coerceAtLeast(0)
        return intArrayOf(
            left, top,
            visW.toInt().coerceAtMost(frame.width - left),
            visH.toInt().coerceAtMost(frame.height - top)
        )
    }

    /** فریمِ چرخانده‌شده -> نوار پلاک (همون چیزی که زیر کادر سبز دیده می‌شه) */
    fun cropBand(frame: Bitmap): Bitmap {
        val vis = visibleRect(frame)
        val bandH = minOf(vis[2] / BAND_ASPECT, vis[3].toFloat())
        val left = vis[0]
        val top = (vis[1] + (vis[3] - bandH) / 2f).toInt().coerceAtLeast(0)
        val w = vis[2].coerceAtMost(frame.width - left)
        val h = bandH.toInt().coerceAtMost(frame.height - top)
        return Bitmap.createBitmap(frame, left, top, w, h)
    }

    /** برش + کوچک‌کردن مرحله‌ای (نیم‌نیم) تا بدون aliasing به اندازه‌ی هدف برسه */
    fun downscale(src: Bitmap, left: Int, top: Int, w: Int, h: Int, dstW: Int, dstH: Int): Bitmap {
        var cur = Bitmap.createBitmap(src, left, top, w, h)
        while (cur.width / 2 >= dstW && cur.height / 2 >= dstH) {
            val next = Bitmap.createScaledBitmap(cur, cur.width / 2, cur.height / 2, true)
            if (cur !== src) cur.recycle()
            cur = next
        }
        val out = Bitmap.createScaledBitmap(cur, dstW, dstH, true)
        if (out !== cur && cur !== src) cur.recycle()
        return out
    }
}
