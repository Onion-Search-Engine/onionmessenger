package com.onionmessenger.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import com.onionmessenger.app.messenger.CallState
import com.onionmessenger.app.messenger.EndReason
import com.onionmessenger.app.messenger.Messenger
import kotlinx.coroutines.flow.collect

/**
 * Keeps the microphone open while a call goes on, even with the screen off or another app in front:
 * Android allows that only to a foreground service that says so. Also hangs up from its notification.
 */
class CallService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as OnionMessengerApp
        if (intent?.action == ACTION_HANG_UP) {
            app.runningMessenger()?.hangUp()
            return START_NOT_STICKY
        }
        val notification = ongoing(this)
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                startForeground(ONGOING_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            } else {
                startForeground(ONGOING_ID, notification)
            }
        } catch (_: RuntimeException) {
            // Started from the background after all: the call goes on while the app is in front.
            stopSelf()
        }
        return START_NOT_STICKY
    }

    companion object {
        private const val ACTION_HANG_UP = "hang_up"
        private const val CALL_CHANNEL = "calls"
        private const val ONGOING_CHANNEL = "call_ongoing"
        private const val RINGING_ID = 41
        private const val ONGOING_ID = 42
        private const val MISSED_ID = 43

        /**
         * Follows the calls of [messenger] for as long as it runs: rings for an incoming call, keeps
         * the service up during one, and says when one was missed. The texts never name the contact:
         * other apps may read notifications, and the lock screen shows them.
         */
        suspend fun follow(context: Context, messenger: Messenger) {
            val manager = context.getSystemService(NotificationManager::class.java)
            var previous: CallState? = null
            messenger.call.collect { call ->
                if (call is CallState.Incoming && previous !is CallState.Incoming) manager.notify(RINGING_ID, ringing(context))
                if (call !is CallState.Incoming) manager.cancel(RINGING_ID)
                // Started while the user is at the app, which Android requires for the microphone.
                if (call is CallState.Calling || (call is CallState.Active && previous is CallState.Incoming)) start(context)
                if (call == null || call is CallState.Ended) context.stopService(Intent(context, CallService::class.java))
                if (call is CallState.Ended && call.reason == EndReason.MISSED) manager.notify(MISSED_ID, missed(context))
                previous = call
            }
        }

        private fun start(context: Context) {
            try {
                context.startForegroundService(Intent(context, CallService::class.java))
            } catch (_: RuntimeException) {
                // Not allowed from the background: the call still works while the app is open.
            }
        }

        private fun channels(context: Context) {
            val texts = AppLanguage.wrap(context)
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CALL_CHANNEL, texts.getString(R.string.calls), NotificationManager.IMPORTANCE_HIGH).apply {
                    setSound(
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
                        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
                    )
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 800, 800)
                },
            )
            manager.createNotificationChannel(
                NotificationChannel(ONGOING_CHANNEL, texts.getString(R.string.call_ongoing_channel), NotificationManager.IMPORTANCE_LOW),
            )
        }

        private fun open(context: Context, code: Int, answer: Boolean = false) = PendingIntent.getActivity(
            context, code, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_CALL, true)
                .putExtra(MainActivity.EXTRA_ANSWER, answer).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        private fun hangUpAction(context: Context, label: String) = Notification.Action.Builder(
            null, label,
            PendingIntent.getService(
                context, 1, Intent(context, CallService::class.java).setAction(ACTION_HANG_UP), PendingIntent.FLAG_IMMUTABLE,
            ),
        ).build()

        private fun ringing(context: Context): Notification {
            channels(context)
            val texts = AppLanguage.wrap(context)
            val disguise = Disguise.current(context)
            val title = if (disguise == Disguise.NONE) texts.getString(R.string.call_incoming) else texts.getString(disguise.label)
            val text = if (disguise == Disguise.NONE) texts.getString(R.string.call_incoming_body) else texts.getString(R.string.disguise_notification)
            val notification = Notification.Builder(context, CALL_CHANNEL)
                .setSmallIcon(disguise.notificationIcon)
                .setColor(context.getColor(R.color.brand))
                .setContentTitle(title)
                .setContentText(text)
                .setCategory(Notification.CATEGORY_CALL)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(open(context, 2))
                .setFullScreenIntent(open(context, 3), true)
                .addAction(hangUpAction(context, texts.getString(R.string.call_decline)))
                .addAction(Notification.Action.Builder(null, texts.getString(R.string.call_answer), open(context, 6, answer = true)).build())
                .setOngoing(true)
                .build()
            // Rings until answered, declined or given up, as a phone does.
            notification.flags = notification.flags or Notification.FLAG_INSISTENT
            return notification
        }

        private fun ongoing(context: Context): Notification {
            channels(context)
            val texts = AppLanguage.wrap(context)
            val disguise = Disguise.current(context)
            val title = if (disguise == Disguise.NONE) texts.getString(R.string.call_ongoing) else texts.getString(disguise.label)
            return Notification.Builder(context, ONGOING_CHANNEL)
                .setSmallIcon(disguise.notificationIcon)
                .setColor(context.getColor(R.color.brand))
                .setContentTitle(title)
                .setCategory(Notification.CATEGORY_CALL)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(open(context, 4))
                .addAction(hangUpAction(context, texts.getString(R.string.call_hang_up)))
                .setOngoing(true)
                .build()
        }

        private fun missed(context: Context): Notification {
            channels(context)
            val texts = AppLanguage.wrap(context)
            val disguise = Disguise.current(context)
            val text = if (disguise == Disguise.NONE) texts.getString(R.string.call_missed) else texts.getString(R.string.disguise_notification)
            // The quiet channel: a missed call has nothing left to ring for.
            return Notification.Builder(context, ONGOING_CHANNEL)
                .setSmallIcon(disguise.notificationIcon)
                .setColor(context.getColor(R.color.brand))
                .setContentTitle(texts.getString(if (disguise == Disguise.NONE) R.string.calls else disguise.label))
                .setContentText(text)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(open(context, 5))
                .setAutoCancel(true)
                .build()
        }
    }
}
