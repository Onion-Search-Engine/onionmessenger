package com.onionmessenger.app.crypto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class IdentityTest {
    private val alice = Identity.generate()
    private val mallory = Identity.generate()

    @Test
    fun `an identity can be stored and restored`() {
        assertEquals(alice.publicKeys, Identity.decode(alice.encode()).publicKeys)
    }

    @Test
    fun `the fingerprint covers both keys`() {
        val mixedKem = PublicKeys(alice.publicKeys.x25519, mallory.publicKeys.mlKem)
        val mixedX25519 = PublicKeys(mallory.publicKeys.x25519, alice.publicKeys.mlKem)
        assertNotEquals(alice.fingerprint, mixedKem.fingerprint)
        assertNotEquals(alice.fingerprint, mixedX25519.fingerprint)
        assertEquals(alice.fingerprint, Fingerprint.fromHex(alice.fingerprint.hex))
    }
}
