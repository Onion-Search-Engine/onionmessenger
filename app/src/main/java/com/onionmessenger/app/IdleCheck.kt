package com.onionmessenger.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import com.onionmessenger.app.storage.AppLock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Wakes the app when it may have gone unopened for too long, also after the phone restarts. Android
 * delivers these alarms late rather than early, by up to an hour or so: the deadline is a day, not a minute.
 */
object IdleCheck {
    private const val EVERY = 6 * 60 * 60_000L
    private const val EXTRA_PRETEND_DAYS = "pretend_days"

    /** Checks every few hours while a deadline is set, or stops checking if [deadline] is null. */
    fun schedule(context: Context, deadline: Long?) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val wake = PendingIntent.getBroadcast(
            context, 0, Intent(context, Receiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        if (deadline == null) {
            alarms.cancel(wake)
            return
        }
        val now = System.currentTimeMillis()
        // The reminder is due a day before, so the next look is never later than that.
        val next = listOf(deadline - AppLock.DAY, deadline, now + EVERY).filter { it > now }.minOrNull() ?: (now + EVERY)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, wake)
    }

    /** The alarm, and the phone starting up. */
    class Receiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val pending = goAsync()
            val app = context.applicationContext as OnionMessengerApp
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    // For trying it out: debug builds can be told to pretend that days have passed.
                    val debug = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
                    val pretend = if (debug) intent.getFloatExtra(EXTRA_PRETEND_DAYS, 0f) else 0f
                    app.checkIdle(System.currentTimeMillis() + (pretend * AppLock.DAY).toLong())
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
