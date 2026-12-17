package com.onionmessenger.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.AppState
import com.onionmessenger.app.OnionMessengerApp
import com.onionmessenger.app.R
import com.onionmessenger.app.voice.VoiceAudio
import com.onionmessenger.app.contacts.Contact
import com.onionmessenger.app.files.FileStore
import com.onionmessenger.app.files.FileTooLargeException
import com.onionmessenger.app.files.PickedFile
import com.onionmessenger.app.files.SharedFileProvider
import com.onionmessenger.app.messenger.FileState
import com.onionmessenger.app.messenger.Message
import com.onionmessenger.app.messenger.Messenger
import com.onionmessenger.app.messenger.SharedFile
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun fileSize(bytes: Long): String = Formatter.formatShortFileSize(LocalContext.current, bytes)

/** Pictures taken or edited in the app have no name of their own, nor a date in it. */
private const val PICTURE_NAME = "picture.jpg"

/** Chooses a file, says what will be sent, and sends it once the user agrees. */
@Composable
internal fun AttachButton(messenger: Messenger, contact: Contact) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var picked by remember { mutableStateOf<PickedFile?>(null) }
    var preparing by remember { mutableStateOf(false) }
    // A video whose details could not be removed, kept until the user decides.
    var uncleaned by remember { mutableStateOf<PickedFile?>(null) }
    // The in-app camera, or a chosen picture to cover parts of. Kept in memory only.
    var camera by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Bitmap?>(null) }
    var voice by remember { mutableStateOf(false) }
    val tooLarge = stringResource(R.string.file_too_large, fileSize(FileStore.MAX_SIZE))
    val unreadable = stringResource(R.string.file_error)
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri = it }
    fun failed(e: IOException) = context.say(if (e is FileTooLargeException) tooLarge else unreadable)

    LaunchedEffect(uri) {
        picked = null
        val chosen = uri ?: return@LaunchedEffect
        try {
            val file = PickedFile.inspect(context, chosen)
            if ((file.size ?: 0) > FileStore.MAX_SIZE) throw FileTooLargeException()
            picked = file
        } catch (e: IOException) {
            uri = null
            failed(e)
        }
    }
    if (preparing) {
        val description = stringResource(R.string.file_preparing)
        CircularProgressIndicator(
            Modifier.padding(12.dp).size(24.dp).semantics { contentDescription = description }, strokeWidth = 3.dp,
        )
    } else {
        Row {
            IconButton({ pick.launch(arrayOf("*/*")) }) { SmallIcon(R.drawable.ic_attach, stringResource(R.string.attach)) }
            IconButton({ camera = true }) { SmallIcon(R.drawable.ic_camera, stringResource(R.string.camera)) }
            IconButton({ voice = true }) { SmallIcon(R.drawable.ic_mic, stringResource(R.string.voice_title)) }
        }
    }
    val state by (context.applicationContext as OnionMessengerApp).state.collectAsStateWithLifecycle()
    val settings = (state as? AppState.Running)?.settings
    if (voice && settings != null) {
        VoiceDialog(
            settings = settings,
            onSend = { aac, preset ->
                preparing = true
                scope.launch {
                    try {
                        settings.update { it.copy(voice = preset.name) }
                        messenger.sendFile(contact.id, VoiceAudio.FILE_NAME) { it.write(aac) }
                    } catch (e: IOException) {
                        failed(e)
                    } finally {
                        preparing = false
                    }
                }
            },
            onClose = { voice = false },
        )
    }
    if (camera || editing != null) {
        PictureDialog(
            start = editing,
            onSend = { jpeg ->
                camera = false
                editing = null
                preparing = true
                try {
                    messenger.sendFile(contact.id, PICTURE_NAME) { it.write(jpeg) }
                } catch (e: IOException) {
                    failed(e)
                } finally {
                    preparing = false
                }
            },
            onClose = { camera = false; editing = null },
        )
    }
    picked?.let { file ->
        AlertDialog(
            onDismissRequest = { uri = null },
            title = { Text(stringResource(R.string.send_file_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(listOfNotNull(file.name, file.size?.let { fileSize(it) }).joinToString(" · "), fontWeight = FontWeight.Medium)
                    Text(stringResource(if (file.isVideo) R.string.send_file_video else if (file.isCleaned) R.string.send_file_picture else R.string.send_file_other))
                }
            },
            confirmButton = {
                TextButton({
                    uri = null
                    preparing = true
                    scope.launch {
                        try {
                            messenger.sendFile(contact.id, file.name, file::copyTo)
                        } catch (e: IOException) {
                            if (file.isVideo && e !is FileTooLargeException) uncleaned = file else failed(e)
                        } finally {
                            preparing = false
                        }
                    }
                }) { Text(stringResource(R.string.send)) }
            },
            dismissButton = {
                Row {
                    if (file.isPicture) {
                        TextButton({
                            uri = null
                            preparing = true
                            scope.launch {
                                try {
                                    editing = withContext(Dispatchers.IO) { file.decodePicture() }
                                } catch (e: IOException) {
                                    failed(e)
                                } finally {
                                    preparing = false
                                }
                            }
                        }) { Text(stringResource(R.string.picture_cover)) }
                    }
                    TextButton({ uri = null }) { Text(stringResource(R.string.cancel)) }
                }
            },
        )
    }
    uncleaned?.let { file ->
        AlertDialog(
            onDismissRequest = { uncleaned = null },
            title = { Text(stringResource(R.string.video_not_cleaned)) },
            text = { Text(stringResource(R.string.video_not_cleaned_body)) },
            confirmButton = {
                TextButton({
                    uncleaned = null
                    preparing = true
                    scope.launch {
                        try {
                            messenger.sendFile(contact.id, file.name, file::copyAsItIs)
                        } catch (e: IOException) {
                            failed(e)
                        } finally {
                            preparing = false
                        }
                    }
                }) { Text(stringResource(R.string.video_send_anyway)) }
            },
            dismissButton = { TextButton({ uncleaned = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** A file within a message. Pictures received from verified contacts are shown small; nothing is opened without being asked to. */
@Composable
internal fun FileCard(messenger: Messenger, contact: Contact, message: Message, file: SharedFile) {
    val scope = rememberCoroutineScope()
    val transfers by messenger.transfers.collectAsStateWithLifecycle()
    var showActions by rememberSaveable { mutableStateOf(false) }
    val isHere = file.state != FileState.GONE && (message.isOutgoing || file.state == FileState.RECEIVED || file.state == FileState.DONE)
    val progress = transfers[file.stored]?.let { (it.toFloat() / FileStore.blocksFor(file.size)).coerceAtMost(1f) }
    Column(
        (if (isHere) Modifier.clickable { showActions = true } else Modifier).padding(12.dp, 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isHere && !message.isOutgoing && contact.verified) PicturePreview(file)
        if (isHere && file.name == VoiceAudio.FILE_NAME && (message.isOutgoing || contact.verified)) VoicePlayer(file)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            SmallIcon(R.drawable.ic_file)
            Column {
                Text(file.name, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val total = fileSize(file.size)
                val detail = when {
                    file.state == FileState.GONE -> stringResource(R.string.file_gone)
                    progress != null || file.state == FileState.WANTED ->
                        stringResource(R.string.file_progress, fileSize((file.size * (progress ?: 0f)).toLong()), total)
                    else -> total
                }
                Text(detail, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (!isHere && file.state == FileState.WANTED || isHere && progress != null) {
            LinearProgressIndicator({ progress ?: 0f }, Modifier.fillMaxWidth())
        }
        if (!message.isOutgoing && file.state == FileState.OFFERED) {
            TextButton({ scope.launch { messenger.downloadFile(message) } }) { Text(stringResource(R.string.download)) }
        }
        if (!message.isOutgoing && file.state == FileState.WANTED) {
            TextButton({ scope.launch { messenger.cancelDownload(message) } }) { Text(stringResource(R.string.cancel)) }
        }
    }
    val save = rememberSaver(file)
    if (showActions && isHere) {
        FileDialog(
            file, sender = contact.displayName.takeIf { !message.isOutgoing },
            onSave = { save() },
            onDelete = { scope.launch { messenger.deleteFile(message) } },
            onDismiss = { showActions = false },
        )
    }
}

/** Takes no room if the file is not a picture. */
@Composable
private fun PicturePreview(file: SharedFile) {
    val context = LocalContext.current
    val bitmap by produceState(PicturePreviews.cached(file), file.stored) {
        if (value == null) value = PicturePreviews.load(context, file)
    }
    bitmap?.let {
        // The name is written below it.
        Image(
            it.asImageBitmap(), null,
            Modifier.heightIn(max = 320.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit,
        )
    }
}

@Composable
private fun FileDialog(file: SharedFile, sender: String?, onSave: () -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val noApp = stringResource(R.string.no_app)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(file.name, maxLines = 3, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (sender != null) Text(stringResource(R.string.file_received_body, sender))
                Text(stringResource(R.string.save_copy_note))
            }
        },
        confirmButton = {
            TextButton({
                onDismiss()
                if (!context.open(file)) context.say(noApp)
            }) { Text(stringResource(R.string.open)) }
        },
        dismissButton = {
            TextButton(
                { onDismiss(); onDelete() },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(R.string.delete_file)) }
            TextButton({ onDismiss(); onSave() }) { Text(stringResource(R.string.save_copy)) }
        },
    )
}

@Composable
private fun rememberSaver(file: SharedFile): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val failed = stringResource(R.string.file_error)
    val contract = remember(file.name) { ActivityResultContracts.CreateDocument(SharedFileProvider.typeOf(file.name)) }
    val launcher = rememberLauncherForActivityResult(contract) { uri ->
        if (uri != null) scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val files = (context.applicationContext as OnionMessengerApp).files
                    val output = context.contentResolver.openOutputStream(uri) ?: throw IOException("Cannot write")
                    output.use { files.open(file.stored, file.keyBytes, file.size).copyTo(it) }
                }
            } catch (_: IOException) {
                context.say(failed)
            }
        }
    }
    return { launcher.launch(file.name) }
}

/** Returns false if no app takes this kind of file. */
private fun Context.open(file: SharedFile): Boolean {
    val view = Intent(Intent.ACTION_VIEW)
        .setDataAndType(SharedFileProvider.uriOf(this, file), SharedFileProvider.typeOf(file.name))
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return try {
        startActivity(view)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

private fun Context.say(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()
