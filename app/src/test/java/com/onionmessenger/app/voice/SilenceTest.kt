package com.onionmessenger.app.voice

import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SilenceTest {
    private val rate = 16_000

    private fun tone(ms: Int) = ShortArray(rate * ms / 1000) { (8000 * sin(2 * PI * 220 * it / rate)).toInt().toShort() }
    private fun hush(ms: Int) = ShortArray(rate * ms / 1000) { ((it * 7919 % 61) - 30).toShort() }

    @Test
    fun longPausesAreShortened() {
        val message = tone(1000) + hush(3000) + tone(1000)
        val shorter = Silence.shorten(message, rate)
        val ms = shorter.size * 1000 / rate
        assertTrue("$ms ms", ms in 2600..2800)
    }

    @Test
    fun shortPausesStay() {
        val message = tone(1000) + hush(500) + tone(1000)
        assertSame(message, Silence.shorten(message, rate))
    }

    @Test
    fun speechIsKept() {
        val message = tone(1000) + hush(3000) + tone(1000)
        val shorter = Silence.shorten(message, rate)
        // The loud parts survive whole: the cut is inside the pause.
        val loud = shorter.count { kotlin.math.abs(it.toInt()) > 4000 }
        assertEquals(message.count { kotlin.math.abs(it.toInt()) > 4000 }.toDouble(), loud.toDouble(), 40.0)
    }

    @Test
    fun onlyBackgroundIsLeftAlone() {
        val message = hush(5000)
        assertSame(message, Silence.shorten(message, rate))
    }
}
