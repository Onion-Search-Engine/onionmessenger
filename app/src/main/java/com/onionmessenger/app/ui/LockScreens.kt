package com.onionmessenger.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.messenger.Messenger
import com.onionmessenger.app.AppState
import com.onionmessenger.app.Disguise
import com.onionmessenger.app.contacts.Contact
import com.onionmessenger.app.settings.Farewell
import com.onionmessenger.app.OnionMessengerApp
import com.onionmessenger.app.OnionMessengerApp.LockChange
import com.onionmessenger.app.R
import com.onionmessenger.app.storage.AppLock
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Asks for the app password. Shows neither the name nor the logo of the app, which may be disguised.
 * The emergency PIN is typed into the same field.
 */
@Composable
fun LockScreen(unlock: suspend (String) -> AppLock.Attempt) = MessagePage {
    val scope = rememberCoroutineScope()
    var secret by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(false) }
    var waitUntil by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(waitUntil) {
        while (now < waitUntil) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val waiting = now < waitUntil
    val submit = {
        if (secret.isNotEmpty() && !busy && !waiting) {
            busy = true
            scope.launch {
                when (val result = unlock(secret)) {
                    is AppLock.Attempt.Wait -> {
                        waitUntil = result.until
                        now = System.currentTimeMillis()
                        wrong = true
                    }
                    AppLock.Attempt.Wrong -> wrong = true
                    else -> Unit
                }
                secret = ""
                busy = false
            }
        }
    }
    Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.headlineMedium)
    OutlinedTextField(
        secret, { secret = it; wrong = false },
        label = { Text(stringResource(R.string.password)) },
        supportingText = when {
            waiting -> { { Text(stringResource(R.string.lock_wait, ((waitUntil - now + 999) / 1000).toInt())) } }
            wrong -> { { Text(stringResource(R.string.lock_wrong)) } }
            else -> null
        },
        isError = wrong,
        enabled = !busy && !waiting,
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { submit() }),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    )
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    Button(submit, Modifier.fillMaxWidth(), enabled = secret.isNotEmpty() && !busy && !waiting) {
        Text(stringResource(R.string.lock_unlock))
    }
}

private enum class Editing { SET_PASSWORD, CHANGE_PASSWORD, REMOVE_PASSWORD, SET_PIN, SET_COVER }

/**
 * In the cover profile, everything about passwords, erasing and the cover itself is left out: someone
 * made to open it should find a plain app.
 */
@Composable
fun PrivacyScreen(
    app: OnionMessengerApp,
    running: AppState.Running,
    contacts: List<Contact>,
    onShowChats: () -> Unit,
    onBack: () -> Unit,
) = ScrollingPage(stringResource(R.string.privacy), onBack) {
    val options by app.lock.options.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<Editing?>(null) }
    val cover = app.isCover

    if (!cover) Section(stringResource(R.string.app_password)) {
        Text(stringResource(R.string.app_password_body))
        when (val form = editing) {
            Editing.SET_PASSWORD, Editing.CHANGE_PASSWORD, Editing.REMOVE_PASSWORD -> PasswordForm(app, form) { editing = null }
            else -> if (options.hasPassword) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ editing = Editing.CHANGE_PASSWORD }) { Text(stringResource(R.string.password_change)) }
                    TextButton({ editing = Editing.REMOVE_PASSWORD }) { Text(stringResource(R.string.password_remove)) }
                }
            } else {
                Button({ editing = Editing.SET_PASSWORD }) { Text(stringResource(R.string.password_set)) }
            }
        }
    }

    if (options.hasPassword) {
        Section(stringResource(R.string.auto_lock)) {
            for (seconds in listOf(0, 60, 300, 1800)) {
                Choice(
                    if (seconds == 0) stringResource(R.string.auto_lock_now) else stringResource(R.string.auto_lock_after, seconds / 60),
                    options.autoLockSeconds == seconds,
                ) { scope.launch { app.setAutoLock(seconds) } }
            }
        }
        Section(stringResource(R.string.lock_now)) {
            Text(stringResource(R.string.lock_now_body))
            OutlinedButton(app::lockNow) { Text(stringResource(R.string.lock_now)) }
        }
        if (!cover) Section(stringResource(R.string.emergency_pin)) {
            Text(stringResource(R.string.emergency_pin_body))
            if (editing == Editing.SET_PIN) {
                PinForm(app) { editing = null }
            } else if (options.hasEmergencyPin) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ editing = Editing.SET_PIN }) { Text(stringResource(R.string.pin_change)) }
                    TextButton({ scope.launch { app.removeEmergencyPin() } }) { Text(stringResource(R.string.pin_remove)) }
                }
            } else {
                Button({ editing = Editing.SET_PIN }) { Text(stringResource(R.string.pin_set)) }
            }
        }
        if (!cover) Section(stringResource(R.string.wipe_after)) {
            Text(stringResource(R.string.wipe_after_body))
            for (attempts in listOf(null, 5, 10, 20)) {
                Choice(
                    attempts?.let { stringResource(R.string.wipe_after_attempts, it) } ?: stringResource(R.string.wipe_after_never),
                    options.wipeAfter == attempts,
                ) { scope.launch { app.setWipeAfter(attempts) } }
            }
        }
    }

    if (!cover) {
        PanicSection(app, options)
        IdleSection(app, running, contacts, options)
        if (options.hasPassword) Section(stringResource(R.string.cover)) {
            Text(stringResource(R.string.cover_body))
            if (editing == Editing.SET_COVER) {
                CoverForm(app) { editing = null }
            } else if (options.hasCover) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ editing = Editing.SET_COVER }) { Text(stringResource(R.string.cover_change)) }
                    TextButton({ scope.launch { app.removeCover() } }) { Text(stringResource(R.string.cover_remove)) }
                }
            } else {
                Button({ editing = Editing.SET_COVER }) { Text(stringResource(R.string.cover_set)) }
            }
        }
    }

    Section(stringResource(R.string.hidden_chats)) {
        Text(stringResource(R.string.hidden_chats_body))
        var code by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        PasswordField(code, { code = it }, stringResource(R.string.hide_code), null, false)
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        Button(
            {
                busy = true
                scope.launch {
                    app.revealChats(code)
                    busy = false
                    code = ""
                    onShowChats()
                }
            },
            enabled = code.trim().length >= Messenger.MIN_HIDE_CODE && !busy,
        ) { Text(stringResource(R.string.hidden_show)) }
    }

    Section {
        SwitchRow(stringResource(R.string.screenshots), stringResource(R.string.screenshots_body), checked = options.blockScreenshots) {
            scope.launch { app.setBlockScreenshots(it) }
        }
    }

    val context = LocalContext.current
    var disguise by remember { mutableStateOf(Disguise.current(context)) }
    Section(stringResource(R.string.disguise)) {
        Text(stringResource(R.string.disguise_body))
        if (!app.isCover) Text(stringResource(if (options.hasPassword) R.string.disguise_screens else R.string.disguise_needs_password))
        for (choice in Disguise.entries) {
            Choice(stringResource(choice.label), disguise == choice) {
                Disguise.choose(context, choice)
                disguise = choice
            }
        }
    }
}

