package com.onionmessenger.app.ui

import android.Manifest
import com.onionmessenger.app.voice.VoiceDisguise
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import android.content.Context
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.R
import com.onionmessenger.app.contacts.Contact
import com.onionmessenger.app.messenger.CallState
import com.onionmessenger.app.messenger.EndReason
import com.onionmessenger.app.messenger.Messenger
import kotlinx.coroutines.delay

/** Asks for the microphone if needed, then does [then]. Calls without it would send nothing. */
@Composable
internal fun rememberWithMicrophone(then: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val denied = stringResource(R.string.call_microphone)
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) then() else context.say(denied)
    }
    return {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            then()
        } else {
            ask.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
}

/** Covers everything while a call rings, goes on or has just ended. */
@Composable
fun CallOverlay(messenger: Messenger, contacts: List<Contact>) {
    val call by messenger.call.collectAsStateWithLifecycle()
    val current = call ?: return
    val contact = contacts.find { it.id == current.contactId } ?: return
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        val video by messenger.callVideo.collectAsStateWithLifecycle()
        val pictures = video as? com.onionmessenger.app.calls.CallVideo.Running
        val remoteOn = pictures?.remoteOn?.collectAsStateWithLifecycle()?.value == true
        // The camera is off at the start of every call.
        DisposableEffect(pictures) { onDispose { CallCamera.on = false } }
        KeepAwake(
            current is CallState.Active || current is CallState.Calling || current is CallState.Ringing,
            // Looking at the screen, not holding the phone to the ear.
            proximity = !CallCamera.on && !remoteOn,
        )
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            CallView(messenger, contact, current, pictures.takeIf { current is CallState.Active })
        }
    }
}

@Composable
private fun CallView(messenger: Messenger, contact: Contact, call: CallState, video: com.onionmessenger.app.calls.CallVideo.Running?) {
    val answer = rememberWithMicrophone { messenger.answer() }
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        @Composable
        fun Who(avatar: androidx.compose.ui.unit.Dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AvatarImage(contact.shownAvatar, contact.displayName, contact.id, avatar)
                Spacer(Modifier.height(24.dp))
                Text(contact.displayName, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            }
        }
        if (video == null) {
            Spacer(Modifier.height(64.dp))
            Who(120.dp)
        } else {
            Text(contact.displayName, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(8.dp))
        Text(status(call), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (call is CallState.Active && call.route.isNotEmpty()) {
            Text(stringResource(R.string.call_over, routeName(call.route)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (video == null) {
            Spacer(Modifier.weight(1f))
        } else {
            CallPictures(video, Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp)) {
                AvatarImage(contact.shownAvatar, contact.displayName, contact.id, 120.dp)
            }
            if (CallCamera.on) {
                FacesChoice()
                Spacer(Modifier.height(4.dp))
            }
        }
        if (call !is CallState.Ended) {
            VoiceChoice(messenger)
            Spacer(Modifier.height(if (video == null) 32.dp else 16.dp))
        }
        when (call) {
            is CallState.Incoming -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RoundButton(R.drawable.ic_call_end, stringResource(R.string.call_decline), MaterialTheme.colorScheme.error) { messenger.hangUp() }
                RoundButton(R.drawable.ic_call, stringResource(R.string.call_answer), ANSWER_GREEN, onClick = answer)
            }
            is CallState.Ended -> Unit
            else -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (video == null) 32.dp else 16.dp)) {
                if (call is CallState.Active) {
                    var muted by remember { mutableStateOf(messenger.muted) }
                    var speaker by remember { mutableStateOf(messenger.speaker) }
                    val mute = @Composable { modifier: Modifier ->
                        Toggle(R.drawable.ic_mic_off, stringResource(R.string.call_mute), muted, modifier) { muted = it; messenger.muted = it }
                    }
                    val loud = @Composable { modifier: Modifier ->
                        Toggle(R.drawable.ic_speaker, stringResource(R.string.call_speaker), speaker, modifier) { speaker = it; messenger.speaker = it }
                    }
                    if (video == null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                            mute(Modifier)
                            loud(Modifier)
                        }
                    } else {
                        val switchCamera = rememberCameraSwitch()
                        // Equal parts of the width, so that four fit on the narrowest phones.
                        Row(Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                            mute(Modifier.weight(1f))
                            loud(Modifier.weight(1f))
                            Toggle(
                                R.drawable.ic_camera, stringResource(R.string.call_camera), CallCamera.on, Modifier.weight(1f),
                                description = stringResource(if (CallCamera.on) R.string.call_camera_off else R.string.call_camera_on),
                                onChange = switchCamera,
                            )
                            if (CallCamera.on) {
                                Labelled(stringResource(R.string.call_switch), Modifier.weight(1f)) {
                                    FilledTonalIconButton({ CallCamera.front = !CallCamera.front }, Modifier.size(64.dp), shape = CircleShape) {
                                        SmallIcon(R.drawable.ic_switch_camera, stringResource(R.string.call_switch_camera))
                                    }
                                }
                            }
                        }
                    }
                }
                RoundButton(R.drawable.ic_call_end, stringResource(R.string.call_hang_up), MaterialTheme.colorScheme.error) { messenger.hangUp() }
            }
        }
        Spacer(Modifier.height(if (video == null) 48.dp else 8.dp))
    }
}

