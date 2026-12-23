package org.apwlabs.krypton

import org.apwlabs.krypton.crypto.ItemCrypto
import org.apwlabs.krypton.crypto.SecureKey
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.security.GeneralSecurityException
import javax.crypto.AEADBadTagException

class ItemCryptoTest {
    private val vmk = ByteArray(32) { (it * 7 + 1).toByte() }
    private val secret = "hunter2".encodeToByteArray()

    private fun raw(): ByteArray = ByteArray(32) { (it * 7 + 1).toByte() }

    @Test
    fun roundTrip_encryptAndDecrypt_returnsOriginalPlaintext() {
        val blob = ItemCrypto.encrypt(vmk, 1, 7L, secret)
        val decrypted = ItemCrypto.decrypt(vmk, 1, 7L, blob)
        assertArrayEquals(secret, decrypted)
    }

    @Test
    fun decrypt_withMismatchedItemId_throwsAEADBadTagException() {
        val blob = ItemCrypto.encrypt(vmk, 1, 7L, secret)
        assertThrows(AEADBadTagException::class.java) {
            ItemCrypto.decrypt(vmk, 1, 8L, blob)
        }
    }

    @Test
    fun decrypt_withMismatchedKind_throwsAEADBadTagException() {
        val blob = ItemCrypto.encrypt(vmk, 1, 7L, secret)
        assertThrows(AEADBadTagException::class.java) {
            ItemCrypto.decrypt(vmk, 2, 7L, blob)
        }
    }

    @Test
    fun decrypt_withTamperedCiphertext_throwsAEADBadTagException() {
        val blob = ItemCrypto.encrypt(vmk, 1, 7L, secret)
        blob[blob.lastIndex] = (blob.last().toInt() xor 1).toByte()
        assertThrows(AEADBadTagException::class.java) {
            ItemCrypto.decrypt(vmk, 1, 7L, blob)
        }
    }

    @Test
    fun decrypt_withInvalidVersion_throwsGeneralSecurityException() {
        val blob = ItemCrypto.encrypt(vmk, 1, 7L, secret)
        blob[0] = 0x99.toByte()
        assertThrows(GeneralSecurityException::class.java) {
            ItemCrypto.decrypt(vmk, 1, 7L, blob)
        }
    }

    @Test
    fun categoryKeysMatchTheOldDerivation() {
        val rawKey = raw()
        SecureKey.from(rawKey).use { key ->
            (0..4).forEach { kind ->
                assertArrayEquals(
                    "Key mismatch for kind $kind",
                    ItemCrypto.kindKey(rawKey, kind),
                    key.derive("krypton/kind/$kind")
                )
            }
        }
    }
}