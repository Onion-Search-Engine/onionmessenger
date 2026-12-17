package com.onionmessenger.app.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SendSizeTest {
    @Test
    fun unknownNamesMeanNormal() {
        assertEquals(SendSize.NORMAL, SendSize.of("SOMETHING"))
        assertEquals(SendSize.SAVE_DATA, SendSize.of("SAVE_DATA"))
        assertEquals(SendSize.MINIMUM, SendSize.of("MINIMUM"))
    }

    @Test
    fun eachLevelIsSmallerInEveryWay() {
        for ((larger, smaller) in listOf(SendSize.NORMAL to SendSize.SAVE_DATA, SendSize.SAVE_DATA to SendSize.MINIMUM)) {
            assertTrue(smaller.pictureSide < larger.pictureSide && smaller.pictureQuality < larger.pictureQuality)
            assertTrue(smaller.videoSide < larger.videoSide && smaller.videoBitRate < larger.videoBitRate)
            assertTrue(smaller.videoFrameRate < larger.videoFrameRate)
            assertTrue(smaller.videoAudioBitRate < larger.videoAudioBitRate && smaller.voiceBitRate < larger.voiceBitRate)
        }
        // About 2 MB and 1 MB a minute of video.
        assertTrue(SendSize.SAVE_DATA.videoBytes(60.0)!! in 1_800_000L..2_300_000L)
        assertTrue(SendSize.MINIMUM.videoBytes(60.0)!! in 800_000L..1_200_000L)
        // Opus goes no lower.
        assertEquals(6_000, SendSize.MINIMUM.voiceBitRate)
        assertTrue(!SendSize.ORIGINAL.shrinks)
        assertNull(SendSize.ORIGINAL.videoBytes(60.0))
    }

    @Test
    fun savingLevelsAskBeforeDownloading() {
        assertTrue(SendSize.SAVE_DATA.savesData && SendSize.MINIMUM.savesData)
        assertTrue(!SendSize.NORMAL.savesData && !SendSize.ORIGINAL.savesData)
    }
}
