package com.onionmessenger.app.ui

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.AppState
import com.onionmessenger.app.MessageNotifier
import com.onionmessenger.app.OnionMessengerApp
import com.onionmessenger.app.R
import com.onionmessenger.app.contacts.Contact
import com.onionmessenger.app.messenger.Conversations
import com.onionmessenger.app.messenger.Message
import com.onionmessenger.app.transport.Transport
import com.onionmessenger.app.transport.TransportState
import com.onionmessenger.app.settings.BridgeMode
import kotlinx.coroutines.launch

// Tabs
private const val CHATS = "chats"
private const val MY_CODE = "my-code"
private const val SETTINGS = "settings"

// One step below a tab, or two
private const val ADD_CONTACT = "add-contact"
private const val NOTES = "notes"
internal const val PROFILE = "profile"
private const val BACKUP = "backup"
internal const val CONNECTIONS = "connections"
internal const val BRIDGES = "bridges"
private const val BRIDGES_FROM_CHATS = "bridges-chats"
internal const val LANGUAGE = "language"
internal const val DOWNLOADS = "downloads"
internal const val BACKGROUND = "background"
internal const val PRIVACY = "privacy"
internal const val SHARE_APP = "share-app"
internal const val UPDATES = "updates"
internal const val CHECK = "check"
internal const val GUIDE = "guide"
private const val BACKGROUND_GUIDE = "background-guide"
internal const val REQUESTS = "requests"
private const val REQUESTS_FROM_CHATS = "new-requests"
private const val INVITE = "invite:"
private const val VERIFY = "verify:"
private const val CHAT = "chat:"
private const val DETAILS = "details:"

