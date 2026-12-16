package com.onionmessenger.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import com.onionmessenger.app.contacts.Avatar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

private const val SIZE = 256
private const val MAX_RECEIVED_SIZE = 1024

/**
 * Turns any picture into a small square one. It is drawn anew, so nothing hidden in the original
 * file, such as the place where a photo was taken, gets through.
 */
internal suspend fun Context.readAvatar(uri: Uri): Avatar = withContext(Dispatchers.IO) {
    val source = decodeSmall(uri)
    val side = minOf(source.width, source.height)
    val left = (source.width - side) / 2
    val top = (source.height - side) / 2
    val square = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
    Canvas(square).run {
        drawColor(Color.WHITE) // JPEG has no transparency.
        drawBitmap(source, Rect(left, top, left + side, top + side), Rect(0, 0, SIZE, SIZE), Paint(Paint.FILTER_BITMAP_FLAG))
    }
    for (quality in 85 downTo 5 step 10) {
        val jpeg = ByteArrayOutputStream().also { square.compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()
        if (jpeg.size <= Avatar.MAX_BYTES) return@withContext Avatar(jpeg)
    }
    throw IOException("Picture cannot be made small enough")
}

private fun Context.decodeSmall(uri: Uri): Bitmap {
    if (Build.VERSION.SDK_INT >= 28) {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSampleSize(sampleSize(info.size.width, info.size.height))
        }
    }
    fun decode(options: BitmapFactory.Options) =
        contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, options) }
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    decode(options)
    options.inSampleSize = sampleSize(options.outWidth, options.outHeight)
    options.inJustDecodeBounds = false
    return decode(options) ?: throw IOException("Not a picture")
}

private fun sampleSize(width: Int, height: Int) = (minOf(width, height) / (2 * SIZE)).coerceAtLeast(1)

/** Null if the picture is broken or absurdly large: it may come from someone else. */
internal fun Avatar.decode(): Bitmap? {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    if (options.outWidth !in 1..MAX_RECEIVED_SIZE || options.outHeight !in 1..MAX_RECEIVED_SIZE) return null
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}
