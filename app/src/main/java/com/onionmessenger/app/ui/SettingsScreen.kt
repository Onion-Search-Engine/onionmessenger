package com.onionmessenger.app.ui

import androidx.compose.material3.IconButton
import com.onionmessenger.app.contacts.Contact
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.AppLanguage
import com.onionmessenger.app.AppState
import com.onionmessenger.app.R
import com.onionmessenger.app.files.FileStore
import com.onionmessenger.app.files.SendSize
import com.onionmessenger.app.settings.BridgeMode
import com.onionmessenger.app.storage.AppLock
import com.onionmessenger.app.settings.Settings
import com.onionmessenger.app.transport.BluetoothTransport
import com.onionmessenger.app.transport.BridgeLine
import com.onionmessenger.app.transport.DirectTransport
import com.onionmessenger.app.transport.TransportState
import kotlinx.coroutines.launch

/** A menu. Each entry shows its current value, so most questions are answered without opening it. */
@Composable
fun SettingsScreen(app: AppState.Running, lock: AppLock, tabs: @Composable () -> Unit, onOpen: (String) -> Unit) =
    ScrollingPage(stringResource(R.string.settings), onBack = null, bottomBar = tabs) {
        val settings by app.settings.settings.collectAsStateWithLifecycle()
        val avatar by app.profile.avatar.collectAsStateWithLifecycle()
        val name by app.profile.name.collectAsStateWithLifecycle()
        Card(
            { onOpen(PROFILE) },
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Row(
                Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AvatarImage(avatar, name, app.profile.identity.fingerprint.hex, 64.dp)
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.profile_body), style = MaterialTheme.typography.bodyMedium)
                }
                SmallIcon(R.drawable.ic_next)
            }
        }
        val enabled = app.transports.forDisplay().filter { settings.isEnabled(it.scheme) }.map { transportName(it.scheme) }
        MenuRow(
            R.drawable.ic_connection, stringResource(R.string.connections),
            if (enabled.isEmpty()) stringResource(R.string.status_off) else enabled.joinToString(" · "),
        ) { onOpen(CONNECTIONS) }
        MenuRow(R.drawable.ic_bridge, stringResource(R.string.bridges), stringResource(settings.bridgeMode.label)) { onOpen(BRIDGES) }
        MenuRow(R.drawable.ic_connection, stringResource(R.string.check), stringResource(R.string.check_menu)) { onOpen(CHECK) }
        val lock by lock.options.collectAsStateWithLifecycle()
        MenuRow(R.drawable.ic_lock, stringResource(R.string.privacy), stringResource(if (lock.hasPassword) R.string.privacy_on else R.string.privacy_off)) {
            onOpen(PRIVACY)
        }
        MenuRow(
            R.drawable.ic_language, stringResource(R.string.language),
            AppLanguage.current(LocalContext.current)?.let(AppLanguage::nameOf) ?: stringResource(R.string.language_system),
        ) { onOpen(LANGUAGE) }
        MenuRow(
            R.drawable.ic_download, stringResource(R.string.data_downloads),
            stringResource(sizeLabel(SendSize.of(settings.sendSize))) + " · " + downloadLimit(settings.autoDownloadLimit),
        ) {
            onOpen(DOWNLOADS)
        }
        val requests by app.requests.requests.collectAsStateWithLifecycle()
        MenuRow(
            R.drawable.ic_person_add, stringResource(R.string.requests),
            stringResource(if (requests.pending.isEmpty()) R.string.requests_empty else R.string.request_new),
        ) { onOpen(REQUESTS) }
        MenuRow(R.drawable.ic_info, stringResource(R.string.guide), stringResource(R.string.guide_menu)) { onOpen(GUIDE) }
        MenuRow(R.drawable.ic_share, stringResource(R.string.share_app), stringResource(R.string.share_app_body)) { onOpen(SHARE_APP) }
        val updates by app.updates.collectAsStateWithLifecycle()
        MenuRow(
            R.drawable.ic_download, stringResource(R.string.updates),
            when {
                updates.newerThan(LocalContext.current) != null -> stringResource(R.string.update_available, updates.available!!.version)
                settings.checkUpdates -> stringResource(R.string.updates_on)
                else -> stringResource(R.string.status_off)
            },
        ) { onOpen(UPDATES) }
        MenuRow(
            R.drawable.ic_battery, stringResource(R.string.background),
            stringResource(if (rememberExempt()) R.string.background_allowed else R.string.background_restricted),
        ) { onOpen(BACKGROUND) }
        val change = app.rememberChange()
        Section {
            SwitchRow(
                stringResource(R.string.preview), stringResource(R.string.preview_body), checked = settings.notificationPreview,
            ) { on -> change { it.copy(notificationPreview = on) } }
        }
    }

