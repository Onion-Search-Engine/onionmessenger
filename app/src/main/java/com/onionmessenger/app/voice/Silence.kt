package com.onionmessenger.app.voice

import kotlin.math.sqrt

/**
 * Shortens long pauses in a voice message, which then costs fewer bytes without the voice changing.
 * A pause is quiet compared with the message itself, so a noisy room or a quiet voice both work.
 */
object Silence {
    private const val FRAME_MS = 20
    /** Pauses longer than this are shortened to it. */
    const val LONGEST_MS = 700
    private const val FADE_MS = 10

    fun shorten(samples: ShortArray, sampleRate: Int): ShortArray {
        val frame = sampleRate * FRAME_MS / 1000
        val frames = samples.size / frame
        if (frames < 10) return samples
        val loudness = DoubleArray(frames) { f ->
            var sum = 0.0
            for (i in f * frame until (f + 1) * frame) sum += samples[i].toDouble() * samples[i]
            sqrt(sum / frame)
        }
        val sorted = loudness.sorted()
        val floor = sorted[frames / 10]
        val speech = sorted[frames * 9 / 10]
        // Nothing clearly louder than the background: no pauses to tell apart.
        if (speech < floor * 4 || speech < 300) return samples
        val quiet = maxOf(floor * 2, speech / 10)
        val longest = LONGEST_MS / FRAME_MS
        val keep = BooleanArray(frames) { true }
        var f = 0
        while (f < frames) {
            if (loudness[f] >= quiet) { f++; continue }
            var end = f
            while (end < frames && loudness[end] < quiet) end++
            if (end - f > longest) {
                // Half of what is kept at each end of the pause.
                for (i in f + longest / 2 until end - longest / 2) keep[i] = false
            }
            f = end
        }
        if (keep.all { it }) return samples
        val out = ShortArray(samples.size)
        val fade = sampleRate * FADE_MS / 1000
        var n = 0
        var i = 0
        while (i < frames) {
            if (keep[i]) {
                var end = i
                while (end < frames && keep[end]) end++
                val from = i * frame
                val to = if (end == frames) samples.size else end * frame
                val length = to - from
                for (k in 0 until length) {
                    // Faded in and out where something was cut, so that no click is heard.
                    val gain = when {
                        i > 0 && k < fade -> k.toFloat() / fade
                        end < frames && length - k <= fade -> (length - k).toFloat() / fade
                        else -> 1f
                    }
                    out[n++] = (samples[from + k] * gain).toInt().toShort()
                }
                i = end
            } else {
                i++
            }
        }
        return out.copyOf(n)
    }
}
