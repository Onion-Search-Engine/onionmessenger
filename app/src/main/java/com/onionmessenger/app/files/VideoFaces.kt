package com.onionmessenger.app.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * Where faces are in a video, found on the phone by Android's own detector in frames a quarter of
 * a second apart, and in between by following them from one to the next. Covered areas are made
 * larger than the face, as people move between two looks.
 *
 * Kept apart from encoding, so that a live picture, as in a video call, can use the same areas.
 */
object VideoFaces {
    /** Time between two frames looked at, in microseconds. */
    const val STEP_US = 250_000L
    private const val DETECT_SIDE = 512
    /** Each side of a face moves out by this share of its size: about 30% larger in all. */
    private const val GROWTH = 0.15f
    /** Two areas a quarter of a second apart are the same face if their centres are this close, in face sizes. */
    private const val SAME_FACE = 1.0f

    /**
     * What to cover in a video.
     * @property track faces found, or null to cover none automatically.
     * @property areas marked by the user, covered for the whole video.
     * @property keep if set, everything outside it is blurred.
     */
    data class Cover(
        val track: Track?,
        val style: PictureEdit.Style,
        val areas: List<PictureEdit.Area> = emptyList(),
        val keep: PictureEdit.Area? = null,
    ) {
        /** Everything to cover at [timeUs], in fractions of the upright picture. */
        fun areasAt(timeUs: Long): List<PictureEdit.Area> = areas + (track?.at(timeUs) ?: emptyList())
    }

    /** The faces in each frame looked at, [STEP_US] apart, the first at the start. */
    class Track(val frames: List<List<PictureEdit.Area>>) {
        /** Moments at which a face was found. */
        val withFaces get() = frames.count { it.isNotEmpty() }

        /**
         * The faces around [timeUs]: those seen just before and just after, moved part of the way
         * where the same face is in both. A face seen in only one of the two is still covered.
         */
        fun at(timeUs: Long): List<PictureEdit.Area> {
            if (frames.isEmpty()) return emptyList()
            val index = (timeUs / STEP_US).toInt().coerceIn(0, frames.lastIndex)
            val before = frames[index]
            val after = frames.getOrElse(index + 1) { before }
            val part = ((timeUs - index * STEP_US).toFloat() / STEP_US).coerceIn(0f, 1f)
            val result = mutableListOf<PictureEdit.Area>()
            val matched = mutableSetOf<Int>()
            for (face in before) {
                val next = after.indices.filter { it !in matched }.minByOrNull { distance(face, after[it]) }
                    ?.takeIf { distance(face, after[it]) <= SAME_FACE }
                if (next == null) {
                    result += face
                } else {
                    matched += next
                    result += between(face, after[next], part)
                }
            }
            after.indices.filter { it !in matched }.forEach { result += after[it] }
            return result.map(::grow)
        }
    }

