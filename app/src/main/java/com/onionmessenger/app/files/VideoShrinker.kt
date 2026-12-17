package com.onionmessenger.app.files

import android.content.Context
import android.media.MediaCodecInfo
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.util.UnstableApi
import androidx.annotation.OptIn
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.AudioEncoderSettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * Encodes a video anew, smaller, with the phone's own H.264 and AAC encoders through Media3
 * Transformer: no codec is shipped with the app. The result still goes through [VideoCleaner].
 * Media3 marks these parts as liable to change between its versions, which only matters on updating it.
 */
@OptIn(UnstableApi::class)
object VideoShrinker {
    private const val FOLDER = "shrinking"
    private const val RECORDING = "recording"
    const val MAX_RECORDING_SECONDS = 300
    private const val KEY_FRAME_SECONDS = 3f

    /** Roughly how large [uri] becomes at [size], or null if not known or sent as it is. Blocking. */
    fun estimate(context: Context, uri: Uri, size: SendSize): Long? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: return null
            size.videoBytes(ms / 1000.0)
        } catch (_: RuntimeException) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    /** Left over if the app was stopped while recording or encoding. */
    fun clear(context: Context) {
        File(context.noBackupFilesDir, FOLDER).deleteRecursively()
        File(context.noBackupFilesDir, RECORDING).deleteRecursively()
    }

    /** Where the in-app camera records a video: readable by the app only, and never more than one. */
    fun newRecording(context: Context): File {
        val folder = File(context.noBackupFilesDir, RECORDING)
        folder.deleteRecursively()
        folder.mkdirs()
        return File(folder, "video.mp4")
    }

    /**
     * Encodes [uri] anew at [size], with [cover] applied if given. At [SendSize.ORIGINAL] only the
     * cover changes it, and the phone chooses the bit rate.
     * @throws IOException if the phone cannot do it; the caller may offer to send it as it is.
     */
    suspend fun shrink(context: Context, uri: Uri, size: SendSize, cover: VideoFaces.Cover? = null, onProgress: (Int) -> Unit): File {
        val folder = File(context.noBackupFilesDir, FOLDER)
        val output = File(folder, "video.mp4")
        val shortSide = withContext(Dispatchers.IO) {
            folder.deleteRecursively()
            if (!folder.mkdirs()) throw IOException("Cannot make a folder")
            shortSideOf(context, uri)
        }
        val video = mutableListOf<Effect>()
        // Covered first, at full size, so that nothing of a face is left in the pixels that remain.
        if (cover != null) video += FaceCoverEffect.effects(cover)
        if (size.videoSide > 0 && (shortSide == null || shortSide > size.videoSide)) video += Presentation.createForShortSide(size.videoSide)
        if (size.videoFrameRate > 0) video += FrameDropEffect.createDefaultFrameDropEffect(size.videoFrameRate.toFloat())
        val mono = ChannelMixingAudioProcessor().apply {
            // Media3 knows how to mix only one or two channels by itself.
            for (channels in 1..8) putChannelMixingMatrix(ChannelMixingMatrix(channels, 1, FloatArray(channels) { 1f / channels }))
        }
        val item = EditedMediaItem.Builder(MediaItem.fromUri(uri)).setEffects(Effects(if (size.shrinks) listOf(mono) else emptyList(), video))
            .build()
        val encoders = DefaultEncoderFactory.Builder(context).apply {
            if (size.videoBitRate > 0) {
                // A constant bit rate: with a variable one, Android 13 and later keep a minimum quality
                // and may send twice the bytes asked for. Media3 picks another encoder, or the variable
                // rate, where a phone cannot do it. Few key frames leave more bytes for the picture.
                setRequestedVideoEncoderSettings(
                    VideoEncoderSettings.Builder().setBitrate(size.videoBitRate)
                        .setBitrateMode(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR)
                        .setiFrameIntervalSeconds(KEY_FRAME_SECONDS).build(),
                )
            }
            if (size.videoAudioBitRate > 0) setRequestedAudioEncoderSettings(AudioEncoderSettings.Builder().setBitrate(size.videoAudioBitRate).build())
        }.build()
        return withContext(Dispatchers.Main) {
            coroutineScope {
                val done = CompletableResult()
                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .setEncoderFactory(encoders)
                    .addListener(done)
                    .build()
                val progress = launch {
                    val holder = ProgressHolder()
                    while (isActive) {
                        if (transformer.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) onProgress(holder.progress)
                        delay(500)
                    }
                }
                try {
                    suspendCancellableCoroutine { continuation ->
                        done.continuation = continuation
                        continuation.invokeOnCancellation { transformer.cancel() }
                        transformer.start(item, output.path)
                    }
                    output
                } catch (e: Throwable) {
                    withContext(Dispatchers.IO) { folder.deleteRecursively() }
                    throw e
                } finally {
                    progress.cancel()
                }
            }
        }
    }

    private class CompletableResult : Transformer.Listener {
        var continuation: kotlinx.coroutines.CancellableContinuation<Unit>? = null

        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
            continuation?.resume(Unit)
        }

        override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
            continuation?.resumeWithException(IOException("Cannot encode the video", exportException))
        }
    }

    private fun shortSideOf(context: Context, uri: Uri): Int? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
            if (width == null || height == null) null else minOf(width, height)
        } catch (_: RuntimeException) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}
