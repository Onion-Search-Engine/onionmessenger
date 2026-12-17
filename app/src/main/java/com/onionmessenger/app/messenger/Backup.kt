package com.onionmessenger.app.messenger

import com.onionmessenger.app.settings.SettingsStore
import com.onionmessenger.app.storage.Vault
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.util.Base64

/**
 * Everything needed to carry on elsewhere as the same person: keys, name, picture, contacts,
 * requests and blocks, settings, the Tor and I2P addresses and, if wanted, the messages. Not the files, and not the
 * encryption sessions: see [SessionStore].
 *
 * Contains PRIVATE keys. Outside a vault it must only exist inside a
 * [com.onionmessenger.app.crypto.PasswordBox].
 *
 * @property entries vault entries by name, in Base64.
 * @property onionService files of Tor's onion service directory, in Base64. Empty if Tor never ran.
 */
@Serializable
class Backup private constructor(
    private val version: Int,
    private val entries: Map<String, String>,
    private val onionService: Map<String, String>,
) {
    fun encode(): ByteArray = Json.encodeToString(this).toByteArray()

    /** Replaces whatever [vault] and [onionDirectory] hold. Safe to repeat if interrupted. */
    fun restore(vault: Vault, onionDirectory: File) {
        for (name in ENTRIES) {
            val data = entries[name]
            if (data == null) vault.delete(name) else vault.write(name, Base64.getDecoder().decode(data))
        }
        // Continuing old sessions would use keys a second time. New ones start by themselves.
        vault.delete(SessionStore.ENTRY)
        // Without its key in the backup, the old address must not be linked to this profile.
        if (onionDirectory.exists() && !onionDirectory.deleteRecursively()) throw IOException("Cannot replace the Tor address")
        if (onionService.isEmpty()) return
        if (!onionDirectory.mkdirs()) throw IOException("Cannot store the Tor address")
        // Tor refuses a directory that others can read.
        onionDirectory.setReadable(false, false)
        onionDirectory.setExecutable(false, false)
        onionDirectory.setReadable(true, true)
        onionDirectory.setExecutable(true, true)
        onionService.forEach { (name, data) -> File(onionDirectory, name).writeBytes(Base64.getDecoder().decode(data)) }
    }

    /** Opens everything once, so that a broken backup is refused before anything is replaced. */
    private fun validate() {
        require(version == VERSION) { "Unsupported backup version" }
        require(entries.keys.all { it in ENTRIES } && onionService.keys.all { it in ONION_FILES }) { "Unexpected content" }
        val vault = object : Vault {
            val data = entries.mapValues { Base64.getDecoder().decode(it.value) }.toMutableMap()
            override fun read(name: String) = data[name]
            override fun write(name: String, data: ByteArray) { this.data[name] = data }
            override fun delete(name: String) { data.remove(name) }
        }
        requireNotNull(Profile.load(vault)) { "No profile in this backup" }
        ConversationStore.open(vault)
        RequestStore.open(vault)
        SettingsStore(vault)
        NotesStore.validate(vault)
        onionService.values.forEach { Base64.getDecoder().decode(it) }
    }

    companion object {
        /** Vault entry with the private key of our I2P address. */
        const val I2P_ENTRY = "i2p"
        private const val VERSION = 1
        private val ENTRIES = listOf(Profile.ENTRY, Profile.AVATAR_ENTRY, ConversationStore.ENTRY, RequestStore.ENTRY, SettingsStore.ENTRY, I2P_ENTRY, NotesStore.ENTRY)
        private val ONION_FILES = listOf("hs_ed25519_secret_key", "hs_ed25519_public_key", "hostname")

        fun create(vault: Vault, store: ConversationStore, onionDirectory: File, includeMessages: Boolean): Backup {
            val base64 = Base64.getEncoder()
            val entries = ENTRIES.mapNotNull { name ->
                val data = when (name) {
                    ConversationStore.ENTRY -> store.export(includeMessages)
                    RequestStore.ENTRY -> RequestStore.open(vault).export(includeMessages)
                    NotesStore.ENTRY -> if (includeMessages) vault.read(name) else null
                    else -> vault.read(name)
                }
                data?.let { name to base64.encodeToString(it) }
            }
            val files = ONION_FILES.map { File(onionDirectory, it) }
            // All or nothing: Tor may be creating them right now.
            val onionService = if (files.all { it.isFile }) files.associate { it.name to base64.encodeToString(it.readBytes()) } else emptyMap()
            return Backup(VERSION, entries.toMap(), onionService)
        }

        /** @throws IllegalArgumentException if [data] is not a complete, readable backup. */
        fun decode(data: ByteArray): Backup = try {
            Json.decodeFromString<Backup>(data.decodeToString()).also { it.validate() }
        } catch (e: RuntimeException) {
            throw IllegalArgumentException("Unreadable backup", e)
        }
    }
}