@Composable
private fun status(call: CallState): String = when (call) {
    is CallState.Calling -> stringResource(R.string.call_calling)
    is CallState.Ringing -> stringResource(R.string.call_ringing)
    is CallState.Incoming -> stringResource(R.string.call_incoming)
    is CallState.Active -> {
        var now by remember { mutableLongStateOf(System.nanoTime() / 1_000_000) }
        LaunchedEffect(call) {
            while (true) {
                now = System.nanoTime() / 1_000_000
                delay(500)
            }
        }
        duration(((now - call.since) / 1000).coerceAtLeast(0))
    }
    is CallState.Ended -> stringResource(
        when (call.reason) {
            EndReason.HUNG_UP -> R.string.call_ended
            EndReason.DECLINED -> R.string.call_declined
            EndReason.BUSY -> R.string.call_busy
            EndReason.NO_ANSWER -> R.string.call_no_answer
            EndReason.UNREACHABLE -> R.string.call_unreachable
            EndReason.LOST -> R.string.call_lost
            EndReason.MISSED -> R.string.call_missed
        },
    )
}

internal fun duration(seconds: Long) = "%d:%02d".format(seconds / 60, seconds % 60)

@Composable
private fun routeName(scheme: String) = when (scheme) {
    "tor" -> "Tor"
    "i2p" -> "I2P"
    "lan" -> stringResource(R.string.call_route_wifi)
    "bt" -> "Bluetooth"
    else -> stringResource(R.string.call_route_internet)
}

@Composable
private fun RoundButton(icon: Int, label: String, color: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledIconButton(
            onClick, Modifier.size(72.dp), shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = color, contentColor = Color.White),
        ) { SmallIcon(icon, label) }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/** Which voice the other person hears; can be changed before answering and during the call. */
@Composable
private fun VoiceChoice(messenger: Messenger) {
    var voice by remember { mutableStateOf(messenger.callVoice) }
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton({ open = true }) {
            SmallIcon(R.drawable.ic_mic, null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.call_voice, stringResource(labelOf(voice))))
        }
        DropdownMenu(open, { open = false }) {
            for (choice in VoiceDisguise.Preset.entries) {
                DropdownMenuItem(
                    text = { Text(stringResource(labelOf(choice))) },
                    onClick = {
                        voice = choice
                        messenger.callVoice = choice
                        open = false
                    },
                )
            }
        }
    }
}

@Composable
private fun Toggle(
    icon: Int,
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    description: String = label,
    onChange: (Boolean) -> Unit,
) = Labelled(label, modifier) {
    FilledTonalIconToggleButton(checked, onChange, Modifier.size(64.dp), shape = CircleShape) { SmallIcon(icon, description) }
}

/** A round button with its name below, on one line whatever the language. */
@Composable
private fun Labelled(label: String, modifier: Modifier, button: @Composable () -> Unit) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        button()
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The screen stays on, and turns off when the phone is held to the ear. */
@Composable
private fun KeepAwake(on: Boolean, proximity: Boolean) {
    val view = LocalView.current
    val context = LocalContext.current
    DisposableEffect(on, proximity) {
        if (!on) return@DisposableEffect onDispose {}
        view.keepScreenOn = true
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val near = if (proximity && power.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
            power.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "onionmessenger:call").apply { acquire(MAX_CALL_MILLIS) }
        } else {
            null
        }
        onDispose {
            view.keepScreenOn = false
            near?.let { if (it.isHeld) it.release() }
        }
    }
}

private val ANSWER_GREEN = Color(0xFF2E7D32)
private const val MAX_CALL_MILLIS = 4 * 60 * 60 * 1000L
