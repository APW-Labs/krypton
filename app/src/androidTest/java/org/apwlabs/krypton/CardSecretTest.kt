package org.apwlabs.krypton

import org.apwlabs.krypton.crypto.ItemCrypto
import org.apwlabs.krypton.data.CardSecret
import org.apwlabs.krypton.data.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import javax.crypto.AEADBadTagException

class CardSecretTest {
    private val vmk = ByteArray(32) { it.toByte() }
    private fun bytes(s: String) = s.toByteArray()

    @Test
    fun roundTripThroughEncryption() {
        val packed = CardSecret(
            bytes("A. Kumar"), bytes("4111111111111111"), bytes("08/27"), bytes("123"), bytes("नोट")
        ).pack()
        val blob = ItemCrypto.encrypt(vmk, Kind.Card.ordinal, 9L, packed)
        val back = CardSecret.unpack(ItemCrypto.decrypt(vmk, Kind.Card.ordinal, 9L, blob))
        assertEquals("4111111111111111", back.number.decodeToString())
        assertEquals("08/27", back.expiry.decodeToString())
        assertEquals("123", back.cvv.decodeToString())
        assertEquals("नोट", back.notes.decodeToString())
    }

    @Test
    fun noSecurityCodeIsFine() {
        val back = CardSecret.unpack(
            CardSecret(
                bytes("A"), bytes("4111111111111111"), bytes("08/27")
            ).pack()
        )
        assertEquals(0, back.cvv.size)
    }

    @Test
    fun cardCannotBeOpenedAsAnotherKind() {
        val blob = ItemCrypto.encrypt(
            vmk, Kind.Card.ordinal, 9L, CardSecret(bytes("A"), bytes("1"), bytes("1")).pack()
        )
        assertThrows(AEADBadTagException::class.java) {
            ItemCrypto.decrypt(
                vmk, Kind.Password.ordinal, 9L, blob
            )
        }
        assertThrows(AEADBadTagException::class.java) {
            ItemCrypto.decrypt(
                vmk, Kind.Card.ordinal, 10L, blob
            )
        }
    }
}