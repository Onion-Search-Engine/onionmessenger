package com.onionmessenger.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.OnionMessengerApp
import com.onionmessenger.app.R
import com.onionmessenger.app.files.SendSize
import com.onionmessenger.app.messenger.SharedFile
import com.onionmessenger.app.settings.SettingsStore
import com.onionmessenger.app.voice.VoiceAudio
import com.onionmessenger.app.voice.VoiceDisguise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Records a voice message, changes the voice as chosen, and lets the user listen before sending.
 * Only the changed voice is ever encoded; the recording itself stays in memory and is dropped.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VoiceDialog(settings: SettingsStore, onSend: (VoiceAudio.Encoded, VoiceDisguise.Preset) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var allowed by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = granted
        if (!granted) onClose()
    }
    LaunchedEffect(Unit) { if (!allowed) ask.launch(Manifest.permission.RECORD_AUDIO) }
    if (!allowed) return

    val saved by settings.settings.collectAsStateWithLifecycle()
    var preset by remember { mutableStateOf(VoiceDisguise.Preset.entries.firstOrNull { it.name == saved.voice } ?: VoiceDisguise.Preset.OWN) }
    var recorder by remember { mutableStateOf<VoiceAudio.Recorder?>(null) }
    var seconds by remember { mutableIntStateOf(0) }
    var recording by remember { mutableStateOf<ShortArray?>(null) }
    // The encoded message for the preset shown, made again when the preset changes.
    var encoded by remember { mutableStateOf<VoiceAudio.Encoded?>(null) }
    var working by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<VoiceAudio.Player?>(null) }
    var playing by remember { mutableStateOf(false) }

    fun stopPlaying() {
        player?.release()
        player = null
        playing = false
    }
    DisposableEffect(Unit) {
        onDispose {
            recorder?.stop()
            player?.release()
        }
    }
    LaunchedEffect(recorder) {
        while (recorder?.isRunning == true) {
            seconds = recorder?.seconds ?: 0
            delay(250)
        }
        val done = recorder ?: return@LaunchedEffect
        recording = withContext(Dispatchers.IO) { done.stop() }
        recorder = null
    }
    LaunchedEffect(recording, preset) {
        val samples = recording ?: return@LaunchedEffect
        stopPlaying()
        encoded = null
        working = true
        encoded = try {
            withContext(Dispatchers.Default) { VoiceAudio.encode(VoiceDisguise.apply(samples, preset), SendSize.of(saved.sendSize)) }
        } catch (_: Exception) {
            failed = true
            null
        }
        working = false
    }

    AlertDialog(
        onDismissRequest = { if (!working) onClose() },
        title = { Text(stringResource(R.string.voice_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.voice_choose))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (choice in VoiceDisguise.Preset.entries) {
                        FilterChip(preset == choice, { preset = choice }, { Text(stringResource(labelOf(choice))) }, enabled = !working)
                    }
                }
                Text(
                    stringResource(if (preset == VoiceDisguise.Preset.OWN) R.string.voice_own_warning else R.string.voice_warning),
                    style = MaterialTheme.typography.bodySmall,
                )
                val active = recorder
                when {
                    active != null -> {
                        Text(stringResource(R.string.voice_recording, seconds / 60, seconds % 60), style = MaterialTheme.typography.titleMedium)
                        LinearProgressIndicator({ seconds.toFloat() / VoiceAudio.MAX_SECONDS }, Modifier.fillMaxWidth())
                        Button({ recorder?.let { scope.launch(Dispatchers.IO) { it.stop() } } }) { Text(stringResource(R.string.voice_stop)) }
                    }
                    recording == null -> Button({
                        try {
                            recorder = VoiceAudio.Recorder().also { it.start() }
                        } catch (_: Exception) {
                            failed = true
                        }
                    }) { Text(stringResource(R.string.voice_record)) }
                    working -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                        Text(stringResource(R.string.voice_working))
                    }
                    else -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton({
                            if (playing) {
                                stopPlaying()
                            } else {
                                encoded?.let { bytes ->
                                    player = VoiceAudio.Player(VoiceAudio.Bytes(bytes.bytes)) { stopPlaying() }.also { it.play() }
                                    playing = true
                                }
                            }
                        }, enabled = encoded != null) { Text(stringResource(if (playing) R.string.voice_stop else R.string.voice_listen)) }
                        TextButton({ stopPlaying(); recording = null; encoded = null }) { Text(stringResource(R.string.voice_again)) }
                    }
                }
                if (failed) Text(stringResource(R.string.voice_failed), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(
                {
                    val bytes = encoded ?: return@TextButton
                    stopPlaying()
                    // Sent by the caller: this dialog, and anything it started, is gone in a moment.
                    onSend(bytes, preset)
                    onClose()
                },
                enabled = encoded != null && !working,
            ) { Text(stringResource(R.string.send)) }
        },
        dismissButton = { TextButton(onClose, enabled = !working) { Text(stringResource(R.string.cancel)) } },
    )
}

internal fun labelOf(preset: VoiceDisguise.Preset) = when (preset) {
    VoiceDisguise.Preset.OWN -> R.string.voice_own
    VoiceDisguise.Preset.WOMAN -> R.string.voice_woman
    VoiceDisguise.Preset.MAN -> R.string.voice_man
    VoiceDisguise.Preset.CHILD -> R.string.voice_child
    VoiceDisguise.Preset.DEEP -> R.string.voice_deep
    VoiceDisguise.Preset.ROBOT -> R.string.voice_robot
}

/** Plays a voice message in the chat, decrypted as it plays. Nothing is played without a tap. */
@Composable
internal fun VoicePlayer(file: SharedFile) {
    val context = LocalContext.current
    var player by remember { mutableStateOf<VoiceAudio.Player?>(null) }
    var progress by remember { mutableFloatStateOf(0f) }
    var failed by remember { mutableStateOf(false) }
    DisposableEffect(file.stored) { onDispose { player?.release() } }
    LaunchedEffect(player) {
        val active = player ?: return@LaunchedEffect
        while (player === active) {
            progress = active.positionMs.toFloat() / active.durationMs.coerceAtLeast(1)
            delay(200)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton({
            val active = player
            if (active != null) {
                active.release()
                player = null
                progress = 0f
            } else {
                failed = false
                try {
                    val files = (context.applicationContext as OnionMessengerApp).files
                    val reader = files.open(file.stored, file.keyBytes, file.size)
                    player = VoiceAudio.Player(VoiceAudio.Stored({ at, target, length -> synchronized(reader) { reader.read(at, target, length) } }, file.size)) {
                        player?.release()
                        player = null
                        progress = 0f
                    }.also { it.play() }
                } catch (_: Exception) {
                    failed = true
                }
            }
        }) { Text(stringResource(if (player != null) R.string.voice_stop else R.string.voice_play)) }
        if (failed) Text(stringResource(R.string.voice_cannot_play), style = MaterialTheme.typography.bodySmall)
        else LinearProgressIndicator({ progress }, Modifier.fillMaxWidth())
    }
}
