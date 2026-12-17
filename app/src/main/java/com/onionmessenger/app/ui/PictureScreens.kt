package com.onionmessenger.app.ui

import android.Manifest
import android.annotation.SuppressLint
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.compose.runtime.mutableIntStateOf
import com.onionmessenger.app.files.VideoShrinker
import java.io.File
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.onionmessenger.app.R
import com.onionmessenger.app.files.PictureEdit
import com.onionmessenger.app.files.SendSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Taking a picture in the app, then covering faces and other parts before sending it. The picture
 * stays in memory: it is never written to the gallery or anywhere else in the clear.
 */
@Composable
internal fun PictureDialog(
    start: Bitmap?,
    size: SendSize,
    onSend: suspend (PictureEdit.Encoded) -> Unit,
    onVideo: (File) -> Unit,
    onClose: () -> Unit,
) {
    var picture by remember { mutableStateOf(start) }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = Color.Black) {
            val current = picture
            if (current == null) {
                InAppCamera(onTaken = { picture = it }, onRecorded = onVideo, onClose = onClose)
            } else {
                PictureEditor(current, size, onSend = onSend, onCancel = { if (start == null) picture = null else onClose() })
            }
        }
    }
}

/**
 * Pictures and videos. A video is recorded into a file only the app can read, never the gallery,
 * and deleted once it has been made smaller and sent, or dropped.
 */
@Composable
private fun InAppCamera(onTaken: (Bitmap) -> Unit, onRecorded: (File) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    var allowed by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = granted
        if (!granted) onClose()
    }
    LaunchedEffect(Unit) { if (!allowed) ask.launch(Manifest.permission.CAMERA) }
    if (!allowed) return

    var front by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var filming by remember { mutableStateOf(false) }
    var sound by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val askMicrophone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { sound = it }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var seconds by remember { mutableIntStateOf(0) }
    val capture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build() }
    val recorder = remember {
        Recorder.Builder()
            .setQualitySelector(QualitySelector.from(Quality.HD, FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)))
            .build()
    }
    val video = remember { VideoCapture.withOutput(recorder) }
    val preview = remember { Preview.Builder().build() }
    val view = remember { PreviewView(context) }
    DisposableEffect(front, filming) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val provider = future.get()
            provider.unbindAll()
            preview.surfaceProvider = view.surfaceProvider
            val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
            runCatching { provider.bindToLifecycle(lifecycle, selector, preview, if (filming) video else capture) }
                .onFailure { if (front) front = false else onClose() }
        }, ContextCompat.getMainExecutor(context))
        onDispose { runCatching { future.get().unbindAll() } }
    }
    // Leaving while recording drops the video.
    var gone by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose {
            gone = true
            recording?.stop()
        }
    }

    @SuppressLint("MissingPermission")
    fun record() {
        val file = VideoShrinker.newRecording(context)
        val options = FileOutputOptions.Builder(file).setDurationLimitMillis(VideoShrinker.MAX_RECORDING_SECONDS * 1000L).build()
        val pending = recorder.prepareRecording(context, options).let { if (sound) it.withAudioEnabled() else it }
        seconds = 0
        recording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Status -> seconds = (event.recordingStats.recordedDurationNanos / 1_000_000_000L).toInt()
                is VideoRecordEvent.Finalize -> {
                    recording = null
                    val kept = !event.hasError() || event.error == VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED
                    if (kept && !gone && file.length() > 0) onRecorded(file) else file.delete()
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView({ view }, Modifier.fillMaxSize())
        Row(
            Modifier.align(Alignment.TopCenter).padding(top = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (recording == null) {
                FilterChip(!filming, { filming = false }, { Text(stringResource(R.string.camera_photo)) })
                FilterChip(filming, { filming = true }, { Text(stringResource(R.string.camera_video)) })
                if (filming) {
                    FilterChip(sound, {
                        if (sound) {
                            sound = false
                        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            sound = true
                        } else {
                            askMicrophone.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }, { Text(stringResource(if (sound) R.string.camera_sound_on else R.string.camera_sound_off)) })
                }
            } else {
                Text(stringResource(R.string.voice_recording, seconds / 60, seconds % 60), color = Color.White)
            }
        }
        if (filming) {
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(24.dp, 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClose, enabled = recording == null) { Text(stringResource(R.string.cancel), color = Color.White) }
                FilledIconButton(
                    onClick = { recording?.stop() ?: record() },
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (recording == null) Color.White else Color.Red, contentColor = Color.Black,
                    ),
                ) {
                    SmallIcon(
                        if (recording == null) R.drawable.ic_camera else R.drawable.ic_close,
                        stringResource(if (recording == null) R.string.camera_record else R.string.camera_stop_recording),
                    )
                }
                IconButton({ front = !front }, enabled = recording == null) {
                    Icon(painterResource(R.drawable.ic_switch_camera), stringResource(R.string.camera_switch), tint = Color.White)
                }
            }
        } else Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(24.dp, 48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClose) { Text(stringResource(R.string.cancel), color = Color.White) }
            FilledIconButton(
                onClick = {
                    busy = true
                    capture.takePicture(
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageCapturedCallback() {
                            override fun onCaptureSuccess(image: ImageProxy) {
                                val degrees = image.imageInfo.rotationDegrees
                                // Taken in memory only; the camera's own details are not kept either.
                                val bitmap = image.use { it.toBitmap() }
                                onTaken(PictureEdit.limit(PictureEdit.rotate(bitmap, degrees, mirror = front)))
                                busy = false
                            }

                            override fun onError(exception: ImageCaptureException) {
                                busy = false
                            }
                        },
                    )
                },
                enabled = !busy,
                modifier = Modifier.size(72.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White, contentColor = Color.Black),
            ) { SmallIcon(R.drawable.ic_camera, stringResource(R.string.camera_take)) }
            IconButton({ front = !front }) { Icon(painterResource(R.drawable.ic_switch_camera), stringResource(R.string.camera_switch), tint = Color.White) }
        }
    }
}

