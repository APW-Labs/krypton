package org.apwlabs.krypton

import org.apwlabs.krypton.crypto.ItemCrypto
import org.apwlabs.krypton.data.LinkSecret
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import javax.crypto.AEADBadTagException

class LinkSecretTest {
    private val vmk = ByteArray(32) { it.toByte() }

    @Test
    fun roundTripThroughEncryption() {
        val packed =
            LinkSecret("https://example.com/a?t=1".toByteArray(), "नोट".toByteArray()).pack()
        val blob = ItemCrypto.encrypt(vmk, 2, 5L, packed)
        val back = LinkSecret.unpack(ItemCrypto.decrypt(vmk, 2, 5L, blob))
        assertEquals("https://example.com/a?t=1", back.url.decodeToString())
        assertEquals("नोट", back.notes.decodeToString())
    }

    @Test
    fun emptyNotesAreFine() {
        val back = LinkSecret.unpack(LinkSecret("https://a.b".toByteArray()).pack())
        assertEquals(0, back.notes.size)
    }

    @Test
    fun linkCannotBeOpenedAsAPassword() {
        val blob = ItemCrypto.encrypt(vmk, 2, 5L, LinkSecret("https://a.b".toByteArray()).pack())
        assertThrows(AEADBadTagException::class.java) { ItemCrypto.decrypt(vmk, 0, 5L, blob) }
    }
}