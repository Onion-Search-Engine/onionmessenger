package com.onionmessenger.app.storage

import com.onionmessenger.app.crypto.PasswordBox
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Keeps the data key of [SealedVault] and what has to be known before it is available: whether there
 * is an app password, the emergency PIN, and the lock options. Stored in the outer vault only.
 *
 * Without a password the data key is stored as it is, so the Keystore alone protects it, as before.
 * With one it is stored in a [PasswordBox], which takes about a second to open on purpose.
 */
class AppLock(private val vault: Vault, private val clock: () -> Long = System::currentTimeMillis) {
    @Serializable
    data class Options(
        val hasPassword: Boolean = false,
        val hasEmergencyPin: Boolean = false,
        /** Seconds in the background before the password is asked again. */
        val autoLockSeconds: Int = 60,
        val blockScreenshots: Boolean = true,
        /** Wrong passwords in a row after which everything is erased, as with the emergency PIN. Null: never. */
        val wipeAfter: Int? = null,
    )

    @Serializable
    private data class Stored(
        val key: String? = null,
        val sealedKey: String? = null,
        val pinSalt: String? = null,
        val pinHash: String? = null,
        val migrated: Boolean = false,
        val autoLockSeconds: Int = 60,
        val blockScreenshots: Boolean = true,
        val failures: Int = 0,
        val lastFailure: Long = 0,
        val wipeAfter: Int? = null,
    ) {
        val options get() = Options(sealedKey != null, pinHash != null, autoLockSeconds, blockScreenshots, wipeAfter)
    }

    sealed interface Attempt {
        class Opened(val key: ByteArray) : Attempt
        data object Emergency : Attempt
        data object Wrong : Attempt
        /** Too many wrong attempts: no check is made before then. */
        class Wait(val until: Long) : Attempt
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val random = SecureRandom()
    private var stored = load()
    private val _options = MutableStateFlow(stored.options)
    val options: StateFlow<Options> = _options.asStateFlow()

    /** Whether the data was written before there was a data key, and still has to be sealed. */
    val needsMigration get() = !stored.migrated

    /** The data key, if no password protects it. Creates it on first use. */
    @Synchronized
    fun keyWithoutPassword(): ByteArray? {
        stored.key?.let { return decode(it) }
        if (stored.sealedKey != null) return null
        val key = ByteArray(KEY_SIZE).also(random::nextBytes)
        // An install without any data needs no migration.
        save(stored.copy(key = encode(key), migrated = vault is KeystoreVault && vault.names().none { it != ENTRY }))
        return key
    }

    /** Checks [secret] against the password and the emergency PIN, taking the same time for either. */
    fun attempt(secret: String): Attempt {
        val current = synchronized(this) { stored }
        waitUntil(current)?.let { return Attempt.Wait(it) }
        val opened = current.sealedKey?.let {
            try {
                PasswordBox.open(secret, decode(it))
            } catch (_: GeneralSecurityException) {
                null
            }
        }
        val emergency = isEmergencyPin(secret)
        return synchronized(this) {
            when {
                // The PIN cannot be the password, so at most one of these holds.
                emergency -> Attempt.Emergency
                opened != null -> {
                    if (stored.failures != 0) save(stored.copy(failures = 0, lastFailure = 0))
                    Attempt.Opened(opened)
                }
                else -> {
                    save(stored.copy(failures = stored.failures + 1, lastFailure = clock()))
                    val limit = stored.wipeAfter
                    if (limit != null && stored.failures >= limit) return@synchronized Attempt.Emergency
                    waitUntil(stored)?.let { Attempt.Wait(it) } ?: Attempt.Wrong
                }
            }
        }
    }

    /** Whether [secret] is the password, for confirming changes. Does not count as an attempt to unlock. */
    fun isPassword(secret: String): Boolean = stored.sealedKey?.let {
        try {
            PasswordBox.open(secret, decode(it))
            true
        } catch (_: GeneralSecurityException) {
            false
        }
    } ?: false

    fun isEmergencyPin(secret: String): Boolean {
        val current = stored
        return current.pinHash != null && current.pinSalt != null &&
            MessageDigest.isEqual(PasswordBox.derive(secret, decode(current.pinSalt)), decode(current.pinHash))
    }

    @Synchronized
    fun setPassword(key: ByteArray, password: String) {
        require(password.length >= MIN_PASSWORD_LENGTH) { "Password too short" }
        save(stored.copy(key = null, sealedKey = encode(PasswordBox.sealAny(password, key, random)), failures = 0, lastFailure = 0))
    }

    @Synchronized
    fun removePassword(key: ByteArray) {
        // Without a password an emergency PIN could not be asked for.
        save(stored.copy(key = encode(key), sealedKey = null, pinSalt = null, pinHash = null, wipeAfter = null))
    }

    /** The PIN must differ from the password, which the caller checks with [isPassword]. */
    @Synchronized
    fun setEmergencyPin(pin: String) {
        require(pin.length >= MIN_PIN_LENGTH && stored.sealedKey != null)
        val salt = ByteArray(16).also(random::nextBytes)
        save(stored.copy(pinSalt = encode(salt), pinHash = encode(PasswordBox.derive(pin, salt))))
    }

    @Synchronized
    fun removeEmergencyPin() = save(stored.copy(pinSalt = null, pinHash = null))

    /** Only with a password, which is what can be guessed wrong. */
    @Synchronized
    fun setWipeAfter(attempts: Int?) {
        require(attempts == null || (attempts >= MIN_WIPE_AFTER && stored.sealedKey != null))
        save(stored.copy(wipeAfter = attempts))
    }

    @Synchronized
    fun setAutoLock(seconds: Int) = save(stored.copy(autoLockSeconds = seconds))

    @Synchronized
    fun setBlockScreenshots(block: Boolean) = save(stored.copy(blockScreenshots = block))

    @Synchronized
    fun migrated() = save(stored.copy(migrated = true))

    private fun waitUntil(current: Stored): Long? {
        if (current.failures < FREE_ATTEMPTS) return null
        val delay = BASE_DELAY shl minOf(current.failures - FREE_ATTEMPTS, 10)
        return (current.lastFailure + delay).takeIf { it > clock() }
    }

    private fun load(): Stored =
        vault.read(ENTRY)?.let { json.decodeFromString<Stored>(it.decodeToString()) } ?: Stored()

    private fun save(updated: Stored) {
        vault.write(ENTRY, json.encodeToString(updated).toByteArray())
        stored = updated
        _options.value = updated.options
    }

    companion object {
        const val ENTRY = "lock"
        const val MIN_PASSWORD_LENGTH = 6
        const val MIN_PIN_LENGTH = 4
        /** Fewer would erase everything after a few slips of the finger. */
        const val MIN_WIPE_AFTER = 3
        const val KEY_SIZE = 32
        private const val FREE_ATTEMPTS = 5
        private const val BASE_DELAY = 30_000L

        private fun encode(bytes: ByteArray) = Base64.getEncoder().encodeToString(bytes)
        private fun decode(text: String) = Base64.getDecoder().decode(text)
    }
}
