package com.onionmessenger.app.files

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer

/**
 * Copies a video in the MP4 family (MP4, MOV, 3GP, M4V) without the place, the device, the dates
 * and other details that cameras and apps write next to the picture and sound.
 *
 * Such a file is a sequence of boxes. The index (`moov`) points into the media data (`mdat`) by
 * position, so nothing may move: boxes with details are turned into empty `free` boxes of the same
 * size, and dates are set to zero. Unknown boxes at the top go the same way; data after the last box
 * that is not a box at all is left out. Tracks other than picture and sound, such as the GPS track of
 * action cameras, are removed from the index and their data overwritten with zeros. The picture and
 * sound are not touched.
 *
 * The index often comes after the media data, so the file is read twice.
 *
 * Not covered: details an encoder writes inside the picture or sound data itself.
 */
object VideoCleaner {
    /** The index is read into memory; real ones are a few megabytes at most. */
    private const val MAX_INDEX = 64L shl 20

    /** Top-level boxes that hold only what is needed to play the file. */
    private val KEEP_TOP = setOf("ftyp", "moov", "mdat", "free", "skip", "wide", "moof", "mfra", "sidx", "styp", "pdin")

    /** Boxes, at any depth inside the index, that only hold details. */
    private val DETAILS = setOf("udta", "meta", "uuid", "smta", "loci", "©xyz", "cprt", "auth", "titl", "dscp", "gnre", "perf", "albm", "yrrc", "rtng", "clsf", "kywd")

    /** Tracks of picture and sound. Others, such as GPS, text or timecode tracks, are removed. */
    private val KEEP_TRACKS = setOf("vide", "soun")

    /** Boxes inside the index whose children are boxes too. */
    private val CONTAINERS = setOf("moov", "trak", "mdia", "minf", "edts", "dinf", "mvex", "tref")

    /** Boxes that start with a version, then a creation and a modification date. */
    private val DATED = setOf("mvhd", "tkhd", "mdhd")

    /** Whether the first 12 bytes look like such a video. Pictures in the same format are excluded by the caller. */
    fun recognises(header: ByteArray): Boolean = header.size >= 12 && header.ascii(4, 8) in setOf("ftyp", "moov", "wide", "mdat", "free", "skip")

    /**
     * Blocking. [open] is called twice and must give the same bytes each time.
     * @throws IOException if the file cannot be understood; nothing should be sent then.
     */
    fun clean(open: () -> InputStream, output: OutputStream) {
        try {
            val removed = open().use { findIndex(it.buffered(1 shl 16)) }?.let(::removedData) ?: throw IOException("No index")
            open().use { write(it.buffered(1 shl 16), Zeroing(output, removed)) }
        } catch (e: RuntimeException) {
            // Tables that point outside the index.
            throw IOException("Invalid video", e)
        }
    }

    /** The index alone, from a first reading. */
    private fun findIndex(source: InputStream): ByteArray? {
        while (true) {
            val box = nextBox(source) ?: return null
            if (box.type == "moov") {
                if (box.body < 0 || box.body > MAX_INDEX) throw IOException("Unsupported index")
                return readUpTo(source, box.body.toInt()).also { if (it.size.toLong() != box.body) throw IOException("Unexpected end of file") }
            }
            if (box.type == "moof") throw IOException("Fragmented files are not supported")
            if (box.body < 0 || skip(source, box.body) < box.body) return null
        }
    }

    private class Box(val header: ByteArray, val type: String, val body: Long)

    /** Null at the end, or where what follows is not a box. */
    private fun nextBox(source: InputStream): Box? {
        val head = readUpTo(source, 8)
        if (head.size < 8 || !validType(head, 4)) return null
        val small = ByteBuffer.wrap(head).int.toLong() and 0xFFFFFFFFL
        val type = head.ascii(4, 8)
        return when (small) {
            0L -> Box(head, type, -1)
            1L -> {
                val large = readUpTo(source, 8)
                if (large.size < 8) return null
                val size = ByteBuffer.wrap(large).long
                if (size < 16) throw IOException("Invalid box size")
                Box(head + large, type, size - 16)
            }
            in 2L..7L -> null
            else -> Box(head, type, small - 8)
        }
    }

    private fun write(source: InputStream, output: Zeroing) {
        var sawIndex = false
        while (true) {
            val box = nextBox(source) ?: break // Something appended that is not a box: left out.
            val header = box.header
            val type = box.type
            val body = box.body
            when {
                type == "moov" -> {
                    if (body < 0 || body > MAX_INDEX) throw IOException("Unsupported index")
                    val data = readUpTo(source, body.toInt())
                    if (data.size.toLong() != body) throw IOException("Unexpected end of file")
                    cleanChildren(data, 0, data.size, removeTracks = true)
                    output.write(header)
                    output.write(data)
                    sawIndex = true
                }
                type in KEEP_TOP -> {
                    output.write(header)
                    if (body < 0) source.copyTo(output) else copy(source, body, output)
                }
                else -> {
                    // Read first, so that a box cut off by the end of the file is left out entirely.
                    val read = if (body < 0) skipAll(source) else skip(source, body)
                    if (body >= 0 && read < body) break
                    writeFree(output, header.size + read)
                }
            }
            if (body < 0) break
        }
        if (!sawIndex) throw IOException("No index")
    }

