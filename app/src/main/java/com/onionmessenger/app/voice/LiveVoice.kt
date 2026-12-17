package com.onionmessenger.app.voice

import java.util.Random
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * The voice changes of [VoiceDisguise], on a voice as it is spoken, for calls. The same frames are
 * used, so the voice comes out about [DELAY_SAMPLES] later: some 70 ms, little next to Tor.
 *
 * A recording can be measured whole before it is changed; a call cannot. Until a few seconds of
 * voice have been heard, the change aims from a typical voice, then from the speaker's own.
 */
class LiveVoice(preset: VoiceDisguise.Preset, private val random: Random = Random()) {
    @Volatile private var wanted = preset
    private var current: VoiceDisguise.Preset? = null
    private var changer: VoiceDisguise.FrameChanger? = null

    private val window = DoubleArray(FRAME)
    private val frame = DoubleArray(FRAME)
    private val added = DoubleArray(FRAME)
    private var filled = 0
    private val ready = ArrayDeque<Short>()

    // For finding the speaker's pitch: the first voiced seconds, kept until there are enough.
    private var heard = FloatArray(PITCH_SAMPLES)
    private var heardCount = 0
    private var measured: Double? = null

    // The level, followed slowly, so that the changed voice is as loud as the speaker.
    private var levelIn = 0.0
    private var levelOut = 0.0

    /** Takes effect at the next frame. */
    var preset: VoiceDisguise.Preset
        get() = wanted
        set(value) { wanted = value }

    init {
        // Each step gives out as many samples as it takes in; this keeps one step in hand.
        repeat(HOP) { ready.addLast(0) }
    }

    /** Mono 16-bit samples at [VoiceDisguise.SAMPLE_RATE] in; as many out, [DELAY_SAMPLES] later. */
    fun process(samples: ShortArray): ShortArray {
        for (sample in samples) {
            window[FRAME - HOP + filled] = sample / 32768.0
            if (++filled == HOP) {
                filled = 0
                step()
            }
        }
        return ShortArray(samples.size) { ready.removeFirstOrNull() ?: 0 }
    }

    private fun step() {
        listen()
        val changer = changerFor(wanted)
        System.arraycopy(window, 0, frame, 0, FRAME)
        if (changer == null) {
            // The own voice: windowed twice, as the changers do, so that switching mid-call does not jump.
            for (i in 0 until FRAME) frame[i] *= HANN[i] * HANN[i]
        } else {
            changer.change(frame)
        }
        for (i in 0 until FRAME) added[i] += frame[i] / 1.5
        // The first HOP samples have had all four frames added to them: they are done.
        var sumIn = 0.0
        var sumOut = 0.0
        for (i in 0 until HOP) {
            val input = window[i]
            sumIn += input * input
            sumOut += added[i] * added[i]
        }
        levelIn += (sqrt(sumIn / HOP) - levelIn) * LEVEL_FOLLOW
        levelOut += (sqrt(sumOut / HOP) - levelOut) * LEVEL_FOLLOW
        val gain = if (changer == null || levelOut < 1e-5) 1.0 else (levelIn / levelOut).coerceIn(0.25, 4.0)
        for (i in 0 until HOP) {
            ready.addLast((added[i] * gain * 32767).roundToInt().coerceIn(-32768, 32767).toShort())
        }
        System.arraycopy(added, HOP, added, 0, FRAME - HOP)
        added.fill(0.0, FRAME - HOP, FRAME)
        System.arraycopy(window, HOP, window, 0, FRAME - HOP)
    }

    /** Keeps voiced parts until the speaker's pitch can be measured, then aims the change from it. */
    private fun listen() {
        if (measured != null) return
        var energy = 0.0
        for (i in FRAME - HOP until FRAME) energy += window[i] * window[i]
        if (energy / HOP < 1e-4) return
        for (i in FRAME - HOP until FRAME) heard[heardCount++] = window[i].toFloat()
        if (heardCount + HOP > heard.size) {
            measured = VoiceDisguise.medianPitch(heard) ?: 150.0
            heard = FloatArray(0)
            current = null
        }
    }

    private fun changerFor(preset: VoiceDisguise.Preset): VoiceDisguise.FrameChanger? {
        if (preset == current) return changer
        current = preset
        changer = when (preset) {
            VoiceDisguise.Preset.OWN -> null
            VoiceDisguise.Preset.ROBOT -> (changer as? VoiceDisguise.Robot) ?: VoiceDisguise.Robot(random)
            else -> {
                val shift = VoiceDisguise.shiftFor(preset, measured, random)
                // Keep the phases running when only the amount changes, so that there is no click.
                (changer as? VoiceDisguise.Shifter)?.apply { pitch = shift.pitch; formants = shift.formants }
                    ?: VoiceDisguise.Shifter(shift.pitch, shift.formants)
            }
        }
        return changer
    }

    companion object {
        private const val FRAME = VoiceDisguise.FRAME
        private const val HOP = VoiceDisguise.HOP

        /** How much later the voice comes out: three steps in the frames, and the one in hand. */
        const val DELAY_SAMPLES = FRAME

        /** About three seconds of voice before the speaker's own pitch is known. */
        private const val PITCH_SAMPLES = VoiceDisguise.SAMPLE_RATE * 3

        private const val LEVEL_FOLLOW = 0.05

        private val HANN = DoubleArray(FRAME) { 0.5 - 0.5 * kotlin.math.cos(2 * Math.PI * it / FRAME) }
    }
}
