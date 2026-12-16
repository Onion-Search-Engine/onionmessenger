package com.onionmessenger.app.files

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.PushbackInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Copies a picture without what cameras and apps hide in it: the place, the time, the device,
 * previews, comments. The image itself is not touched, so it loses no quality.
 *
 * Only parts known to be needed for display are kept. A picture that cannot be understood is
 * refused with an [IOException] rather than sent with its secrets.
 */
object PictureCleaner {
    const val HEADER_SIZE = 12

    enum class Format { JPEG, PNG, WEBP }

    /** Looks at the first [HEADER_SIZE] bytes, because names and declared types can be wrong. */
    fun formatOf(header: ByteArray): Format? = when {
        header.startsWith(JPEG) -> Format.JPEG
        header.startsWith(PNG) -> Format.PNG
        header.startsWith("RIFF".toByteArray()) && header.size >= 12 && header.ascii(8, 12) == "WEBP" -> Format.WEBP
        else -> null
    }

    fun clean(format: Format, input: InputStream, output: OutputStream) = when (format) {
        Format.JPEG -> cleanJpeg(PushbackInputStream(input.buffered(), 2), output)
        Format.PNG -> cleanPng(input.buffered(), output)
        Format.WEBP -> cleanWebp(input.buffered(), output)
    }

    // --- JPEG: markers FF xx, most followed by a length and data -----------------------------------

    private fun cleanJpeg(input: PushbackInputStream, output: OutputStream) {
        if (!input.readExactly(2).contentEquals(byteArrayOf(-1, 0xD8.toByte()))) throw IOException("Not a JPEG")
        output.write(0xFF); output.write(0xD8)
        var orientation = 1
        var headerDone = false
        while (true) {
            val marker = nextMarker(input)
            if (marker == 0xD9) break
            if (marker == 0x01 || marker in 0xD0..0xD8) throw IOException("Unexpected JPEG marker")
            val length = input.readExactly(2).let { (it[0].toInt() and 0xFF shl 8) or (it[1].toInt() and 0xFF) }
            if (length < 2) throw IOException("Invalid JPEG segment")
            val data = input.readExactly(length - 2)
            val keep = when (marker) {
                0xE0 -> data.startsWith("JFIF\u0000".toByteArray()) && data.size >= 14
                0xE1 -> { orientationIn(data)?.let { orientation = it }; false }
                0xE2 -> data.startsWith("ICC_PROFILE\u0000".toByteArray())
                0xEE -> data.startsWith("Adobe".toByteArray())
                in 0xE0..0xEF, 0xFE -> false
                else -> true
            }
            if (!keep) continue
            // Metadata comes before the image. This is the one entry needed to show it upright.
            if (!headerDone && marker !in 0xE0..0xEF) {
                headerDone = true
                if (orientation != 1) output.segment(0xE1, orientationOnly(orientation))
            }
            // A JFIF header may hold a preview. Its size goes to zero and the preview away.
            output.segment(marker, if (marker == 0xE0) data.copyOf(12) + byteArrayOf(0, 0) else data)
            if (marker == 0xDA) copyScan(input, output)
        }
        // Whatever follows the end, such as a second picture or a film, is left out.
        output.write(0xFF); output.write(0xD9)
    }

    private fun nextMarker(input: InputStream): Int {
        if (input.read() != 0xFF) throw IOException("Expected a JPEG marker")
        var marker = input.read()
        while (marker == 0xFF) marker = input.read()
        if (marker <= 0) throw IOException("Expected a JPEG marker")
        return marker
    }

    /** Image data ends at the first marker that is neither a stuffed FF nor a restart. */
    private fun copyScan(input: PushbackInputStream, output: OutputStream) {
        while (true) {
            val byte = input.read()
            if (byte < 0) throw IOException("Unexpected end of file")
            if (byte != 0xFF) {
                output.write(byte)
                continue
            }
            var next = input.read()
            while (next == 0xFF) next = input.read()
            if (next < 0) throw IOException("Unexpected end of file")
            if (next == 0 || next in 0xD0..0xD7) {
                output.write(0xFF); output.write(next)
            } else {
                input.unread(byteArrayOf(-1, next.toByte()))
                return
            }
        }
    }

    private fun OutputStream.segment(marker: Int, data: ByteArray) {
        write(0xFF); write(marker)
        write(data.size + 2 shr 8); write(data.size + 2 and 0xFF)
        write(data)
    }

