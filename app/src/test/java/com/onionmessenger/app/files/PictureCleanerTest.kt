package com.onionmessenger.app.files

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

class PictureCleanerTest {
    private val picture = BufferedImage(120, 80, BufferedImage.TYPE_INT_RGB).apply {
        for (x in 0 until width) for (y in 0 until height) setRGB(x, y, x * y * 977)
    }

    private fun encode(format: String, progressive: Boolean = false): ByteArray = ByteArrayOutputStream().also { output ->
        val writer = ImageIO.getImageWritersByFormatName(format).next()
        ImageIO.createImageOutputStream(output).use {
            writer.output = it
            val options = writer.defaultWriteParam
            if (progressive) options.progressiveMode = ImageWriteParam.MODE_DEFAULT
            writer.write(null, IIOImage(picture, null, null), options)
        }
    }.toByteArray()

    private fun clean(bytes: ByteArray): ByteArray = ByteArrayOutputStream().also {
        PictureCleaner.clean(PictureCleaner.formatOf(bytes.copyOf(PictureCleaner.HEADER_SIZE))!!, ByteArrayInputStream(bytes), it)
    }.toByteArray()

    private fun pixels(bytes: ByteArray) = ImageIO.read(ByteArrayInputStream(bytes)).run { getRGB(0, 0, width, height, null, 0, width) }
    private fun ByteArray.text() = String(this, Charsets.ISO_8859_1)

    private fun segment(marker: Int, data: ByteArray) =
        byteArrayOf(-1, marker.toByte(), (data.size + 2 shr 8).toByte(), (data.size + 2).toByte()) + data

    private fun exif(order: ByteOrder, orientation: Int): ByteArray = ByteBuffer.allocate(32).order(order)
        .put((if (order == ByteOrder.BIG_ENDIAN) "MM" else "II").toByteArray()).putShort(42).putInt(8)
        .putShort(1).putShort(0x0112).putShort(3).putInt(1).putShort(orientation.toShort()).putShort(0).putInt(0)
        .array().let { "Exif\u0000\u0000".toByteArray() + it + "SECRET gps".toByteArray() }

    @Test
    fun `JPEG secrets go, the image and its orientation stay`() {
        for (progressive in listOf(false, true)) for (order in listOf(ByteOrder.BIG_ENDIAN, ByteOrder.LITTLE_ENDIAN)) {
            val original = encode("jpeg", progressive)
            val dirty = original.copyOf(2) + segment(0xE1, exif(order, 6)) +
                segment(0xE1, "http://ns.adobe.com/xap/1.0/\u0000SECRET xmp".toByteArray()) +
                segment(0xE2, "MPF\u0000SECRET".toByteArray()) + segment(0xED, "Photoshop 3.0 SECRET".toByteArray()) +
                segment(0xFE, "SECRET comment".toByteArray()) + original.copyOfRange(2, original.size) +
                "SECRET film".toByteArray()
            val cleaned = clean(dirty)
            assertFalse(cleaned.text().contains("SECRET"))
            assertArrayEquals(pixels(original), pixels(cleaned))
            val at = cleaned.text().indexOf("Exif")
            assertEquals(6, cleaned[at + 6 + 8 + 2 + 8 + 1].toInt())
            assertEquals(1, cleaned.text().split("Exif").size - 1)
            // Nothing is left to remove.
            assertArrayEquals(cleaned, clean(cleaned))
        }
        assertFalse(clean(encode("jpeg")).text().contains("Exif"))
    }

    @Test
    fun `PNG secrets go`() {
        val original = encode("png")
        val data = "Comment\u0000SECRET".toByteArray()
        val body = "tEXt".toByteArray() + data
        val crc = CRC32().apply { update(body) }.value.toInt()
        val chunk = ByteBuffer.allocate(4).putInt(data.size).array() + body + ByteBuffer.allocate(4).putInt(crc).array()
        // After the header chunk, and after the end.
        val cleaned = clean(original.copyOf(33) + chunk + original.copyOfRange(33, original.size) + "SECRET".toByteArray())
        assertFalse(cleaned.text().contains("SECRET"))
        assertArrayEquals(pixels(original), pixels(cleaned))
    }

    @Test
    fun `WebP secrets go`() {
        fun chunk(type: String, data: ByteArray) = type.toByteArray() +
            ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(data.size).array() + data + ByteArray(data.size and 1)
        fun webp(chunks: ByteArray) = "RIFF".toByteArray() +
            ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(chunks.size + 4).array() + "WEBP".toByteArray() + chunks
        val image = chunk("VP8 ", "pixels!".toByteArray())
        val dirty = webp(chunk("VP8X", byteArrayOf(0x1C) + ByteArray(9)) + image + chunk("EXIF", "SECRET".toByteArray()) + chunk("XMP ", "SECRET!".toByteArray()))
        assertArrayEquals(webp(chunk("VP8X", byteArrayOf(0x10) + ByteArray(9)) + image), clean(dirty))
    }

    @Test
    fun `broken pictures are refused, not sent as they are`() {
        val jpeg = encode("jpeg")
        for (size in listOf(3, 20, 300, jpeg.size - 2)) assertThrows("$size", IOException::class.java) {
            PictureCleaner.clean(PictureCleaner.Format.JPEG, ByteArrayInputStream(jpeg.copyOf(size)), ByteArrayOutputStream())
        }
        val png = encode("png")
        assertThrows(IOException::class.java) { clean(png.copyOf(png.size - 5)) }
        assertEquals(null, PictureCleaner.formatOf("%PDF-1.7 abcd".toByteArray()))
    }
}
