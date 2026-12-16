package com.onionmessenger.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.LruCache
import com.onionmessenger.app.OnionMessengerApp
import com.onionmessenger.app.files.PictureCleaner
import com.onionmessenger.app.files.SharedFileProvider
import com.onionmessenger.app.messenger.SharedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Small versions of received pictures, for the chat. They exist in memory only.
 *
 * Pictures come from others and may be made to do harm, so only common formats are tried, judged by
 * their content, and nothing of unreasonable size. Android does the decoding.
 */
internal object PicturePreviews {
    private const val TARGET_SIZE = 720
    private const val MAX_PIXELS = 120_000_000L
    private const val CACHE_BYTES = 24 * 1024 * 1024

    private val cache = object : LruCache<String, Bitmap>(CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    // One at a time: a chat full of photos must not use up the memory.
    private val mutex = Mutex()

    fun cached(file: SharedFile): Bitmap? = cache.get(file.stored)

    /** Null if this is no picture, or not one that can be shown. */
    suspend fun load(context: Context, file: SharedFile): Bitmap? = mutex.withLock {
        cached(file) ?: withContext(Dispatchers.IO) {
            try {
                if (isPicture(context, file)) decode(context, SharedFileProvider.uriOf(context, file)) else null
            } catch (_: IOException) {
                null
            } catch (_: RuntimeException) {
                null
            } catch (_: OutOfMemoryError) {
                null
            }
        }?.also { cache.put(file.stored, it) }
    }

    private fun isPicture(context: Context, file: SharedFile): Boolean {
        val header = ByteArray(PictureCleaner.HEADER_SIZE)
        val files = (context.applicationContext as OnionMessengerApp).files
        val count = files.open(file.stored, file.keyBytes, file.size).read(0, header, header.size)
        return PictureCleaner.formatOf(header.copyOf(count)) != null
    }

    private fun decode(context: Context, uri: Uri): Bitmap {
        if (Build.VERSION.SDK_INT >= 28) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSampleSize(sampleSize(info.size.width, info.size.height))
            }
        }
        fun decode(options: BitmapFactory.Options) =
            context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, options) }
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        decode(options)
        options.inSampleSize = sampleSize(options.outWidth, options.outHeight)
        options.inJustDecodeBounds = false
        val bitmap = decode(options) ?: throw IOException("Not a picture")
        // Newer versions of Android turn the picture upright by themselves.
        val orientation = context.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true)
    }

    private fun sampleSize(width: Int, height: Int): Int {
        if (width <= 0 || height <= 0 || width.toLong() * height > MAX_PIXELS) throw IOException("Unreasonable picture size")
        return (maxOf(width, height) / TARGET_SIZE).coerceAtLeast(1)
    }
}
