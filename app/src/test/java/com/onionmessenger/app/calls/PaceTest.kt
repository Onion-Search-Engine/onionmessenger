package com.onionmessenger.app.calls

import com.onionmessenger.app.files.PictureEdit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaceTest {
    private val second = 1_000_000_000L

    @Test
    fun `pictures wait while too many are on their way, and go once confirmed`() {
        val pace = Pace(48_000, 450_000, 160_000)
        var now = 10 * second
        // About a second of pictures at 160 kbit/s with no answer: more than the window allows.
        var seq = 0
        while (pace.room(now)) {
            pace.sent(seq++, 2_000, now)
            now += second / 12
        }
        assertTrue(seq in 3..20)
        pace.acknowledged(seq - 1, now)
        assertTrue(pace.room(now))
    }

    @Test
    fun `the bit rate falls while round trips grow and rises when calm`() {
        val pace = Pace(48_000, 450_000, 160_000)
        var now = 10 * second
        var seq = 0
        fun trip(millis: Long) {
            pace.sent(seq, 1_000, now)
            pace.acknowledged(seq++, now + millis * 1_000_000)
            now += second
        }
        trip(200)
        pace.adjust(now)
        trip(2_000)
        assertEquals(120_000, pace.adjust(now))
        repeat(3) { trip(200); pace.adjust(now) }
        assertTrue(pace.bitRate > 120_000)
        // Never below the floor.
        repeat(5) { trip(3_000); pace.adjust(now) }
        assertEquals(48_000, pace.bitRate)
    }

    @Test
    fun `a face missed for a moment stays covered`() {
        val hold = FaceHold(holdNanos = second)
        val face = PictureEdit.Area(0.1f, 0.1f, 0.4f, 0.4f)
        hold.add(listOf(face), 0)
        hold.add(emptyList(), second / 2)
        assertEquals(listOf(face), hold.at(second / 2))
        hold.add(emptyList(), 2 * second)
        assertFalse(hold.at(2 * second).contains(face))
    }
}
