package com.onionmessenger.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

/** Keeps the app reachable in the background. The connections themselves live in [OnionMessengerApp]. */
class ConnectionService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as OnionMessengerApp
        if (intent?.action == ACTION_DISCONNECT) {
            app.disconnect()
            return START_NOT_STICKY
        }
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification())
        }
        // Android may have restarted us after killing the process, with no activity around. Without
        // the app password nothing can be read then, so the service waits for the user instead.
        if (app.lock.options.value.hasPassword && app.currentKey() == null) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        app.goOnline()
        return START_STICKY
    }

    private fun notification(): Notification {
        val texts = AppLanguage.wrap(this)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, texts.getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW).apply {
                description = texts.getString(R.string.channel_description)
                setShowBadge(false)
            },
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val disconnect = PendingIntent.getService(
            this, 0, Intent(this, ConnectionService::class.java).setAction(ACTION_DISCONNECT), PendingIntent.FLAG_IMMUTABLE,
        )
        val disguise = Disguise.current(this)
        val (title, text) = if (disguise == Disguise.NONE) {
            texts.getString(R.string.notification_title) to texts.getString(R.string.notification_text)
        } else {
            texts.getString(disguise.label) to texts.getString(R.string.disguise_running)
        }
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(disguise.notificationIcon)
            .setColor(getColor(R.color.brand))
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, texts.getString(R.string.disconnect), disconnect).build())
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "connection"
        private const val NOTIFICATION_ID = 1
        private const val ACTION_DISCONNECT = "com.onionmessenger.app.DISCONNECT"

        fun start(context: Context) {
            context.startForegroundService(Intent(context, ConnectionService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ConnectionService::class.java))
        }
    }
}
