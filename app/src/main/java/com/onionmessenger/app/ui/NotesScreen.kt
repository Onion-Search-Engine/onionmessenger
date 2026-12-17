package com.onionmessenger.app.ui

import android.text.format.DateUtils
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.R
import com.onionmessenger.app.messenger.Note
import com.onionmessenger.app.messenger.NotesStore
import kotlinx.coroutines.launch

/** Notes to oneself, like a chat that sends nothing. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NotesScreen(store: NotesStore, onBack: () -> Unit) {
    val notes by store.notes.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var field by rememberSaveable { mutableStateOf("") }
    var acting by remember { mutableStateOf<Note?>(null) }
    val list = rememberLazyListState()
    LaunchedEffect(notes.size) { if (notes.isNotEmpty()) list.scrollToItem(0) }
    Scaffold(topBar = { BackTopBar(onBack) { Text(stringResource(R.string.notes_self)) } }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            Text(
                stringResource(R.string.notes_self_body),
                Modifier.fillMaxWidth().padding(16.dp, 8.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                state = list,
                reverseLayout = true,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
            ) {
                items(notes.asReversed(), key = { it.id }) { note ->
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                        Surface(
                            shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.combinedClickable(
                                onLongClickLabel = stringResource(R.string.message_actions), onClick = {}, onLongClick = { acting = note },
                            ),
                        ) { Text(note.text, Modifier.padding(12.dp, 8.dp)) }
                        Text(
                            DateUtils.formatDateTime(context, note.writtenAt, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME),
                            Modifier.padding(horizontal = 8.dp),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            val tooLong = field.toByteArray().size > NotesStore.MAX_BYTES
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    field, { field = it }, Modifier.weight(1f),
                    placeholder = { Text(stringResource(R.string.notes_self_write)) },
                    shape = RoundedCornerShape(28.dp), maxLines = 6, isError = tooLong,
                )
                FilledIconButton(
                    {
                        val text = field.trim()
                        field = ""
                        scope.launch { store.add(text) }
                    },
                    enabled = field.isNotBlank() && !tooLong,
                    modifier = Modifier.size(52.dp),
                ) { SmallIcon(R.drawable.ic_add, stringResource(R.string.notes_self_add)) }
            }
        }
    }
    acting?.let { note ->
        AlertDialog(
            onDismissRequest = { acting = null },
            text = { Text(note.text, maxLines = 6) },
            confirmButton = {
                TextButton({ acting = null; clipboard.setText(AnnotatedString(note.text)) }) { Text(stringResource(R.string.copy)) }
            },
            dismissButton = {
                TextButton(
                    { acting = null; scope.launch { store.delete(note.id) } },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.delete_here)) }
            },
        )
    }
}
