package com.onionmessenger.app.voice

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class OggOpusTest {
    @Test
    fun checksumIsTheOggOne() {
        // The check value of CRC-32 as Ogg uses it.
        assertEquals(0x89A1897F.toInt(), OggOpus.crc("123456789".toByteArray()))
    }

    @Test
    fun packetLengthsComeFromTheirFirstByte() {
        assertEquals(960, OggOpus.samplesIn(byteArrayOf((1 shl 3).toByte(), 0)))
        assertEquals(960, OggOpus.samplesIn(byteArrayOf((19 shl 3).toByte(), 0)))
        assertEquals(2 * 480, OggOpus.samplesIn(byteArrayOf(((14 shl 3) or 1).toByte(), 0)))
        assertEquals(3 * 960, OggOpus.samplesIn(byteArrayOf(((19 shl 3) or 3).toByte(), 3, 0)))
    }

    @Test
    fun pagesHoldTheHeadersAndEveryPacket() {
        val packets = List(120) { i -> ByteArray(if (i == 7) 300 else 40) { (i + it).toByte() }.also { it[0] = (1 shl 3).toByte() } }
        val ogg = OggOpus(312, 16000).apply { packets.forEach(::add) }.finish()
        val pages = mutableListOf<Page>()
        var at = 0
        while (at < ogg.size) pages += Page.read(ogg, at).also { at = it.end }
        assertEquals(at, ogg.size)
        assertEquals(2, pages.first().flags)
        assertEquals(4, pages.last().flags)
        assertEquals("OpusHead", String(pages[0].packets[0], 0, 8))
        assertEquals(312, pages[0].packets[0][10].toInt() and 0xFF or ((pages[0].packets[0][11].toInt() and 0xFF) shl 8))
        assertEquals("OpusTags", String(pages[1].packets[0], 0, 8))
        val audio = pages.drop(2).flatMap { it.packets }
        assertEquals(packets.size, audio.size)
        packets.zip(audio).forEach { (sent, read) -> assertArrayEquals(sent, read) }
        assertEquals(312L + 120 * 960, pages.last().granule)
        pages.forEachIndexed { i, page -> assertEquals(i, page.sequence) }
        // Every checksum matches.
        for (page in pages) {
            val copy = ogg.copyOfRange(page.start, page.end)
            val stored = ByteBuffer.wrap(copy, 22, 4).order(ByteOrder.LITTLE_ENDIAN).int
            for (i in 22 until 26) copy[i] = 0
            assertEquals(stored, OggOpus.crc(copy))
        }
    }

    private class Page(val start: Int, val end: Int, val flags: Int, val granule: Long, val sequence: Int, val packets: List<ByteArray>) {
        companion object {
            fun read(data: ByteArray, start: Int): Page {
                assertEquals("OggS", String(data, start, 4))
                val header = ByteBuffer.wrap(data, start, 27).order(ByteOrder.LITTLE_ENDIAN)
                val flags = data[start + 5].toInt()
                val granule = header.getLong(start + 6)
                val sequence = header.getInt(start + 18)
                val count = data[start + 26].toInt() and 0xFF
                var at = start + 27 + count
                val packets = mutableListOf<ByteArray>()
                var length = 0
                for (i in 0 until count) {
                    val lace = data[start + 27 + i].toInt() and 0xFF
                    length += lace
                    if (lace < 255) {
                        packets += data.copyOfRange(at, at + length)
                        at += length
                        length = 0
                    }
                }
                return Page(start, at, flags, granule, sequence, packets)
            }
        }
    }
}
