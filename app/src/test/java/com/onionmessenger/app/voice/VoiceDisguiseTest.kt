package com.onionmessenger.app.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class VoiceDisguiseTest {
    /** A buzzing vowel-like sound at [hz], with a little vibrato, as a stand-in for a voice. */
    private fun voice(hz: Double, seconds: Double = 1.5): ShortArray {
        val n = (seconds * VoiceDisguise.SAMPLE_RATE).toInt()
        var phase = 0.0
        return ShortArray(n) { i ->
            val f = hz * (1 + 0.01 * sin(2 * PI * 5 * i / VoiceDisguise.SAMPLE_RATE))
            phase += 2 * PI * f / VoiceDisguise.SAMPLE_RATE
            var v = 0.0
            for (h in 1..12) v += sin(h * phase) / h * (if (h in 3..5) 1.5 else 1.0)
            (v * 5000).toInt().toShort()
        }
    }

    private fun pitchOf(samples: ShortArray) = VoiceDisguise.medianPitch(FloatArray(samples.size) { samples[it] / 32768f })

    @Test
    fun `the pitch of a voice is found`() {
        assertEquals(120.0, pitchOf(voice(120.0))!!, 6.0)
        assertEquals(220.0, pitchOf(voice(220.0))!!, 10.0)
    }

    @Test
    fun `presets move the pitch towards their kind of voice`() {
        val random = Random(1)
        val man = voice(115.0)
        val woman = VoiceDisguise.apply(man, VoiceDisguise.Preset.WOMAN, random)
        assertEquals(man.size, woman.size)
        assertEquals(215.0, pitchOf(woman)!!, 25.0)
        val deep = VoiceDisguise.apply(voice(210.0), VoiceDisguise.Preset.DEEP, random)
        // No more than an octave down, which would sound broken.
        assertEquals(105.0, pitchOf(deep)!!, 12.0)
        assertTrue(VoiceDisguise.loudness(woman) > 0.02)
    }

    @Test
    fun `a preset always changes the voice, also when it is already of that kind`() {
        repeat(20) {
            val shift = VoiceDisguise.shiftFor(VoiceDisguise.Preset.WOMAN, 215.0, Random(it.toLong()))
            assertTrue(abs(shift.pitch - 1) > 0.07)
            assertTrue(abs(shift.formants - 1) > 0.03)
        }
        // And each message a little differently.
        val a = VoiceDisguise.shiftFor(VoiceDisguise.Preset.MAN, 200.0, Random(1))
        val b = VoiceDisguise.shiftFor(VoiceDisguise.Preset.MAN, 200.0, Random(2))
        assertTrue(a != b)
    }

    @Test
    fun `the robot voice has no trace of the speaker's pitch`() {
        val robot = VoiceDisguise.apply(voice(180.0), VoiceDisguise.Preset.ROBOT, Random(3))
        val found = pitchOf(robot)
        assertNotNull(found)
        assertEquals(95.0, found!!, 12.0)
        assertEquals(robot.size, voice(180.0).size)
    }

    @Test
    fun `own voice is left as it is`() {
        val own = voice(150.0)
        assertTrue(own.contentEquals(VoiceDisguise.apply(own, VoiceDisguise.Preset.OWN)))
    }

    /**
     * Not a test: with VOICE_SAMPLES set to a directory holding WAV files (16 kHz, mono, 16-bit), writes
     * each one in every preset next to it, to listen to.
     */
    @Test
    fun `write samples to listen to`() {
        val directory = System.getenv("VOICE_SAMPLES")?.let(::File) ?: return
        for (file in directory.listFiles { f -> f.name.endsWith(".wav") && !f.name.contains("-") }.orEmpty()) {
            val samples = readWav(file)
            for (preset in VoiceDisguise.Preset.entries.drop(1)) {
                val out = VoiceDisguise.apply(samples, preset, Random())
                println("${file.name} ${preset.name}: ${pitchOf(samples)?.toInt()} Hz -> ${pitchOf(out)?.toInt()} Hz, loudness ${"%.3f".format(VoiceDisguise.loudness(samples))} -> ${"%.3f".format(VoiceDisguise.loudness(out))}")
                writeWav(File(directory, "${file.nameWithoutExtension}-${preset.name.lowercase()}.wav"), out)
            }
        }
    }

    private fun readWav(file: File): ShortArray {
        val bytes = ByteBuffer.wrap(file.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        bytes.position(12)
        while (bytes.remaining() >= 8) {
            val id = ByteArray(4).also { bytes.get(it) }.decodeToString()
            val size = bytes.int
            if (id == "data") return ShortArray(size / 2) { bytes.short }
            bytes.position(bytes.position() + size + (size and 1))
        }
        error("No data in ${file.name}")
    }

    private fun writeWav(file: File, samples: ShortArray) {
        val data = samples.size * 2
        val out = ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN)
        out.put("RIFF".toByteArray()).putInt(36 + data).put("WAVE".toByteArray())
        out.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
            .putInt(VoiceDisguise.SAMPLE_RATE).putInt(VoiceDisguise.SAMPLE_RATE * 2).putShort(2).putShort(16)
        out.put("data".toByteArray()).putInt(data)
        samples.forEach { out.putShort(it) }
        file.writeBytes(out.array())
    }
}
