package com.onionmessenger.app.files

/**
 * How large pictures, videos and voice messages are sent. Smaller ones cost less data and get
 * through slow or blocked connections sooner. Hidden details are removed at every size.
 */
enum class SendSize(
    /** Longer side of pictures, in pixels, and their WebP quality. */
    val pictureSide: Int,
    val pictureQuality: Int,
    /** Shorter side of videos, in pixels; 0 sends them as they are. */
    val videoSide: Int,
    val videoBitRate: Int,
    /** At most this many frames a second; 0 keeps the frame rate. */
    val videoFrameRate: Int,
    val videoAudioBitRate: Int,
    /** Voice messages in Opus; older phones without an Opus encoder use AAC at [voiceAacBitRate]. */
    val voiceBitRate: Int,
    val voiceAacBitRate: Int,
) {
    NORMAL(1600, 75, 480, 600_000, 30, 64_000, 16_000, 16_000),
    SAVE_DATA(1024, 60, 360, 250_000, 15, 32_000, 8_000, 16_000),

    /** For slow, blocked or costly connections: about 1 MB a minute of video, 45 kB of voice. */
    MINIMUM(800, 50, 240, 110_000, 12, 24_000, 6_000, 16_000),

    /** Pictures and videos as chosen, with hidden details removed; voice a little clearer. */
    ORIGINAL(PictureEdit.MAX_SIDE, 90, 0, 0, 0, 0, 24_000, 24_000),
    ;

    val shrinks get() = this != ORIGINAL

    /** Nothing is downloaded on a metered network without asking. */
    val savesData get() = this == SAVE_DATA || this == MINIMUM

    /** Roughly how many bytes a video of [seconds] becomes, or null if it is sent as it is. */
    fun videoBytes(seconds: Double): Long? = if (shrinks) ((videoBitRate + videoAudioBitRate) * seconds / 8).toLong() else null

    companion object {
        fun of(name: String) = entries.firstOrNull { it.name == name } ?: NORMAL
    }
}
