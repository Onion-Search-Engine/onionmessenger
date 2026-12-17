package com.onionmessenger.app.voice

import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Changes a recorded voice on the phone, before anything is sent. Each sound is split into short
 * overlapping frames; in each, the spectrum is divided into its envelope, which carries the vowels and
 * much of what makes a voice someone's own, and the fine structure, which carries the pitch. The pitch
 * is moved with a phase vocoder and the envelope stretched on its own, so that a lower or higher voice
 * still sounds like a person rather than a recording played too slow or fast. *Robot* keeps only the
 * envelope and puts a steady buzz under it, which removes the speaker's pitch altogether.
 *
 * Not proof against an expert: pitch and envelope shifts can partly be undone, and accent, rhythm and
 * words stay. The small random change per message makes it harder to undo by comparing messages.
 */
object VoiceDisguise {
    const val SAMPLE_RATE = 16_000
    internal const val FRAME = 1024
    internal const val HOP = FRAME / 4
    private const val LIFTER = 28

    enum class Preset { OWN, WOMAN, MAN, CHILD, DEEP, ROBOT }

    /** How a preset was applied to one recording, for tests and for telling apart what changed. */
    data class Shift(val pitch: Double, val formants: Double)

    /** Mono 16-bit samples at [SAMPLE_RATE] in, the same out. [random] gives each message its own small variation. */
    fun apply(samples: ShortArray, preset: Preset, random: Random = Random()): ShortArray {
        if (preset == Preset.OWN || samples.isEmpty()) return samples
        val input = FloatArray(samples.size) { samples[it] / 32768f }
        val output = if (preset == Preset.ROBOT) robot(input, random) else {
            val shift = shiftFor(preset, medianPitch(input), random)
            shifted(input, shift.pitch, shift.formants)
        }
        return toShorts(output, rmsOf(input))
    }

    /**
     * Aims each preset at a typical voice of that kind, from wherever the speaker's own voice is, and
     * always moves it some way, so that a woman choosing "Woman" also sounds like someone else.
     */
    fun shiftFor(preset: Preset, ownPitch: Double?, random: Random): Shift {
        val own = ownPitch ?: 150.0
        val (target, formantBias) = when (preset) {
            Preset.WOMAN -> 215.0 to 1.10
            Preset.MAN -> 112.0 to 0.90
            Preset.CHILD -> 290.0 to 1.22
            Preset.DEEP -> 78.0 to 0.82
            else -> return Shift(1.0, 1.0)
        }
        var pitch = target / own
        // At least a tenth up or down, in the preset's direction.
        val up = target >= 150.0
        if (abs(pitch - 1) < MIN_CHANGE) pitch = if (up) 1 + MIN_CHANGE else 1 - MIN_CHANGE
        pitch = pitch.coerceIn(0.5, 2.2)
        // Formants follow the pitch part of the way, as they do between real speakers.
        var formants = formantBias * Math.pow(pitch, 0.25)
        if (abs(formants - 1) < MIN_FORMANT_CHANGE) formants = if (up) 1 + MIN_FORMANT_CHANGE else 1 - MIN_FORMANT_CHANGE
        // Each message a little different.
        pitch *= 1 + (random.nextDouble() * 2 - 1) * 0.04
        formants *= 1 + (random.nextDouble() * 2 - 1) * 0.03
        return Shift(pitch, formants.coerceIn(0.7, 1.4))
    }

    private const val MIN_CHANGE = 0.12
    private const val MIN_FORMANT_CHANGE = 0.07

    /** The median pitch of the voiced parts, in Hz, by autocorrelation; null if there are hardly any. */
    fun medianPitch(input: FloatArray): Double? {
        val window = 640
        val found = ArrayList<Double>()
        var start = 0
        while (start + window <= input.size) {
            var energy = 0.0
            for (i in start until start + window) energy += input[i] * input[i]
            if (energy / window > 1e-4) {
                val minLag = SAMPLE_RATE / 400
                val maxLag = SAMPLE_RATE / 60
                var best = 0.0
                var bestLag = 0
                for (lag in minLag..maxLag) {
                    var sum = 0.0
                    for (i in start until start + window - lag) sum += input[i] * input[i + lag]
                    if (sum > best) {
                        best = sum
                        bestLag = lag
                    }
                }
                if (bestLag > 0 && best / energy > 0.5) found += SAMPLE_RATE.toDouble() / bestLag
            }
            start += window / 2
        }
        if (found.size < 3) return null
        found.sort()
        return found[found.size / 2]
    }

    private val hann = DoubleArray(FRAME) { 0.5 - 0.5 * cos(2 * PI * it / FRAME) }

