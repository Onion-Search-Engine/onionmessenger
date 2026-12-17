package com.onionmessenger.app.ui

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.AppState
import com.onionmessenger.app.R
import com.onionmessenger.app.contacts.Contact
import com.onionmessenger.app.contacts.SafetyNumber
import com.onionmessenger.app.messenger.ContactRequest
import com.onionmessenger.app.messenger.Invite
import com.onionmessenger.app.messenger.Messenger
import com.onionmessenger.app.messenger.Requests
import kotlinx.coroutines.launch

/** People who want to be added, the invitations we gave out, and who may no longer ask. */
@Composable
fun RequestsScreen(app: AppState.Running, onOpenChat: (String) -> Unit, onOpenInvite: (Invite) -> Unit, onBack: () -> Unit) =
    ScrollingPage(stringResource(R.string.requests), onBack) {
        val scope = rememberCoroutineScope()
        val messenger = app.messenger
        val requests by app.requests.requests.collectAsStateWithLifecycle()
        val conversations by app.store.conversations.collectAsStateWithLifecycle()
        val settings by app.settings.settings.collectAsStateWithLifecycle()
        Text(stringResource(R.string.requests_body))
        if (requests.pending.isEmpty()) {
            Text(
                stringResource(R.string.requests_empty), Modifier.fillMaxWidth().padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            )
        }
        for (request in requests.pending.sortedWith(compareBy({ !it.invited }, { -it.receivedAt }))) {
            val namesake = conversations.contacts.find { sameName(it.name, request.name) || sameName(it.displayName, request.name) }
            RequestCard(
                request, namesake,
                onAccept = { scope.launch { messenger.acceptRequest(request.id); onOpenChat(request.id) } },
                onDecline = { scope.launch { messenger.declineRequest(request.id) } },
                onBlock = { scope.launch { messenger.blockRequest(request.id) } },
            )
        }
        if (requests.pending.size > 1) {
            TextButton({ scope.launch { messenger.declineAllRequests() } }, Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.request_decline_all))
            }
        }
        Section {
            SwitchRow(
                stringResource(R.string.requests_open), stringResource(R.string.requests_open_body), checked = settings.openRequests,
            ) { on -> scope.launch { app.settings.update { it.copy(openRequests = on) } } }
        }
        Section(stringResource(R.string.invites)) {
            Text(stringResource(R.string.invites_body), style = MaterialTheme.typography.bodyMedium)
            val valid = requests.invites.filter { it.isValid(System.currentTimeMillis()) }
            for (invite in valid) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton({ onOpenInvite(invite) }, Modifier.weight(1f)) {
                        Text(stringResource(R.string.invite_until, dateTime(invite.expiresAt)), Modifier.fillMaxWidth())
                    }
                    TextButton({ scope.launch { messenger.revokeInvite(invite) } }) { Text(stringResource(R.string.invite_revoke)) }
                }
            }
            OutlinedButton(
                { scope.launch { messenger.createInvite()?.let(onOpenInvite) } },
                Modifier.fillMaxWidth(), enabled = valid.size < Requests.MAX_INVITES,
            ) { Text(stringResource(R.string.invite_create)) }
        }
        if (requests.blocked.isNotEmpty()) {
            Section(stringResource(R.string.blocked)) {
                for (sender in requests.blocked) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(sender.name, Modifier.weight(1f))
                        TextButton({ scope.launch { messenger.unblock(sender.id) } }) { Text(stringResource(R.string.unblock)) }
                    }
                }
            }
        }
    }

private fun sameName(one: String, other: String) = one.trim().equals(other.trim(), ignoreCase = true)

@Composable
private fun RequestCard(
    request: ContactRequest, namesake: Contact?, onAccept: () -> Unit, onDecline: () -> Unit, onBlock: () -> Unit,
) = Section {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        AvatarImage(null, request.name, request.id, 48.dp)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(request.name, style = MaterialTheme.typography.titleMedium)
            Label(stringResource(if (request.invited) R.string.invited else R.string.unverified), positive = request.invited)
        }
    }
    if (request.note.isNotBlank()) Text(request.note)
    if (namesake != null) {
        Text(stringResource(R.string.request_same_name, namesake.displayName), color = MaterialTheme.colorScheme.error)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onAccept) { Text(stringResource(R.string.request_accept)) }
        OutlinedButton(onDecline) { Text(stringResource(R.string.request_decline)) }
        TextButton(onBlock) { Text(stringResource(R.string.request_block), color = MaterialTheme.colorScheme.error) }
    }
}

