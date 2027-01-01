package com.example.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer

/**
 * Decodes QR codes (e.g. cross-platform VTX1: sync codes) from captured camera bitmaps
 * or gallery images using ZXing core with zero extra camera SDK dependencies.
 */
object QrBitmapDecoder {

    private const val MAX_DECODE_DIMENSION = 1280

    fun decodeFromBitmap(bitmap: Bitmap): String? {
        val working = downscaleIfNeeded(bitmap)
        val width = working.width
        val height = working.height
        if (width <= 0 || height <= 0) return null

        val pixels = IntArray(width * height)
        working.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)
        )
        return runCatching {
            MultiFormatReader().apply { setHints(hints) }.decode(binaryBitmap).text?.trim()
        }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    fun decodeFromUri(context: Context, uri: Uri): String? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (maxSide / sampleSize > MAX_DECODE_DIMENSION * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bmp = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null
        return try {
            decodeFromBitmap(bmp)
        } finally {
            bmp.recycle()
        }
    }

    private fun downscaleIfNeeded(bitmap: Bitmap): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= MAX_DECODE_DIMENSION) return bitmap
        val ratio = MAX_DECODE_DIMENSION.toFloat() / maxSide.toFloat()
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }
}