private fun Settings.isEnabled(scheme: String) = when (scheme) {
    "tor" -> tor
    "i2p" -> i2p
    "lan" -> lan
    "bt" -> bluetooth
    else -> direct
}

internal val BridgeMode.label
    get() = when (this) {
        BridgeMode.NONE -> R.string.bridge_none
        BridgeMode.AUTO -> R.string.bridge_auto
        BridgeMode.OBFS4 -> R.string.bridge_obfs4
        BridgeMode.SNOWFLAKE -> R.string.bridge_snowflake
        BridgeMode.CUSTOM -> R.string.bridge_custom
    }

@Composable
internal fun AppState.Running.rememberChange(): ((Settings) -> Settings) -> Unit {
    val scope = rememberCoroutineScope()
    return { edit -> scope.launch { settings.update(edit) } }
}

@Composable
fun ConnectionsScreen(app: AppState.Running, onBack: () -> Unit) = ScrollingPage(stringResource(R.string.connections), onBack) {
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val change = app.rememberChange()
    val askBluetooth = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it }) change { it.copy(bluetooth = true) }
    }
    for (transport in app.transports.forDisplay()) {
        val state by transport.state.collectAsStateWithLifecycle()
        val enabled = settings.isEnabled(transport.scheme)
        val description = when (transport.scheme) {
            "tor" -> R.string.tor_body
            "i2p" -> R.string.i2p_body
            "lan" -> R.string.lan_body
            "bt" -> R.string.bt_body
            else -> R.string.ip_body
        }
        Section {
            SwitchRow(
                title = transportName(transport.scheme),
                description = stringResource(description),
                status = transportStatus(state).takeIf { enabled },
                checked = enabled,
            ) { on ->
                when (transport.scheme) {
                    "tor" -> change { it.copy(tor = on) }
                    "i2p" -> change { it.copy(i2p = on) }
                    "lan" -> change { it.copy(lan = on) }
                    "bt" -> if (on && state != TransportState.Unsupported && !BluetoothTransport.hasPermissions(context)) {
                        askBluetooth.launch(BluetoothTransport.PERMISSIONS)
                    } else {
                        change { it.copy(bluetooth = on) }
                    }
                    else -> change { it.copy(direct = on) }
                }
            }
            if (transport.scheme == DirectTransport.SCHEME && enabled) DirectOptions(settings, change)
        }
    }
}

@Composable
fun BridgesScreen(app: AppState.Running, contacts: List<Contact>, onBack: () -> Unit) = ScrollingPage(stringResource(R.string.bridges), onBack) {
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    BridgeOptions(settings, app.rememberChange())
    Section(stringResource(R.string.bridges_share)) { ShareBridges(app, contacts) }
}

@Composable
fun LanguageScreen(onBack: () -> Unit) = ScrollingPage(stringResource(R.string.language), onBack) {
    val activity = LocalActivity.current
    val language = AppLanguage.current(LocalContext.current)
    Section {
        ChoiceRow(stringResource(R.string.language_system), language == null) { activity?.let { AppLanguage.choose(it, null) } }
        AppLanguage.SUPPORTED.forEach { tag ->
            ChoiceRow(AppLanguage.nameOf(tag), language == tag) { activity?.let { AppLanguage.choose(it, tag) } }
        }
    }
}

@Composable
fun DownloadsScreen(app: AppState.Running, onBack: () -> Unit) = ScrollingPage(stringResource(R.string.data_downloads), onBack) {
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val change = app.rememberChange()
    Section(stringResource(R.string.send_size)) {
        for (size in SendSize.entries) {
            ChoiceRow(stringResource(sizeLabel(size)), SendSize.of(settings.sendSize) == size, stringResource(sizeBody(size))) {
                change { it.copy(sendSize = size.name) }
            }
        }
    }
    Section(stringResource(R.string.auto_download)) {
        Text(stringResource(R.string.auto_download_body))
        for (limit in listOf(0, 1_000_000, 10_000_000, FileStore.MAX_SIZE)) {
            ChoiceRow(downloadLimit(limit), settings.autoDownloadLimit == limit) { change { it.copy(autoDownloadLimit = limit) } }
        }
    }
}

