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
}