    /** Where in the file the data of removed tracks lies, as start and end, sorted. */
    private fun removedData(index: ByteArray): List<LongArray> {
        val ranges = mutableListOf<LongArray>()
        children(index, 0, index.size).filter { it.type == "trak" }.forEach { trak ->
            val mdia = children(index, trak.from, trak.to).firstOrNull { it.type == "mdia" } ?: return@forEach
            val inside = children(index, mdia.from, mdia.to)
            val handler = inside.firstOrNull { it.type == "hdlr" }?.let { if (it.to - it.from >= 12) index.ascii(it.from + 8, it.from + 12) else null }
            if (handler in KEEP_TRACKS) return@forEach
            val minf = inside.firstOrNull { it.type == "minf" } ?: return@forEach
            val stbl = children(index, minf.from, minf.to).firstOrNull { it.type == "stbl" } ?: return@forEach
            ranges += sampleRanges(index, children(index, stbl.from, stbl.to))
        }
        return ranges.sortedBy { it[0] }
    }

    private class Child(val type: String, val from: Int, val to: Int)

    private fun children(data: ByteArray, from: Int, to: Int): List<Child> {
        val list = mutableListOf<Child>()
        var at = from
        while (at + 8 <= to) {
            var size = ByteBuffer.wrap(data, at, 4).int.toLong() and 0xFFFFFFFFL
            var headerSize = 8
            if (size == 1L) {
                if (at + 16 > to) throw IOException("Invalid box")
                size = ByteBuffer.wrap(data, at + 8, 8).long
                headerSize = 16
            } else if (size == 0L) {
                size = (to - at).toLong()
            }
            if (size < headerSize || at + size > to) throw IOException("Invalid box")
            list += Child(data.ascii(at + 4, at + 8), at + headerSize, (at + size).toInt())
            at = (at + size).toInt()
        }
        return list
    }

    /** From the sample tables: each chunk as one range. */
    private fun sampleRanges(data: ByteArray, tables: List<Child>): List<LongArray> {
        fun table(type: String) = tables.firstOrNull { it.type == type }
        if (table("stz2") != null) throw IOException("Unsupported sample table")
        val stsz = table("stsz") ?: return emptyList()
        val stsc = table("stsc") ?: throw IOException("No chunk table")
        val offsets: LongArray = table("stco")?.let { box ->
            val b = ByteBuffer.wrap(data, box.from + 4, box.to - box.from - 4)
            LongArray(b.int) { b.int.toLong() and 0xFFFFFFFFL }
        } ?: table("co64")?.let { box ->
            val b = ByteBuffer.wrap(data, box.from + 4, box.to - box.from - 4)
            LongArray(b.int) { b.long }
        } ?: throw IOException("No chunk offsets")
        val sizes = ByteBuffer.wrap(data, stsz.from + 4, stsz.to - stsz.from - 4)
        val fixed = sizes.int.toLong() and 0xFFFFFFFFL
        val count = sizes.int
        val all = ByteBuffer.wrap(data)
        val base = stsz.from + 12
        if (fixed == 0L && base + 4L * count > stsz.to) throw IOException("Invalid sample table")
        val sampleSize: (Int) -> Long = if (fixed != 0L) { _ -> fixed } else { i -> all.getInt(base + 4 * i).toLong() and 0xFFFFFFFFL }
        val chunks = ByteBuffer.wrap(data, stsc.from + 4, stsc.to - stsc.from - 4)
        val runs = chunks.int
        val firstChunk = IntArray(runs)
        val perChunk = LongArray(runs)
        for (i in 0 until runs) {
            firstChunk[i] = chunks.int
            perChunk[i] = chunks.int.toLong() and 0xFFFFFFFFL
            chunks.int
        }
        val ranges = mutableListOf<LongArray>()
        var sample = 0
        var run = 0
        for (chunk in offsets.indices) {
            while (run + 1 < runs && chunk + 1 >= firstChunk[run + 1]) run++
            val n = if (runs == 0) 0L else perChunk[run]
            var length = 0L
            for (k in 0 until n) {
                if (sample >= count) break
                length += sampleSize(sample++)
            }
            if (length > 0) ranges += longArrayOf(offsets[chunk], offsets[chunk] + length)
        }
        return ranges
    }

    /** Writes through, replacing the given ranges of the file with zeros. */
    private class Zeroing(private val out: OutputStream, private val ranges: List<LongArray>) : OutputStream() {
        private var position = 0L
        private var next = 0

