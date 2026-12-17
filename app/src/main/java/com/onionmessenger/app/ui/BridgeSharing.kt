package com.onionmessenger.app.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.AppState
import com.onionmessenger.app.R
import com.onionmessenger.app.contacts.Contact
import com.onionmessenger.app.transport.BridgeLine
import kotlinx.coroutines.launch

/** Bridges in a message or a QR code: a few lines, each of which can be read as a bridge. */
internal fun bridgesIn(text: String): String? {
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    if (lines.isEmpty() || lines.size > MAX_SHARED_BRIDGES) return null
    return runCatching { lines.map(BridgeLine::parse) }.getOrNull()?.joinToString("\n") { it.text }
}

private const val MAX_SHARED_BRIDGES = 10

/**
 * Passes on the bridges Tor is connected through right now: to a contact, to another app, or as a
 * QR code for a phone nearby. Shown only once they have worked here.
 */
@Composable
internal fun ColumnScope.ShareBridges(app: AppState.Running, contacts: List<Contact>) {
    val bridges by app.workingBridges.collectAsStateWithLifecycle()
    Text(stringResource(R.string.bridges_share_body))
    if (bridges.isEmpty()) {
        Text(stringResource(R.string.bridges_share_none), style = MaterialTheme.typography.bodyMedium)
        return
    }
    val text = bridges.take(MAX_SHARED_BRIDGES).joinToString("\n")
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var choosing by remember { mutableStateOf(false) }
    var sentTo by remember { mutableStateOf<String?>(null) }
    val qr = remember(text) { qrCode(text).asImageBitmap() }
    Surface(
        // Scanners need the light quiet zone, in dark theme too.
        color = Color.White,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.align(Alignment.CenterHorizontally).widthIn(max = 280.dp),
    ) {
        Image(qr, stringResource(R.string.bridges_share_qr), Modifier.fillMaxWidth().aspectRatio(1f), filterQuality = FilterQuality.None)
    }
    // The lines themselves are long and say little to people: the QR code and the buttons carry them.
    Text(stringResource(R.string.bridges_share_lines, bridges.size), style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button({ choosing = true }, Modifier.weight(1f), enabled = contacts.isNotEmpty()) { Text(stringResource(R.string.bridges_send_contact)) }
        OutlinedButton(
            {
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
            },
            Modifier.weight(1f),
        ) { Text(stringResource(R.string.share)) }
    }
    sentTo?.let { Text(stringResource(R.string.bridges_sent, it), style = MaterialTheme.typography.bodyMedium) }
    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text(stringResource(R.string.bridges_send_contact)) },
            text = {
                Column {
                    for (contact in contacts) {
                        Text(
                            contact.displayName,
                            Modifier.fillMaxWidth().clickable {
                                choosing = false
                                scope.launch {
                                    app.messenger.send(contact.id, text)
                                    sentTo = contact.displayName
                                }
                            }.padding(vertical = 12.dp),
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton({ choosing = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** Under a received message that holds bridges: puts them to use, once the user agrees. */
@Composable
internal fun UseBridgesButton(lines: String, onUse: (String) -> Unit) {
    var asking by remember { mutableStateOf(false) }
    TextButton({ asking = true }, Modifier.padding(horizontal = 4.dp)) { Text(stringResource(R.string.bridges_use)) }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.bridges_use)) },
            text = { Text(stringResource(R.string.bridges_use_body)) },
            confirmButton = {
                TextButton({
                    asking = false
                    onUse(lines)
                }) { Text(stringResource(R.string.bridges_use_confirm)) }
            },
            dismissButton = { TextButton({ asking = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