/** Navigation between the screens. Back goes up one step, and from the other tabs to the chats. */
@Composable
fun MessengerScreens(app: OnionMessengerApp, running: AppState.Running, online: Boolean) {
    var screen by rememberSaveable { mutableStateOf(if (running.showBackgroundGuide) BACKGROUND_GUIDE else CHATS) }
    val stored by running.store.conversations.collectAsStateWithLifecycle()
    val revealed by app.revealedChats.collectAsStateWithLifecycle()
    // Hidden chats are left out everywhere, their unread messages included, unless their code was given.
    val conversations = stored.copy(contacts = stored.contacts.filter { it.hidden == null || it.hidden == revealed })
    val parent = when {
        screen.startsWith(DETAILS) -> CHAT + screen.removePrefix(DETAILS)
        screen.startsWith(VERIFY) -> DETAILS + screen.removePrefix(VERIFY)
        screen.startsWith(INVITE) -> REQUESTS
        screen == BACKUP -> PROFILE
        screen in listOf(PROFILE, CONNECTIONS, BRIDGES, LANGUAGE, DOWNLOADS, BACKGROUND, REQUESTS, PRIVACY, SHARE_APP, UPDATES, CHECK, GUIDE) -> SETTINGS
        else -> CHATS
    }
    val back = { screen = parent }
    val scope = rememberCoroutineScope()
    val requested by app.requestedChat.collectAsStateWithLifecycle()
    LaunchedEffect(requested) {
        requested?.let {
            if (it == MessageNotifier.UPDATES_SCREEN) screen = UPDATES
            else if (conversations.contact(it) != null) screen = CHAT + it
            app.requestedChat.value = null
        }
    }
    BackHandler(enabled = screen != CHATS, onBack = back)

    val requests by running.requests.requests.collectAsStateWithLifecycle()
    val unread = conversations.contacts.sumOf { it.unread } + requests.pending.size
    val tabs = @Composable { Tabs(screen, unread) { screen = it } }
    val chatContact = screen.takeIf { it.startsWith(CHAT) }?.let { conversations.contact(it.removePrefix(CHAT)) }
    val detailsContact = screen.takeIf { it.startsWith(DETAILS) }?.let { conversations.contact(it.removePrefix(DETAILS)) }

    val verifyContact = screen.takeIf { it.startsWith(VERIFY) }?.let { conversations.contact(it.removePrefix(VERIFY)) }

    when {
        chatContact != null -> {
            LaunchedEffect(chatContact.id, chatContact.unread) {
                if (chatContact.unread > 0) running.messenger.markRead(chatContact.id)
            }
            OnScreen(app, chatContact.id)
            ChatScreen(
                running.messenger, chatContact, conversations.messagesWith(chatContact.id),
                onDetails = { screen = DETAILS + chatContact.id }, onBack = back,
                onUseBridges = { lines ->
                    scope.launch { running.settings.update { it.copy(bridgeMode = BridgeMode.CUSTOM, customBridges = lines) } }
                    screen = BRIDGES
                },
            )
        }
        detailsContact != null -> ContactScreen(
            running.messenger, detailsContact, onBack = back, onVerify = { screen = VERIFY + detailsContact.id },
            onRemove = {
                screen = CHATS
                scope.launch { running.messenger.removeContact(detailsContact.id) }
            },
            // Out of sight at once, and not on show again until the code is given.
            onHidden = {
                app.revealedChats.value = null
                screen = CHATS
            },
        )
        verifyContact != null -> VerifyScreen(running, verifyContact, back)
        screen == REQUESTS || screen == REQUESTS_FROM_CHATS -> {
            OnScreen(app, MessageNotifier.REQUESTS)
            RequestsScreen(running, onOpenChat = { screen = CHAT + it }, onOpenInvite = { screen = INVITE + it.token }, onBack = back)
        }
        screen.startsWith(INVITE) -> InviteScreen(running, screen.removePrefix(INVITE), back)
        screen == MY_CODE -> MyCodeScreen(running, tabs)
        screen == SETTINGS -> SettingsScreen(running, app.lock, tabs, onOpen = { screen = it })
        screen == PROFILE -> ProfileScreen(running.profile, onBackup = { screen = BACKUP }, onBack = back)
        screen == BACKUP -> BackupScreen(app, back)
        screen == CONNECTIONS -> ConnectionsScreen(running, back)
        screen == BRIDGES || screen == BRIDGES_FROM_CHATS -> BridgesScreen(running, conversations.contacts, back)
        screen == LANGUAGE -> LanguageScreen(back)
        screen == UPDATES -> UpdatesScreen(running, back)
        screen == SHARE_APP -> ShareAppScreen(running, conversations.contacts, back)
        screen == PRIVACY -> PrivacyScreen(app, running, stored.contacts.filter { it.hidden == null }, onShowChats = { screen = CHATS }, onBack = back)
        screen == DOWNLOADS -> DownloadsScreen(running, back)
        screen == BACKGROUND -> BackgroundScreen(back)
        screen == BACKGROUND_GUIDE -> {
            LaunchedEffect(Unit) { app.backgroundGuideShown() }
            BackgroundScreen(back, onContinue = back)
        }
        screen == NOTES -> NotesScreen(running.notes, onBack = back)
        screen == CHECK -> ConnectionCheckScreen(running, onBridges = { screen = BRIDGES }, onBackground = { screen = BACKGROUND }, onBack = back)
        screen == GUIDE -> GuideScreen(onBack = back)
        screen == ADD_CONTACT -> AddContactScreen(
            messenger = running.messenger,
            supportedSchemes = running.transports.map { it.scheme }.toSet(),
            onAdded = { screen = CHAT + it },
            onBack = back,
        )
        else -> {
            OnScreen(app, MessageNotifier.ALL_CHATS)
            ChatsScreen(
                running, conversations, requests.pending.size, online, tabs,
                onRequests = { screen = REQUESTS_FROM_CHATS },
                onConnect = app::connect,
                onAddContact = { screen = ADD_CONTACT },
                onOpenChat = { screen = CHAT + it },
                onNotes = { screen = NOTES },
                onBridges = { screen = BRIDGES_FROM_CHATS },
                hiddenShown = revealed != null && conversations.contacts.any { it.hidden != null },
                onHideAgain = { app.revealedChats.value = null },
            )
        }
    }
    // Hidden chats stay hidden: a call from one rings unseen, and the caller hears no answer.
    CallOverlay(running.messenger, conversations.contacts)
}

