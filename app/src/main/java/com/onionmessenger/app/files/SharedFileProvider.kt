package com.onionmessenger.app.files

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.os.ProxyFileDescriptorCallback
import android.os.storage.StorageManager
import android.provider.OpenableColumns
import android.system.ErrnoException
import android.system.OsConstants
import android.webkit.MimeTypeMap
import com.onionmessenger.app.AppState
import com.onionmessenger.app.OnionMessengerApp
import com.onionmessenger.app.messenger.FileState
import com.onionmessenger.app.messenger.SharedFile
import java.io.FileNotFoundException
import java.io.IOException

/**
 * Shows one file to the app the user opens it with. It is decrypted piece by piece as that app
 * reads, and never written to disk in the clear by us.
 */
class SharedFileProvider : ContentProvider() {
    // Reads must not wait for anything else the app does.
    private val handler by lazy { Handler(HandlerThread("shared-files").apply { start() }.looper) }

    override fun onCreate() = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("Read only")
        val file = find(uri) ?: throw FileNotFoundException()
        val context = requireNotNull(context)
        val reader = (context.applicationContext as OnionMessengerApp).files.open(file.stored, file.keyBytes, file.size)
        val callback = object : ProxyFileDescriptorCallback() {
            override fun onGetSize() = file.size
            override fun onRead(offset: Long, size: Int, data: ByteArray) = try {
                reader.read(offset, data, size)
            } catch (_: IOException) {
                throw ErrnoException("read", OsConstants.EIO)
            }
            override fun onRelease() = Unit
        }
        return context.getSystemService(StorageManager::class.java)
            .openProxyFileDescriptor(ParcelFileDescriptor.MODE_READ_ONLY, callback, handler)
    }

    override fun getType(uri: Uri): String? = find(uri)?.let { typeOf(it.name) }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?): Cursor? {
        val file = find(uri) ?: return null
        val columns = (projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE))
            .filter { it == OpenableColumns.DISPLAY_NAME || it == OpenableColumns.SIZE }
        return MatrixCursor(columns.toTypedArray()).apply {
            addRow(columns.map { if (it == OpenableColumns.SIZE) file.size else file.name })
        }
    }

    private fun find(uri: Uri): SharedFile? {
        val state = (context?.applicationContext as? OnionMessengerApp)?.state?.value as? AppState.Running ?: return null
        val stored = uri.lastPathSegment ?: return null
        return state.store.conversations.value.messages.find { it.file?.stored == stored }?.file?.takeIf { it.state != FileState.GONE }
    }

    override fun insert(uri: Uri, values: ContentValues?) = null
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?) = 0
    override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0

    companion object {
        fun uriOf(context: Context, file: SharedFile): Uri =
            Uri.Builder().scheme("content").authority("${context.packageName}.files").appendPath(file.stored).build()

        /** Goes by the name alone, as the sender could claim anything anyway. */
        fun typeOf(name: String): String =
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase()) ?: "application/octet-stream"
    }
}
