package org.apwlabs.krypton

import org.apwlabs.krypton.autofill.HostMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HostMatchTest {
    @Test
    fun normalizesWebsites() {
        assertEquals("example.com", HostMatch.normalize("https://www.Example.com/login?x=1"))
        assertEquals("example.com", HostMatch.normalize("example.com:8443/path"))
        assertEquals("evil.com", HostMatch.normalize("https://google.com@evil.com/x"))
        assertEquals("xn--mnchen-3ya.de", HostMatch.normalize("münchen.de"))
        assertEquals("shop.example.co.uk", HostMatch.normalize("shop.example.co.uk"))
    }

    @Test
    fun refusesWhatIsNotASite() {
        listOf(
            null, "", "   ", "localhost", "co.uk", "not a host", "https://", "javascript:alert(1)"
        ).forEach {
            assertNull(it, HostMatch.normalize(it))
        }
    }

    @Test
    fun normalizesApps() {
        assertEquals("android:com.example.app", HostMatch.normalize("android:com.example.app"))
        assertNull(HostMatch.normalize("android:not a package"))
    }

    @Test
    fun matchesOnLabelBoundariesOnly() {
        assertTrue(HostMatch.matches("example.com", "example.com"))
        assertTrue(HostMatch.matches("login.example.com", "example.com"))
        assertFalse(HostMatch.matches("evil-example.com", "example.com"))
        assertFalse(HostMatch.matches("example.com.evil.com", "example.com"))
        assertFalse(
            HostMatch.matches(
                "example.com", "login.example.com"
            )
        )
        assertFalse(HostMatch.matches(null, "example.com"))
    }

    @Test
    fun appsMatchOnlyThemselves() {
        assertTrue(HostMatch.matches("android:com.a.b", "android:com.a.b"))
        assertFalse(HostMatch.matches("android:com.a.b", "android:com.a.c"))
        assertFalse(HostMatch.matches("android:com.a.b", "example.com"))
        assertFalse(HostMatch.matches("example.com", "android:com.a.b"))
    }
}