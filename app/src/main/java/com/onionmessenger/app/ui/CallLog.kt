package com.onionmessenger.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.onionmessenger.app.R
import com.onionmessenger.app.messenger.EndReason
import com.onionmessenger.app.messenger.Message

/** The words for a call in the chat: "Outgoing call · 3:12", "Missed call", "Outgoing call · Busy". */
@Composable
internal fun callLine(message: Message): String {
    val call = message.call ?: return message.text
    val kind = stringResource(if (message.isOutgoing) R.string.call_outgoing else R.string.call_incoming)
    if (call.seconds > 0) return "$kind · ${duration(call.seconds)}"
    val reason = EndReason.entries.firstOrNull { it.name == call.reason }
    if (!message.isOutgoing && reason != EndReason.DECLINED) return stringResource(R.string.call_missed)
    val why = when (reason) {
        EndReason.DECLINED -> R.string.call_declined
        EndReason.BUSY -> R.string.call_busy
        EndReason.UNREACHABLE -> R.string.call_unreachable
        EndReason.LOST -> R.string.call_lost
        EndReason.NO_ANSWER, EndReason.MISSED -> R.string.call_no_answer
        EndReason.HUNG_UP, null -> R.string.call_cancelled
    }
    return "$kind · ${stringResource(why)}"
}
