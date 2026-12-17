package com.onionmessenger.app.calls

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Surface
import com.onionmessenger.app.messenger.CallVideoMedia
import com.onionmessenger.app.messenger.VideoSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

/**
 * The pictures of a call, with the phone's own H.264 encoder and decoder: small, and few a second,
 * so that they get through Tor next to the sound.
 *
 * The connection is reliable and in order, so nothing is lost on the way; what can happen is that
 * pictures go out faster than the connection carries them, and the delay grows. The other phone
 * confirms each picture as it arrives, and pictures are skipped, and the quality lowered, while too
 * many are still on their way. Where the connection allows, the quality goes back up.
 *
 * Packets (VIDEO frames): `flags (1) | sequence (2) | [width (2) | height (2), with CONFIG] | data`.
 * A CONFIG packet carries the encoder's setup and comes before every full picture, so that the
 * other phone can start showing at any full picture.
 */
class CallVideo : CallVideoMedia {
    override fun start(compact: Boolean, send: (ByteArray) -> Unit, acknowledge: (ByteArray) -> Unit): Running =
        Running(compact, send, acknowledge)

    class Running internal constructor(
        private val compact: Boolean,
        private val send: (ByteArray) -> Unit,
        private val acknowledge: (ByteArray) -> Unit,
    ) : VideoSession {
        @Volatile private var running = true
        private val width = if (compact) COMPACT_WIDTH else WIDTH
        private val height = if (compact) COMPACT_HEIGHT else HEIGHT
        private val frameNanos = 1_000_000_000L / if (compact) COMPACT_FPS else FPS
        private val minBitRate = if (compact) COMPACT_MIN_BIT_RATE else MIN_BIT_RATE
        private val maxBitRate = if (compact) COMPACT_MAX_BIT_RATE else MAX_BIT_RATE

        private val local = MutableStateFlow<Bitmap?>(null)

        /** What the other phone is shown, faces covered: null while the camera is off. */
        val localPicture: StateFlow<Bitmap?> = local.asStateFlow()

        private val remote = MutableStateFlow(false)

        /** Whether the other phone's camera is on and pictures arrive. */
        val remoteOn: StateFlow<Boolean> = remote.asStateFlow()

        // --- Sending ------------------------------------------------------------------------------

        private val outgoing = LinkedBlockingQueue<ByteArray>()
        private val latest = AtomicReference<Bitmap?>(null)
        private val drawing: Thread
        private val sending: Thread
        private val pace = Pace(minBitRate, maxBitRate, if (compact) COMPACT_BIT_RATE else BIT_RATE)
        private var encoder: MediaCodec? = null
        private var input: Surface? = null
        private var draining: Thread? = null
        @Volatile private var config: ByteArray? = null
        private var sequence = 0
        @Volatile private var keyWanted = false

        /** A new upright picture from the camera, faces already covered. Returns at once; only the newest waits. */
        fun offer(frame: Bitmap) {
            if (running) latest.set(frame)
        }

        // --- Receiving ----------------------------------------------------------------------------

        private val incoming = LinkedBlockingQueue<ByteArray>(MAX_QUEUED)
        private val decoding: Thread
        private val screen = AtomicReference<Surface?>(null)
        @Volatile private var screenChanged = false
        @Volatile private var dropped = false
        @Volatile private var lastKeyAsked = 0L

        /** Where the other phone's pictures are shown, or null while there is nowhere. */
        var display: Surface?
            get() = screen.get()
            set(value) {
                screen.set(value)
                screenChanged = true
            }

        init {
            drawing = thread(name = "call-video-draw") { draw() }
            sending = thread(name = "call-video-send") { sendAll() }
            decoding = thread(name = "call-video-decode") { decode() }
        }

        override fun receive(packet: ByteArray) {
            if (packet.size < 3) return
            val flags = packet[0].toInt()
            val seq = ((packet[1].toInt() and 0xFF) shl 8) or (packet[2].toInt() and 0xFF)
            if (flags and OFF != 0) {
                remote.value = false
            } else if (!incoming.offer(packet)) {
                // Far behind: start again from the next full picture.
                incoming.clear()
                dropped = true
                askKey(force = true, seq = seq)
                return
            }
            ack(seq, wantsKey = false)
        }

        override fun acknowledged(ack: ByteArray) {
            if (ack.size < 3) return
            val seq = ((ack[0].toInt() and 0xFF) shl 8) or (ack[1].toInt() and 0xFF)
            pace.acknowledged(seq, System.nanoTime())
            if (ack[2].toInt() != 0) keyWanted = true
        }

        override fun stop() {
            if (!running) return
            running = false
            drawing.interrupt()
            sending.interrupt()
            decoding.interrupt()
        }

        private fun ack(seq: Int, wantsKey: Boolean) {
            outgoing.offer(byteArrayOf(ACK_MARK, (seq shr 8).toByte(), seq.toByte(), if (wantsKey) 1 else 0))
        }

        private fun askKey(force: Boolean, seq: Int) {
            val now = System.nanoTime()
            if (!force && now - lastKeyAsked < KEY_ASK_NANOS) return
            lastKeyAsked = now
            ack(seq, wantsKey = true)
        }

        /** Sends packets and confirmations in order, off the threads that make them. */
        private fun sendAll() {
            try {
                while (running) {
                    val item = outgoing.poll(200, TimeUnit.MILLISECONDS) ?: continue
                    if (item.isNotEmpty() && item[0] == ACK_MARK) acknowledge(item.copyOfRange(1, item.size)) else send(item)
                }
            } catch (_: InterruptedException) {
                // Stopped.
            }
        }

        private fun draw() {
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            var lastFrame = 0L
            var lastOffer = System.nanoTime()
            try {
                while (running) {
                    Thread.sleep(maxOf(1L, (lastFrame + frameNanos - System.nanoTime()) / 1_000_000))
                    val now = System.nanoTime()
                    val frame = latest.getAndSet(null)
                    if (frame == null) {
                        // No pictures any more: the camera was turned off, or the app left the screen.
                        if (encoder != null && now - lastOffer > CAMERA_GONE_NANOS) cameraOff()
                        continue
                    }
                    lastOffer = now
                    lastFrame = now
                    local.value = frame
                    if (encoder == null) startEncoder()
                    val surface = input ?: continue
                    pace.adjust(now)?.let { rate -> setParameter(MediaCodec.PARAMETER_KEY_VIDEO_BITRATE, rate) }
                    if (keyWanted) {
                        keyWanted = false
                        setParameter(MediaCodec.PARAMETER_KEY_REQUEST_SYNC_FRAME, 0)
                    }
                    if (!pace.room(now)) continue
                    val canvas = try {
                        surface.lockHardwareCanvas()
                    } catch (e: RuntimeException) {
                        Log.w("CallVideo", "Cannot draw: $e")
                        continue
                    }
                    try {
                        canvas.drawBitmap(frame, null, Rect(0, 0, width, height), paint)
                    } finally {
                        surface.unlockCanvasAndPost(canvas)
                    }
                }
            } catch (_: InterruptedException) {
                // Stopped.
            } finally {
                stopEncoder()
                local.value = null
            }
        }

        private fun setParameter(key: String, value: Int) {
            runCatching { encoder?.setParameters(Bundle().apply { putInt(key, value) }) }
        }

        private fun cameraOff() {
            stopEncoder()
            local.value = null
            outgoing.offer(packet(OFF, ByteArray(0)))
        }

        private fun startEncoder() {
            fun format(baseline: Boolean, cbr: Boolean) = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, pace.bitRate)
                setInteger(MediaFormat.KEY_FRAME_RATE, (1_000_000_000L / frameNanos).toInt())
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, KEY_SECONDS)
                setInteger(MediaFormat.KEY_PRIORITY, 0)
                if (baseline) {
                    setInteger(MediaFormat.KEY_PROFILE, MediaCodecInfo.CodecProfileLevel.AVCProfileBaseline)
                    setInteger(MediaFormat.KEY_LEVEL, MediaCodecInfo.CodecProfileLevel.AVCLevel3)
                }
                if (Build.VERSION.SDK_INT >= 29) setInteger(MediaFormat.KEY_MAX_B_FRAMES, 0)
                if (cbr) setInteger(MediaFormat.KEY_BITRATE_MODE, MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR)
            }
            val codec = try {
                MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            } catch (e: IOException) {
                Log.w("CallVideo", "No encoder: $e")
                return
            }
            val cbr = runCatching {
                codec.codecInfo.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC).encoderCapabilities
                    ?.isBitrateModeSupported(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR) == true
            }.getOrDefault(false)
            try {
                try {
                    codec.configure(format(baseline = true, cbr), null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                } catch (_: RuntimeException) {
                    // Some encoders refuse the profile asked for: their own then.
                    codec.reset()
                    codec.configure(format(baseline = false, cbr), null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                }
                input = codec.createInputSurface()
                codec.start()
            } catch (e: RuntimeException) {
                Log.w("CallVideo", "Cannot start the encoder: $e")
                runCatching { codec.release() }
                input?.release()
                input = null
                return
            }
            encoder = codec
            config = null
            draining = thread(name = "call-video-encode") { drain(codec) }
        }

        private fun stopEncoder() {
            val codec = encoder ?: return
            encoder = null
            draining?.interrupt()
            runCatching { draining?.join(500) }
            draining = null
            runCatching { codec.stop() }
            runCatching { codec.release() }
            input?.release()
            input = null
        }

        private fun drain(codec: MediaCodec) {
            val info = MediaCodec.BufferInfo()
            try {
                while (running && !Thread.currentThread().isInterrupted) {
                    val index = codec.dequeueOutputBuffer(info, 100_000)
                    if (index < 0) continue
                    val buffer = codec.getOutputBuffer(index)
                    val data = ByteArray(info.size)
                    buffer?.position(info.offset)
                    buffer?.get(data)
                    codec.releaseOutputBuffer(index, false)
                    when {
                        info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0 -> config = data
                        data.isEmpty() -> Unit
                        else -> {
                            val key = info.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME != 0
                            if (key) {
                                val setup = config ?: continue
                                val sizes = ByteBuffer.allocate(4).putShort(width.toShort()).putShort(height.toShort()).array()
                                outgoing.offer(packet(CONFIG, sizes + setup))
                            }
                            outgoing.offer(packet(if (key) KEY else 0, data))
                        }
                    }
                }
            } catch (_: IllegalStateException) {
                // The encoder was stopped.
            }
        }

        @Synchronized
        private fun packet(flags: Int, data: ByteArray): ByteArray {
            val seq = sequence++ and 0xFFFF
            if (flags and OFF == 0) pace.sent(seq, data.size, System.nanoTime())
            return byteArrayOf(flags.toByte(), (seq shr 8).toByte(), seq.toByte()) + data
        }

        // --- Showing ------------------------------------------------------------------------------

        private fun decode() {
            var decoder: MediaCodec? = null
            var setup: ByteArray? = null
            var waitingForKey = true
            val info = MediaCodec.BufferInfo()
            fun release() {
                decoder?.let { runCatching { it.stop() }; runCatching { it.release() } }
                decoder = null
                setup = null
                waitingForKey = true
            }
            try {
                while (running) {
                    val packet = incoming.poll(200, TimeUnit.MILLISECONDS)
                    if (screenChanged) {
                        screenChanged = false
                        release()
                        if (screen.get() != null) askKey(force = true, seq = 0)
                    }
                    if (dropped) {
                        dropped = false
                        waitingForKey = true
                    }
                    if (packet == null) continue
                    val flags = packet[0].toInt()
                    val seq = ((packet[1].toInt() and 0xFF) shl 8) or (packet[2].toInt() and 0xFF)
                    val surface = screen.get()
                    if (flags and CONFIG != 0) {
                        if (packet.size < 8) continue
                        val sizes = ByteBuffer.wrap(packet, 3, 4)
                        val w = sizes.short.toInt()
                        val h = sizes.short.toInt()
                        if (w !in 16..MAX_SIDE || h !in 16..MAX_SIDE) continue
                        remote.value = true
                        if (surface == null) continue
                        val received = packet.copyOfRange(3, packet.size)
                        if (decoder != null && received.contentEquals(setup)) {
                            // The same setup as before, which every full picture repeats.
                            waitingForKey = false
                            continue
                        }
                        release()
                        run {
                            decoder = try {
                                MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).also {
                                    it.configure(MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h), surface, null, 0)
                                    it.start()
                                }
                            } catch (e: Exception) {
                                Log.w("CallVideo", "Cannot start the decoder: $e")
                                null
                            }
                            setup = received
                        }
                        val codec = decoder ?: continue
                        if (queue(codec, packet, 7, MediaCodec.BUFFER_FLAG_CODEC_CONFIG)) waitingForKey = false
                        continue
                    }
                    remote.value = true
                    val codec = decoder
                    if (codec == null || waitingForKey) {
                        if (surface != null) askKey(force = false, seq = seq)
                        continue
                    }
                    if (!queue(codec, packet, 3, 0)) {
                        release()
                        continue
                    }
                    // Shown as soon as decoded: waiting would only add to the delay.
                    try {
                        while (true) {
                            val index = codec.dequeueOutputBuffer(info, 0)
                            if (index >= 0) codec.releaseOutputBuffer(index, true) else if (index == MediaCodec.INFO_TRY_AGAIN_LATER) break
                        }
                    } catch (e: IllegalStateException) {
                        release()
                    }
                }
            } catch (_: InterruptedException) {
                // Stopped.
            } finally {
                release()
                remote.value = false
            }
        }

        private fun queue(codec: MediaCodec, packet: ByteArray, from: Int, flags: Int): Boolean = try {
            val index = codec.dequeueInputBuffer(100_000)
            if (index >= 0) {
                val buffer = checkNotNull(codec.getInputBuffer(index))
                buffer.clear()
                buffer.put(packet, from, packet.size - from)
                codec.queueInputBuffer(index, 0, packet.size - from, System.nanoTime() / 1000, flags)
            }
            // A picture left out would spoil the ones after it until the next full one.
            index >= 0
        } catch (e: RuntimeException) {
            Log.w("CallVideo", "Cannot decode: $e")
            false
        }
    }

    companion object {
        internal const val CONFIG = 1
        internal const val KEY = 2
        internal const val OFF = 4
        private const val ACK_MARK: Byte = -1

        private const val WIDTH = 240
        private const val HEIGHT = 320
        private const val FPS = 12
        private const val BIT_RATE = 160_000
        private const val MIN_BIT_RATE = 48_000
        private const val MAX_BIT_RATE = 450_000

        // For the smallest data use: about as much as a voice message at normal quality.
        private const val COMPACT_WIDTH = 144
        private const val COMPACT_HEIGHT = 192
        private const val COMPACT_FPS = 8
        private const val COMPACT_BIT_RATE = 40_000
        private const val COMPACT_MIN_BIT_RATE = 24_000
        private const val COMPACT_MAX_BIT_RATE = 64_000

        private const val KEY_SECONDS = 3
        private const val MAX_SIDE = 1920
        private const val MAX_QUEUED = 60
        private const val KEY_ASK_NANOS = 1_000_000_000L
        private const val CAMERA_GONE_NANOS = 1_500_000_000L
    }
}

