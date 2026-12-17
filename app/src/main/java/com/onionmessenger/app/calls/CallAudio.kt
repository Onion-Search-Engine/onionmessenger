package com.onionmessenger.app.calls

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import com.onionmessenger.app.messenger.CallMedia
import com.onionmessenger.app.voice.LiveVoice
import com.onionmessenger.app.voice.VoiceDisguise
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.ArrayDeque
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * The sound of a call, with the phone's own codecs: Opus where the phone can encode it (Android 10
 * and later), AAC before. Every phone decodes both. The microphone is opened for calls, so that the
 * phone cancels the echo of the loudspeaker and evens out the level.
 *
 * Packets are `codec (1) | encoded frame`. Received ones wait in a short buffer before they are
 * played, so that packets arriving unevenly over Tor still give smooth sound; when the buffer grows
 * too long, the oldest sound is dropped to keep the delay down.
 */
class CallAudio(private val context: Context) : CallMedia {
    override fun start(compact: Boolean, voice: VoiceDisguise.Preset, onPacket: (ByteArray) -> Unit): CallMedia.Session =
        Running(compact, voice, onPacket)

    private inner class Running(
        compact: Boolean,
        voice: VoiceDisguise.Preset,
        private val onPacket: (ByteArray) -> Unit,
    ) : CallMedia.Session {
        private val changer = LiveVoice(voice)
        override var voice: VoiceDisguise.Preset
            get() = changer.preset
            set(value) { changer.preset = value }
        private val audio = context.getSystemService(AudioManager::class.java)
        private val previousMode = audio.mode
        @Volatile private var running = true
        @Volatile override var muted = false
        override var speaker = false
            set(value) {
                field = value
                route(value)
            }
        private val incoming = LinkedBlockingQueue<ByteArray>(MAX_QUEUED_PACKETS)
        private val sound = ArrayDeque<ShortArray>()
        private var buffered = 0
        private val capture: Thread
        private val decoding: Thread
        private val playing: Thread
        private val debuggable = context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0
        @Volatile private var sent = 0
        @Volatile private var received = 0
        @Volatile private var dry = 0

        init {
            audio.mode = AudioManager.MODE_IN_COMMUNICATION
            route(false)
            val bitRate = if (compact) COMPACT_BIT_RATE else BIT_RATE
            capture = thread(name = "call-capture") { record(bitRate) }
            decoding = thread(name = "call-decode") { decode() }
            playing = thread(name = "call-play") { play() }
        }

        override fun play(packet: ByteArray) {
            received++
            // A full queue means the sound is far behind: the oldest goes.
            if (!incoming.offer(packet)) {
                incoming.poll()
                incoming.offer(packet)
            }
        }

        override fun stop() {
            if (!running) return
            running = false
            capture.interrupt()
            decoding.interrupt()
            playing.interrupt()
            runCatching {
                if (Build.VERSION.SDK_INT >= 31) audio.clearCommunicationDevice() else @Suppress("DEPRECATION") { audio.isSpeakerphoneOn = false }
                audio.mode = previousMode
            }
        }

        private fun route(loud: Boolean) {
            if (Build.VERSION.SDK_INT >= 31) {
                if (loud) {
                    audio.availableCommunicationDevices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                        ?.let { audio.setCommunicationDevice(it) }
                } else {
                    audio.clearCommunicationDevice()
                }
            } else {
                @Suppress("DEPRECATION")
                audio.isSpeakerphoneOn = loud
            }
        }

        @SuppressLint("MissingPermission") // Asked for before calling or answering.
        private fun record(bitRate: Int) {
            val minimum = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION, SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, maxOf(minimum, FRAME_SAMPLES * 2 * 4),
            )
            val effects = listOfNotNull(
                if (AcousticEchoCanceler.isAvailable()) AcousticEchoCanceler.create(recorder.audioSessionId) else null,
                if (NoiseSuppressor.isAvailable()) NoiseSuppressor.create(recorder.audioSessionId) else null,
                if (AutomaticGainControl.isAvailable()) AutomaticGainControl.create(recorder.audioSessionId) else null,
            ).onEach { runCatching { it.enabled = true } }
            val opus = Build.VERSION.SDK_INT >= 29 && hasEncoder(MediaFormat.MIMETYPE_AUDIO_OPUS)
            val mime = if (opus) MediaFormat.MIMETYPE_AUDIO_OPUS else MediaFormat.MIMETYPE_AUDIO_AAC
            val format = MediaFormat.createAudioFormat(mime, SAMPLE_RATE, 1).apply {
                setInteger(MediaFormat.KEY_BIT_RATE, if (opus) bitRate else AAC_BIT_RATE)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, FRAME_SAMPLES * 2 * 4)
                if (!opus) setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            }
            val encoder = MediaCodec.createEncoderByType(mime)
            val codec = if (opus) OPUS else AAC
            try {
                encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                encoder.start()
                recorder.startRecording()
                val frame = ShortArray(FRAME_SAMPLES)
                val info = MediaCodec.BufferInfo()
                var samples = 0L
                while (running) {
                    var read = 0
                    while (read < frame.size && running) {
                        val n = recorder.read(frame, read, frame.size - read)
                        if (n <= 0) break
                        read += n
                    }
                    if (read < frame.size) break
                    // Always through the changer, so that choosing a voice mid-call keeps the timing.
                    val changed = changer.process(frame)
                    val index = encoder.dequeueInputBuffer(CODEC_WAIT_US)
                    if (index >= 0) {
                        val input = checkNotNull(encoder.getInputBuffer(index))
                        input.clear()
                        input.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(changed)
                        encoder.queueInputBuffer(index, 0, frame.size * 2, samples * 1_000_000 / SAMPLE_RATE, 0)
                        samples += frame.size
                    }
                    while (true) {
                        val out = encoder.dequeueOutputBuffer(info, 0)
                        if (out < 0) break
                        if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0 && info.size > 0 && !muted) {
                            val data = ByteArray(info.size + 1)
                            data[0] = codec.toByte()
                            checkNotNull(encoder.getOutputBuffer(out)).apply { position(info.offset); get(data, 1, info.size) }
                            onPacket(data)
                            sent++
                        }
                        encoder.releaseOutputBuffer(out, false)
                    }
                }
            } catch (_: RuntimeException) {
                // The microphone or the encoder failed; the other side then hears nothing.
            } finally {
                runCatching { recorder.stop() }
                recorder.release()
                effects.forEach { runCatching { it.release() } }
                runCatching { encoder.stop() }
                encoder.release()
            }
        }

        private fun decode() {
            var decoder: MediaCodec? = null
            var codec = 0
            val info = MediaCodec.BufferInfo()
            var count = 0L
            try {
                while (running) {
                    val packet = try {
                        incoming.poll(100, TimeUnit.MILLISECONDS)
                    } catch (_: InterruptedException) {
                        break
                    } ?: continue
                    if (packet.size < 2) continue
                    val kind = packet[0].toInt()
                    if (kind != codec) {
                        decoder?.release()
                        decoder = newDecoder(kind) ?: continue
                        codec = kind
                    }
                    val current = checkNotNull(decoder)
                    val index = current.dequeueInputBuffer(CODEC_WAIT_US)
                    if (index >= 0) {
                        val input = checkNotNull(current.getInputBuffer(index))
                        input.clear()
                        input.put(packet, 1, packet.size - 1)
                        current.queueInputBuffer(index, 0, packet.size - 1, count++ * FRAME_US, 0)
                    }
                    while (true) {
                        val out = current.dequeueOutputBuffer(info, 0)
                        if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                            outputFormat(current.outputFormat)
                            continue
                        }
                        if (out < 0) break
                        if (info.size > 0) {
                            val pcm = ShortArray(info.size / 2)
                            checkNotNull(current.getOutputBuffer(out)).apply {
                                position(info.offset)
                                order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(pcm)
                            }
                            queueSound(pcm)
                        }
                        current.releaseOutputBuffer(out, false)
                    }
                }
            } catch (_: RuntimeException) {
                // A decoder that fails leaves silence.
            } finally {
                runCatching { decoder?.stop() }
                decoder?.release()
            }
        }

        private fun newDecoder(kind: Int): MediaCodec? {
            val format = when (kind) {
                OPUS -> MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_OPUS, SAMPLE_RATE, 1).apply {
                    setByteBuffer("csd-0", ByteBuffer.wrap(opusHead()))
                    setByteBuffer("csd-1", ByteBuffer.allocate(8).order(ByteOrder.nativeOrder()).putLong(0).flip() as ByteBuffer)
                    setByteBuffer("csd-2", ByteBuffer.allocate(8).order(ByteOrder.nativeOrder()).putLong(80_000_000).flip() as ByteBuffer)
                }
                // AAC-LC, 16 kHz, mono.
                AAC -> MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, SAMPLE_RATE, 1).apply {
                    setByteBuffer("csd-0", ByteBuffer.wrap(byteArrayOf(0x14, 0x08)))
                }
                else -> return null
            }
            return try {
                MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!).apply {
                    configure(format, null, null, 0)
                    start()
                    outputFormat(outputFormat)
                }
            } catch (_: Exception) {
                null
            }
        }

        // --- Playing ---------------------------------------------------------------------------

        @Volatile private var rate = SAMPLE_RATE
        @Volatile private var channels = 1

        private fun outputFormat(format: MediaFormat) {
            if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        }

        private fun queueSound(pcm: ShortArray) {
            // Always mono at the rate the track plays: decoders may give 48 kHz or two channels.
            val mono = if (channels == 2) ShortArray(pcm.size / 2) { ((pcm[2 * it] + pcm[2 * it + 1]) / 2).toShort() } else pcm
            val converted = if (rate == SAMPLE_RATE) mono else resample(mono, rate, SAMPLE_RATE)
            synchronized(sound) {
                sound.addLast(converted)
                buffered += converted.size
                while (buffered > MAX_BUFFER_SAMPLES) buffered -= sound.removeFirst().size
            }
        }

        private fun play() {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder().setSampleRate(SAMPLE_RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build(),
                )
                .setBufferSizeInBytes(
                    maxOf(AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT), FRAME_SAMPLES * 2 * 2),
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            val silence = ShortArray(FRAME_SAMPLES)
            var filling = true
            try {
                track.play()
                var loops = 0
                while (running) {
                    // Debug builds only: how the sound is getting through, for trying calls.
                    if (debuggable && ++loops % 250 == 0) {
                        android.util.Log.d("CallAudio", "sent $sent, received $received, ran dry $dry, buffered ${buffered * 1000 / SAMPLE_RATE} ms")
                    }
                    val next = synchronized(sound) {
                        if (filling && buffered < TARGET_BUFFER_SAMPLES) {
                            null
                        } else {
                            filling = false
                            sound.pollFirst()?.also { buffered -= it.size }
                        }
                    }
                    if (next == null) {
                        // Nothing yet, or it ran dry: wait until there is a little in hand again.
                        if (!filling) dry++
                        filling = true
                        if (track.write(silence, 0, silence.size) < 0) break
                    } else if (track.write(next, 0, next.size) < 0) {
                        break
                    }
                }
            } catch (_: RuntimeException) {
                // Nothing more can be played.
            } finally {
                runCatching { track.stop() }
                track.release()
            }
        }
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        private const val FRAME_SAMPLES = SAMPLE_RATE / 50
        private const val FRAME_US = 20_000L
        const val BIT_RATE = 16_000
        const val COMPACT_BIT_RATE = 8_000
        private const val AAC_BIT_RATE = 24_000
        private const val OPUS = 1
        private const val AAC = 2
        private const val CODEC_WAIT_US = 10_000L
        private const val MAX_QUEUED_PACKETS = 50

        /** Sound kept in hand before playing starts again: absorbs most of Tor's unevenness. */
        const val TARGET_BUFFER_SAMPLES = SAMPLE_RATE * 160 / 1000

        /** Beyond this, the oldest sound is dropped, so that the delay does not keep growing. */
        const val MAX_BUFFER_SAMPLES = SAMPLE_RATE * 400 / 1000

        private fun hasEncoder(mime: String) = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.any { info ->
            info.isEncoder && info.supportedTypes.any { it.equals(mime, ignoreCase = true) }
        }

        /** What the decoder needs to know of the stream: mono, 16 kHz, no gain. */
        internal fun opusHead(): ByteArray = ByteBuffer.allocate(19).order(ByteOrder.LITTLE_ENDIAN)
            .put("OpusHead".toByteArray()).put(1).put(1).putShort(0).putInt(SAMPLE_RATE).putShort(0).put(0).array()

        /** Linear, which is enough for speech from a decoder at 48 kHz. */
        internal fun resample(input: ShortArray, from: Int, to: Int): ShortArray {
            val size = (input.size.toLong() * to / from).toInt()
            return ShortArray(size) { i ->
                val position = i.toDouble() * from / to
                val left = position.toInt().coerceAtMost(input.size - 1)
                val right = (left + 1).coerceAtMost(input.size - 1)
                val fraction = position - left
                (input[left] * (1 - fraction) + input[right] * fraction).toInt().toShort()
            }
        }
    }
}
