package com.onionmessenger.app.files

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.security.GeneralSecurityException

class FileStoreTest {
    @get:Rule val folder = TemporaryFolder()
    private val store by lazy { FileStore(folder.root) }

    @Test
    fun `any part can be read`() {
        val content = ByteArray(200_000) { (it / 7).toByte() }
        val stored = store.create { it.write(content) }
        assertEquals(200_000L, stored.size)
        assertEquals(FileStore.blocksFor(stored.size), store.blocks(stored.name))
        val reader = store.open(stored.name, stored.key, stored.size)
        val buffer = ByteArray(100_000)
        for (position in listOf(0, 65_535, 65_536, 131_000, 199_999, 10)) {
            val count = reader.read(position.toLong(), buffer, buffer.size)
            assertEquals(minOf(100_000, 200_000 - position), count)
            assertArrayEquals(content.copyOfRange(position, position + count), buffer.copyOf(count))
        }
        assertEquals(0, reader.read(200_000, buffer, 1))
    }

    @Test
    fun `blocks cannot be altered, swapped or skipped`() {
        val stored = store.create { it.write(ByteArray(200_000)) }
        val copy = store.newName()
        val first = store.sealedBlock(stored.name, 0)
        val second = store.sealedBlock(stored.name, 1)
        fun refused(index: Int, block: ByteArray) {
            assertThrows(GeneralSecurityException::class.java) { store.append(copy, stored.key, index, block) }
        }
        refused(0, second)
        refused(0, first.copyOf().also { it[5] = (it[5] + 1).toByte() })
        refused(0, first.copyOf(100))
        assertThrows(IOException::class.java) { store.append(copy, stored.key, 1, second) }
        store.append(copy, stored.key, 0, first)
        store.append(copy, stored.key, 1, second)
        assertEquals(2, store.blocks(copy))
    }

    @Test
    fun `failures and files that are too large leave nothing behind`() {
        assertThrows(IOException::class.java) { store.create { throw IOException() } }
        assertThrows(FileTooLargeException::class.java) {
            store.create { output -> repeat(101) { output.write(ByteArray(1024 * 1024)) } }
        }
        assertEquals(0, folder.root.listFiles()!!.size)
    }

    @Test(timeout = 5_000)
    fun `very short files can be looked at`() {
        assertEquals(0, ByteArray(0).inputStream().readStart(12).size)
        assertArrayEquals(byteArrayOf(1, 2), byteArrayOf(1, 2).inputStream().readStart(12))
        assertArrayEquals(byteArrayOf(1), byteArrayOf(1, 2).inputStream().readStart(1))
        assertEquals(null, PictureCleaner.formatOf(byteArrayOf(1, 2)))
    }

    @Test
    fun `names are made harmless`() {
        for ((name, safe) in mapOf(
            "photo.jpg" to "photo.jpg",
            "../../etc/passwd" to "passwd",
            "C:\\temp\\a.exe" to "a.exe",
            "photo\u202Egpj.apk" to "photogpj.apk",
            "a\nb\u0000.txt" to "ab.txt",
            "..hidden" to "hidden",
            "" to "file",
            "..." to "file",
            "عکس.png" to "عکس.png",
        )) assertEquals(safe, FileStore.safeName(name))
        val long = FileStore.safeName("x".repeat(500) + ".pdf")
        assertEquals(true, long.length <= 120 && long.endsWith(".pdf"))
    }
}
