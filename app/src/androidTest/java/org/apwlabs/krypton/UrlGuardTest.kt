package org.apwlabs.krypton

import org.apwlabs.krypton.crypto.UrlGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlGuardTest {
    @Test
    fun acceptsAndCleans() {
        assertEquals("https://example.com", UrlGuard.check("example.com").url)
        assertEquals("https://example.com:8080/x", UrlGuard.check("example.com:8080/x").url)
        val http = UrlGuard.check("HTTP://Example.com/A?b=1")
        assertEquals("http://example.com/A?b=1", http.url)
        assertTrue(http.insecure)
        assertTrue(UrlGuard.check("https://xn--pple-43d.com").lookalike)
    }

    @Test
    fun rejectsDangerousInput() {
        listOf(
            "javascript:alert(1)",
            "javascript://%0aalert(1)",
            "intent://x#Intent;end",
            "file:///etc/passwd",
            "data:text/html,hi",
            "mailto:a@b.com",
            "https://google.com@evil.com",
            "a b.com",
            "https://",
            ""
        ).forEach { bad ->
            assertThrows(bad, IllegalArgumentException::class.java) { UrlGuard.check(bad) }
        }
    }
}