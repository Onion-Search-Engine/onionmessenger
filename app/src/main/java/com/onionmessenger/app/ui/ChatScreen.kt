package com.onionmessenger.app.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.height
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.viewinterop.AndroidView
import androidx.emoji2.emojipicker.EmojiPickerView
import androidx.emoji2.emojipicker.RecentEmojiProvider
import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.runtime.remember
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.R
import com.onionmessenger.app.contacts.Contact
import com.onionmessenger.app.messenger.DeliveryIssue
import com.onionmessenger.app.messenger.FileState
import com.onionmessenger.app.messenger.Message
import com.onionmessenger.app.messenger.MessageStatus
import com.onionmessenger.app.messenger.Messenger
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    messenger: Messenger,
    contact: Contact,
    messages: List<Message>,
    onDetails: () -> Unit,
    onBack: () -> Unit,
    onUseBridges: (String) -> Unit,
) {
    val issues by messenger.deliveryIssues.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    // The message being answered, and the one whose actions are shown.
    var replyingId by rememberSaveable(contact.id) { mutableStateOf<String?>(null) }
    var actingOn by remember { mutableStateOf<Message?>(null) }
    val attaching = remember { Attaching() }
    val replying = replyingId?.let { id -> messages.find { it.id == id } }
    Scaffold(topBar = {
        val details = stringResource(R.string.contact_details)
        val call = rememberWithMicrophone { messenger.call(contact.id) }
        BackTopBar(onBack, actions = {
            IconButton(call) { SmallIcon(R.drawable.ic_call, stringResource(R.string.call)) }
            IconButton(onDetails) { SmallIcon(R.drawable.ic_info, details) }
        }) {
            Row(
                Modifier.fillMaxWidth().clickable(onClickLabel = details, onClick = onDetails),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AvatarImage(contact.shownAvatar, contact.displayName, contact.id, 40.dp)
                Column {
                    Text(contact.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!contact.verified) Label(stringResource(R.string.unverified), positive = false)
                    contact.expiry?.let {
                        Text(
                            stringResource(R.string.expiry_label, expiryLabel(it)),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            if (contact.keyAlert) KeyAlert(contact)
            if (contact.renewed != null) RenewalAlert(messenger, contact)
            if (contact.requestSent) {
                Banner(stringResource(R.string.request_waiting, contact.displayName))
            } else {
                issues[contact.id]?.let { DeliveryIssueBanner(it, contact.displayName) }
            }
            if (messages.isEmpty()) {
                Text(
                    stringResource(R.string.chat_empty, contact.displayName),
                    Modifier.fillMaxWidth().padding(32.dp), textAlign = TextAlign.Center,
                )
            }
            // Reversed, so the newest message stays in view above the keyboard.
            val newestFirst = messages.asReversed()
            val list = rememberLazyListState()
            val newest = newestFirst.firstOrNull()
            // A list stays with the message it shows, so a new one would be added out of sight. Go to it,
            // unless the user is reading older messages and it is not their own.
            LaunchedEffect(newest?.isOutgoing, newest?.id) {
                if (newest != null && (newest.isOutgoing || list.firstVisibleItemIndex <= 1)) list.scrollToItem(0)
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                state = list,
                reverseLayout = true,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
            ) {
                itemsIndexed(newestFirst, key = { _, it -> "${it.isOutgoing}:${it.id}" }) { index, message ->
                    Column {
                        val day = dayOf(message.sentAt)
                        val previous = newestFirst.getOrNull(index + 1)
                        if (previous == null || dayOf(previous.sentAt) != day) DayLabel(day)
                        if (message.call != null) CallLine(message) else MessageBubble(message, onActions = { actingOn = message }) {
                            Column {
                                message.replyTo?.let { quoted -> messages.find { it.id == quoted } }?.let {
                                    Quote(it, contact, Modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp))
                                }
                                message.file?.let { FileCard(messenger, contact, message, it) }
                                    ?: Text(message.text, Modifier.padding(12.dp, 8.dp))
                                if (message.file == null && !message.isOutgoing) bridgesIn(message.text)?.let { UseBridgesButton(it, onUseBridges) }
                            }
                        }
                    }
                }
            }
            Composer(
                attach = { AttachButton(messenger, contact, attaching) },
                onVoice = { attaching.voice = true }.takeIf { !attaching.preparing },
                quote = replying?.let { quoted ->
                    {
                        Row(Modifier.padding(start = 12.dp, top = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Quote(quoted, contact, Modifier.weight(1f))
                            IconButton({ replyingId = null }) { SmallIcon(R.drawable.ic_close, stringResource(R.string.reply_cancel)) }
                        }
                    }
                },
            ) {
                messenger.send(contact.id, it, replying)
                replyingId = null
            }
        }
    }
    actingOn?.let { message ->
        MessageActions(
            message,
            onReply = { replyingId = message.id },
            onDeleteHere = { scope.launch { messenger.deleteMessage(message) } },
            onDeleteForEveryone = { scope.launch { messenger.deleteForEveryone(message) } },
            onDismiss = { actingOn = null },
        )
    }
}

/** The message being answered, small. */
@Composable
private fun Quote(message: Message, contact: Contact, modifier: Modifier = Modifier) = Surface(
    color = MaterialTheme.colorScheme.surfaceVariant,
    shape = RoundedCornerShape(12.dp),
    modifier = modifier,
) {
    Column(Modifier.padding(10.dp, 6.dp)) {
        Text(
            if (message.isOutgoing) stringResource(R.string.reply_you) else contact.displayName,
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(message.preview, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MessageActions(
    message: Message,
    onReply: () -> Unit,
    onDeleteHere: () -> Unit,
    onDeleteForEveryone: () -> Unit,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var confirming by remember { mutableStateOf(false) }
    if (confirming) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.delete_everyone_title)) },
            text = { Text(stringResource(R.string.delete_everyone_body)) },
            confirmButton = {
                TextButton(
                    { onDismiss(); onDeleteForEveryone() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.delete_everyone)) }
            },
            dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column {
                ActionRow(stringResource(R.string.reply)) { onDismiss(); onReply() }
                if (message.file == null) ActionRow(stringResource(R.string.copy)) {
                    onDismiss()
                    clipboard.setText(AnnotatedString(message.text))
                }
                ActionRow(stringResource(R.string.delete_here)) { onDismiss(); onDeleteHere() }
                if (message.isOutgoing) ActionRow(stringResource(R.string.delete_everyone), danger = true) { confirming = true }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun ActionRow(label: String, danger: Boolean = false, onClick: () -> Unit) = Text(
    label,
    Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
    style = MaterialTheme.typography.bodyLarge,
    color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
)

@Composable
private fun DeliveryIssueBanner(issue: DeliveryIssue, name: String) {
    val text = when (issue) {
        DeliveryIssue.UNREACHABLE -> R.string.issue_unreachable
        DeliveryIssue.REJECTED -> R.string.issue_rejected
        DeliveryIssue.KEY_MISMATCH -> R.string.issue_key_mismatch
        DeliveryIssue.NO_SPACE -> R.string.issue_no_space
    }
    Banner(stringResource(text, name), severe = issue == DeliveryIssue.KEY_MISMATCH)
}

@Composable
private fun Banner(text: String, severe: Boolean = false) = Surface(
    color = if (severe) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
    modifier = Modifier.fillMaxWidth(),
) { Text(text, Modifier.padding(16.dp, 8.dp), style = MaterialTheme.typography.bodyMedium) }

@Composable
private fun dayOf(time: Long): String = DateUtils.formatDateTime(
    LocalContext.current, time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_WEEKDAY,
)

@Composable
private fun DayLabel(day: String) = Text(
    day, Modifier.fillMaxWidth().padding(vertical = 12.dp), textAlign = TextAlign.Center,
    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
)

/** A call, in the middle of the chat: who called, and how long it lasted or why it did not happen. */
@Composable
private fun CallLine(message: Message) = Row(
    Modifier.fillMaxWidth().padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
) {
    val time = DateUtils.formatDateTime(LocalContext.current, message.sentAt, DateUtils.FORMAT_SHOW_TIME)
    val missed = !message.isOutgoing && message.call?.seconds == 0L
    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(R.drawable.ic_call), null, Modifier.size(16.dp),
                tint = if (missed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(8.dp))
            Text("${callLine(message)} · $time", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MessageBubble(message: Message, onActions: () -> Unit, content: @Composable () -> Unit) = Column(
    Modifier.fillMaxWidth(),
    horizontalAlignment = if (message.isOutgoing) Alignment.End else Alignment.Start,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        // The flatter corner points at whoever wrote it.
        shape = if (message.isOutgoing) RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp) else RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp),
        color = if (message.isOutgoing) colors.primaryContainer else colors.surfaceContainerHigh,
        modifier = Modifier.widthIn(max = 320.dp).combinedClickable(
            onClickLabel = null, onLongClickLabel = stringResource(R.string.message_actions), onClick = {}, onLongClick = onActions,
        ),
        content = content,
    )
    val time = DateUtils.formatDateTime(
        LocalContext.current, message.sentAt, DateUtils.FORMAT_SHOW_TIME,
    )
    val status = when (message.status) {
        MessageStatus.QUEUED -> stringResource(R.string.status_queued)
        MessageStatus.DELIVERED -> when (message.file?.state) {
            null, FileState.DONE -> stringResource(R.string.status_delivered)
            FileState.GONE -> null
            else -> stringResource(R.string.file_waiting)
        }
        MessageStatus.RECEIVED -> null
    }
    Text(
        listOfNotNull(time, status).joinToString(" · "),
        Modifier.padding(horizontal = 8.dp),
        style = MaterialTheme.typography.labelSmall,
        color = colors.onSurfaceVariant,
    )
}

/** Emoji picked lately, in memory only: the picker would otherwise store them unencrypted. */
private object RecentEmoji : RecentEmojiProvider {
    private val recent = ArrayDeque<String>()

    override fun recordSelection(emoji: String) = synchronized(recent) {
        recent.remove(emoji)
        recent.addFirst(emoji)
        while (recent.size > 24) recent.removeLast()
    }

    override suspend fun getRecentEmojiList(): List<String> = synchronized(recent) { recent.toList() }
}

@Composable
private fun Composer(
    attach: @Composable () -> Unit,
    /** Null while something else is being made ready to send. */
    onVoice: (() -> Unit)?,
    quote: (@Composable () -> Unit)?,
    onSend: suspend (String) -> Unit,
) {
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    var emoji by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val text = field.text
    val tooLong = text.toByteArray().size > Messenger.MAX_TEXT_BYTES
    // The picker takes the place of the keyboard, and the back button closes it as it would the keyboard.
    BackHandler(enabled = emoji) { emoji = false }
    Column {
        quote?.invoke()
        Row(
            Modifier.padding(start = 4.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            attach()
            OutlinedTextField(
                value = field,
                onValueChange = { field = it },
                placeholder = { Text(stringResource(R.string.message_label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                shape = RoundedCornerShape(28.dp),
                isError = tooLong,
                supportingText = if (tooLong) { { Text(stringResource(R.string.message_too_long)) } } else null,
                leadingIcon = {
                    IconButton({
                        if (emoji) keyboard?.show() else keyboard?.hide()
                        emoji = !emoji
                    }) {
                        if (emoji) SmallIcon(R.drawable.ic_keyboard, stringResource(R.string.keyboard))
                        else SmallIcon(R.drawable.ic_emoji, stringResource(R.string.emoji))
                    }
                },
                maxLines = 5,
                modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused && emoji) keyboard?.hide() },
            )
            // The microphone, until there is something to send.
            if (text.isBlank()) {
                FilledIconButton({ onVoice?.invoke() }, Modifier.size(52.dp), enabled = onVoice != null) {
                    SmallIcon(R.drawable.ic_mic, stringResource(R.string.voice_title))
                }
            } else {
                FilledIconButton(
                    onClick = {
                        val message = text.trim()
                        field = TextFieldValue()
                        scope.launch { onSend(message) }
                    },
                    enabled = !tooLong,
                    modifier = Modifier.size(52.dp),
                ) { SmallIcon(R.drawable.ic_send, stringResource(R.string.send)) }
            }
        }
        if (emoji) {
            AndroidView(
                factory = { context ->
                    EmojiPickerView(context).apply {
                        setRecentEmojiProvider(RecentEmoji)
                        emojiGridColumns = 8
                    }
                },
                update = { view ->
                    view.setOnEmojiPickedListener { picked ->
                        field = field.inserting(picked.emoji)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(300.dp),
            )
        }
    }
}

/** Puts [insert] in place of the selection, with the cursor after it. */
private fun TextFieldValue.inserting(insert: String): TextFieldValue {
    val start = minOf(selection.start, selection.end)
    val end = maxOf(selection.start, selection.end)
    val updated = text.replaceRange(start, end, insert)
    return TextFieldValue(updated, TextRange(start + insert.length))
}