/** Holds back notifications for [chat] while the user is looking at it. */
@Composable
private fun OnScreen(app: OnionMessengerApp, chat: String) = LifecycleStartEffect(chat) {
    app.visibleChat.value = chat
    onStopOrDispose { app.visibleChat.value = null }
}

@Composable
private fun Tabs(selected: String, unread: Int, onSelect: (String) -> Unit) = NavigationBar {
    for ((tab, icon, label) in listOf(
        Triple(CHATS, R.drawable.ic_chat, R.string.chats),
        Triple(MY_CODE, R.drawable.ic_qr, R.string.my_code),
        Triple(SETTINGS, R.drawable.ic_settings, R.string.settings),
    )) {
        NavigationBarItem(
            selected = selected == tab,
            onClick = { onSelect(tab) },
            icon = {
                Box {
                    SmallIcon(icon)
                    if (tab == CHATS && unread > 0) {
                        Badge(Modifier.align(Alignment.TopEnd).padding(start = 14.dp)) { Text("$unread") }
                    }
                }
            },
            label = { Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        )
    }
}

@Composable
private fun ChatsScreen(
    app: AppState.Running,
    conversations: Conversations,
    requests: Int,
    online: Boolean,
    tabs: @Composable () -> Unit,
    onRequests: () -> Unit,
    onConnect: () -> Unit,
    onAddContact: () -> Unit,
    onOpenChat: (String) -> Unit,
    onNotes: () -> Unit,
    onBridges: () -> Unit,
    hiddenShown: Boolean,
    onHideAgain: () -> Unit,
) = Scaffold(
    topBar = {
        BackTopBar(onBack = null, actions = {
            IconButton(onNotes) { SmallIcon(R.drawable.ic_note, stringResource(R.string.notes_self)) }
        }) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.logo), null, Modifier.size(40.dp))
                Text(stringResource(R.string.app_name), fontWeight = FontWeight.SemiBold)
            }
        }
    },
    bottomBar = tabs,
    floatingActionButton = {
        ExtendedFloatingActionButton(
            text = { Text(stringResource(R.string.add_contact)) },
            // Read out instead of the text, which this component hides from screen readers.
            icon = { SmallIcon(R.drawable.ic_add, stringResource(R.string.add_contact)) },
            onClick = onAddContact,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        )
    },
) { padding ->
    Column(Modifier.padding(padding)) {
        ConnectionStatus(app.transports, online, onConnect)
        if (online) TorHint(app, onBridges)
        if (requests > 0) RequestsRow(requests, onRequests)
        if (hiddenShown) {
            ListItem(
                leadingContent = { SmallIcon(R.drawable.ic_lock) },
                headlineContent = { Text(stringResource(R.string.hidden_shown)) },
                trailingContent = { TextButton(onHideAgain) { Text(stringResource(R.string.hidden_hide_again)) } },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            )
        }
        if (conversations.contacts.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(painterResource(R.drawable.logo), null, Modifier.size(140.dp))
                Text(stringResource(R.string.contacts_empty_title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.contacts_empty_body), textAlign = TextAlign.Center)
            }
        }
        val latest = conversations.messages.associateBy { it.contactId }
        LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
            items(conversations.contacts.sortedByDescending { latest[it.id]?.sentAt ?: 0 }, key = { it.id }) {
                ContactRow(it, latest[it.id]) { onOpenChat(it.id) }
            }
        }
    }
}

@Composable
private fun RequestsRow(count: Int, onClick: () -> Unit) = ListItem(
    leadingContent = { SmallIcon(R.drawable.ic_person_add) },
    headlineContent = { Text(stringResource(R.string.requests), fontWeight = FontWeight.Bold) },
    trailingContent = {
        Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) { Text("$count") }
    },
    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier.clickable(onClick = onClick),
)

