package com.onionmessenger.app.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SendSizeTest {
    @Test
    fun unknownNamesMeanNormal() {
        assertEquals(SendSize.NORMAL, SendSize.of("SOMETHING"))
        assertEquals(SendSize.SAVE_DATA, SendSize.of("SAVE_DATA"))
    }

    @Test
    fun savingDataIsSmallerInEveryWay() {
        val normal = SendSize.NORMAL
        val saving = SendSize.SAVE_DATA
        assertTrue(saving.pictureSide < normal.pictureSide && saving.pictureQuality < normal.pictureQuality)
        assertTrue(saving.videoSide < normal.videoSide && saving.videoBitRate < normal.videoBitRate)
        assertTrue(saving.videoAudioBitRate < normal.videoAudioBitRate && saving.voiceBitRate < normal.voiceBitRate)
        // About 1.5 MB a minute.
        assertTrue((saving.videoBitRate + saving.videoAudioBitRate) * 60 / 8 in 1_200_000..1_700_000)
        assertTrue(!SendSize.ORIGINAL.shrinks)
    }
}
