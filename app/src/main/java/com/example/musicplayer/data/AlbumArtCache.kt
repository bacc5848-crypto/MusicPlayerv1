package com.example.musicplayer.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AlbumArtCache {
    private const val THUMB_SIZE = 256
    private const val MAX_CACHE_BYTES = 12 * 1024 * 1024 // 12 MB

    private val bitmapCache = object : LruCache<Long, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: Long, value: Bitmap): Int = value.byteCount
    }

    // Store ARGB Ints rather than inline value class Color for safe Java LruCache + R8 handling
    private val colorCache = LruCache<Long, Int>(256)

    fun getCachedBitmap(songId: Long): Bitmap? = bitmapCache.get(songId)

    fun getCachedColor(songId: Long): Color? = colorCache.get(songId)?.let { Color(it) }

    suspend fun loadThumbnail(
        context: Context,
        songId: Long,
        albumArtUri: Uri,
        contentUri: Uri
    ): Bitmap? {
        bitmapCache.get(songId)?.let { return it }
        return withContext(Dispatchers.IO) {
            val bitmap = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.loadThumbnail(
                        contentUri,
                        Size(THUMB_SIZE, THUMB_SIZE),
                        null
                    )
                } else {
                    decodeSampledBitmap(context, albumArtUri, THUMB_SIZE)
                }
            } catch (_: Exception) {
                decodeSampledBitmap(context, albumArtUri, THUMB_SIZE)
            }
            if (bitmap != null) {
                bitmapCache.put(songId, bitmap)
            }
            bitmap
        }
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, targetSize: Int): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            var sampleSize = 1
            while ((boundsOpts.outWidth / sampleSize) > targetSize * 2 &&
                (boundsOpts.outHeight / sampleSize) > targetSize * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun extractDominantColor(songId: Long, bitmap: Bitmap?, fallback: Color): Color {
        colorCache.get(songId)?.let { return Color(it) }
        if (bitmap == null) return fallback
        return withContext(Dispatchers.Default) {
            val fallbackArgb = fallback.toArgb()
            val palette = Palette.from(bitmap).maximumColorCount(12).generate()
            val colorInt = palette.getVibrantColor(
                palette.getDominantColor(fallbackArgb)
            )
            colorCache.put(songId, colorInt)
            Color(colorInt)
        }
    }
}
