package com.onionmessenger.app.ui

import androidx.compose.runtime.remember
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onionmessenger.app.R
import com.onionmessenger.app.contacts.Contact
import com.onionmessenger.app.contacts.ContactCode
import com.onionmessenger.app.messenger.Messenger
import kotlinx.coroutines.launch

@Composable
fun ContactScreen(
    messenger: Messenger, contact: Contact, onVerify: () -> Unit, onRemove: () -> Unit, onHidden: () -> Unit, onBack: () -> Unit,
) =
    ScrollingPage(stringResource(R.string.contact_details), onBack) {
        val scope = rememberCoroutineScope()
        var renaming by rememberSaveable { mutableStateOf(false) }
        var removing by rememberSaveable { mutableStateOf(false) }
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AvatarImage(contact.shownAvatar, contact.displayName, contact.id, 112.dp)
            Text(contact.displayName, style = MaterialTheme.typography.headlineSmall)
            if (contact.alias != null) {
                // So that nobody forgets who is behind a name they made up.
                Text(
                    stringResource(R.string.original_name, contact.name),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Label(stringResource(if (contact.verified) R.string.verified else R.string.unverified), positive = contact.verified)
            OutlinedButton({ renaming = true }) { Text(stringResource(R.string.rename)) }
        }
        if (contact.keyAlert) KeyAlert(contact)
        if (contact.renewed != null) RenewalAlert(messenger, contact)
        Section {
            if (!contact.verified) Text(stringResource(R.string.unverified_body), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onVerify, Modifier.fillMaxWidth()) { Text(stringResource(R.string.verify_title)) }
        }
        Section {
            SwitchRow(
                title = stringResource(R.string.allow_direct),
                description = stringResource(R.string.allow_direct_body, contact.displayName),
                checked = contact.allowDirect,
            ) { scope.launch { messenger.setAllowDirect(contact.id, it) } }
        }
        Section(stringResource(R.string.expiry)) {
            Text(stringResource(R.string.expiry_body, contact.displayName), style = MaterialTheme.typography.bodyMedium)
            Choice(stringResource(R.string.expiry_off), contact.expiry == null) { scope.launch { messenger.setExpiry(contact.id, null) } }
            for (seconds in (EXPIRY_CHOICES + listOfNotNull(contact.expiry)).distinct()) {
                Choice(expiryLabel(seconds), contact.expiry == seconds) { scope.launch { messenger.setExpiry(contact.id, seconds) } }
            }
        }
        Section(stringResource(R.string.hide_chat)) {
            if (contact.hidden != null) {
                OutlinedButton({ scope.launch { messenger.hide(contact.id, null) } }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.unhide_chat))
                }
            } else {
                HideForm(messenger, contact, onHidden)
            }
        }
        Section { Detail(stringResource(R.string.key_fingerprint), contact.fingerprint.display) }
        Section(stringResource(R.string.addresses)) {
            if (contact.addresses.isEmpty()) Text(stringResource(R.string.no_addresses)) else AddressList(contact.addresses)
        }
        OutlinedButton(
            onClick = { removing = true },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.remove_contact)) }

        if (renaming) {
            RenameDialog(contact, onDismiss = { renaming = false }) { alias ->
                renaming = false
                scope.launch { messenger.rename(contact.id, alias) }
            }
        }
        if (removing) {
            AlertDialog(
                onDismissRequest = { removing = false },
                title = { Text(stringResource(R.string.remove_title, contact.displayName)) },
                text = { Text(stringResource(R.string.remove_body)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            removing = false
                            onRemove()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text(stringResource(R.string.remove_contact)) }
                },
                dismissButton = { TextButton({ removing = false }) { Text(stringResource(R.string.cancel)) } },
            )
        }
    }

/** An empty field brings back the name the contact chose. */
@Composable
private fun RenameDialog(contact: Contact, onDismiss: () -> Unit, onRename: (String?) -> Unit) {
    var text by rememberSaveable { mutableStateOf(contact.displayName) }
    val name = text.trim()
    val valid = name.isEmpty() || ContactCode.isValidName(name)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename)) },
        text = {
            OutlinedTextField(
                text, { text = it },
                label = { Text(stringResource(R.string.contact_name)) },
                supportingText = { Text(stringResource(R.string.rename_body, contact.name)) },
                isError = !valid,
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton({ onRename(name.takeIf { it.isNotEmpty() && it != contact.name }) }, enabled = valid) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** The code is asked for twice: a mistake would hide the chat for good. */
@Composable
private fun HideForm(messenger: Messenger, contact: Contact, onHidden: () -> Unit) {
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Text(stringResource(R.string.hide_chat_body), style = MaterialTheme.typography.bodyMedium)
    val min = Messenger.MIN_HIDE_CODE
    PasswordField(code, { code = it }, stringResource(R.string.hide_code), stringResource(R.string.password_help, min.toString()), false)
    val mismatch = repeat.isNotEmpty() && repeat != code
    PasswordField(repeat, { repeat = it }, stringResource(R.string.hide_repeat), if (mismatch) stringResource(R.string.password_mismatch) else null, mismatch)
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    Button(
        {
            busy = true
            scope.launch {
                messenger.hide(contact.id, code)
                busy = false
                onHidden()
            }
        },
        enabled = code.trim().length >= min && code == repeat && !busy,
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(R.string.hide_confirm)) }
}