/** A word about a person, in a small box. */
@Composable
internal fun Label(text: String, positive: Boolean) = Surface(
    color = if (positive) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
    shape = MaterialTheme.shapes.small,
) { Text(text, Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelMedium) }

@Composable
private fun dateTime(time: Long): String =
    DateUtils.formatDateTime(LocalContext.current, time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_ALL)

@Composable
fun InviteScreen(app: AppState.Running, token: String, onBack: () -> Unit) =
    ScrollingPage(stringResource(R.string.invites), onBack) {
        val scope = rememberCoroutineScope()
        val requests by app.requests.requests.collectAsStateWithLifecycle()
        val code by remember { app.messenger.contactCode(includeLocation = false) }.collectAsStateWithLifecycle(null)
        val invite = requests.invites.find { it.token == token && it.isValid(System.currentTimeMillis()) }
        if (invite == null) {
            Text(stringResource(R.string.invite_over), style = MaterialTheme.typography.titleMedium)
            return@ScrollingPage
        }
        Text(stringResource(R.string.invites_body))
        code?.let { CodeCard(it.copy(invite = token)) }
        Text(stringResource(R.string.invite_until, dateTime(invite.expiresAt)), style = MaterialTheme.typography.titleMedium)
        OutlinedButton({ scope.launch { app.messenger.revokeInvite(invite) } }, Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.invite_revoke))
        }
    }

/** Two ways to make sure that a contact's keys are theirs: a number to compare, or their code to scan. */
@Composable
fun VerifyScreen(app: AppState.Running, contact: Contact, onBack: () -> Unit) =
    ScrollingPage(stringResource(R.string.verify_title), onBack) {
        val scope = rememberCoroutineScope()
        val messenger: Messenger = app.messenger
        val number = remember(contact.id) { SafetyNumber.of(app.profile.identity.fingerprint, contact.fingerprint) }
        val scan = rememberScanner { code -> scope.launch { messenger.verify(contact.id, code) } }
        if (contact.keyAlert) KeyAlert(contact)
        Text(stringResource(R.string.verify_body, contact.displayName))
        Section(stringResource(R.string.safety_number)) {
            Text(
                number.chunked(4).joinToString("\n") { it.joinToString("  ") }, Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleLarge.merge(LeftToRight), fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center,
            )
        }
        if (contact.verified) {
            Label(stringResource(R.string.verified), positive = true)
            OutlinedButton({ scope.launch { messenger.setVerified(contact.id, false) } }, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.mark_unverified))
            }
        } else {
            Button({ scope.launch { messenger.setVerified(contact.id, true) } }, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.mark_verified))
            }
            OutlinedButton(scan, Modifier.fillMaxWidth()) { Text(stringResource(R.string.verify_scan)) }
        }
    }

@Composable
internal fun KeyAlert(contact: Contact) = Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
    Text(stringResource(R.string.key_alert, contact.displayName), Modifier.padding(16.dp, 8.dp), style = MaterialTheme.typography.bodyMedium)
}

/** Another session can mean a new installation, or someone else with the contact's keys. */
@Composable
internal fun RenewalAlert(messenger: Messenger, contact: Contact) =
    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, modifier = Modifier.fillMaxWidth()) {
        val scope = rememberCoroutineScope()
        Column(Modifier.padding(16.dp, 8.dp)) {
            Text(stringResource(R.string.session_renewed, contact.displayName), style = MaterialTheme.typography.bodyMedium)
            TextButton({ scope.launch { messenger.dismissRenewal(contact.id) } }, Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.understood))
            }
        }
    }

/** The times a chat can keep its messages for, in seconds. */
internal val EXPIRY_CHOICES = listOf(5L * 60, 60L * 60, 24L * 60 * 60, 7L * 24 * 60 * 60)

@Composable
internal fun expiryLabel(seconds: Long): String = when (seconds) {
    60L * 60 -> stringResource(R.string.expiry_hour)
    24L * 60 * 60 -> stringResource(R.string.expiry_day)
    7L * 24 * 60 * 60 -> stringResource(R.string.expiry_week)
    else -> stringResource(R.string.expiry_minutes, (seconds / 60).toInt())
}
