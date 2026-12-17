package com.onionmessenger.app.calls

import android.graphics.Bitmap
import com.onionmessenger.app.files.PictureEdit
import com.onionmessenger.app.files.VideoFaces
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/**
 * Faces seen lately, so that a face the detector misses in one look stays covered: the phone's
 * detector loses faces now and then, as they turn or the light changes, and an uncovered face for
 * a moment is enough to recognise someone.
 */
internal class FaceHold(private val holdNanos: Long = HOLD_NANOS) {
    private val seen = ArrayDeque<Pair<Long, List<PictureEdit.Area>>>()

    @Synchronized
    fun add(areas: List<PictureEdit.Area>, at: Long) {
        seen.addLast(at to areas)
        while (seen.isNotEmpty() && at - seen.first().first > holdNanos) seen.removeFirst()
    }

    /** Every face seen in the last [holdNanos] before [now]. */
    @Synchronized
    fun at(now: Long): List<PictureEdit.Area> = seen.filter { now - it.first <= holdNanos }.flatMap { it.second }

    companion object {
        const val HOLD_NANOS = 1_200_000_000L
    }
}

/**
 * Covers faces in the live picture of a call, with the same detector and the same styles as videos
 * sent in the chat. Looking for faces takes longer than a frame, so it runs on a thread of its own
 * on the newest frame, while each frame is covered where faces were seen lately, made larger to allow
 * for movement.
 *
 * Until the first look is done, nothing is shown or sent: a face must not go out uncovered while
 * the detector starts.
 *
 * @param style how faces are covered, or null to leave them as they are.
 * @param keep if set, everything outside it is blurred, and faces inside it are still covered.
 */
internal class LiveCover(
    @Volatile var style: PictureEdit.Style?,
    @Volatile var keep: PictureEdit.Area?,
    private val clock: () -> Long = System::nanoTime,
) {
    private val hold = FaceHold()
    private val busy = AtomicBoolean(false)
    @Volatile private var looked = false
    @Volatile private var stopped = false

    /** [frame] covered, upright as it is, or null if it cannot be shown yet. Called on the camera's thread. */
    fun cover(frame: Bitmap): Bitmap? {
        val style = style
        val keep = keep
        if (style == null) return if (keep == null) frame else VideoFaces.preview(frame, VideoFaces.Cover(null, PictureEdit.Style.BLUR, emptyList(), keep), 0)
        if (!stopped && busy.compareAndSet(false, true)) {
            val copy = frame.copy(Bitmap.Config.ARGB_8888, false)
            val at = clock()
            thread(name = "call-faces") {
                try {
                    val faces = runCatching { PictureEdit.findFaces(copy) }.getOrDefault(emptyList())
                    hold.add(faces.map { VideoFaces.grow(VideoFaces.grow(it)) }, at)
                    looked = true
                } finally {
                    copy.recycle()
                    busy.set(false)
                }
            }
        }
        if (!looked) return null
        return VideoFaces.preview(frame, VideoFaces.Cover(null, style, hold.at(clock()), keep), 0)
    }

    fun stop() {
        stopped = true
    }

    companion object {
        /** What "blur all but the middle" keeps clear: where the face usually is in a call. */
        val MIDDLE = PictureEdit.Area(0.2f, 0.1f, 0.8f, 0.75f)
    }
}
