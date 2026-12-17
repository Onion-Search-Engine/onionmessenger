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
        /** What the panic tile and panic apps do. */
        val panicAction: PanicAction = PanicAction.LOCK,
        /** The panic app the user connected, which alone may ask for more than locking. */
        val panicTrigger: String? = null,
        /** Days without opening the app after which [idleErase] or the farewell message applies. Null: never. */
        val idleDays: Int? = null,
        val idleErase: Boolean = false,
        /** Whether a cover password opens a second, separate profile. */
        val hasCover: Boolean = false,
    )

    enum class PanicAction { LOCK, HIDE, ERASE }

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
        val panicAction: PanicAction = PanicAction.LOCK,
        val panicTrigger: String? = null,
        val idleDays: Int? = null,
        val idleErase: Boolean = false,
        val lastOpened: Long = 0,
        val coverSealedKey: String? = null,
        val remindedFor: Long = 0,
        val hasFarewell: Boolean = false,
    ) {
        val options get() = Options(
            sealedKey != null, pinHash != null, autoLockSeconds, blockScreenshots, wipeAfter,
            panicAction, panicTrigger, idleDays, idleErase, coverSealedKey != null,
        )
    }

    sealed interface Attempt {
        /** [cover]: the key is that of the cover profile. */
        class Opened(val key: ByteArray, val cover: Boolean = false) : Attempt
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

    /**
     * Checks [secret] against the password, the cover password and the emergency PIN, taking the same
     * time for each. [counted] false is for the disguise screens, where most of what is typed is no
     * attempt at all: there, wrong guesses neither wait nor erase.
     */
    fun attempt(secret: String, counted: Boolean = true): Attempt {
        val current = synchronized(this) { stored }
        if (counted) waitUntil(current)?.let { return Attempt.Wait(it) }
        val opened = current.sealedKey?.let {
            try {
                PasswordBox.open(secret, decode(it))
            } catch (_: GeneralSecurityException) {
                null
            }
        }
        // Always a second box of the same cost, so that the time taken does not tell whether there is a cover.
        val cover = (current.coverSealedKey ?: current.sealedKey)?.let {
            try {
                PasswordBox.open(secret, decode(it)).takeIf { current.coverSealedKey != null }
            } catch (_: GeneralSecurityException) {
                null
            }
        }
        val emergency = isEmergencyPin(secret)
        return synchronized(this) {
            when {
                // The PIN, the password and the cover password all differ, so at most one of these holds.
                emergency -> Attempt.Emergency
                cover != null -> {
                    if (stored.failures != 0) save(stored.copy(failures = 0, lastFailure = 0))
                    Attempt.Opened(cover, cover = true)
                }
                opened != null -> {
                    if (stored.failures != 0) save(stored.copy(failures = 0, lastFailure = 0))
                    Attempt.Opened(opened)
                }
                !counted -> Attempt.Wrong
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
        save(stored.copy(key = encode(key), sealedKey = null, pinSalt = null, pinHash = null, wipeAfter = null, coverSealedKey = null))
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

    /** Whether [secret] is the cover password. Takes about a second. */
    fun isCoverPassword(secret: String): Boolean = stored.coverSealedKey?.let {
        try {
            PasswordBox.open(secret, decode(it))
            true
        } catch (_: GeneralSecurityException) {
            false
        }
    } ?: false

    /** A new, empty cover profile under [password], which the caller checked to be neither the password nor the PIN. Returns its key. */
    @Synchronized
    fun setCover(password: String): ByteArray {
        require(password.length >= MIN_PIN_LENGTH && stored.sealedKey != null)
        val key = ByteArray(KEY_SIZE).also(random::nextBytes)
        save(stored.copy(coverSealedKey = encode(PasswordBox.sealAny(password, key, random))))
        return key
    }

    @Synchronized
    fun removeCover() = save(stored.copy(coverSealedKey = null))

    @Synchronized
    fun setPanicAction(action: PanicAction) = save(stored.copy(panicAction = action))

    @Synchronized
    fun setPanicTrigger(packageName: String?) = save(stored.copy(panicTrigger = packageName))

    /** [days] null switches it off. */
    @Synchronized
    fun setIdle(days: Int?, erase: Boolean) {
        require(days == null || days >= MIN_IDLE_DAYS)
        save(stored.copy(idleDays = days, idleErase = erase, lastOpened = clock()))
    }

    /** The user has opened their own profile. Written at most once an hour. */
    @Synchronized
    fun opened() {
        if (clock() - stored.lastOpened >= OPENED_EVERY) save(stored.copy(lastOpened = clock()))
    }

    fun remindedFor() = stored.remindedFor

    @Synchronized
    fun reminded(deadline: Long) = save(stored.copy(remindedFor = deadline))

    fun hasFarewell() = stored.hasFarewell

    @Synchronized
    fun setHasFarewell(has: Boolean) = save(stored.copy(hasFarewell = has))

    /** When the app counts as not opened for too long, or null if that is switched off. */
    fun idleDeadline(): Long? = stored.idleDays?.let { stored.lastOpened + it * DAY }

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
        /** How long the app may be away to let the user pick a file or the like, without locking. */
        const val RETURN_GRACE = 5 * 60 * 1000L

        /**
         * Whether coming back after [awaySince] locks the screen. Not when the app itself sent the user to
         * another screen for an answer, such as the file picker, unless that took longer than [RETURN_GRACE].
         */
        fun locksOnReturn(options: Options, awaySince: Long, now: Long, expectedReturn: Boolean): Boolean {
            if (!options.hasPassword || awaySince == 0L) return false
            val away = now - awaySince
            if (expectedReturn && away < RETURN_GRACE) return false
            return away >= options.autoLockSeconds * 1000L
        }

        const val ENTRY = "lock"
        const val MIN_PASSWORD_LENGTH = 6
        const val MIN_PIN_LENGTH = 4
        /** Fewer would erase everything after a few slips of the finger. */
        const val MIN_WIPE_AFTER = 3
        const val KEY_SIZE = 32
        const val MIN_IDLE_DAYS = 2
        const val DAY = 24 * 60 * 60_000L
        private const val OPENED_EVERY = 60 * 60_000L
        private const val FREE_ATTEMPTS = 5
        private const val BASE_DELAY = 30_000L

        private fun encode(bytes: ByteArray) = Base64.getEncoder().encodeToString(bytes)
        private fun decode(text: String) = Base64.getDecoder().decode(text)
    }
}