@Composable
internal fun Choice(label: String, selected: Boolean, onSelect: () -> Unit) = Row(
    Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onSelect).padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    RadioButton(selected, onClick = null)
    Text(label, Modifier.padding(start = 12.dp))
}

/** Asks for the current password where there is one, and for the new one twice. */
@Composable
private fun PasswordForm(app: OnionMessengerApp, editing: Editing, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<LockChange?>(null) }
    val min = AppLock.MIN_PASSWORD_LENGTH
    if (editing != Editing.SET_PASSWORD) {
        PasswordField(
            current, { current = it; problem = null }, stringResource(R.string.password_current),
            if (problem == LockChange.WRONG_PASSWORD) stringResource(R.string.lock_wrong) else null,
            problem == LockChange.WRONG_PASSWORD,
        )
    }
    if (editing != Editing.REMOVE_PASSWORD) {
        PasswordField(
            new, { new = it; problem = null }, stringResource(R.string.password_new),
            if (problem == LockChange.SAME_AS_PIN) stringResource(R.string.password_same_as_pin) else stringResource(R.string.password_help, min.toString()),
            problem == LockChange.SAME_AS_PIN,
        )
        val mismatch = repeat.isNotEmpty() && repeat != new
        PasswordField(
            repeat, { repeat = it }, stringResource(R.string.password_repeat),
            if (mismatch) stringResource(R.string.password_mismatch) else null, mismatch,
        )
    }
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    val ready = when (editing) {
        Editing.REMOVE_PASSWORD -> current.isNotEmpty()
        else -> new.length >= min && new == repeat && (editing == Editing.SET_PASSWORD || current.isNotEmpty())
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            {
                busy = true
                scope.launch {
                    val result = if (editing == Editing.REMOVE_PASSWORD) {
                        app.removePassword(current)
                    } else {
                        app.setPassword(current.takeIf { editing == Editing.CHANGE_PASSWORD }, new)
                    }
                    busy = false
                    if (result == LockChange.DONE) onDone() else problem = result
                }
            },
            enabled = ready && !busy,
        ) { Text(stringResource(if (editing == Editing.REMOVE_PASSWORD) R.string.password_remove else R.string.save)) }
        TextButton(onDone, enabled = !busy) { Text(stringResource(R.string.cancel)) }
    }
}

@Composable
private fun PanicSection(app: OnionMessengerApp, options: AppLock.Options) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    Section(stringResource(R.string.panic)) {
        Text(stringResource(R.string.panic_body))
        for (action in AppLock.PanicAction.entries) {
            Choice(
                stringResource(
                    when (action) {
                        AppLock.PanicAction.LOCK -> R.string.panic_lock
                        AppLock.PanicAction.HIDE -> R.string.panic_hide
                        AppLock.PanicAction.ERASE -> R.string.panic_erase_all
                    },
                ),
                options.panicAction == action,
            ) { scope.launch { app.setPanicAction(action) } }
        }
        if (!options.hasPassword && options.panicAction != AppLock.PanicAction.ERASE) Text(stringResource(R.string.panic_no_password))
        val trigger = options.panicTrigger
        if (trigger == null) {
            Text(stringResource(R.string.panic_no_app))
        } else {
            val name = remember(trigger) {
                runCatching { context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(trigger, 0)).toString() }.getOrDefault(trigger)
            }
            Text(stringResource(R.string.panic_app, name))
            TextButton({ scope.launch { app.setPanicTrigger(null) } }) { Text(stringResource(R.string.panic_disconnect)) }
        }
    }
}

