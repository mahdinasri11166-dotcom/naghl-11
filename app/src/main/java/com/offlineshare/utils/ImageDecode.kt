package com.offlineshare.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.InputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Fast image decode with inSampleSize — avoids loading full-resolution bitmaps for UI.
 */
object ImageDecode {

    fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            var halfH = height / 2
            var halfW = width / 2
            while (halfH / inSampleSize >= reqHeight && halfW / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    fun decodeStream(input: InputStream, maxSide: Int): Bitmap? {
        val buffered = if (input.markSupported()) input else java.io.BufferedInputStream(input, 64 * 1024)
        buffered.mark(64 * 1024 * 1024)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeStream(buffered, null, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val maxDim = max(bounds.outWidth, bounds.outHeight)
        val sample = if (maxDim > maxSide) {
            val scale = maxDim.toFloat() / maxSide
            var s = 1
            while (s * 2 <= scale) s *= 2
            s
        } else 1
        buffered.reset()
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565 // faster, less RAM for previews
            inDither = true
        }
        return BitmapFactory.decodeStream(buffered, null, opts)
    }

    fun decodeFile(path: String, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val maxDim = max(bounds.outWidth, bounds.outHeight)
        var sample = 1
        if (maxDim > maxSide) {
            val scale = maxDim.toFloat() / maxSide
            while (sample * 2 <= scale) sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = if (maxSide <= 512) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(path, opts)
    }

    fun decodeUri(context: Context, uri: Uri, maxSide: Int): Bitmap? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { decodeStream(it, maxSide) }
        } catch (_: Exception) {
            null
        }
    }

    /** Decode full resolution only when needed (e.g. metadata strip / export). */
    fun decodeFull(context: Context, uri: Uri): Bitmap? {
        return try {
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun screenMaxSide(context: Context): Int {
        val dm = context.resources.displayMetrics
        return max(dm.widthPixels, dm.heightPixels).coerceAtLeast(720)
    }
}
