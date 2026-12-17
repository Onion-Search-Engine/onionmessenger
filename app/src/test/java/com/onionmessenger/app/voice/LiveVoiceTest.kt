package com.onionmessenger.app.voice

import java.util.Random
import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveVoiceTest {
    /** A buzzing "voice" at [hz], with harmonics, as 20 ms pieces come from the microphone. */
    private fun voice(hz: Double, seconds: Double): ShortArray {
        val rate = VoiceDisguise.SAMPLE_RATE
        return ShortArray((rate * seconds).toInt()) { i ->
            var v = 0.0
            for (h in 1..8) v += sin(2 * PI * hz * h * i / rate) / h
            (v * 6000).toInt().toShort()
        }
    }

    private fun run(live: LiveVoice, input: ShortArray): ShortArray {
        val out = ShortArray(input.size)
        var at = 0
        while (at + 320 <= input.size) {
            live.process(input.copyOfRange(at, at + 320)).copyInto(out, at)
            at += 320
        }
        return out
    }

    @Test
    fun ownVoicePassesUnchangedOnlyLater() {
        val input = voice(140.0, 2.0)
        val out = run(LiveVoice(VoiceDisguise.Preset.OWN), input)
        val delay = LiveVoice.DELAY_SAMPLES
        for (i in delay until input.size - 400 step 97) {
            assertEquals("sample $i", input[i - delay].toDouble(), out[i].toDouble(), 3.0)
        }
    }

    @Test
    fun womanRaisesThePitchAndKeepsTheLevel() {
        val input = voice(120.0, 6.0)
        val out = run(LiveVoice(VoiceDisguise.Preset.WOMAN, Random(1)), input)
        // After the pitch is measured, in the last seconds.
        val tail = out.copyOfRange(out.size - 32_000, out.size)
        val pitch = VoiceDisguise.medianPitch(FloatArray(tail.size) { tail[it] / 32768f })!!
        assertTrue("pitch $pitch", pitch > 160)
        val ratio = VoiceDisguise.loudness(tail) / VoiceDisguise.loudness(input.copyOfRange(input.size - 32_000, input.size))
        assertTrue("loudness ratio $ratio", ratio in 0.6..1.6)
    }

    @Test
    fun theVoiceCanChangeDuringTheCall() {
        val live = LiveVoice(VoiceDisguise.Preset.OWN, Random(2))
        run(live, voice(120.0, 1.0))
        live.preset = VoiceDisguise.Preset.DEEP
        val out = run(live, voice(120.0, 4.0))
        val tail = out.copyOfRange(out.size - 32_000, out.size)
        val pitch = VoiceDisguise.medianPitch(FloatArray(tail.size) { tail[it] / 32768f })!!
        assertTrue("pitch $pitch", pitch < 105)
    }
}
