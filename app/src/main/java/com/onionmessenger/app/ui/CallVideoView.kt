package com.onionmessenger.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.util.Size
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onionmessenger.app.R
import com.onionmessenger.app.calls.CallVideo
import com.onionmessenger.app.calls.LiveCover
import com.onionmessenger.app.files.PictureEdit
import java.util.concurrent.Executors

/** How the user's own picture goes out, kept from one call to the next while the app runs. */
internal object CallCamera {
    /** Off at the start of every call: turning it on is always the user's choice. */
    var on by mutableStateOf(false)
    var front by mutableStateOf(true)

    /** Faces are covered unless the user says otherwise; null leaves them as they are. */
    var style by mutableStateOf<PictureEdit.Style?>(PictureEdit.Style.EMOJI)
    var blurRest by mutableStateOf(false)
}

/** The other person's picture, or [fallback] while there is none, with the user's own in a corner. */
@Composable
internal fun CallPictures(video: CallVideo.Running, modifier: Modifier, fallback: @Composable () -> Unit) {
    val remoteOn by video.remoteOn.collectAsStateWithLifecycle()
    val own by video.localPicture.collectAsStateWithLifecycle()
    Box(modifier, contentAlignment = Alignment.Center) {
        if (remoteOn) RemotePicture(video, Modifier.fillMaxSize()) else fallback()
        if (CallCamera.on) {
            Box(Modifier.align(Alignment.BottomEnd).padding(8.dp).width(96.dp).aspectRatio(3f / 4f).clip(RoundedCornerShape(12.dp))) {
                own?.let {
                    Image(it.asImageBitmap(), stringResource(R.string.call_your_picture), Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } ?: Text(
                    stringResource(R.string.call_camera_starting), Modifier.align(Alignment.Center).padding(4.dp),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            LiveCamera(video)
        }
    }
}

@Composable
private fun RemotePicture(video: CallVideo.Running, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { context ->
                TextureView(context).apply {
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        private var surface: Surface? = null
                        override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
                            surface = Surface(texture).also { video.display = it }
                        }
                        override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = Unit
                        override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                            video.display = null
                            surface?.release()
                            surface = null
                            return true
                        }
                        override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
                    }
                }
            },
            modifier = Modifier.aspectRatio(3f / 4f).clip(RoundedCornerShape(16.dp)),
        )
    }
}

/**
 * Pictures from the camera, upright, faces covered, to [video]. Stops when the app leaves the
 * screen: the camera is never used in the background.
 */
@Composable
private fun LiveCamera(video: CallVideo.Running) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    val front = CallCamera.front
    val cover = remember { LiveCover(CallCamera.style, if (CallCamera.blurRest) LiveCover.MIDDLE else null) }
    cover.style = CallCamera.style
    cover.keep = if (CallCamera.blurRest) LiveCover.MIDDLE else null
    DisposableEffect(front) {
        val executor = Executors.newSingleThreadExecutor()
        var last = 0L
        val analysis = ImageAnalysis.Builder()
            .setResolutionSelector(
                ResolutionSelector.Builder().setResolutionStrategy(
                    ResolutionStrategy(Size(640, 480), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
                ).build(),
            )
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .build()
        analysis.setAnalyzer(executor) { image ->
            try {
                val now = System.nanoTime()
                if (now - last >= FRAME_NANOS) {
                    last = now
                    val upright = upright(image.toBitmap(), image.imageInfo.rotationDegrees)
                    cover.cover(upright)?.let(video::offer)
                }
            } catch (_: RuntimeException) {
                // One picture fewer.
            } finally {
                image.close()
            }
        }
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val provider = future.get()
            val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
            runCatching { provider.bindToLifecycle(lifecycle, selector, analysis) }
                .onFailure { if (front) CallCamera.front = false else CallCamera.on = false }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            runCatching { future.get().unbind(analysis) }
            analysis.clearAnalyzer()
            executor.shutdown()
        }
    }
    DisposableEffect(Unit) { onDispose { cover.stop() } }
}

/** Turned upright and cut to 3:4 upright, [SIDE] pixels wide. */
private fun upright(frame: Bitmap, degrees: Int): Bitmap {
    val turned = degrees % 180 != 0
    val width = if (turned) frame.height else frame.width
    val height = if (turned) frame.width else frame.height
    // The largest 3:4 upright part in the middle.
    val cropWidth = minOf(width, height * 3 / 4)
    val scale = SIDE.toFloat() / cropWidth
    val matrix = Matrix().apply {
        postTranslate(-frame.width / 2f, -frame.height / 2f)
        postRotate(degrees.toFloat())
        postScale(scale, scale)
        postTranslate(SIDE / 2f, SIDE * 4 / 3 / 2f)
    }
    val result = Bitmap.createBitmap(SIDE, SIDE * 4 / 3, Bitmap.Config.ARGB_8888)
    android.graphics.Canvas(result).drawBitmap(frame, matrix, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
    return result
}

/** Camera on and off, front and back, and how faces are covered. */
@Composable
internal fun CameraControls(video: CallVideo.Running?) {
    if (video == null) return
    val context = LocalContext.current
    val denied = stringResource(R.string.call_camera_denied)
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) CallCamera.on = true else context.say(denied)
    }
    androidx.compose.foundation.layout.Row(
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton({
            if (CallCamera.on) {
                CallCamera.on = false
            } else if (context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                CallCamera.on = true
            } else {
                ask.launch(Manifest.permission.CAMERA)
            }
        }) {
            SmallIcon(R.drawable.ic_camera, null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (CallCamera.on) R.string.call_camera_off else R.string.call_camera_on))
        }
        if (CallCamera.on) {
            androidx.compose.material3.IconButton({ CallCamera.front = !CallCamera.front }) {
                SmallIcon(R.drawable.ic_switch_camera, stringResource(R.string.call_switch_camera))
            }
            FacesChoice()
        }
    }
}

@Composable
private fun FacesChoice() {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton({ open = true }) {
            Text(stringResource(R.string.call_faces, stringResource(styleLabel(CallCamera.style))))
        }
        DropdownMenu(open, { open = false }) {
            for (choice in listOf(PictureEdit.Style.EMOJI, PictureEdit.Style.BLUR, PictureEdit.Style.BLACK, null)) {
                DropdownMenuItem(
                    text = { Text(stringResource(styleLabel(choice))) },
                    onClick = { CallCamera.style = choice; open = false },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.call_blur_rest)) },
                leadingIcon = { Checkbox(CallCamera.blurRest, null) },
                onClick = { CallCamera.blurRest = !CallCamera.blurRest },
            )
            Text(
                stringResource(R.string.call_faces_note), Modifier.width(260.dp).padding(16.dp, 8.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun styleLabel(style: PictureEdit.Style?) = when (style) {
    PictureEdit.Style.EMOJI -> R.string.picture_emoji
    PictureEdit.Style.BLUR -> R.string.picture_blur
    PictureEdit.Style.BLACK -> R.string.picture_black
    null -> R.string.call_faces_shown
}

private const val SIDE = 360
private const val FRAME_NANOS = 80_000_000L
