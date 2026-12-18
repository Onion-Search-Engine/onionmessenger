package com.onionmessenger.app.messenger

import com.onionmessenger.app.voice.VoiceDisguise

/**
 * A voice call with one contact, as the app shows it. At most one call exists at a time; another
 * contact calling meanwhile hears that the line is busy.
 */
sealed interface CallState {
    val contactId: String

    /** Reaching the contact's phone. */
    data class Calling(override val contactId: String) : CallState

    /** Their phone rings. */
    data class Ringing(override val contactId: String) : CallState

    /** They call us. */
    data class Incoming(override val contactId: String) : CallState

    /** Talking since [since] (ms on the monotonic clock), over [route], a transport scheme such as "tor". */
    data class Active(override val contactId: String, val since: Long, val route: String) : CallState

    /** Shown briefly, then the call is gone. */
    data class Ended(override val contactId: String, val reason: EndReason, val seconds: Long) : CallState
}

enum class EndReason { HUNG_UP, DECLINED, BUSY, NO_ANSWER, UNREACHABLE, LOST, MISSED }

/**
 * Records, encodes, decodes and plays the sound of a call. Kept apart from the messenger, which only
 * moves the packets, so that tests can run without a microphone.
 */
interface CallMedia {
    /** Starts both directions. [onPacket] is called on a thread of its own with each encoded packet to send. */
    fun start(compact: Boolean, voice: VoiceDisguise.Preset, onPacket: (ByteArray) -> Unit): Session

    interface Session {
        /** A packet from the other phone, in the order sent. Returns at once. */
        fun play(packet: ByteArray)

        var muted: Boolean
        var speaker: Boolean

        /** How the user's voice is changed before it is sent; can change during the call. */
        var voice: VoiceDisguise.Preset
        fun stop()
    }
}

/** The byte in a CALL_STATE frame. */
internal object CallSignal {
    const val RINGING = 1
    const val ANSWER = 2
    const val DECLINE = 3
    const val HANG_UP = 4
    const val BUSY = 5

    /**
     * Since 0.20: the phone called has video too. Sent right after RINGING, and only to a caller whose
     * announcement said it has video: a 0.19 phone would take an unknown signal for the end of the call.
     */
    const val VIDEO = 6

    /**
     * Since 0.20.1, every few seconds while talking: the first byte of a CALL_STATE body of two bytes,
     * which older versions pass over, as they only read bodies of one. A muted phone sends no sound, so
     * without this its silence could not be told from a broken connection.
     */
    const val STILL_HERE = 7
}

/**
 * @property stillHereMillis how often each phone says that it is still there while talking.
 * @property lostMillis without a sign from the other phone for this long, the call has ended.
 * @property goodbyeMillis how long hanging up may take to be sent.
 */
class CallTiming(val stillHereMillis: Long = 4_000, val lostMillis: Long = 18_000, val goodbyeMillis: Long = 2_000)

/** Bits in [MessagePayload.features] of a call's announcement. */
internal object CallFeatures {
    /** The caller can send and show video (0.20 and later). */
    const val VIDEO = 1
}

/**
 * Encodes and decodes the pictures of a call, and paces them to what the connection carries. Kept
 * apart from the messenger, like [CallMedia], so that tests can run without a camera.
 */
interface CallVideoMedia {
    /**
     * Starts once both phones have video. Nothing is sent until the user turns the camera on.
     * [send] is called on a thread of its own with each VIDEO body; [acknowledge] with each VIDEO_ACK body.
     * @param compact the lowest quality, to save data.
     */
    fun start(compact: Boolean, send: (ByteArray) -> Unit, acknowledge: (ByteArray) -> Unit): VideoSession

    interface Session {
        /** The body of a VIDEO frame from the other phone. Returns at once. */
        fun receive(packet: ByteArray)

        /** The body of a VIDEO_ACK frame from the other phone. */
        fun acknowledged(ack: ByteArray)
        fun stop()
    }
}

/** What the UI needs of a call's video; the implementation adds the camera and the screen. */
typealias VideoSession = CallVideoMedia.Session
