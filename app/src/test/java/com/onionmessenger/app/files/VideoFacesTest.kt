package com.onionmessenger.app.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoFacesTest {
    private val face = PictureEdit.Area(0.1f, 0.1f, 0.3f, 0.3f)
    private val moved = PictureEdit.Area(0.2f, 0.1f, 0.4f, 0.3f)
    private val elsewhere = PictureEdit.Area(0.7f, 0.6f, 0.9f, 0.8f)

    private fun centreX(a: PictureEdit.Area) = (a.left + a.right) / 2

    @Test
    fun aFaceSeenTwiceIsFollowedInBetween() {
        val track = VideoFaces.Track(listOf(listOf(face), listOf(moved)))
        val half = track.at(VideoFaces.STEP_US / 2)
        assertEquals(1, half.size)
        assertEquals(0.25f, centreX(half[0]), 0.001f)
    }

    @Test
    fun coveredAreasAreAboutThirtyPercentLarger() {
        val track = VideoFaces.Track(listOf(listOf(face)))
        val area = track.at(0).single()
        assertEquals(0.2f * 1.3f, area.right - area.left, 0.001f)
        assertEquals(centreX(face), centreX(area), 0.001f)
    }

    @Test
    fun aFaceSeenOnlyOnceIsStillCoveredUntilTheNextLook() {
        val track = VideoFaces.Track(listOf(listOf(face), listOf(elsewhere), emptyList()))
        // Between the first two looks both faces are covered: they are too far apart to be one.
        assertEquals(2, track.at(VideoFaces.STEP_US / 2).size)
        // Just before a look that finds nothing, the face last seen stays covered.
        assertEquals(1, track.at(VideoFaces.STEP_US + VideoFaces.STEP_US / 2).size)
        // After the last look, what it found.
        assertTrue(track.at(10 * VideoFaces.STEP_US).isEmpty())
    }

    @Test
    fun growingStaysInsideThePicture() {
        val area = VideoFaces.grow(PictureEdit.Area(0f, 0f, 1f, 1f))
        assertEquals(PictureEdit.Area(0f, 0f, 1f, 1f), area)
    }

    @Test
    fun theUserAreasCoverTheWholeVideo() {
        val cover = VideoFaces.Cover(VideoFaces.Track(listOf(emptyList(), listOf(face))), PictureEdit.Style.BLUR, listOf(elsewhere))
        assertEquals(listOf(elsewhere), cover.areasAt(0).take(1))
        assertEquals(2, cover.areasAt(VideoFaces.STEP_US).size)
    }
}
