package com.onionmessenger.app.contacts

import com.onionmessenger.app.crypto.Fingerprint
import com.onionmessenger.app.crypto.PublicKeys
import com.onionmessenger.app.transport.TransportAddress

/**
 * Someone we can talk to. The fingerprint is the contact's identity: names and addresses may
 * change, the keys may not.
 *
 * @property name what they call themselves.
 * @property alias what the user calls them instead, if anything. They never learn it.
 * @property keys null until downloaded on first contact and checked against [fingerprint].
 * @property allowDirect whether the user accepts that the two see each other's IP address.
 * @property announced our own addresses as this contact last knew them.
 * @property avatar the picture they sent us.
 * @property sentAvatar id of our own picture as they last got it, empty if they have none, or null
 *   if we cannot tell.
 * @property sentName our own name as they last got it, or null if we cannot tell.
 * @property verified whether the user has made sure that the keys belong to this person.
 * @property keyAlert other keys have turned up for a contact who was verified.
 * @property awaiting whether they may not have accepted us yet.
 * @property requestSent whether they have our request, as far as we can tell.
 * @property invite the invitation that came with their code, until it is used.
 * @property unread how many of their messages have not been on screen yet.
 * @property expiry seconds after which messages in this chat disappear, or null to keep them.
 * @property expirySent whether the contact has been told the current [expiry].
 * @property renewed when they started a new session while an earlier one was still in use, until
 *   the user has seen the warning.
 * @property hidden the hash of the code under which the chat is hidden, or null if it is shown.
 * @property deletions ids of the user's messages that the contact is still to be told to remove.
 */
data class Contact(
    val name: String,
    val addresses: List<TransportAddress>,
    val fingerprint: Fingerprint,
    val keys: PublicKeys? = null,
    val allowDirect: Boolean = false,
    val announced: List<TransportAddress> = emptyList(),
    val avatar: Avatar? = null,
    val sentAvatar: String? = "",
    val unread: Int = 0,
    val alias: String? = null,
    val sentName: String? = null,
    val verified: Boolean = false,
    val keyAlert: Boolean = false,
    val awaiting: Boolean = false,
    val requestSent: Boolean = false,
    val invite: String? = null,
    val expiry: Long? = null,
    val expirySent: Boolean = true,
    val renewed: Long? = null,
    val hidden: String? = null,
    val deletions: List<String> = emptyList(),
) {
    init {
        require(keys == null || keys.fingerprint == fingerprint) { "Keys do not match the fingerprint" }
    }

    val id: String get() = fingerprint.hex
    val displayName: String get() = alias ?: name

    /** Opening a picture is a risk, so it is not done unasked for someone who may be a stranger. */
    val shownAvatar: Avatar? get() = avatar.takeIf { verified }
}
