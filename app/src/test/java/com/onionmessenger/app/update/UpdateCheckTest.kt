package com.onionmessenger.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateCheckTest {
    private val file = "a2b94e4e984c55eca2e80ff1f304b7bf7a2038dd18da6e4f120bd0621d084f80"
    private val certificate = "5d3c7677d043073d7c15a943c4e63682c9e7b9990921f153da6a19f844666d20"

    private fun release(tag: String, draft: Boolean = false) = """
        {"tag_name": "$tag", "draft": $draft, "prerelease": true,
         "html_url": "https://github.com/Onion-Search-Engine/onionmessenger/releases/tag/$tag",
         "body": "SHA-256 of the APK:\n```\n$file\n```\nCertificate:\n```\n${certificate.uppercase()}\n```"}
    """

    @Test
    fun `finds the newest later version, drafts left out`() {
        val releases = UpdateCheck.parse("[${release("v0.15.0-beta", draft = true)}, ${release("v0.14.0-beta")}, ${release("v0.13.0-beta")}, ${release("v0.9.0-beta")}]")
        assertEquals(3, releases.size)
        val newer = UpdateCheck.newest(releases, "0.13.0-beta")!!
        assertEquals("0.14.0-beta", newer.version)
        assertEquals(file, newer.fileSha256)
        assertEquals(listOf(certificate), newer.certificates)
        assertNull(UpdateCheck.newest(releases, "0.14.0-beta"))
        // 0.10 is newer than 0.9, however the text sorts.
        assertEquals("0.14.0-beta", UpdateCheck.newest(releases, "0.9.0-beta")!!.version)
    }

    @Test
    fun `leaves out what it cannot read`() {
        val odd = """[{"tag_name": "latest", "html_url": "https://github.com/x"}, {"tag_name": "v1.0.0", "html_url": "https://example.com/"}]"""
        assertNull(UpdateCheck.newest(UpdateCheck.parse(odd), "0.13.0-beta"))
        assertNull(UpdateCheck.newest(UpdateCheck.parse("[${release("v0.14.0-beta")}]"), "custom"))
    }
}
