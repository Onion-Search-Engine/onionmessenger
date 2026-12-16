package com.onionmessenger.app.transport

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnionV3Test {
    private val valid = "2gzyxa5ihm7nsggfxnu52rck2vv4rvmdlkiu3zzui5du4xyclen53wid.onion"

    @Test
    fun `accepts real v3 addresses`() {
        assertTrue(OnionV3.isValid(valid))
        assertTrue(OnionV3.isValid("duckduckgogg42xjoc72x3sjasowoarfbgcmvfimaftt6twagswzczad.onion"))
    }

    @Test
    fun `rejects typos and other hosts`() {
        for (bad in listOf(
            valid.replaceFirst('2', '3'),
            valid.uppercase(),
            valid.removeSuffix(".onion"),
            "sub.$valid",
            "expyuzz4wqqyqhjn.onion",
            "example.com",
            "",
        )) assertFalse(bad, OnionV3.isValid(bad))
    }
}
