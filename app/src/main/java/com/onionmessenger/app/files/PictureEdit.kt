package com.onionmessenger.app.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.media.ExifInterface
import android.media.FaceDetector
import android.net.Uri
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * Covers parts of a picture before it is sent: faces found on the phone, and areas the user marks.
 * Nothing leaves the phone to do so; faces are found by Android's own detector, which needs no
 * Google services. The result is drawn anew as a JPEG, so no hidden details come along.
 */
object PictureEdit {
    /** Larger pictures are made smaller first: plenty for a message, and safe for memory. */
    const val MAX_SIDE = 2560
    private const val MAX_PIXELS = 100_000_000L
    private const val DETECT_SIDE = 1024
    private const val MAX_FACES = 32
    private const val JPEG_QUALITY = 90

    /** How a covered area looks. Blurred keeps the shape of the scene; black hides everything. */
    /** EMOJI blurs too, then puts a face larger than the area on top, so nothing shows past its edges. */
    enum class Style { BLUR, BLACK, EMOJI }

    /** An area to cover, in fractions of the picture's width and height. */
    data class Area(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        fun contains(x: Float, y: Float) = x in left..right && y in top..bottom
    }

    /** Upright, at most [MAX_SIDE] on its longer side. Blocking. */
    fun decode(context: Context, uri: Uri): Bitmap {
        val bitmap = try {
            if (Build.VERSION.SDK_INT >= 28) {
                // Turns the picture upright by itself.
                return ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.setTargetSampleSize(sampleSize(info.size.width, info.size.height))
                }.let(::limit)
            }
            fun decode(options: BitmapFactory.Options) =
                context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, options) }
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            decode(options)
            options.inSampleSize = sampleSize(options.outWidth, options.outHeight)
            options.inJustDecodeBounds = false
            decode(options) ?: throw IOException("Not a picture")
        } catch (e: OutOfMemoryError) {
            throw IOException("Picture too large", e)
        } catch (e: RuntimeException) {
            throw IOException("Cannot read the picture", e)
        }
        val orientation = context.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
        return limit(rotate(bitmap, degrees, mirror = false))
    }

    /** Turns a camera picture upright, and the front camera's the way the user saw it on the screen. */
    fun rotate(bitmap: Bitmap, degrees: Int, mirror: Boolean): Bitmap {
        if (degrees == 0 && !mirror) return bitmap
        val matrix = Matrix().apply {
            postRotate(degrees.toFloat())
            if (mirror) postScale(-1f, 1f)
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also { if (it !== bitmap) bitmap.recycle() }
    }

    fun limit(bitmap: Bitmap): Bitmap {
        val side = maxOf(bitmap.width, bitmap.height)
        if (side <= MAX_SIDE) return bitmap
        val scale = MAX_SIDE.toFloat() / side
        return Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1), true)
            .also { bitmap.recycle() }
    }

    private fun sampleSize(width: Int, height: Int): Int {
        if (width <= 0 || height <= 0 || width.toLong() * height > MAX_PIXELS) throw IOException("Unreasonable picture size")
        var sample = 1
        while (maxOf(width, height) / (sample * 2) >= MAX_SIDE) sample *= 2
        return sample
    }

    /**
     * Faces looking roughly at the camera, with a margin for hair and chin. Faces in profile or far
     * away may be missed, which the user is told: they can mark those by hand. Blocking.
     */
    fun findFaces(picture: Bitmap): List<Area> {
        val scale = minOf(1f, DETECT_SIDE.toFloat() / maxOf(picture.width, picture.height))
        // The detector wants 16-bit colour and an even width.
        val width = ((picture.width * scale).toInt() / 2 * 2).coerceAtLeast(2)
        val height = (picture.height * scale).toInt().coerceAtLeast(1)
        val small = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        Canvas(small).drawBitmap(picture, null, Rect(0, 0, width, height), Paint(Paint.FILTER_BITMAP_FLAG))
        val faces = arrayOfNulls<FaceDetector.Face>(MAX_FACES)
        val found = FaceDetector(width, height, MAX_FACES).findFaces(small, faces)
        small.recycle()
        val centre = android.graphics.PointF()
        return faces.take(found).filterNotNull().map { face ->
            face.getMidPoint(centre)
            val eyes = face.eyesDistance()
            Area(
                ((centre.x - 1.6f * eyes) / width).coerceIn(0f, 1f),
                ((centre.y - 1.8f * eyes) / height).coerceIn(0f, 1f),
                ((centre.x + 1.6f * eyes) / width).coerceIn(0f, 1f),
                ((centre.y + 2.4f * eyes) / height).coerceIn(0f, 1f),
            )
        }
    }

    /** A copy of [picture] with [areas] covered. The original is left as it is. */
    fun cover(picture: Bitmap, areas: List<Area>, style: Style): Bitmap {
        val result = picture.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val black = Paint().apply { color = Color.BLACK }
        for (area in areas) {
            val rect = Rect(
                (area.left * result.width).toInt(), (area.top * result.height).toInt(),
                (area.right * result.width).toInt().coerceAtMost(result.width), (area.bottom * result.height).toInt().coerceAtMost(result.height),
            )
            if (rect.width() < 1 || rect.height() < 1) continue
            when (style) {
                Style.BLACK -> canvas.drawRect(rect, black)
                Style.BLUR, Style.EMOJI -> {
                    // Shrunk to a few blocks and stretched back: what was there cannot be recovered,
                    // as only the average colour of each block is left.
                    val blocks = BLUR_BLOCKS
                    val across = if (rect.width() >= rect.height()) blocks else (blocks * rect.width() / rect.height()).coerceAtLeast(1)
                    val down = if (rect.height() >= rect.width()) blocks else (blocks * rect.height() / rect.width()).coerceAtLeast(1)
                    val part = Bitmap.createBitmap(result, rect.left, rect.top, rect.width(), rect.height())
                    val tiny = Bitmap.createScaledBitmap(part, across, down, true)
                    canvas.drawBitmap(tiny, null, RectF(rect), Paint(Paint.FILTER_BITMAP_FLAG))
                    part.recycle()
                    tiny.recycle()
                    if (style == Style.EMOJI) drawFace(canvas, RectF(rect))
                }
            }
        }
        return result
    }

    private const val BLUR_BLOCKS = 5
    private const val FACE = "\uD83D\uDE42"
    private const val FACE_SCALE = 1.5f

    internal fun drawFace(canvas: Canvas, area: RectF) {
        val size = maxOf(area.width(), area.height()) * FACE_SCALE
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; textAlign = Paint.Align.CENTER }
        val bounds = Rect()
        paint.getTextBounds(FACE, 0, FACE.length, bounds)
        // Fitted so the drawn face, not the font's line, is the size wanted.
        if (bounds.width() > 0) paint.textSize = size * size / maxOf(bounds.width(), bounds.height())
        paint.getTextBounds(FACE, 0, FACE.length, bounds)
        canvas.drawText(FACE, area.centerX(), area.centerY() - bounds.exactCenterY(), paint)
    }

    /** Only the image: a JPEG has nothing else unless one adds it. [small] for saving data: about a fifth of the bytes. */
    /** A picture ready to send, and the extension its name gets. */
    class Encoded(val bytes: ByteArray, val extension: String)

    /**
     * Drawn anew, so nothing but the image gets through: WebP, which is about a quarter smaller than
     * JPEG at the same quality, or JPEG for [SendSize.ORIGINAL]. Never made larger. Blocking.
     */
    fun encode(picture: Bitmap, size: SendSize): Encoded {
        val side = maxOf(picture.width, picture.height)
        val shown = if (side > size.pictureSide) {
            val scale = size.pictureSide.toFloat() / side
            Bitmap.createScaledBitmap(picture, (picture.width * scale).toInt().coerceAtLeast(1), (picture.height * scale).toInt().coerceAtLeast(1), true)
        } else {
            picture
        }
        val opaque = if (shown.hasAlpha()) onWhite(shown) else shown
        return if (size.shrinks) {
            Encoded(compress(opaque, webp(), size.pictureQuality), "webp")
        } else {
            Encoded(compress(opaque, Bitmap.CompressFormat.JPEG, size.pictureQuality), "jpg")
        }
    }

    /** For other apps, which do not all open WebP. Blocking. */
    fun jpeg(picture: Bitmap): ByteArray = compress(if (picture.hasAlpha()) onWhite(picture) else picture, Bitmap.CompressFormat.JPEG, JPEG_QUALITY)

    @Suppress("DEPRECATION")
    private fun webp() = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP

    private fun compress(picture: Bitmap, format: Bitmap.CompressFormat, quality: Int) = ByteArrayOutputStream().also {
        if (!picture.compress(format, quality, it)) throw IOException("Cannot write the picture")
    }.toByteArray()

    /** Transparent parts would turn black. */
    private fun onWhite(picture: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(picture.width, picture.height, Bitmap.Config.ARGB_8888)
        Canvas(result).apply { drawColor(android.graphics.Color.WHITE); drawBitmap(picture, 0f, 0f, null) }
        return result
    }
}