/**
 * How fast pictures may go: no more on their way than the connection carries in a fraction of a
 * second beyond its shortest round trip, and a lower bit rate while round trips grow.
 */
internal class Pace(private val minBitRate: Int, private val maxBitRate: Int, start: Int) {
    var bitRate = start
        private set
    private val unacked = LinkedHashMap<Int, Pair<Long, Int>>()
    private var unackedBytes = 0L
    private var shortest = Long.MAX_VALUE
    private var shortestSince = 0L
    private var recent = 0L
    private var recentCount = 0
    private var skipped = 0
    private var drawn = 0
    private var lastAdjust = 0L
    private var calm = 0

    @Synchronized
    fun sent(seq: Int, bytes: Int, at: Long) {
        unacked[seq] = at to bytes
        unackedBytes += bytes
        // Never confirmed (the other phone may not show video): do not wait for it for ever.
        while (unacked.size > MAX_UNACKED) {
            val first = unacked.entries.first()
            unackedBytes -= first.value.second
            unacked.remove(first.key)
        }
    }

    /** Confirms [seq] and everything sent before it. */
    @Synchronized
    fun acknowledged(seq: Int, at: Long) {
        val sentAt = unacked[seq]?.first ?: return
        val trip = at - sentAt
        recent += trip
        recentCount++
        if (trip < shortest || at - shortestSince > SHORTEST_NANOS) {
            shortest = trip
            shortestSince = at
        }
        val iterator = unacked.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            iterator.remove()
            unackedBytes -= entry.value.second
            if (entry.key == seq) break
        }
    }

    /** Whether another picture may go now; counts the ones skipped. */
    @Synchronized
    fun room(now: Long): Boolean {
        val trip = if (shortest == Long.MAX_VALUE) DEFAULT_TRIP_NANOS else shortest
        val window = maxOf(MIN_WINDOW, bitRate / 8L * (trip + SLACK_NANOS) / 1_000_000_000L)
        // Pictures that never got an answer stop counting after a while.
        val old = unacked.entries.filter { now - it.value.first > FORGET_NANOS }
        for (entry in old) {
            unacked.remove(entry.key)
            unackedBytes -= entry.value.second
        }
        return if (unackedBytes > window) {
            skipped++
            false
        } else {
            drawn++
            true
        }
    }

    /** Once a second: the new bit rate, if it changes. */
    @Synchronized
    fun adjust(now: Long): Int? {
        if (now - lastAdjust < ADJUST_NANOS) return null
        lastAdjust = now
        val trip = if (recentCount > 0) recent / recentCount else null
        val crowded = skipped > (skipped + drawn) / 4 ||
            (trip != null && shortest != Long.MAX_VALUE && trip > shortest + SLOW_NANOS)
        val old = bitRate
        if (crowded) {
            calm = 0
            bitRate = maxOf(minBitRate, bitRate * 3 / 4)
        } else if (skipped == 0 && trip != null) {
            if (++calm >= CALM_SECONDS) {
                calm = 0
                bitRate = minOf(maxBitRate, bitRate * 115 / 100)
            }
        }
        skipped = 0
        drawn = 0
        recent = 0
        recentCount = 0
        return bitRate.takeIf { it != old }
    }

    private companion object {
        const val MAX_UNACKED = 200
        const val MIN_WINDOW = 6_000L
        const val SLACK_NANOS = 300_000_000L
        const val DEFAULT_TRIP_NANOS = 1_000_000_000L
        const val FORGET_NANOS = 5_000_000_000L
        const val SHORTEST_NANOS = 20_000_000_000L
        const val ADJUST_NANOS = 1_000_000_000L
        const val SLOW_NANOS = 500_000_000L
        const val CALM_SECONDS = 3
    }
}
