package com.onionmessenger.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.onionmessenger.app.contacts.Contact
import com.onionmessenger.app.messenger.ConversationStore
import com.onionmessenger.app.messenger.Conversations
import com.onionmessenger.app.messenger.RequestStore
import com.onionmessenger.app.settings.SettingsStore
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Tells the user about new messages. Unless they ask for more, a single notification says only that
 * something arrived: other apps may read notifications, and Android can keep a history of them.
 */
class MessageNotifier(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    suspend fun run(store: ConversationStore, requests: RequestStore, settings: SettingsStore, visibleChat: StateFlow<String?>) = coroutineScope {
        launch { announceRequests(requests, visibleChat) }
        var previous = store.conversations.value
        var preview = settings.settings.value.notificationPreview
        combine(store.conversations, settings.settings) { data, current -> data to current.notificationPreview }
            .collect { (data, wanted) ->
                if (wanted != preview) {
                    // Nothing shown before may outlive the change.
                    previous.contacts.forEach { manager.cancel(tagOf(it), MESSAGE_ID) }
                    manager.cancel(MESSAGE_ID)
                    preview = wanted
                }
                if (data !== previous) update(previous, data, preview, visibleChat.value)
                previous = data
            }
    }

    /** Never says who it is: the name is made up by a stranger. */
    private suspend fun announceRequests(requests: RequestStore, visibleChat: StateFlow<String?>) {
        var known = requests.requests.value.pending.map { it.id }.toSet()
        requests.requests.collect { current ->
            val pending = current.pending.map { it.id }.toSet()
            if (pending.isEmpty()) manager.cancel(REQUEST_ID)
            if (!known.containsAll(pending) && visibleChat.value != ALL_CHATS && visibleChat.value != REQUESTS) {
                val texts = AppLanguage.wrap(context)
                val disguise = Disguise.current(context)
                val text = if (disguise == Disguise.NONE) texts.getString(R.string.request_new) else texts.getString(R.string.disguise_notification)
                manager.notify(REQUEST_ID, build(texts.getString(disguise.label), text, pending.size, null))
            }
            known = pending
        }
    }

    private fun update(old: Conversations, new: Conversations, preview: Boolean, visibleChat: String?) {
        // Read or removed.
        old.contacts.filter { it.unread > 0 && (new.contact(it.id)?.unread ?: 0) == 0 }
            .forEach { manager.cancel(tagOf(it), MESSAGE_ID) }
        if (new.contacts.none { it.unread > 0 }) manager.cancel(MESSAGE_ID)

        val arrived = new.contacts.filter { it.unread > (old.contact(it.id)?.unread ?: 0) && it.id != visibleChat }
        if (arrived.isEmpty() || visibleChat == ALL_CHATS) return
        val disguise = Disguise.current(context)
        // A disguised app keeps its notifications as plain as the icon: no names, no text. So do hidden
        // chats, and messages meant to disappear, which a notification could outlive.
        val (named, plain) = arrived.partition { contact ->
            preview && disguise == Disguise.NONE && contact.hidden == null && contact.expiry == null
        }
        named.forEach { contact ->
            val text = new.messages.last { it.contactId == contact.id && !it.isOutgoing }.preview
            manager.notify(tagOf(contact), MESSAGE_ID, build(contact.displayName, text, contact.unread, contact))
        }
        if (plain.isNotEmpty()) {
            val texts = AppLanguage.wrap(context)
            val title = texts.getString(disguise.label)
            val discreet = disguise != Disguise.NONE || plain.any { it.hidden != null }
            val text = texts.getString(if (discreet) R.string.disguise_notification else R.string.new_message)
            manager.notify(MESSAGE_ID, build(title, text, plain.sumOf { it.unread }, null))
        }
    }

    private fun build(title: String, text: String, count: Int, contact: Contact?): Notification {
        val texts = AppLanguage.wrap(context)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, texts.getString(R.string.messages), NotificationManager.IMPORTANCE_HIGH),
        )
        val open = Intent(context, MainActivity::class.java).putExtra(EXTRA_CONTACT, contact?.id)
        // The request code tells the contacts apart: extras alone do not make an intent different.
        val tap = PendingIntent.getActivity(
            context, contact?.let { tagOf(it).hashCode() } ?: 0, open,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(Disguise.current(context).notificationIcon)
            .setColor(context.getColor(R.color.brand))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setNumber(count)
            .setCategory(Notification.CATEGORY_MESSAGE)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
    }

    /** Says that a new version is out. A disguised app says only that something happened. */
    fun announceUpdate(version: String) {
        val texts = AppLanguage.wrap(context)
        manager.createNotificationChannel(
            NotificationChannel(UPDATE_CHANNEL_ID, texts.getString(R.string.updates), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val disguise = Disguise.current(context)
        val text = if (disguise == Disguise.NONE) texts.getString(R.string.update_available, version) else texts.getString(R.string.disguise_notification)
        val open = Intent(context, MainActivity::class.java).putExtra(EXTRA_UPDATES, true)
        val tap = PendingIntent.getActivity(context, UPDATE_ID, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        manager.notify(
            UPDATE_ID,
            Notification.Builder(context, UPDATE_CHANNEL_ID)
                .setSmallIcon(disguise.notificationIcon)
                .setColor(context.getColor(R.color.brand))
                .setContentTitle(texts.getString(disguise.label))
                .setContentText(text)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(tap)
                .setAutoCancel(true)
                .build(),
        )
    }

    /** A day before the app counts as not opened for too long. Says no more than that, also undisguised. */
    fun remindToOpen() {
        val texts = AppLanguage.wrap(context)
        manager.createNotificationChannel(
            NotificationChannel(REMINDER_CHANNEL_ID, texts.getString(R.string.idle_reminders), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val disguise = Disguise.current(context)
        val tap = PendingIntent.getActivity(
            context, REMINDER_ID, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        manager.notify(
            REMINDER_ID,
            Notification.Builder(context, REMINDER_CHANNEL_ID)
                .setSmallIcon(disguise.notificationIcon)
                .setColor(context.getColor(R.color.brand))
                .setContentTitle(texts.getString(disguise.label))
                .setContentText(texts.getString(R.string.idle_reminder))
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(tap)
                .setAutoCancel(true)
                .build(),
        )
    }

    /** Other apps may see the tag, so it must not be the contact's fingerprint. */
    private fun tagOf(contact: Contact) = "chat-${contact.id.hashCode()}"

    companion object {
        /** Stands for the list of chats, which shows every new message. */
        const val ALL_CHATS = "all"

        /** Stands for the list of contact requests. */
        const val REQUESTS = "requests"
        const val EXTRA_CONTACT = "contact"
        const val EXTRA_UPDATES = "updates"

        /** Asked for in place of a chat, to open the screen about new versions. Not a contact id, which is hex. */
        const val UPDATES_SCREEN = ":updates"
        private const val CHANNEL_ID = "messages"
        private const val UPDATE_CHANNEL_ID = "updates"
        private const val UPDATE_ID = 4
        private const val REMINDER_CHANNEL_ID = "reminders"
        private const val REMINDER_ID = 5
        private const val MESSAGE_ID = 2
        private const val REQUEST_ID = 3
    }
}
