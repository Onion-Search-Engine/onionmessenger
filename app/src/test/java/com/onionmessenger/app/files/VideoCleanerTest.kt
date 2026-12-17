package com.onionmessenger.app.files

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer

class VideoCleanerTest {
    private val picture = ByteArray(3000) { (it * 7 + 1).toByte() }
    private val sound = ByteArray(1000) { (it * 3 + 2).toByte() }
    private val gps = "GPS +45.4642+009.1900 Milano".toByteArray()

    private fun box(type: String, vararg parts: ByteArray): ByteArray {
        val body = parts.fold(ByteArray(0)) { all, part -> all + part }
        return ByteBuffer.allocate(8 + body.size).putInt(8 + body.size).put(type.toByteArray(Charsets.ISO_8859_1)).put(body).array()
    }

    private fun ints(vararg values: Int) = ByteBuffer.allocate(4 * values.size).apply { values.forEach { putInt(it) } }.array()

    /** version 0, then creation and modification dates. */
    private fun dated(type: String) = box(type, ints(0, 0x5EEDBEEF, 0x5EEDBEEF), ByteArray(80))

    private fun track(handler: String, offset: Int, size: Int) = box(
        "trak",
        dated("tkhd"),
        box(
            "mdia", dated("mdhd"), box("hdlr", ints(0, 0), handler.toByteArray(), ByteArray(12)),
            box(
                "minf",
                box(
                    "stbl",
                    box("stsz", ints(0, 0, 2, size / 2, size - size / 2)),
                    box("stsc", ints(0, 1, 1, 2, 1)),
                    box("stco", ints(0, 1, offset)),
                ),
            ),
        ),
    )

    private fun video(moovFirst: Boolean, trailer: ByteArray = ByteArray(0)): ByteArray {
        val ftyp = box("ftyp", "isom".toByteArray(), ints(0x200), "isomiso2avc1mp41".toByteArray())
        val media = picture + sound + gps
        fun moov(mdatStart: Int) = box(
            "moov",
            dated("mvhd"),
            box("udta", box("©xyz", "+45.4642+009.1900/".toByteArray()), box("auth", "Phone SM-X".toByteArray())),
            track("vide", mdatStart + 8, picture.size),
            track("soun", mdatStart + 8 + picture.size, sound.size),
            track("meta", mdatStart + 8 + picture.size + sound.size, gps.size),
            box("meta", ints(0), box("hdlr", ints(0, 0), "mdta".toByteArray(), ByteArray(12)), box("ilst", "com.android.model SM-X".toByteArray())),
        )
        val mdat = box("mdat", media)
        return if (moovFirst) {
            val size = moov(0).size
            ftyp + moov(ftyp.size + size) + mdat + trailer
        } else {
            ftyp + mdat + moov(ftyp.size) + trailer
        }
    }

    private fun clean(input: ByteArray) = ByteArrayOutputStream().also { out ->
        VideoCleaner.clean({ ByteArrayInputStream(input) }, out)
    }.toByteArray()

    private fun ByteArray.contains(part: ByteArray) = (0..size - part.size).any { i -> part.indices.all { this[i + it] == part[it] } }

    private fun check(moovFirst: Boolean) {
        val trailer = "SEFH\u0001\u0002secret samsung data SEFT".toByteArray(Charsets.ISO_8859_1)
        val input = video(moovFirst, trailer)
        val output = clean(input)
        assertEquals("the size stays, apart from what was appended", input.size - trailer.size, output.size)
        assertTrue(output.contains(picture))
        assertTrue(output.contains(sound))
        for (secret in listOf("+45.4642", "SM-X", "Milano", "samsung")) {
            assertFalse(secret, output.contains(secret.toByteArray()))
        }
        assertFalse("dates", output.contains(ints(0x5EEDBEEF)))
        // Positions are unchanged, so the picture is where the index says.
        val at = (0..output.size - picture.size).first { i -> picture.indices.all { output[i + it] == picture[it] } }
        assertEquals((0..input.size - picture.size).first { i -> picture.indices.all { input[i + it] == picture[it] } }, at)
        // Picture and sound tracks stay in the index.
        assertTrue(output.contains("vide".toByteArray()))
        assertTrue(output.contains("soun".toByteArray()))
    }

    @Test fun indexAfterTheMedia() = check(moovFirst = false)

    @Test fun indexBeforeTheMedia() = check(moovFirst = true)

    @Test fun cleanedTwiceIsTheSame() {
        val once = clean(video(false))
        assertArrayEquals(once, clean(once))
    }

    @Test fun refusesWhatItCannotUnderstand() {
        assertThrows(IOException::class.java) { clean("not a video at all, just text".toByteArray()) }
        val broken = video(true).copyOf(200)
        assertThrows(IOException::class.java) { clean(broken) }
    }

    @Test fun recognisesVideosByTheirStart() {
        assertTrue(VideoCleaner.recognises(video(true).copyOf(12)))
        assertFalse(VideoCleaner.recognises("RIFF....WEBP".toByteArray()))
    }
}
