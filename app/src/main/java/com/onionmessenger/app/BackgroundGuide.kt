package com.onionmessenger.app

import android.content.Context
import android.os.PowerManager
import com.onionmessenger.app.storage.Vault

/**
 * Decides whether to explain, once on each phone, that Android must not put the app to sleep. Whether
 * that has happened is not part of a backup, because another phone has to be set up again.
 */
class BackgroundGuide(private val vault: Vault, private val isExempt: () -> Boolean) {
    /** Reads from disk. */
    fun isDue(): Boolean = vault.read(ENTRY) == null && !isExempt()

    fun markShown() = vault.write(ENTRY, byteArrayOf(1))

    companion object {
        private const val ENTRY = "background-guide"

        /** Whether Android lets the app use the network while the phone sleeps. */
        fun isExempt(context: Context): Boolean =
            context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
    }
}