@Composable
private fun ContactRow(contact: Contact, last: Message?, onClick: () -> Unit) = ListItem(
    leadingContent = { AvatarImage(contact.shownAvatar, contact.displayName, contact.id, 48.dp) },
    headlineContent = {
        Text(
            contact.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis,
            fontWeight = if (contact.unread > 0) FontWeight.Bold else FontWeight.Medium,
        )
    },
    supportingContent = {
        Text(
            when {
                last == null -> stringResource(R.string.no_messages)
                last.call != null -> "📞 " + callLine(last)
                last.isOutgoing -> stringResource(R.string.message_from_me, last.preview)
                else -> last.preview
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    },
    trailingContent = {
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (last != null) Text(shortTime(last.sentAt), style = MaterialTheme.typography.labelMedium)
            if (contact.unread > 0) {
                Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                    Text("${contact.unread}")
                }
            }
        }
    },
    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
    modifier = Modifier.clickable(onClick = onClick),
)

/** The time for today, the date for earlier. */
@Composable
private fun shortTime(time: Long): String = DateUtils.formatDateTime(
    LocalContext.current, time,
    if (DateUtils.isToday(time)) DateUtils.FORMAT_SHOW_TIME else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_ALL,
)

/** Shown when Tor keeps connecting without success, as where it is blocked: points to bridges. */
@Composable
private fun TorHint(app: AppState.Running, onBridges: () -> Unit) {
    val stalled by app.torStalled.collectAsStateWithLifecycle()
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    if (!stalled || !settings.tor) return
    val scope = rememberCoroutineScope()
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(Modifier.padding(16.dp, 12.dp, 16.dp, 4.dp)) {
            Text(stringResource(R.string.tor_stalled), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(
                    when (settings.bridgeMode) {
                        BridgeMode.NONE -> R.string.tor_stalled_none
                        BridgeMode.AUTO -> R.string.tor_stalled_auto
                        else -> R.string.tor_stalled_other
                    },
                ),
                Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (settings.bridgeMode != BridgeMode.AUTO) {
                    TextButton({ scope.launch { app.settings.update { it.copy(bridgeMode = BridgeMode.AUTO) } } }) {
                        Text(stringResource(R.string.bridge_use_auto))
                    }
                }
                TextButton(onBridges) { Text(stringResource(R.string.bridges)) }
            }
        }
    }
}

/** A chip for each transport that is switched on, or a way back online. */
@Composable
private fun ConnectionStatus(transports: List<Transport>, online: Boolean, onConnect: () -> Unit) {
    if (!online) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.offline), Modifier.weight(1f))
                TextButton(onConnect) { Text(stringResource(R.string.connect)) }
            }
        }
        return
    }
    val active = transports.forDisplay()
        .map { it.scheme to it.state.collectAsStateWithLifecycle().value }
        .filter { (_, state) -> state != TransportState.Stopped }
    if (active.isEmpty()) {
        Text(stringResource(R.string.all_off), Modifier.padding(16.dp, 8.dp), style = MaterialTheme.typography.bodyMedium)
    }
    FlowRow(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        active.forEach { (scheme, state) -> StatusChip(transportName(scheme), state) }
    }
}

@Composable
private fun StatusChip(name: String, state: TransportState) {
    val colors = MaterialTheme.colorScheme
    val status = transportStatus(state)
    val ready = state == TransportState.Ready
    val dot = when (state) {
        TransportState.Ready -> colors.secondary
        is TransportState.Starting, TransportState.NoNetwork -> colors.outline
        else -> colors.error
    }
    Surface(
        color = if (ready) colors.secondaryContainer else colors.surfaceContainerHigh,
        shape = CircleShape,
        modifier = Modifier.semantics(mergeDescendants = true) { stateDescription = status },
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
            // Colour alone must not carry a problem.
            Text(if (ready) name else "$name · $status", style = MaterialTheme.typography.labelLarge)
        }
    }
}
