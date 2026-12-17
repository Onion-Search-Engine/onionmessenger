package com.onionmessenger.app.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlinx.coroutines.CancellationException
import java.io.InputStream
import java.io.OutputStream

/** A file the user has chosen to send, not read yet apart from its first bytes. */
class PickedFile private constructor(
    private val context: Context,
    private val uri: Uri,
    val name: String,
    /** As the app that holds the file says. Null if it does not. */
    val size: Long?,
    private val format: PictureCleaner.Format?,
    private val convert: Boolean,
    private val video: Boolean,
) {
    /** Hidden details are removed from pictures and videos only: there is no such way for all kinds of files. */
    val isCleaned: Boolean get() = format != null || convert || video

    val isVideo: Boolean get() = video

    /** A picture that can be shown, and so have parts covered before sending. */
    val isPicture: Boolean get() = format != null || convert

    /** Upright and in memory, for covering parts. Blocking. */
    fun decodePicture() = PictureEdit.decode(context, uri)

    /** Blocking. @throws IOException also if a picture cannot be cleaned: it is not sent then. */
    fun copyTo(output: OutputStream) = when {
        format != null -> open(context, uri).use { PictureCleaner.clean(format, it, output) }
        convert -> redraw(output)
        video -> VideoCleaner.clean({ open(context, uri) }, output)
        else -> open(context, uri).use { it.copyTo(output) }
    }

    /** Whether it is sent smaller at [size]: pictures and videos only. */
    fun shrinksAt(size: SendSize) = size.shrinks && (isPicture || video)

    /** Where it is read from, to look at it before sending. */
    val source: Uri get() = uri

    /** The name it is sent under at [size]. */
    fun nameAt(size: SendSize) = when {
        !shrinksAt(size) -> name
        video -> name.substringBeforeLast('.') + ".mp4"
        else -> name.substringBeforeLast('.') + ".webp"
    }

    /** A picture drawn anew at [size], so no hidden details come along. Blocking. */
    fun copySmaller(output: OutputStream, size: SendSize) {
        val picture = decodePicture()
        val encoded = try {
            PictureEdit.encode(picture, size)
        } finally {
            picture.recycle()
        }
        output.write(encoded.bytes)
    }

    /** A video encoded anew at [size], in a temporary file the caller deletes. */
    suspend fun shrinkVideo(size: SendSize, cover: VideoFaces.Cover? = null, onProgress: (Int) -> Unit) = try {
        VideoShrinker.shrink(context, uri, size, cover, onProgress)
    } catch (e: CancellationException) {
        throw e
    } catch (e: RuntimeException) {
        // Media3 answers some videos it cannot handle this way; the user may still send the original.
        throw IOException("Cannot make the video smaller", e)
    }

    /** Only after the user has been told that the details could not be removed. Blocking. */
    fun copyAsItIs(output: OutputStream) = open(context, uri).use { it.copyTo(output) }

    /** Drawn anew as a JPEG, in which nothing but the image gets through. */
    private fun redraw(output: OutputStream) {
        if (Build.VERSION.SDK_INT < 28) throw IOException("Unsupported picture")
        val bitmap = try {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } catch (e: OutOfMemoryError) {
            throw IOException("Picture too large", e)
        }
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) throw IOException("Cannot convert the picture")
        bitmap.recycle()
    }

    companion object {
        private const val JPEG_QUALITY = 92
        private val HEIF_BRANDS = setOf("heic", "heix", "hevc", "hevx", "heim", "heis", "mif1", "msf1", "avif", "avis")

        suspend fun inspect(context: Context, uri: Uri): PickedFile = withContext(Dispatchers.IO) {
            try {
                var name: String? = null
                var size: Long? = null
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use {
                    if (it.moveToFirst()) {
                        val nameColumn = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeColumn = it.getColumnIndex(OpenableColumns.SIZE)
                        if (nameColumn >= 0) name = it.getString(nameColumn)
                        if (sizeColumn >= 0 && !it.isNull(sizeColumn)) size = it.getLong(sizeColumn)
                    }
                }
                val header = open(context, uri).use { it.readStart(PictureCleaner.HEADER_SIZE) }
                val convert = header.size == PictureCleaner.HEADER_SIZE &&
                    String(header, 4, 4, Charsets.ISO_8859_1) == "ftyp" && String(header, 8, 4, Charsets.ISO_8859_1) in HEIF_BRANDS
                val safeName = FileStore.safeName(name ?: uri.lastPathSegment.orEmpty())
                val format = PictureCleaner.formatOf(header)
                PickedFile(
                    context.applicationContext, uri,
                    if (convert) safeName.substringBeforeLast('.') + ".jpg" else safeName,
                    size, format, convert,
                    video = format == null && !convert && header.size == PictureCleaner.HEADER_SIZE && VideoCleaner.recognises(header),
                )
            } catch (e: RuntimeException) {
                // Other apps answer here, and some do so badly. The permission may also have expired.
                throw IOException("Cannot read the file", e)
            }
        }

        private fun open(context: Context, uri: Uri): InputStream = try {
            context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open the file")
        } catch (e: SecurityException) {
            throw IOException("Not allowed to read the file", e)
        }
    }
}
