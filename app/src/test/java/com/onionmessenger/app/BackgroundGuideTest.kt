package com.onionmessenger.app

import com.onionmessenger.app.messenger.Backup
import com.onionmessenger.app.messenger.ConversationStore
import com.onionmessenger.app.messenger.MemoryVault
import com.onionmessenger.app.messenger.Profile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BackgroundGuideTest {
    @get:Rule val folder = TemporaryFolder()

    private val vault = MemoryVault()

    @Test
    fun `shown once, and only if Android may suspend the app`() {
        assertFalse(BackgroundGuide(vault) { true }.isDue())
        val guide = BackgroundGuide(vault) { false }
        assertTrue(guide.isDue())
        guide.markShown()
        assertFalse(guide.isDue())
        assertFalse(BackgroundGuide(vault) { false }.isDue())
    }

    @Test
    fun `shown again on another phone`() {
        Profile.create(vault, "Alice")
        BackgroundGuide(vault) { false }.markShown()
        val target = MemoryVault()
        Backup.create(vault, ConversationStore.open(vault), File(folder.root, "none"), true).restore(target, File(folder.root, "new"))
        assertTrue(BackgroundGuide(target) { false }.isDue())
    }
}
