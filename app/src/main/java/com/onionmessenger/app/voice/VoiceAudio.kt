package com.onionmessenger.app.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaDataSource
import android.media.MediaFormat
import android.media.MediaPlayer
import android.media.MediaRecorder
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteOrder
import kotlin.concurrent.thread

/**
 * Voice messages: recorded into memory, changed by [VoiceDisguise], and written as AAC in ADTS frames,
 * which need no container and so no file on disk. Nothing is stored unencrypted at any point.
 */
object VoiceAudio {
    const val FILE_NAME = "voice.aac"
    const val MAX_SECONDS = 300
    private const val BIT_RATE = 24_000

    /** Records from the microphone until [stop] is called or [MAX_SECONDS] have passed. */
    class Recorder {
        @Volatile private var running = false
        private val samples = ShortArrayBuilder()
        private var worker: Thread? = null

        val seconds: Int get() = samples.size / VoiceDisguise.SAMPLE_RATE

        /** The caller has the microphone permission. */
        @SuppressLint("MissingPermission")
        fun start() {
            val minimum = AudioRecord.getMinBufferSize(VoiceDisguise.SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val record = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION, VoiceDisguise.SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minimum, 8192),
            )
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                throw IOException("Microphone not available")
            }
            running = true
            record.startRecording()
            worker = thread(name = "voice-recorder") {
                val buffer = ShortArray(1600)
                try {
                    while (running && samples.size < MAX_SECONDS * VoiceDisguise.SAMPLE_RATE) {
                        val read = record.read(buffer, 0, buffer.size)
                        if (read > 0) samples.add(buffer, read)
                    }
                } finally {
                    record.stop()
                    record.release()
                    running = false
                }
            }
        }

        val isRunning get() = running

        fun stop(): ShortArray {
            running = false
            worker?.join()
            return samples.toArray()
        }
    }

    /** AAC-LC at 24 kbit/s, mono, 16 kHz, in ADTS frames. Blocking. */
    fun encode(samples: ShortArray): ByteArray {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, VoiceDisguise.SAMPLE_RATE, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        val out = ByteArrayOutputStream()
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            val info = MediaCodec.BufferInfo()
            var position = 0
            var inputDone = false
            var outputDone = false
            while (!outputDone) {
                if (!inputDone) {
                    val index = codec.dequeueInputBuffer(10_000)
                    if (index >= 0) {
                        val buffer = codec.getInputBuffer(index)!!.order(ByteOrder.nativeOrder())
                        buffer.clear()
                        val count = minOf(buffer.remaining() / 2, samples.size - position)
                        for (i in 0 until count) buffer.putShort(samples[position + i])
                        val time = position * 1_000_000L / VoiceDisguise.SAMPLE_RATE
                        position += count
                        if (position >= samples.size) {
                            codec.queueInputBuffer(index, 0, count * 2, time, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(index, 0, count * 2, time, 0)
                        }
                    }
                }
                val index = codec.dequeueOutputBuffer(info, 10_000)
                if (index >= 0) {
                    if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0 && info.size > 0) {
                        val buffer = codec.getOutputBuffer(index)!!
                        val frame = ByteArray(info.size)
                        buffer.position(info.offset)
                        buffer.get(frame)
                        out.write(adtsHeader(frame.size))
                        out.write(frame)
                    }
                    codec.releaseOutputBuffer(index, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                }
            }
        } catch (e: IllegalStateException) {
            throw IOException("Cannot encode", e)
        } finally {
            runCatching { codec.stop() }
            codec.release()
        }
        return out.toByteArray()
    }

    /** AAC-LC, 16 kHz (index 8), one channel. */
    internal fun adtsHeader(frameLength: Int): ByteArray {
        val length = frameLength + 7
        val profile = 2
        val rate = 8
        val channels = 1
        return byteArrayOf(
            0xFF.toByte(), 0xF1.toByte(),
            (((profile - 1) shl 6) or (rate shl 2) or (channels shr 2)).toByte(),
            (((channels and 3) shl 6) or (length shr 11)).toByte(),
            ((length shr 3) and 0xFF).toByte(),
            (((length and 7) shl 5) or 0x1F).toByte(),
            0xFC.toByte(),
        )
    }

    /** Whether [header] starts like what [encode] writes. */
    fun looksLikeVoice(header: ByteArray) = header.size >= 2 && header[0] == 0xFF.toByte() && (header[1].toInt() and 0xF6) == 0xF0

    /** Plays from [source], which reads from memory or decrypts on the fly. Call [release] when done. */
    class Player(source: MediaDataSource, onEnd: () -> Unit) {
        private val player = MediaPlayer().apply {
            setDataSource(source)
            setOnCompletionListener { onEnd() }
            prepare()
        }

        val durationMs get() = player.duration
        val positionMs get() = runCatching { player.currentPosition }.getOrDefault(0)

        fun play() = player.start()
        fun pause() = player.pause()
        fun release() = player.release()
    }

    /** A sent or received voice message, decrypted piece by piece as it plays. */
    class Stored(private val read: (Long, ByteArray, Int) -> Int, private val size: Long) : MediaDataSource() {
        override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
            if (position >= this.size) return -1
            val part = ByteArray(minOf(size.toLong(), this.size - position).toInt())
            val count = read(position, part, part.size)
            if (count <= 0) return -1
            System.arraycopy(part, 0, buffer, offset, count)
            return count
        }

        override fun getSize() = size
        override fun close() = Unit
    }

    class Bytes(private val bytes: ByteArray) : MediaDataSource() {
        override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
            if (position >= bytes.size) return -1
            val count = minOf(size.toLong(), bytes.size - position).toInt()
            System.arraycopy(bytes, position.toInt(), buffer, offset, count)
            return count
        }

        override fun getSize() = bytes.size.toLong()
        override fun close() = Unit
    }
}

private class ShortArrayBuilder {
    private var data = ShortArray(VoiceDisguise.SAMPLE_RATE * 10)
    @Volatile var size = 0
        private set

    @Synchronized
    fun add(from: ShortArray, count: Int) {
        if (size + count > data.size) data = data.copyOf(maxOf(data.size * 2, size + count))
        System.arraycopy(from, 0, data, size, count)
        size += count
    }

    @Synchronized
    fun toArray() = data.copyOf(size)
}
