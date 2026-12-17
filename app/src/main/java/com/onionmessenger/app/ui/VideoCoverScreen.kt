package com.onionmessenger.app.ui

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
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
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.onionmessenger.app.R
import com.onionmessenger.app.files.PictureEdit
import com.onionmessenger.app.files.VideoFaces
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val PREVIEW_SIDE = 720

/**
 * Covers faces in a video before it is sent. The video is looked through on the phone first;
 * then any moment can be checked as it will be sent, areas marked by hand, or everything but one
 * area blurred. Nothing is encoded here: [onSend] gets what to cover.
 */
@Composable
internal fun VideoCoverDialog(source: Uri, onSend: (VideoFaces.Cover) -> Unit, onFailed: (IOException) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    var progress by remember { mutableIntStateOf(0) }
    var track by remember { mutableStateOf<VideoFaces.Track?>(null) }
    var style by remember { mutableStateOf(PictureEdit.Style.BLUR) }
    val areas = remember { mutableStateListOf<PictureEdit.Area>() }
    var keep by remember { mutableStateOf<PictureEdit.Area?>(null) }
    var keeping by remember { mutableStateOf(false) }
    var drawing by remember { mutableStateOf<PictureEdit.Area?>(null) }
    var position by remember { mutableFloatStateOf(0f) }
    var frame by remember { mutableStateOf<Bitmap?>(null) }
    val retriever = remember { MediaMetadataRetriever() }
    var durationUs by remember { mutableStateOf(0L) }
    DisposableEffect(Unit) { onDispose { runCatching { retriever.release() } } }

    LaunchedEffect(source) {
        try {
            withContext(Dispatchers.IO) {
                retriever.setDataSource(context, source)
                durationUs = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) * 1000
            }
            val found = VideoFaces.track(context, source) { progress = it }
            // Opens at the first moment with a face, to show what is covered.
            val first = found.frames.indexOfFirst { it.isNotEmpty() }
            if (first > 0 && durationUs > 0) position = (first * VideoFaces.STEP_US).toFloat() / durationUs
            track = found
        } catch (e: IOException) {
            onFailed(e)
        } catch (e: RuntimeException) {
            onFailed(IOException("Cannot read the video", e))
        }
    }
    val timeUs = (position * durationUs).toLong()
    LaunchedEffect(timeUs, track) {
        if (track == null) return@LaunchedEffect
        delay(100)
        frame = withContext(Dispatchers.IO) { VideoFaces.frameAt(retriever, timeUs, PREVIEW_SIDE) }
    }
    val cover = VideoFaces.Cover(track, style, areas.toList(), keep)

    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = Color.Black) {
            Column(Modifier.fillMaxSize().padding(top = 32.dp)) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val picture = frame
                    if (track == null || picture == null) {
                        Column(Modifier.padding(32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.video_finding_faces, progress), color = Color.White)
                            LinearProgressIndicator({ progress / 100f }, Modifier.fillMaxWidth())
                        }
                    } else {
                        val shown = remember(picture, cover, timeUs) { VideoFaces.preview(picture, cover, timeUs) }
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
                        Image(shown.asImageBitmap(), stringResource(R.string.video_cover), Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        Box(
                            Modifier.fillMaxSize()
                                .pointerInput(keeping) {
                                    detectTapGestures { tap ->
                                        if (keeping) return@detectTapGestures
                                        val x = (tap.x - left) / width
                                        val y = (tap.y - top) / height
                                        areas.lastOrNull { it.contains(x, y) }?.let { areas.remove(it) }
                                    }
                                }
                                .pointerInput(keeping) {
                                    var start = Offset.Zero
                                    var end = Offset.Zero
                                    detectDragGestures(
                                        onDragStart = { start = it; end = it },
                                        onDrag = { change, amount -> end += amount; change.consume(); drawing = toArea(start, end) },
                                        onDragEnd = {
                                            drawing?.takeIf { it.right - it.left > 0.01f && it.bottom - it.top > 0.01f }?.let {
                                                if (keeping) keep = it else areas.add(it)
                                            }
                                            drawing = null
                                        },
                                        onDragCancel = { drawing = null },
                                    )
                                },
                        ) {
                            (areas + listOfNotNull(keep, drawing)).forEach { area ->
                                with(density) {
                                    Box(
                                        Modifier.offset((left + area.left * width).toDp(), (top + area.top * height).toDp())
                                            .size(((area.right - area.left) * width).toDp(), ((area.bottom - area.top) * height).toDp())
                                            .border(2.dp, if (area == keep) Color.White else MaterialTheme.colorScheme.primary),
                                    )
                                }
                            }
                        }
                    }
                }
                Column(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val found = track
                    if (found != null) {
                        Slider(position, { position = it })
                        Text(
                            if (found.withFaces == 0) {
                                stringResource(R.string.video_no_faces)
                            } else {
                                stringResource(R.string.video_faces, found.withFaces, found.frames.size)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            stringResource(if (keeping) R.string.video_keep_help else R.string.video_cover_help),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(style == PictureEdit.Style.BLUR, { style = PictureEdit.Style.BLUR }, { Text(stringResource(R.string.picture_blur)) })
                            FilterChip(style == PictureEdit.Style.BLACK, { style = PictureEdit.Style.BLACK }, { Text(stringResource(R.string.picture_black)) })
                            FilterChip(style == PictureEdit.Style.EMOJI, { style = PictureEdit.Style.EMOJI }, { Text(stringResource(R.string.picture_emoji)) })
                        }
                        FilterChip(keeping, {
                            keeping = !keeping
                            if (!keeping) keep = null
                        }, { Text(stringResource(R.string.video_keep)) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClose) { Text(stringResource(R.string.cancel)) }
                        Box(Modifier.weight(1f))
                        Button({ onSend(cover) }, enabled = found != null) { Text(stringResource(R.string.send)) }
                    }
                }
            }
        }
    }
}
