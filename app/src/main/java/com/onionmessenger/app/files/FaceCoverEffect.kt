package com.onionmessenger.app.files

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.RectF
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.CanvasOverlay
import androidx.media3.effect.GlEffect
import androidx.media3.effect.OverlayEffect

/**
 * Covers areas of each frame on the phone's graphics chip, as the video is encoded anew: blurred
 * into a few blocks of their average colour, from which the face cannot be recovered, or black.
 * Optionally everything outside one area is blurred too. Works on any frame source that Media3
 * effects take, so a live picture can use it as well.
 *
 * @param areasAt what to cover at a time in microseconds, in fractions of the upright frame from
 *   its top left corner. Called once a frame, on the graphics thread.
 */
@OptIn(UnstableApi::class)
class FaceCoverEffect(
    private val areasAt: (Long) -> List<PictureEdit.Area>,
    private val black: Boolean,
    private val keep: PictureEdit.Area?,
) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): BaseGlShaderProgram = Program(areasAt, black, keep)

    private class Program(
        private val areasAt: (Long) -> List<PictureEdit.Area>,
        private val black: Boolean,
        private val keep: PictureEdit.Area?,
    ) : BaseGlShaderProgram(false, 1) {
        private val program = try {
            GlProgram(VERTEX, FRAGMENT).apply {
                setBufferAttribute("aFramePosition", GlUtil.getNormalizedCoordinateBounds(), GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE)
            }
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
        private var width = 1
        private var height = 1

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            width = inputWidth
            height = inputHeight
            return Size(inputWidth, inputHeight)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                val areas = areasAt(presentationTimeUs).take(MAX_AREAS)
                program.use()
                program.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
                program.setFloatsUniform("uSize", floatArrayOf(width.toFloat(), height.toFloat()))
                program.setIntUniform("uCount", areas.size)
                program.setIntUniform("uBlack", if (black) 1 else 0)
                for (i in 0 until MAX_AREAS) program.setFloatsUniform("uArea$i", areas.getOrNull(i)?.let(::pixels) ?: FloatArray(4))
                program.setIntUniform("uKeepOn", if (keep != null) 1 else 0)
                program.setFloatsUniform("uKeep", keep?.let(::pixels) ?: FloatArray(4))
                program.setFloatUniform("uKeepBlock", maxOf(width, height).toFloat() / VideoFaces.KEEP_BLOCKS)
                program.bindAttributesAndUniforms()
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            } catch (e: GlUtil.GlException) {
                throw VideoFrameProcessingException(e, presentationTimeUs)
            }
        }

        // In the frame's pixels, which OpenGL counts from the bottom.
        private fun pixels(area: PictureEdit.Area) = floatArrayOf(
            area.left * width, (1 - area.bottom) * height, area.right * width, (1 - area.top) * height,
        )

        override fun release() {
            super.release()
            try {
                program.delete()
            } catch (e: GlUtil.GlException) {
                throw VideoFrameProcessingException(e)
            }
        }
    }

    /** Draws a face over each covered area, for [PictureEdit.Style.EMOJI]; goes after the blur. */
    class Faces(private val areasAt: (Long) -> List<PictureEdit.Area>) : CanvasOverlay(true) {
        override fun onDraw(canvas: Canvas, presentationTimeUs: Long) {
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            val width = canvas.width.toFloat()
            val height = canvas.height.toFloat()
            for (area in areasAt(presentationTimeUs).take(MAX_AREAS)) {
                PictureEdit.drawFace(canvas, RectF(area.left * width, area.top * height, area.right * width, area.bottom * height))
            }
        }
    }

    companion object {
        /** Covered at once in a frame; more than this many faces in one video are rare. */
        const val MAX_AREAS = 8
        private const val BLOCKS = 5

        /** The effects for [cover], in order. */
        fun effects(cover: VideoFaces.Cover): List<androidx.media3.common.Effect> {
            val areasAt = cover.track?.let { { time: Long -> cover.areasAt(time) } } ?: { _: Long -> cover.areas }
            val list = mutableListOf<androidx.media3.common.Effect>(
                FaceCoverEffect(areasAt, cover.style == PictureEdit.Style.BLACK, cover.keep),
            )
            if (cover.style == PictureEdit.Style.EMOJI) list += OverlayEffect(listOf(Faces(areasAt)))
            return list
        }

        private const val VERTEX = """
attribute vec4 aFramePosition;
varying vec2 vTexSamplingCoord;
void main() {
  gl_Position = aFramePosition;
  vTexSamplingCoord = aFramePosition.xy * 0.5 + 0.5;
}
"""

        // A covered pixel takes the average of 16 points spread over its block.
        private val FRAGMENT = """
precision highp float;
uniform sampler2D uTexSampler;
uniform vec2 uSize;
uniform int uCount;
uniform int uBlack;
${(0 until MAX_AREAS).joinToString("\n") { "uniform vec4 uArea$it;" }}
uniform int uKeepOn;
uniform vec4 uKeep;
uniform float uKeepBlock;
varying vec2 vTexSamplingCoord;

vec4 blocks(vec2 p, vec2 origin, float block) {
  vec2 start = origin + floor((p - origin) / block) * block;
  vec4 sum = vec4(0.0);
  for (int i = 0; i < 4; i++) {
    for (int j = 0; j < 4; j++) {
      vec2 q = start + (vec2(float(i), float(j)) + 0.5) * block / 4.0;
      sum += texture2D(uTexSampler, clamp(q, vec2(0.5), uSize - 0.5) / uSize);
    }
  }
  return sum / 16.0;
}

bool inside(vec2 p, vec4 a) {
  return p.x >= a.x && p.x <= a.z && p.y >= a.y && p.y <= a.w;
}

vec4 cover(vec2 p, vec4 a) {
  if (uBlack == 1) return vec4(0.0, 0.0, 0.0, 1.0);
  float block = max(max(a.z - a.x, a.w - a.y) / $BLOCKS.0, 1.0);
  return blocks(p, a.xy, block);
}

void main() {
  vec2 p = vTexSamplingCoord * uSize;
${(0 until MAX_AREAS).joinToString("\n") { "  if (uCount > $it && inside(p, uArea$it)) { gl_FragColor = cover(p, uArea$it); return; }" }}
  if (uKeepOn == 1 && !inside(p, uKeep)) { gl_FragColor = blocks(p, vec2(0.0), uKeepBlock); return; }
  gl_FragColor = texture2D(uTexSampler, vTexSamplingCoord);
}
"""
    }
}