    /** Pitch moved by [pitch], envelope by [formants], length unchanged. */
    private fun shifted(input: FloatArray, pitch: Double, formants: Double): FloatArray =
        overlapAdd(input, Shifter(pitch, formants))

    /** Runs [frames] over [input], one frame every [HOP] samples, and adds up what it gives back. */
    private fun overlapAdd(input: FloatArray, frames: FrameChanger): FloatArray {
        val output = FloatArray(input.size + FRAME)
        val frame = DoubleArray(FRAME)
        var position = -FRAME + HOP
        while (position < input.size) {
            for (i in 0 until FRAME) {
                val at = position + i
                frame[i] = if (at in input.indices) input[at].toDouble() else 0.0
            }
            frames.change(frame)
            for (i in 0 until FRAME) {
                val at = position + i
                if (at >= 0 && at < output.size) output[at] += frame[i].toFloat()
            }
            position += HOP
        }
        // Four overlapping Hann windows, applied twice, add up to 1.5.
        return FloatArray(input.size) { output[it] / 1.5f }
    }

    /** Changes one frame of [FRAME] samples in place, windowed on the way in and out; keeps what it needs from frame to frame. */
    internal interface FrameChanger {
        fun change(frame: DoubleArray)
    }

    /** The phase vocoder: pitch moved by [pitch], envelope by [formants]. Either can change between frames. */
    internal class Shifter(@Volatile var pitch: Double, @Volatile var formants: Double) : FrameChanger {
        private val bins = FRAME / 2 + 1
        private val lastPhase = DoubleArray(bins)
        private val sumPhase = DoubleArray(bins)
        private val expected = 2 * PI * HOP / FRAME
        private val re = DoubleArray(FRAME)
        private val im = DoubleArray(FRAME)
        private val magnitude = DoubleArray(bins)
        private val frequency = DoubleArray(bins)
        private val newMagnitude = DoubleArray(bins)
        private val newFrequency = DoubleArray(bins)

        override fun change(frame: DoubleArray) {
            val pitch = pitch
            val formants = formants
            for (i in 0 until FRAME) {
                re[i] = frame[i] * hann[i]
                im[i] = 0.0
            }
            Fft.transform(re, im, inverse = false)
            for (k in 0 until bins) {
                magnitude[k] = hypot(re[k], im[k])
                val phase = atan2(im[k], re[k])
                var delta = phase - lastPhase[k] - k * expected
                lastPhase[k] = phase
                delta -= 2 * PI * Math.round(delta / (2 * PI))
                frequency[k] = k + delta / expected
            }
            val envelope = envelopeOf(magnitude)
            newMagnitude.fill(0.0)
            newFrequency.fill(0.0)
            for (k in 0 until bins) {
                val target = (k * pitch).roundToInt()
                if (target in 0 until bins) {
                    val flat = magnitude[k] / envelope[k]
                    if (flat > newMagnitude[target]) {
                        newMagnitude[target] = flat
                        newFrequency[target] = frequency[k] * pitch
                    }
                }
            }
            for (k in 0 until bins) {
                // The envelope, stretched: what was at k / formants is now at k.
                val source = k / formants
                val low = source.toInt()
                val weight = source - low
                val env = if (low + 1 < bins) envelope[low] * (1 - weight) + envelope[low + 1] * weight else envelope[bins - 1] * 1e-3
                val amplitude = newMagnitude[k] * env
                sumPhase[k] += newFrequency[k] * expected
                re[k] = amplitude * cos(sumPhase[k])
                im[k] = amplitude * sin(sumPhase[k])
            }
            for (k in 1 until FRAME / 2) {
                re[FRAME - k] = re[k]
                im[FRAME - k] = -im[k]
            }
            Fft.transform(re, im, inverse = true)
            for (i in 0 until FRAME) frame[i] = re[i] * hann[i]
        }
    }

    /** Smooth outline of the spectrum, by keeping only the first terms of its cepstrum. */
    private fun envelopeOf(magnitude: DoubleArray): DoubleArray {
        val bins = magnitude.size
        val re = DoubleArray(FRAME)
        val im = DoubleArray(FRAME)
        for (k in 0 until bins) re[k] = ln(magnitude[k] + 1e-9)
        for (k in 1 until FRAME / 2) re[FRAME - k] = re[k]
        Fft.transform(re, im, inverse = true)
        for (n in LIFTER until FRAME - LIFTER + 1) {
            re[n] = 0.0
            im[n] = 0.0
        }
        Fft.transform(re, im, inverse = false)
        return DoubleArray(bins) { exp(re[it]) }
    }