    /**
     * Looks at the video a frame every quarter of a second. Takes a while: about a tenth of the
     * video's length on a recent phone. [onProgress] gets percents.
     * @throws IOException if the video cannot be read.
     */
    suspend fun track(context: Context, uri: Uri, onProgress: (Int) -> Unit): Track = withContext(Dispatchers.Default) {
        val retriever = MediaMetadataRetriever()
        try {
            try {
                retriever.setDataSource(context, uri)
            } catch (e: RuntimeException) {
                throw IOException("Cannot read the video", e)
            }
            val durationUs = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) * 1000
            val count = (durationUs / STEP_US + 1).toInt().coerceAtLeast(1)
            val frames = ArrayList<List<PictureEdit.Area>>(count)
            for (i in 0 until count) {
                coroutineContext.ensureActive()
                val frame = frameAt(retriever, i * STEP_US, DETECT_SIDE)
                frames += frame?.let { runCatching { PictureEdit.findFaces(it) }.getOrDefault(emptyList()).also { _ -> it.recycle() } } ?: emptyList()
                onProgress((i + 1) * 100 / count)
            }
            Track(frames)
        } finally {
            runCatching { retriever.release() }
        }
    }

    /** The upright frame nearest to [timeUs], at most [side] on its longer side, or null. Blocking. */
    fun frameAt(retriever: MediaMetadataRetriever, timeUs: Long, side: Int): Bitmap? = try {
        if (Build.VERSION.SDK_INT >= 27) {
            retriever.getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST, side, side)
        } else {
            retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)?.let { full ->
                val scale = minOf(1f, side.toFloat() / maxOf(full.width, full.height))
                if (scale >= 1f) full else Bitmap.createScaledBitmap(full, (full.width * scale).toInt().coerceAtLeast(1), (full.height * scale).toInt().coerceAtLeast(1), true).also { full.recycle() }
            }
        }
    } catch (_: RuntimeException) {
        null
    }

    /** How [frame] at [timeUs] will look once covered, for the user to check before sending. */
    fun preview(frame: Bitmap, cover: Cover, timeUs: Long): Bitmap {
        val outside = cover.keep?.let { keep ->
            val result = frame.copy(Bitmap.Config.ARGB_8888, true)
            val blocks = KEEP_BLOCKS
            val across = if (frame.width >= frame.height) blocks else (blocks * frame.width / frame.height).coerceAtLeast(1)
            val down = if (frame.height >= frame.width) blocks else (blocks * frame.height / frame.width).coerceAtLeast(1)
            val tiny = Bitmap.createScaledBitmap(frame, across, down, true)
            val canvas = Canvas(result)
            // Unfiltered, so the blocks look as they will in the video.
            canvas.drawBitmap(tiny, null, Rect(0, 0, frame.width, frame.height), null)
            tiny.recycle()
            val area = Rect((keep.left * frame.width).toInt(), (keep.top * frame.height).toInt(), (keep.right * frame.width).toInt(), (keep.bottom * frame.height).toInt())
            canvas.drawBitmap(frame, area, area, null)
            result
        } ?: frame
        return PictureEdit.cover(outside, cover.areasAt(timeUs), cover.style)
    }

    /** Blocks across the longer side of what is blurred outside the area kept. */
    const val KEEP_BLOCKS = 24

    private fun centreX(a: PictureEdit.Area) = (a.left + a.right) / 2
    private fun centreY(a: PictureEdit.Area) = (a.top + a.bottom) / 2

    private fun distance(a: PictureEdit.Area, b: PictureEdit.Area): Float {
        val size = maxOf(a.right - a.left, a.bottom - a.top, b.right - b.left, b.bottom - b.top, 0.01f)
        val dx = centreX(a) - centreX(b)
        val dy = centreY(a) - centreY(b)
        return kotlin.math.sqrt(dx * dx + dy * dy) / size
    }

    private fun between(a: PictureEdit.Area, b: PictureEdit.Area, part: Float) = PictureEdit.Area(
        a.left + (b.left - a.left) * part, a.top + (b.top - a.top) * part,
        a.right + (b.right - a.right) * part, a.bottom + (b.bottom - a.bottom) * part,
    ).let { moved ->
        // The larger of the two, so that a face changing size is covered all along.
        val width = maxOf(a.right - a.left, b.right - b.left) / 2
        val height = maxOf(a.bottom - a.top, b.bottom - b.top) / 2
        PictureEdit.Area(centreX(moved) - width, centreY(moved) - height, centreX(moved) + width, centreY(moved) + height)
    }

    internal fun grow(a: PictureEdit.Area): PictureEdit.Area {
        val dx = (a.right - a.left) * GROWTH
        val dy = (a.bottom - a.top) * GROWTH
        return PictureEdit.Area((a.left - dx).coerceAtLeast(0f), (a.top - dy).coerceAtLeast(0f), (a.right + dx).coerceAtMost(1f), (a.bottom + dy).coerceAtMost(1f))
    }
}
