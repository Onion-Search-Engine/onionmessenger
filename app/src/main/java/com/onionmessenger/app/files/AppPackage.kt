package com.onionmessenger.app.files

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.security.MessageDigest

/** This app's own installation file, to pass on to someone else. */
object AppPackage {
    const val TYPE = "application/vnd.android.package-archive"

    fun file(context: Context) = File(context.applicationInfo.sourceDir)

    fun version(context: Context): String = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

    fun name(context: Context) = "onion-messenger-${version(context)}.apk"

    fun uri(context: Context): Uri = Uri.Builder().scheme("content").authority("${context.packageName}.app").appendPath(name(context)).build()

    /** Of the certificate the app is signed with, as the website shows it. */
    fun certificateSha256(context: Context): String {
        val packages = context.packageManager
        val signer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = packages.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            checkNotNull(info.signingInfo).apkContentsSigners.first()
        } else {
            @Suppress("DEPRECATION")
            packages.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures!!.first()
        }
        return hex(MessageDigest.getInstance("SHA-256").digest(signer.toByteArray()))
    }

    suspend fun fileSha256(context: Context): String = withContext(Dispatchers.IO) {
        val digest = MessageDigest.getInstance("SHA-256")
        file(context).inputStream().use { input ->
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        hex(digest.digest())
    }

    private fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it) }
}

/** Hands the installation file to the app the user shares it with. It is read as it is, never copied. */
class AppPackageProvider : ContentProvider() {
    override fun onCreate() = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("Read only")
        return ParcelFileDescriptor.open(AppPackage.file(requireNotNull(context)), ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri) = AppPackage.TYPE

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?): Cursor {
        val context = requireNotNull(context)
        val columns = (projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE))
            .filter { it == OpenableColumns.DISPLAY_NAME || it == OpenableColumns.SIZE }
        return MatrixCursor(columns.toTypedArray()).apply {
            addRow(columns.map { if (it == OpenableColumns.SIZE) AppPackage.file(context).length() else AppPackage.name(context) })
        }
    }

    override fun insert(uri: Uri, values: ContentValues?) = null
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?) = 0
    override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0
}