    /** Envelope over a steady buzz, plus a little noise for hissing sounds. */
    private fun robot(input: FloatArray, random: Random): FloatArray = overlapAdd(input, Robot(random))

    /** Keeps only the envelope of each frame and puts a steady buzz under it. */
    internal class Robot(random: Random) : FrameChanger {
        private val bins = FRAME / 2 + 1
        private val buzz = 95.0 * (1 + (random.nextDouble() * 2 - 1) * 0.05)
        private val re = DoubleArray(FRAME)
        private val im = DoubleArray(FRAME)
        private val magnitude = DoubleArray(bins)
        private val noise = Random(random.nextLong())
        private var buzzPhase = 0.0

        override fun change(frame: DoubleArray) {
            for (i in 0 until FRAME) {
                re[i] = frame[i] * hann[i]
                im[i] = 0.0
            }
            Fft.transform(re, im, inverse = false)
            for (k in 0 until bins) magnitude[k] = hypot(re[k], im[k])
            val envelope = envelopeOf(magnitude)
            // The excitation: harmonics of the buzz, each at the envelope's height, and noise above 4 kHz.
            for (k in 0 until bins) {
                val hz = k.toDouble() * SAMPLE_RATE / FRAME
                val harmonic = hz / buzz
                val nearHarmonic = abs(harmonic - harmonic.roundToInt()) < 0.5 * FRAME.toDouble().let { buzz * it / SAMPLE_RATE }.let { 1 / it } * 1.5
                val amplitude = envelope[k] * (if (nearHarmonic && hz > 50) 1.0 else 0.08) * (if (hz > 4000) 0.6 + 0.4 * noise.nextDouble() else 1.0)
                val phase = if (hz > 4000) noise.nextDouble() * 2 * PI else buzzPhase * harmonic.roundToInt()
                re[k] = amplitude * cos(phase)
                im[k] = amplitude * sin(phase)
            }
            for (k in 1 until FRAME / 2) {
                re[FRAME - k] = re[k]
                im[FRAME - k] = -im[k]
            }
            Fft.transform(re, im, inverse = true)
            for (i in 0 until FRAME) frame[i] = re[i] * hann[i]
            buzzPhase += 2 * PI * buzz * HOP / SAMPLE_RATE
        }
    }

    private fun peakOf(samples: FloatArray) = samples.maxOfOrNull { abs(it) } ?: 0f

    private fun rmsOf(samples: FloatArray) = sqrt(samples.sumOf { it.toDouble() * it } / samples.size.coerceAtLeast(1)).toFloat()

    /** Back to 16 bits, as loud as the original, without clipping. */
    private fun toShorts(samples: FloatArray, originalLoudness: Float): ShortArray {
        val peak = peakOf(samples)
        val loudness = rmsOf(samples)
        val gain = if (peak > 0f && loudness > 0f) minOf(originalLoudness / loudness, 0.98f / peak) else 1f
        return ShortArray(samples.size) { (samples[it] * gain * 32767f).roundToInt().coerceIn(-32768, 32767).toShort() }
    }

    /** Root mean square, for tests. */
    fun loudness(samples: ShortArray): Double = sqrt(samples.sumOf { it.toDouble() * it } / samples.size.coerceAtLeast(1)) / 32768
}

/** A plain radix-2 FFT, in place. The inverse is scaled by 1/n. */
internal object Fft {
    fun transform(re: DoubleArray, im: DoubleArray, inverse: Boolean) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                var t = re[i]; re[i] = re[j]; re[j] = t
                t = im[i]; im[i] = im[j]; im[j] = t
            }
        }
        var length = 2
        while (length <= n) {
            val angle = 2 * PI / length * if (inverse) 1 else -1
            val stepRe = cos(angle)
            val stepIm = sin(angle)
            var start = 0
            while (start < n) {
                var wRe = 1.0
                var wIm = 0.0
                for (k in 0 until length / 2) {
                    val a = start + k
                    val b = a + length / 2
                    val tRe = re[b] * wRe - im[b] * wIm
                    val tIm = re[b] * wIm + im[b] * wRe
                    re[b] = re[a] - tRe
                    im[b] = im[a] - tIm
                    re[a] += tRe
                    im[a] += tIm
                    val next = wRe * stepRe - wIm * stepIm
                    wIm = wRe * stepIm + wIm * stepRe
                    wRe = next
                }
                start += length
            }
            length = length shl 1
        }
        if (inverse) for (i in 0 until n) {
            re[i] /= n
            im[i] /= n
        }
    }
}
