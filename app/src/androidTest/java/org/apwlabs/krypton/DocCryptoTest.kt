package org.apwlabs.krypton

import org.apwlabs.krypton.crypto.DocCrypto
import org.apwlabs.krypton.crypto.DocCrypto.CHUNK
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.security.GeneralSecurityException
import java.util.Random

class DocCryptoTest {
    private val vmk = ByteArray(32) { it.toByte() }
    private val header = 18 + 121
    private val chunk = CHUNK + 16

    private fun data(n: Int) = ByteArray(n).also { Random(n.toLong()).nextBytes(it) }
    private fun enc(d: ByteArray, id: Long = 1) =
        ByteArrayOutputStream().also { DocCrypto.encrypt(vmk, 3, id, ByteArrayInputStream(d), it) }
            .toByteArray()

    private fun dec(b: ByteArray, id: Long = 1) =
        DocCrypto.decrypt(vmk, 3, id, ByteArrayInputStream(b)).use { it.readBytes() }

    @Test
    fun roundTripAtEdgeSizes() {
        listOf(0, 1, CHUNK - 1, CHUNK, CHUNK + 1, 3 * CHUNK, 3 * CHUNK + 17).forEach { n ->
            assertArrayEquals("size $n", data(n), dec(enc(data(n))))
        }
    }

    @Test
    fun plaintextIsNotVisible() {
        val marker = "TOP-SECRET-MARKER".toByteArray()
        val blob = enc(marker + ByteArray(1000))
        assertFalse(String(blob, Charsets.ISO_8859_1).contains("TOP-SECRET-MARKER"))
    }

    @Test
    fun flippedBitIsDetected() {
        val blob = enc(data(3 * CHUNK + 17))
        blob[header + 100] = (blob[header + 100].toInt() xor 1).toByte()
        assertThrows(IOException::class.java) { dec(blob) }
    }

    @Test
    fun cutOffEndIsDetected() {
        val blob = enc(data(3 * CHUNK + 17))
        assertThrows(IOException::class.java) { dec(blob.copyOf(header + 3 * chunk)) }
        assertThrows(IOException::class.java) { dec(blob.copyOf(header + 3 * chunk + 5)) }
    }

    @Test
    fun reorderedChunksAreDetected() {
        val blob = enc(data(3 * CHUNK + 17))
        val swapped = blob.copyOf()
        System.arraycopy(blob, header + chunk, swapped, header, chunk)
        System.arraycopy(blob, header, swapped, header + chunk, chunk)
        assertThrows(IOException::class.java) { dec(swapped) }
    }

    @Test
    fun cannotBeOpenedAsAnotherItem() {
        val blob = enc(data(100), id = 1)
        assertThrows(GeneralSecurityException::class.java) { dec(blob, id = 2) }
    }
}