        override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)

        override fun write(b: ByteArray, off: Int, len: Int) {
            val chunk = b.copyOfRange(off, off + len)
            val end = position + len
            var i = next
            while (i < ranges.size && ranges[i][1] <= position) i++
            next = i
            while (i < ranges.size && ranges[i][0] < end) {
                val from = maxOf(ranges[i][0], position) - position
                val to = minOf(ranges[i][1], end) - position
                chunk.fill(0, from.toInt(), to.toInt())
                i++
            }
            out.write(chunk)
            position = end
        }

        override fun flush() = out.flush()
    }

    /** Within the index: details are blanked in place, dates set to zero. Sizes never change. */
    private fun cleanChildren(data: ByteArray, from: Int, to: Int, removeTracks: Boolean = false) {
        var at = from
        while (at + 8 <= to) {
            var size = ByteBuffer.wrap(data, at, 4).int.toLong() and 0xFFFFFFFFL
            var headerSize = 8
            if (size == 1L) {
                if (at + 16 > to) throw IOException("Invalid box")
                size = ByteBuffer.wrap(data, at + 8, 8).long
                headerSize = 16
            } else if (size == 0L) {
                size = (to - at).toLong()
            }
            if (size < headerSize || at + size > to) throw IOException("Invalid box")
            val end = (at + size).toInt()
            val type = data.ascii(at + 4, at + 8)
            when {
                type in DETAILS -> blank(data, at, end)
                removeTracks && type == "trak" && handlerOf(data, at + headerSize, end) !in KEEP_TRACKS -> blank(data, at, end)
                type in CONTAINERS -> cleanChildren(data, at + headerSize, end)
                type in DATED -> clearDates(data, at + headerSize, end)
            }
            at = end
        }
    }

    private fun handlerOf(data: ByteArray, from: Int, to: Int): String? {
        val mdia = children(data, from, to).firstOrNull { it.type == "mdia" } ?: return null
        val hdlr = children(data, mdia.from, mdia.to).firstOrNull { it.type == "hdlr" } ?: return null
        return if (hdlr.to - hdlr.from >= 12) data.ascii(hdlr.from + 8, hdlr.from + 12) else null
    }

    private fun clearDates(data: ByteArray, from: Int, to: Int) {
        if (from >= to) return
        val width = if (data[from].toInt() == 1) 8 else 4
        val start = from + 4 // Version and flags.
        if (start + 2 * width > to) throw IOException("Invalid header")
        data.fill(0, start, start + 2 * width)
    }

    /** Turns a box into a `free` one of the same size with nothing in it. */
    private fun blank(data: ByteArray, from: Int, to: Int) {
        val size = to - from
        data.fill(0, from, to)
        ByteBuffer.wrap(data, from, 8).putInt(size).put(FREE)
    }

    private fun writeFree(output: OutputStream, size: Long) {
        var left = size
        if (size <= 0xFFFFFFFFL) {
            output.write(ByteBuffer.allocate(8).putInt(size.toInt()).put(FREE).array())
            left -= 8
        } else {
            output.write(ByteBuffer.allocate(16).putInt(1).put(FREE).putLong(size).array())
            left -= 16
        }
        val zeros = ByteArray(8192)
        while (left > 0) {
            val count = minOf(left, zeros.size.toLong()).toInt()
            output.write(zeros, 0, count)
            left -= count
        }
    }

    private fun validType(bytes: ByteArray, at: Int) = (at until at + 4).all {
        val b = bytes[it].toInt() and 0xFF
        b in 0x20..0x7E || b == 0xA9
    }

    private fun readUpTo(input: InputStream, count: Int): ByteArray {
        val buffer = ByteArray(count)
        var read = 0
        while (read < count) {
            val n = input.read(buffer, read, count - read)
            if (n < 0) break
            read += n
        }
        return if (read == count) buffer else buffer.copyOf(read)
    }

    private fun skip(input: InputStream, length: Long): Long {
        val buffer = ByteArray(8192)
        var done = 0L
        while (done < length) {
            val n = input.read(buffer, 0, minOf(length - done, buffer.size.toLong()).toInt())
            if (n < 0) break
            done += n
        }
        return done
    }

    private fun skipAll(input: InputStream): Long = skip(input, Long.MAX_VALUE)

    private fun copy(input: InputStream, length: Long, output: OutputStream) {
        val buffer = ByteArray(1 shl 16)
        var left = length
        while (left > 0) {
            val n = input.read(buffer, 0, minOf(left, buffer.size.toLong()).toInt())
            if (n < 0) throw IOException("Unexpected end of file")
            output.write(buffer, 0, n)
            left -= n
        }
    }

    private fun ByteArray.ascii(from: Int, to: Int) = String(this, from, to - from, Charsets.ISO_8859_1)

    private val FREE = "free".toByteArray(Charsets.ISO_8859_1)
}
