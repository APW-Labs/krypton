package org.apwlabs.krypton

import org.apwlabs.krypton.share.SharedText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedTextTest {
    @Test
    fun aReelLinkLosesItsTrackingAndIsNamedAfterTheSite() {
        val p = SharedText.parse(
            null,
            "https://www.instagram.com/reel/Cabc123/?igsh=MXx2&utm_source=ig"
        )
        assertEquals("https://www.instagram.com/reel/Cabc123/", p.url)
        assertEquals("instagram.com", p.title)
        assertEquals("", p.notes)
    }

    @Test
    fun chromeSendsAPageTitleAsTheSubject() {
        val p = SharedText.parse("Example Domain", "https://example.com/page?id=7&utm_medium=x#top")
        assertEquals("https://example.com/page?id=7#top", p.url)
        assertEquals("Example Domain", p.title)
    }

    @Test
    fun wordsSharedWithTheLinkBecomeTheTitle() {
        val p = SharedText.parse(null, "Great video\nhttps://youtu.be/abc123")
        assertEquals("https://youtu.be/abc123", p.url)
        assertEquals("Great video", p.title)
        assertEquals("", p.notes)
    }

    @Test
    fun aSubjectKeepsTheMessageAsANote() {
        val p = SharedText.parse("Subject", "Look at this https://example.com/a.")
        assertEquals("https://example.com/a", p.url)
        assertEquals("Subject", p.title)
        assertEquals("Look at this", p.notes)
    }

    @Test
    fun anAddressWithoutASchemeGetsHttps() {
        val p = SharedText.parse(null, "www.example.com/path")
        assertEquals("https://www.example.com/path", p.url)
        assertEquals("example.com", p.title)
    }

    @Test
    fun onlyTheFirstAddressIsUsed() {
        assertEquals(
            "https://one.com/x",
            SharedText.parse(null, "a https://one.com/x b https://two.com/y").url
        )
    }

    @Test
    fun noAddressMeansNoUrl() {
        assertNull(SharedText.parse(null, "no link here").url)
        assertNull(SharedText.parse(null, "javascript:alert(1)").url)
        assertNull(SharedText.parse(null, null).url)
        assertEquals("Shared link", SharedText.parse(null, null).title)
    }

    @Test
    fun onlyKnownTrackersAreRemoved() {
        assertEquals(
            "https://example.com/",
            SharedText.clean("https://example.com/?utm_source=a&FBCLID=b")
        )
        assertEquals(
            "https://example.com/?q=1&page=2",
            SharedText.clean("https://example.com/?q=1&igsh=x&page=2")
        )
        assertEquals(
            "https://example.com/watch?v=1&si=keep",
            SharedText.clean("https://example.com/watch?v=1&si=keep")
        )
    }

    @Test
    fun typedAddressesWork() {
        assertEquals("https://example.com/x", SharedText.fromTyped("example.com/x").url)
        assertEquals("https://a.com/b", SharedText.fromTyped(" https://a.com/b ").url)
        assertNull(SharedText.fromTyped("not a link").url)
    }
}