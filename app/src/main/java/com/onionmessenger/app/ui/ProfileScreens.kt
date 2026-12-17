package com.onionmessenger.app.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.OnionMessengerApp
import com.onionmessenger.app.R
import com.onionmessenger.app.contacts.ContactCode
import com.onionmessenger.app.crypto.PasswordBox
import com.onionmessenger.app.messenger.Profile
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProfileScreen(profile: Profile, onBackup: () -> Unit, onBack: () -> Unit) =
    ScrollingPage(stringResource(R.string.profile), onBack) {
        val avatar by profile.avatar.collectAsStateWithLifecycle()
        val name by profile.name.collectAsStateWithLifecycle()
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        var failed by remember { mutableStateOf(false) }
        var renaming by rememberSaveable { mutableStateOf(false) }
        val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                scope.launch { failed = !attempt { profile.setAvatar(context.readAvatar(uri)) } }
            }
        }
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AvatarImage(avatar, name, profile.identity.fingerprint.hex, 128.dp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.headlineSmall)
                TextButton({ renaming = true }) { Text(stringResource(R.string.rename)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Text(stringResource(R.string.choose_picture))
                }
                if (avatar != null) {
                    OutlinedButton({ scope.launch { profile.setAvatar(null) } }) { Text(stringResource(R.string.remove_picture)) }
                }
            }
            if (failed) Text(stringResource(R.string.file_error), color = MaterialTheme.colorScheme.error)
            Text(
                stringResource(R.string.picture_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Section { Detail(stringResource(R.string.key_fingerprint), profile.identity.fingerprint.display) }
        MenuRow(R.drawable.ic_backup, stringResource(R.string.backup), stringResource(R.string.backup_body), onBackup)

        if (renaming) {
            OwnNameDialog(name, onDismiss = { renaming = false }) {
                renaming = false
                scope.launch { profile.setName(it) }
            }
        }
    }

@Composable
private fun OwnNameDialog(current: String, onDismiss: () -> Unit, onRename: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(current) }
    val name = text.trim()
    val valid = ContactCode.isValidName(name)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename)) },
        text = {
            OutlinedTextField(
                text, { text = it },
                label = { Text(stringResource(R.string.name_label)) },
                supportingText = { Text(stringResource(R.string.name_body)) },
                isError = !valid,
                singleLine = true,
            )
        },
        confirmButton = { TextButton({ onRename(name) }, enabled = valid) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun BackupScreen(app: OnionMessengerApp, onBack: () -> Unit) = ScrollingPage(stringResource(R.string.backup), onBack) {
    Section(stringResource(R.string.export_title)) { ExportForm(app::exportProfile) }
    Section(stringResource(R.string.import_title)) {
        Text(stringResource(R.string.import_body))
        OutlinedButton(rememberImport(replaces = true, app::importProfile), Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.choose_backup))
        }
    }
}

@Composable
private fun ExportForm(export: suspend (String, Boolean) -> ByteArray) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Passwords are deliberately not saved with the screen's state, which Android writes to disk.
    var password by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }
    var includeMessages by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Boolean?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null && password.length >= PasswordBox.MIN_PASSWORD_LENGTH) {
            scope.launch {
                busy = true
                result = attempt { context.write(uri, export(password, includeMessages)) }
                if (result == true) { password = ""; repeated = "" }
                busy = false
            }
        }
    }
    val tooShort = password.length < PasswordBox.MIN_PASSWORD_LENGTH
    val differs = repeated.isNotEmpty() && repeated != password

    Text(stringResource(R.string.export_body))
    PasswordField(
        password, { password = it; result = null }, stringResource(R.string.password),
        stringResource(R.string.password_help, PasswordBox.MIN_PASSWORD_LENGTH.toString()),
        isError = password.isNotEmpty() && tooShort,
    )
    PasswordField(
        repeated, { repeated = it; result = null }, stringResource(R.string.password_repeat),
        if (differs) stringResource(R.string.password_mismatch) else null, isError = differs,
    )
    SwitchRow(
        stringResource(R.string.include_messages), stringResource(R.string.include_messages_body), checked = includeMessages,
    ) { includeMessages = it }
    Button(
        onClick = { save.launch("onion-messenger-${LocalDate.now()}.backup") },
        enabled = !busy && !tooShort && repeated == password,
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(R.string.export_title)) }
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    when (result) {
        true -> Text(stringResource(R.string.export_done), color = MaterialTheme.colorScheme.secondary)
        false -> Text(stringResource(R.string.file_error), color = MaterialTheme.colorScheme.error)
        null -> Unit
    }
}

/**
 * Shows the dialogs of an import when needed. Returns the action that starts one.
 *
 * @param replaces whether there is a profile that would be lost.
 */
@Composable
internal fun rememberImport(replaces: Boolean, import: suspend (ByteArray, String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var file by remember { mutableStateOf<ByteArray?>(null) }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                password = ""
                error = null
                if (!attempt { file = context.read(uri) }) { file = ByteArray(0); error = R.string.file_error }
            }
        }
    }
    val opened = file
    if (opened != null) {
        AlertDialog(
            onDismissRequest = { if (!busy) file = null },
            title = { Text(stringResource(if (replaces) R.string.replace_title else R.string.import_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (replaces) Text(stringResource(R.string.replace_body), color = MaterialTheme.colorScheme.error)
                    Text(stringResource(R.string.one_device))
                    PasswordField(
                        password, { password = it; error = null }, stringResource(R.string.password),
                        error?.let { stringResource(it) }, isError = error != null,
                    )
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            error = try {
                                import(opened, password)
                                file = null
                                null
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: PasswordBox.CannotOpenException) {
                                R.string.import_wrong
                            } catch (_: PasswordBox.NotABoxException) {
                                R.string.import_invalid
                            } catch (_: IllegalArgumentException) {
                                R.string.import_invalid
                            } catch (_: Exception) {
                                R.string.file_error
                            }
                            busy = false
                        }
                    },
                    enabled = !busy && password.isNotEmpty() && opened.isNotEmpty(),
                ) { Text(stringResource(if (replaces) R.string.replace else R.string.import_title)) }
            },
            dismissButton = { TextButton({ file = null }, enabled = !busy) { Text(stringResource(R.string.cancel)) } },
        )
    }
    // Backup files have no type of their own, so all must be offered.
    return { pick.launch(arrayOf("*/*")) }
}

@Composable
internal fun PasswordField(value: String, onChange: (String) -> Unit, label: String, support: String?, isError: Boolean) =
    OutlinedTextField(
        value, onChange,
        label = { Text(label) },
        supportingText = support?.let { { Text(it) } },
        isError = isError,
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    )

private suspend fun attempt(block: suspend () -> Unit): Boolean = try {
    block()
    true
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    false
}

private const val MAX_BACKUP_SIZE = 64 * 1024 * 1024

private suspend fun Context.read(uri: Uri): ByteArray = withContext(Dispatchers.IO) {
    val input = contentResolver.openInputStream(uri) ?: throw IOException("Cannot open file")
    input.use {
        val data = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val count = it.read(buffer)
            if (count < 0) break
            data.write(buffer, 0, count)
            if (data.size() > MAX_BACKUP_SIZE) throw IOException("File too large")
        }
        data.toByteArray()
    }
}

private suspend fun Context.write(uri: Uri, data: ByteArray) = withContext(Dispatchers.IO) {
    val output = contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Cannot write file")
    output.use { it.write(data) }
}