internal fun sizeLabel(size: SendSize) = when (size) {
    SendSize.NORMAL -> R.string.send_normal
    SendSize.SAVE_DATA -> R.string.data_saver
    SendSize.MINIMUM -> R.string.send_minimum
    SendSize.ORIGINAL -> R.string.send_original_level
}

private fun sizeBody(size: SendSize) = when (size) {
    SendSize.NORMAL -> R.string.send_normal_body
    SendSize.SAVE_DATA -> R.string.data_saver_body
    SendSize.MINIMUM -> R.string.send_minimum_body
    SendSize.ORIGINAL -> R.string.send_original_body
}

@Composable
private fun downloadLimit(limit: Long) =
    if (limit == 0L) stringResource(R.string.never) else stringResource(R.string.up_to, fileSize(limit))

@Composable
private fun DirectOptions(settings: Settings, change: ((Settings) -> Settings) -> Unit) {
    var host by rememberSaveable { mutableStateOf(settings.directHost) }
    var port by rememberSaveable { mutableStateOf(settings.directPort.toString()) }
    val portNumber = port.toIntOrNull()?.takeIf { it in 1024..65535 }
    val hostValid = host.isBlank() || portNumber != null &&
        DirectTransport.parse(DirectTransport.format(host.trim(), portNumber)) != null
    OutlinedTextField(
        port, { port = it },
        label = { Text(stringResource(R.string.ip_port)) },
        isError = portNumber == null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        host, { host = it },
        label = { Text(stringResource(R.string.ip_host)) },
        supportingText = { Text(stringResource(R.string.ip_host_help, port)) },
        isError = !hostValid,
        singleLine = true,
        keyboardOptions = CodeKeyboard,
        textStyle = LeftToRight,
        modifier = Modifier.fillMaxWidth(),
    )
    Button(
        onClick = { change { it.copy(directHost = host.trim(), directPort = portNumber!!) } },
        enabled = portNumber != null && hostValid &&
            (host.trim() != settings.directHost || portNumber != settings.directPort),
    ) { Text(stringResource(R.string.save)) }
}

@Composable
private fun BridgeOptions(settings: Settings, change: ((Settings) -> Settings) -> Unit) {
    // "My own" takes effect only once valid lines are saved, so tor is never started without them.
    var selected by rememberSaveable { mutableStateOf(settings.bridgeMode) }
    var lines by rememberSaveable { mutableStateOf(settings.customBridges) }
    Text(stringResource(R.string.bridges_body))
    Section {
        for (mode in BridgeMode.entries) {
            ChoiceRow(stringResource(mode.label), selected == mode) {
                selected = mode
                if (mode != BridgeMode.CUSTOM) change { it.copy(bridgeMode = mode) }
            }
        }
    }
    if (selected == BridgeMode.AUTO) Text(stringResource(R.string.bridge_auto_body), style = MaterialTheme.typography.bodyMedium)
    if (selected == BridgeMode.CUSTOM) {
        val valid = runCatching { BridgeLine.parseAll(lines) }.getOrNull()?.isNotEmpty() == true
        val showError = lines.isNotBlank() && !valid
        OutlinedTextField(
            lines, { lines = it },
            label = { Text(stringResource(R.string.bridge_lines)) },
            supportingText = { Text(stringResource(if (showError) R.string.bridge_invalid else R.string.bridge_lines_help)) },
            trailingIcon = {
                val scan = rememberTextScanner { scanned -> bridgesIn(scanned)?.let { lines = it } }
                IconButton(scan) { SmallIcon(R.drawable.ic_qr, stringResource(R.string.bridges_scan)) }
            },
            isError = showError,
            maxLines = 8,
            keyboardOptions = CodeKeyboard,
            textStyle = LeftToRight,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { change { it.copy(bridgeMode = BridgeMode.CUSTOM, customBridges = lines) } },
            enabled = valid && (settings.bridgeMode != BridgeMode.CUSTOM || settings.customBridges != lines),
        ) { Text(stringResource(R.string.save)) }
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, body: String? = null, onSelect: () -> Unit) = Row(
    Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onSelect).padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    RadioButton(selected, onClick = null)
    Column(Modifier.padding(start = 12.dp)) {
        Text(label)
        if (body != null) Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
