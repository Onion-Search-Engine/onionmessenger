package com.onionmessenger.app.messenger

import com.onionmessenger.app.contacts.Avatar
import com.onionmessenger.app.contacts.ContactCode
import com.onionmessenger.app.crypto.Identity
import com.onionmessenger.app.storage.Vault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** The local user: a display name, the key pairs and a picture. */
class Profile private constructor(
    name: String,
    val identity: Identity,
    private val vault: Vault,
) {
    init {
        require(ContactCode.isValidName(name)) { "Invalid name" }
    }

    private val _name = MutableStateFlow(name)
    val name: StateFlow<String> = _name.asStateFlow()

    private val _avatar = MutableStateFlow(vault.read(AVATAR_ENTRY)?.let(::Avatar))
    val avatar: StateFlow<Avatar?> = _avatar.asStateFlow()

    /** Contacts get the change from [Messenger]. */
    suspend fun setAvatar(avatar: Avatar?) {
        withContext(Dispatchers.IO) {
            if (avatar == null) vault.delete(AVATAR_ENTRY) else vault.write(AVATAR_ENTRY, avatar.bytes)
        }
        _avatar.value = avatar
    }

    /** Contacts get the change from [Messenger]. The keys, and so the identity, stay the same. */
    suspend fun setName(name: String) {
        require(ContactCode.isValidName(name)) { "Invalid name" }
        // Leaving the screen must not leave disk and memory out of step.
        withContext(NonCancellable + Dispatchers.IO) {
            vault.write(ENTRY, encode(name, identity))
            _name.value = name
        }
    }

    companion object {
        internal const val ENTRY = "profile"
        internal const val AVATAR_ENTRY = "avatar"

        fun load(vault: Vault): Profile? {
            val stored = vault.read(ENTRY) ?: return null
            val identityEnd = 1 + stored[0]
            return Profile(
                stored.copyOfRange(identityEnd, stored.size).decodeToString(),
                Identity.decode(stored.copyOfRange(1, identityEnd)),
                vault,
            )
        }

        fun create(vault: Vault, name: String): Profile {
            check(vault.read(ENTRY) == null) { "A profile already exists" }
            val profile = Profile(name, Identity.generate(), vault)
            vault.write(ENTRY, encode(name, profile.identity))
            return profile
        }

        private fun encode(name: String, identity: Identity): ByteArray {
            val keys = identity.encode()
            return byteArrayOf(keys.size.toByte()) + keys + name.toByteArray()
        }
    }
}
