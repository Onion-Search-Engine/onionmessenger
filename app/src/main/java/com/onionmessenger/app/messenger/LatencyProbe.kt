package com.onionmessenger.app.messenger

import kotlin.math.roundToLong

/**
 * Measures, for a prototype of calls, how long a small packet takes there and back over one
 * connection, sent every 20 ms as a voice call would. Debug builds only: the peer answers ECHO frames
 * only there.
 */
internal object LatencyProbe {
    const val INTERVAL_MS = 20L
    /** About the size of 20 ms of Opus at 16 kbit/s, with room for a header. */
    const val PAYLOAD = 48
    const val MAX_ECHOES = 3_000

    class Result(val route: String, val sent: Int, val rttMs: List<Double>) {
        private val sorted = rttMs.sorted()
        private fun at(fraction: Double) = if (sorted.isEmpty()) Double.NaN else sorted[((sorted.size - 1) * fraction).toInt()]
        val median get() = at(0.5)
        val p95 get() = at(0.95)
        val worst get() = sorted.lastOrNull() ?: Double.NaN

        /** Average change between one packet and the next, as RFC 3550 counts jitter. */
        val jitter get() = if (rttMs.size < 2) Double.NaN else rttMs.zipWithNext { a, b -> kotlin.math.abs(b - a) }.average()

        override fun toString() =
            "$route: ${rttMs.size}/$sent back, round trip median ${median.roundToLong()} ms, " +
                "95% under ${p95.roundToLong()} ms, worst ${worst.roundToLong()} ms, jitter ${jitter.roundToLong()} ms"
    }
}