/** Shows the picture as it will be sent, covered parts included. Drag to mark an area, tap one to clear it. */
@Composable
private fun PictureEditor(picture: Bitmap, size: SendSize, onSend: suspend (PictureEdit.Encoded) -> Unit, onCancel: () -> Unit) {
    val scope = rememberCoroutineScope()
    val areas = remember { mutableStateListOf<PictureEdit.Area>() }
    var faces by remember { mutableStateOf<Int?>(null) }
    var style by remember { mutableStateOf(PictureEdit.Style.BLUR) }
    var shown by remember { mutableStateOf(picture) }
    var drawing by remember { mutableStateOf<PictureEdit.Area?>(null) }
    var sending by remember { mutableStateOf(false) }
    LaunchedEffect(picture) {
        val found = withContext(Dispatchers.Default) { runCatching { PictureEdit.findFaces(picture) }.getOrDefault(emptyList()) }
        areas.addAll(found)
        faces = found.size
    }
    LaunchedEffect(areas.toList(), style) {
        val covered = withContext(Dispatchers.Default) { PictureEdit.cover(picture, areas.toList(), style) }
        shown = covered
    }
    Column(Modifier.fillMaxSize().padding(top = 32.dp)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val density = LocalDensity.current
            val boxWidth = with(density) { maxWidth.toPx() }
            val boxHeight = with(density) { maxHeight.toPx() }
            val scale = minOf(boxWidth / picture.width, boxHeight / picture.height)
            val width = picture.width * scale
            val height = picture.height * scale
            val left = (boxWidth - width) / 2
            val top = (boxHeight - height) / 2
            fun toArea(start: Offset, end: Offset) = PictureEdit.Area(
                ((minOf(start.x, end.x) - left) / width).coerceIn(0f, 1f), ((minOf(start.y, end.y) - top) / height).coerceIn(0f, 1f),
                ((maxOf(start.x, end.x) - left) / width).coerceIn(0f, 1f), ((maxOf(start.y, end.y) - top) / height).coerceIn(0f, 1f),
            )
            Image(
                shown.asImageBitmap(), stringResource(R.string.picture_edit), Modifier.fillMaxSize(), contentScale = ContentScale.Fit,
            )
            Box(
                Modifier.fillMaxSize()
                    .pointerInput(picture) {
                        detectTapGestures { tap ->
                            val x = (tap.x - left) / width
                            val y = (tap.y - top) / height
                            areas.lastOrNull { it.contains(x, y) }?.let { areas.remove(it) }
                        }
                    }
                    .pointerInput(picture) {
                        var start = Offset.Zero
                        var end = Offset.Zero
                        detectDragGestures(
                            onDragStart = { start = it; end = it },
                            onDrag = { change, amount -> end += amount; change.consume(); drawing = toArea(start, end) },
                            onDragEnd = {
                                drawing?.takeIf { it.right - it.left > 0.01f && it.bottom - it.top > 0.01f }?.let { areas.add(it) }
                                drawing = null
                            },
                            onDragCancel = { drawing = null },
                        )
                    },
            ) {
                (areas + listOfNotNull(drawing)).forEach { area ->
                    with(density) {
                        Box(
                            Modifier.offset((left + area.left * width).toDp(), (top + area.top * height).toDp())
                                .size(((area.right - area.left) * width).toDp(), ((area.bottom - area.top) * height).toDp())
                                .border(2.dp, MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                when (val count = faces) {
                    null -> stringResource(R.string.picture_finding_faces)
                    0 -> stringResource(R.string.picture_no_faces)
                    else -> stringResource(R.string.picture_faces, count)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(stringResource(R.string.picture_edit_help), style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(style == PictureEdit.Style.BLUR, { style = PictureEdit.Style.BLUR }, { Text(stringResource(R.string.picture_blur)) })
                FilterChip(style == PictureEdit.Style.BLACK, { style = PictureEdit.Style.BLACK }, { Text(stringResource(R.string.picture_black)) })
                FilterChip(style == PictureEdit.Style.EMOJI, { style = PictureEdit.Style.EMOJI }, { Text(stringResource(R.string.picture_emoji)) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onCancel, enabled = !sending) { Text(stringResource(R.string.cancel)) }
                Box(Modifier.weight(1f))
                if (sending) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                Button(
                    {
                        sending = true
                        scope.launch {
                            val bytes = withContext(Dispatchers.Default) { PictureEdit.encode(PictureEdit.cover(picture, areas.toList(), style), size) }
                            onSend(bytes)
                        }
                    },
                    enabled = !sending && faces != null,
                ) { Text(stringResource(R.string.send)) }
            }
        }
    }
}
