package com.onionmessenger.app.files

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class FileTooLargeException : IOException("File too large")

/**
 * Sent and received files, on disk only in encrypted form.
 *
 * A file has its own random key and is cut into blocks of 64 KiB, the last one filled up with
 * zeros. Each is sealed with AES-256-GCM under the block's number, so blocks cannot be altered,
 * swapped or left out. The same sealed blocks are stored by the sender, travel, and are stored by
 * the recipient; the key travels in a message and is kept in the vault.
 */
class FileStore(private val directory: File, private val random: SecureRandom = SecureRandom()) {

    class Stored(val name: String, val key: ByteArray, val size: Long)

    val freeSpace: Long get() = directory.apply { mkdirs() }.usableSpace

    fun newName() = UUID.randomUUID().toString()

    /** Encrypts everything [write] puts out. Nothing is left behind if that fails. */
    fun create(write: (OutputStream) -> Unit): Stored {
        directory.mkdirs()
        val name = newName()
        val key = ByteArray(KEY_SIZE).also(random::nextBytes)
        try {
            FileOutputStream(file(name)).use { file ->
                val sealing = SealingStream(file, key)
                write(sealing)
                sealing.finish()
                file.fd.sync()
                return Stored(name, key, sealing.size)
            }
        } catch (e: Throwable) {
            delete(name)
            throw e
        }
    }

    /** How many whole blocks of [name] are here. */
    fun blocks(name: String): Int = (file(name).length() / SEALED_BLOCK_SIZE).toInt()

    fun sealedBlock(name: String, index: Int): ByteArray = RandomAccessFile(file(name), "r").use {
        it.seek(index.toLong() * SEALED_BLOCK_SIZE)
        ByteArray(SEALED_BLOCK_SIZE).also(it::readFully)
    }

    /**
     * Adds the next block of a file being received.
     * @throws GeneralSecurityException if it is not the true block number [index].
     */
    fun append(name: String, key: ByteArray, index: Int, sealed: ByteArray) {
        if (sealed.size != SEALED_BLOCK_SIZE) throw GeneralSecurityException("Invalid block size")
        cipher(Cipher.DECRYPT_MODE, key, index).doFinal(sealed)
        directory.mkdirs()
        RandomAccessFile(file(name), "rw").use {
            // Deleted in the meantime. Going on would leave a hole.
            if (it.length() < index.toLong() * SEALED_BLOCK_SIZE) throw IOException("Earlier blocks are missing")
            // Overwrites what an interrupted write may have left.
            it.seek(index.toLong() * SEALED_BLOCK_SIZE)
            it.write(sealed)
            it.fd.sync()
        }
    }

    fun delete(name: String) {
        file(name).delete()
    }

    /** Removes what no message refers to, such as after a crash. */
    fun keepOnly(names: Set<String>) {
        directory.listFiles()?.filter { it.name !in names }?.forEach { it.delete() }
    }

    fun open(name: String, key: ByteArray, size: Long) = Reader(name, key, size)

    /** Decrypts any part of a file, in memory only. Not for use by several threads at once. */
    inner class Reader internal constructor(private val name: String, private val key: ByteArray, val size: Long) {
        private var index = -1
        private var block = ByteArray(0)

        /** Returns how many bytes were read, fewer than [length] only at the end of the file. */
        fun read(position: Long, target: ByteArray, length: Int): Int {
            var done = 0
            while (done < length && position + done < size) {
                val at = position + done
                load((at / BLOCK_SIZE).toInt())
                val start = (at % BLOCK_SIZE).toInt()
                val count = minOf((length - done).toLong(), (BLOCK_SIZE - start).toLong(), size - at).toInt()
                block.copyInto(target, done, start, start + count)
                done += count
            }
            return done
        }

        fun copyTo(output: OutputStream) {
            val buffer = ByteArray(BLOCK_SIZE)
            var position = 0L
            while (position < size) {
                val count = read(position, buffer, buffer.size)
                output.write(buffer, 0, count)
                position += count
            }
        }

        private fun load(wanted: Int) {
            if (wanted == index) return
            block = try {
                cipher(Cipher.DECRYPT_MODE, key, wanted).doFinal(sealedBlock(name, wanted))
            } catch (e: GeneralSecurityException) {
                throw IOException("Damaged file", e)
            }
            index = wanted
        }
    }

    private fun file(name: String) = File(directory, UUID.fromString(name).toString())

    private class SealingStream(private val output: OutputStream, private val key: ByteArray) : OutputStream() {
        private val block = ByteArray(BLOCK_SIZE)
        private var filled = 0
        private var index = 0
        var size = 0L
            private set

        override fun write(byte: Int) = write(byteArrayOf(byte.toByte()), 0, 1)

        override fun write(bytes: ByteArray, offset: Int, length: Int) {
            if (size + length > MAX_SIZE) throw FileTooLargeException()
            var done = 0
            while (done < length) {
                if (filled == BLOCK_SIZE) seal()
                val count = minOf(length - done, BLOCK_SIZE - filled)
                bytes.copyInto(block, filled, offset + done, offset + done + count)
                filled += count
                done += count
            }
            size += length
        }

        /** An empty file has one block too. */
        fun finish() = seal()

        private fun seal() {
            block.fill(0, filled)
            output.write(cipher(Cipher.ENCRYPT_MODE, key, index++).doFinal(block))
            filled = 0
        }
    }

    companion object {
        const val MAX_SIZE = 100_000_000L
        const val KEY_SIZE = 32
        const val BLOCK_SIZE = 64 * 1024
        const val SEALED_BLOCK_SIZE = BLOCK_SIZE + 16
        private const val MAX_NAME_LENGTH = 120
        private val DOMAIN = "OnionMessenger/v3/file/AES-256-GCM".toByteArray()

        fun blocksFor(size: Long): Int = maxOf(1, ((size + BLOCK_SIZE - 1) / BLOCK_SIZE).toInt())

        /**
         * A name that is safe to show and to store. Others choose the names of their files: without
         * this, one could climb out of a folder or display "photo[reversed]gpj.apk" as "photokpa.jpg".
         */
        fun safeName(name: String): String {
            val clean = name.substringAfterLast('/').substringAfterLast('\\')
                .filter { !it.isISOControl() && it.category != CharCategory.FORMAT && it !in "  :*?\"<>|" }
                .trim().trimStart('.')
            if (clean.length <= MAX_NAME_LENGTH) return clean.ifEmpty { "file" }
            // Long names keep their ending, which says what the file is.
            val extension = clean.substringAfterLast('.', "").take(10)
            return clean.take(MAX_NAME_LENGTH - 11).trim() + if (extension.isEmpty()) "" else ".$extension"
        }

        private fun cipher(mode: Int, key: ByteArray, index: Int) = Cipher.getInstance("AES/GCM/NoPadding").apply {
            // The key belongs to this file alone, so the block number is a safe nonce.
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, ByteBuffer.allocate(12).putInt(8, index).array()))
            updateAAD(DOMAIN)
        }
    }
}

/** The first [size] bytes, or fewer if there are no more. */
internal fun InputStream.readStart(size: Int): ByteArray {
    val bytes = ByteArray(size)
    var done = 0
    while (done < size) {
        val count = read(bytes, done, size - done)
        if (count < 0) break
        done += count
    }
    return bytes.copyOf(done)
}

internal fun InputStream.readExactly(size: Int): ByteArray =
    readStart(size).also { if (it.size < size) throw IOException("Unexpected end of file") }
