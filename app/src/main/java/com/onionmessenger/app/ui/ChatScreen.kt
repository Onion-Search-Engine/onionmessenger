package com.onionmessenger.app.ui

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
    Scaffold(topBar = {
        val details = stringResource(R.string.contact_details)
        BackTopBar(onBack, actions = { IconButton(onDetails) { SmallIcon(R.drawable.ic_info, details) } }) {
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
                        MessageBubble(message) {
                            message.file?.let { FileCard(messenger, contact, message, it) } ?: Column {
                                Text(message.text, Modifier.padding(12.dp, 8.dp))
                                if (!message.isOutgoing) bridgesIn(message.text)?.let { UseBridgesButton(it, onUseBridges) }
                            }
                        }
                    }
                }
            }
            Composer(attach = { AttachButton(messenger, contact) }) { messenger.send(contact.id, it) }
        }
    }
}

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

@Composable
private fun MessageBubble(message: Message, content: @Composable () -> Unit) = Column(
    Modifier.fillMaxWidth(),
    horizontalAlignment = if (message.isOutgoing) Alignment.End else Alignment.Start,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        // The flatter corner points at whoever wrote it.
        shape = if (message.isOutgoing) RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp) else RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp),
        color = if (message.isOutgoing) colors.primaryContainer else colors.surfaceContainerHigh,
        modifier = Modifier.widthIn(max = 320.dp),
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
private fun Composer(attach: @Composable () -> Unit, onSend: suspend (String) -> Unit) {
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    var emoji by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val text = field.text
    val tooLong = text.toByteArray().size > Messenger.MAX_TEXT_BYTES
    // The picker takes the place of the keyboard, and the back button closes it as it would the keyboard.
    BackHandler(enabled = emoji) { emoji = false }
    Column {
        Row(
            Modifier.padding(start = 4.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            attach()
            OutlinedTextField(
                value = field,
                onValueChange = { field = it },
                placeholder = { Text(stringResource(R.string.message_label)) },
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
            FilledIconButton(
                onClick = {
                    val message = text.trim()
                    field = TextFieldValue()
                    scope.launch { onSend(message) }
                },
                enabled = text.isNotBlank() && !tooLong,
                modifier = Modifier.size(52.dp),
            ) { SmallIcon(R.drawable.ic_send, stringResource(R.string.send)) }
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
