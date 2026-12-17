package com.onionmessenger.app.voice

import java.io.ByteArrayOutputStream

/**
 * Puts Opus packets into an Ogg stream (RFC 7845), in memory, so that no file is written
 * unencrypted. The tags name no encoder or device.
 */
internal class OggOpus(private val preSkip: Int, private val inputRate: Int) {
    private val out = ByteArrayOutputStream()
    private val packets = mutableListOf<ByteArray>()
    private var sequence = 0
    private var granule = preSkip.toLong()
    private val serial = 0x4F4D5653

    init {
        page(listOf(head()), 0, BEGINNING)
        page(listOf(tags()), 0, 0)
    }

    fun add(packet: ByteArray) {
        packets += packet
        granule += samplesIn(packet)
        // About a second per page keeps the overhead under 1%.
        if (packets.size >= PACKETS_PER_PAGE) flush(0)
    }

    fun finish(): ByteArray {
        flush(END)
        return out.toByteArray()
    }

    private fun flush(flags: Int) {
        if (packets.isEmpty() && flags != END) return
        page(packets.toList(), granule, flags)
        packets.clear()
    }

    private fun head() = ByteArrayOutputStream().apply {
        write("OpusHead".toByteArray())
        write(1)
        write(1)
        le(preSkip.toLong(), 2)
        le(inputRate.toLong(), 4)
        le(0, 2)
        write(0)
    }.toByteArray()

    private fun tags() = ByteArrayOutputStream().apply {
        write("OpusTags".toByteArray())
        le(0, 4)
        le(0, 4)
    }.toByteArray()

    private fun page(content: List<ByteArray>, position: Long, flags: Int) {
        val lacing = ByteArrayOutputStream()
        for (packet in content) {
            var left = packet.size
            while (left >= 255) { lacing.write(255); left -= 255 }
            lacing.write(left)
        }
        val segments = lacing.toByteArray()
        require(segments.size <= 255) { "Too many packets for one page" }
        val page = ByteArrayOutputStream().apply {
            write("OggS".toByteArray())
            write(0)
            write(flags)
            le(position, 8)
            le(serial.toLong(), 4)
            le(sequence++.toLong(), 4)
            le(0, 4)
            write(segments.size)
            write(segments)
            content.forEach { write(it) }
        }.toByteArray()
        val crc = crc(page)
        for (i in 0 until 4) page[22 + i] = (crc ushr (8 * i)).toByte()
        out.write(page)
    }

    private fun ByteArrayOutputStream.le(value: Long, bytes: Int) {
        for (i in 0 until bytes) write((value ushr (8 * i)).toInt() and 0xFF)
    }

    companion object {
        private const val BEGINNING = 2
        private const val END = 4
        private const val PACKETS_PER_PAGE = 50

        /** Samples at 48 kHz in a packet, from its first byte (RFC 6716, 3.1). */
        fun samplesIn(packet: ByteArray): Int {
            if (packet.isEmpty()) return 0
            val toc = packet[0].toInt() and 0xFF
            val config = toc shr 3
            val frame = when {
                config < 12 -> intArrayOf(480, 960, 1920, 2880)[config % 4]
                config < 16 -> intArrayOf(480, 960)[config % 2]
                else -> intArrayOf(120, 240, 480, 960)[config % 4]
            }
            val frames = when (toc and 3) {
                0 -> 1
                1, 2 -> 2
                else -> if (packet.size > 1) packet[1].toInt() and 0x3F else 0
            }
            return frame * frames
        }

        private val TABLE = IntArray(256) { n ->
            var c = n shl 24
            repeat(8) { c = if (c and 0x80000000.toInt() != 0) (c shl 1) xor 0x04C11DB7 else c shl 1 }
            c
        }

        internal fun crc(data: ByteArray): Int {
            var c = 0
            for (b in data) c = (c shl 8) xor TABLE[((c ushr 24) xor (b.toInt() and 0xFF)) and 0xFF]
            return c
        }
    }
}