    private fun orientationIn(data: ByteArray): Int? {
        if (!data.startsWith(EXIF) || data.size < 16) return null
        return try {
            val tiff = ByteBuffer.wrap(data, EXIF.size, data.size - EXIF.size).slice()
            tiff.order(if (tiff.get(0) == 'I'.code.toByte()) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN)
            val directory = tiff.getInt(4)
            (0 until tiff.getShort(directory).toInt()).map { directory + 2 + it * 12 }
                .firstOrNull { tiff.getShort(it) == ORIENTATION_TAG }
                ?.let { tiff.getShort(it + 8).toInt() }?.takeIf { it in 1..8 }
        } catch (_: IndexOutOfBoundsException) {
            null
        }
    }

    private fun orientationOnly(orientation: Int): ByteArray = ByteBuffer.allocate(EXIF.size + 26)
        .put(EXIF).put("MM".toByteArray()).putShort(42).putInt(8)
        .putShort(1).putShort(ORIENTATION_TAG).putShort(3).putInt(1).putShort(orientation.toShort()).putShort(0)
        .putInt(0).array()

    // --- PNG: length, type, data, checksum ---------------------------------------------------------

    private fun cleanPng(input: InputStream, output: OutputStream) {
        if (!input.readExactly(PNG.size).contentEquals(PNG)) throw IOException("Not a PNG")
        output.write(PNG)
        while (true) {
            val header = input.readExactly(8)
            val length = ByteBuffer.wrap(header).getInt()
            if (length < 0) throw IOException("Invalid PNG chunk")
            val type = header.ascii(4, 8)
            val keep = type in PNG_CHUNKS
            // Critical chunks start with a capital letter. An unknown one cannot be skipped.
            if (!keep && type[0].isUpperCase()) throw IOException("Unknown PNG chunk")
            if (keep) output.write(header)
            copy(input, length.toLong() + 4, output.takeIf { keep })
            if (type == "IEND") return
        }
    }

    // --- WebP: type, length, data, padded to even --------------------------------------------------

    private fun cleanWebp(input: InputStream, output: OutputStream) {
        input.readExactly(12)
        // The total size stands at the start, so the chunks are collected first.
        val chunks = ByteArrayOutputStream()
        while (true) {
            val first = input.read()
            if (first < 0) break
            val header = byteArrayOf(first.toByte()) + input.readExactly(7)
            val length = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN).getInt(4)
            if (length < 0 || length > FileStore.MAX_SIZE) throw IOException("Invalid WebP chunk")
            val keep = header.ascii(0, 4) in WEBP_CHUNKS
            val padded = length.toLong() + (length and 1)
            if (header.ascii(0, 4) == "VP8X") {
                val data = input.readExactly(padded.toInt())
                if (data.isEmpty()) throw IOException("Invalid WebP chunk")
                // No longer has Exif (8) or XMP (4).
                data[0] = (data[0].toInt() and 0x0C.inv()).toByte()
                chunks.write(header); chunks.write(data)
                continue
            }
            if (keep) chunks.write(header)
            copy(input, padded, chunks.takeIf { keep })
            if (chunks.size() > FileStore.MAX_SIZE) throw FileTooLargeException()
        }
        if (chunks.size() == 0) throw IOException("Empty WebP")
        output.write("RIFF".toByteArray())
        output.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(chunks.size() + 4).array())
        output.write("WEBP".toByteArray())
        chunks.writeTo(output)
    }

    private fun copy(input: InputStream, length: Long, output: OutputStream?) {
        val buffer = ByteArray(8192)
        var left = length
        while (left > 0) {
            val count = input.read(buffer, 0, minOf(left, buffer.size.toLong()).toInt())
            if (count < 0) throw IOException("Unexpected end of file")
            output?.write(buffer, 0, count)
            left -= count
        }
    }

    private fun ByteArray.startsWith(prefix: ByteArray) = size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }
    private fun ByteArray.ascii(from: Int, to: Int) = String(this, from, to - from, Charsets.ISO_8859_1)

    private val JPEG = byteArrayOf(-1, 0xD8.toByte(), -1)
    private val PNG = byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 13, 10, 26, 10)
    private val EXIF = "Exif\u0000\u0000".toByteArray()
    private const val ORIENTATION_TAG: Short = 0x0112
    private val PNG_CHUNKS = setOf(
        "IHDR", "PLTE", "IDAT", "IEND", "tRNS", "cHRM", "gAMA", "iCCP", "sBIT", "sRGB", "cICP", "bKGD", "pHYs",
        "acTL", "fcTL", "fdAT",
    )
    private val WEBP_CHUNKS = setOf("VP8 ", "VP8L", "VP8X", "ALPH", "ANIM", "ANMF", "ICCP")
}
