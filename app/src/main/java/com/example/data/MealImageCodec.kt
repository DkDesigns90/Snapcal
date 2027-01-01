package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * Compresses meal photos into compact Base64 JPEG thumbnails suitable for durable
 * storage inside Firestore documents (strictly capped under 120,000 characters ~90 KB,
 * typically 8–22 KB per meal) and caches decoded Bitmaps in memory for smooth scrolling.
 */
object MealImageCodec {
    const val MAX_BASE64_LENGTH = 120_000
    private const val MAX_BYTES = 88_000
    private const val THUMB_MAX_SIDE = 320

    private val cache = object : LruCache<String, Bitmap>(8 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    suspend fun encodeThumbnailAsync(bitmap: Bitmap): String? = withContext(Dispatchers.Default) {
        encodeThumbnail(bitmap)
    }

    fun encodeThumbnail(bitmap: Bitmap): String? {
        return try {
            val scaled = scaleDown(bitmap, THUMB_MAX_SIDE)
            var quality = 66
            var bytes = compressJpeg(scaled, quality)
            while (bytes.size > MAX_BYTES && quality > 30) {
                quality -= 12
                bytes = compressJpeg(scaled, quality)
            }
            if (bytes.size > MAX_BYTES) {
                val smaller = scaleDown(scaled, 224)
                bytes = compressJpeg(smaller, 45)
                if (smaller !== scaled && smaller !== bitmap) smaller.recycle()
            }
            if (scaled !== bitmap) scaled.recycle()
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (encoded.length <= MAX_BASE64_LENGTH) encoded else null
        } catch (_: Exception) {
            null
        }
    }

    private fun isSafeBase64(value: String): Boolean {
        for (i in value.indices) {
            val c = value[i]
            val ok = (c in 'A'..'Z') || (c in 'a'..'z') || (c in '0'..'9') ||
                c == '+' || c == '/' || c == '=' || c == '\n' || c == '\r'
            if (!ok) return false
        }
        return true
    }

    fun getCachedThumbnail(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        val key = Integer.toHexString(base64.hashCode()) + "_" + base64.length
        return cache.get(key)
    }

    suspend fun decodeThumbnailAsync(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        getCachedThumbnail(base64)?.let { return it }
        return withContext(Dispatchers.Default) {
            decodeThumbnail(base64)
        }
    }

    fun decodeThumbnail(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        val key = Integer.toHexString(base64.hashCode()) + "_" + base64.length
        cache.get(key)?.let { return it }
        if (base64.length > MAX_BASE64_LENGTH || !isSafeBase64(base64)) return null
        return try {
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            if (bytes.isEmpty()) return null
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            cache.put(key, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    fun scaleDown(bitmap: Bitmap, maxSide: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = maxOf(width, height)
        if (longest <= maxSide || longest <= 0) return bitmap
        val scale = maxSide.toFloat() / longest.toFloat()
        val newW = (width * scale).toInt().coerceAtLeast(1)
        val newH = (height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun compressJpeg(bitmap: Bitmap, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(10, 95), out)
        return out.toByteArray()
    }
}