@Composable
private fun IdleSection(app: OnionMessengerApp, running: AppState.Running, contacts: List<Contact>, options: AppLock.Options) {
    val scope = rememberCoroutineScope()
    val settings by running.settings.settings.collectAsStateWithLifecycle()
    Section(stringResource(R.string.idle)) {
        Text(stringResource(R.string.idle_body))
        for (days in listOf(null, 3, 7, 14, 30)) {
            Choice(
                days?.let { stringResource(R.string.idle_days, it) } ?: stringResource(R.string.idle_never),
                options.idleDays == days,
            ) { scope.launch { app.setIdle(days, options.idleErase) } }
        }
        if (options.idleDays != null) {
            SwitchRow(stringResource(R.string.idle_erase), stringResource(R.string.idle_erase_body), checked = options.idleErase) {
                scope.launch { app.setIdle(options.idleDays, it) }
            }
            val saved = settings.farewell
            var text by remember(saved) { mutableStateOf(saved?.text.orEmpty()) }
            val chosen = remember(saved) { mutableStateListOf<String>().apply { addAll(saved?.contacts.orEmpty()) } }
            Text(stringResource(R.string.farewell), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.farewell_body))
            OutlinedTextField(
                text, { text = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.farewell_text)) },
                minLines = 2, shape = MaterialTheme.shapes.medium,
            )
            if (contacts.isEmpty()) Text(stringResource(R.string.farewell_no_contacts))
            for (contact in contacts) {
                Row(
                    Modifier.fillMaxWidth().toggleable(contact.id in chosen, role = Role.Checkbox) {
                        if (it) chosen.add(contact.id) else chosen.remove(contact.id)
                    }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(contact.id in chosen, onCheckedChange = null)
                    Text(contact.displayName, Modifier.padding(start = 12.dp))
                }
            }
            val changed = text.trim() != saved?.text.orEmpty() || chosen.toSet() != saved?.contacts.orEmpty().toSet()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    { scope.launch { app.setFarewell(Farewell(text.trim(), chosen.toList())) } },
                    enabled = changed && text.isNotBlank() && chosen.isNotEmpty(),
                ) { Text(stringResource(R.string.save)) }
                if (saved != null) TextButton({ scope.launch { app.setFarewell(null) } }) { Text(stringResource(R.string.farewell_remove)) }
            }
        }
    }
}

@Composable
private fun CoverForm(app: OnionMessengerApp, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var taken by remember { mutableStateOf(false) }
    val min = AppLock.MIN_PIN_LENGTH
    PasswordField(
        password, { password = it; taken = false }, stringResource(R.string.cover_password),
        if (taken) stringResource(R.string.cover_taken) else stringResource(R.string.password_help, min.toString()),
        taken,
    )
    val mismatch = repeat.isNotEmpty() && repeat != password
    PasswordField(repeat, { repeat = it }, stringResource(R.string.password_repeat), if (mismatch) stringResource(R.string.password_mismatch) else null, mismatch)
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            {
                busy = true
                scope.launch {
                    val result = app.setCover(password)
                    busy = false
                    if (result == LockChange.DONE) onDone() else taken = true
                }
            },
            enabled = password.length >= min && password == repeat && !busy,
        ) { Text(stringResource(R.string.save)) }
        TextButton(onDone, enabled = !busy) { Text(stringResource(R.string.cancel)) }
    }
}

@Composable
private fun PinForm(app: OnionMessengerApp, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var sameAsPassword by remember { mutableStateOf(false) }
    val min = AppLock.MIN_PIN_LENGTH
    PasswordField(
        pin, { pin = it; sameAsPassword = false }, stringResource(R.string.pin_label),
        if (sameAsPassword) stringResource(R.string.pin_same_as_password) else stringResource(R.string.password_help, min.toString()),
        sameAsPassword,
    )
    val mismatch = repeat.isNotEmpty() && repeat != pin
    PasswordField(repeat, { repeat = it }, stringResource(R.string.pin_repeat), if (mismatch) stringResource(R.string.password_mismatch) else null, mismatch)
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            {
                busy = true
                scope.launch {
                    val result = app.setEmergencyPin(pin)
                    busy = false
                    if (result == LockChange.DONE) onDone() else sameAsPassword = true
                }
            },
            enabled = pin.length >= min && pin == repeat && !busy,
        ) { Text(stringResource(R.string.save)) }
        TextButton(onDone, enabled = !busy) { Text(stringResource(R.string.cancel)) }
    }
}
