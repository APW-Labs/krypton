package org.apwlabs.krypton

import org.apwlabs.krypton.crypto.ItemCrypto
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import javax.crypto.AEADBadTagException

class ItemCryptoTest {
    private val vmk = ByteArray(32) { it.toByte() }
    private val secret = "hunter2".toByteArray()

    @Test
    fun roundTripAndTamper() {
        val blob = ItemCrypto.encrypt(vmk, 1, 7L, secret)
        assertArrayEquals(secret, ItemCrypto.decrypt(vmk, 1, 7L, blob))
        assertThrows(AEADBadTagException::class.java) { ItemCrypto.decrypt(vmk, 1, 8L, blob) }
        blob[blob.lastIndex] = (blob.last().toInt() xor 1).toByte()
        assertThrows(AEADBadTagException::class.java) { ItemCrypto.decrypt(vmk, 1, 7L, blob) }
    }
}