package org.apwlabs.krypton

import org.apwlabs.krypton.crypto.SecureKey
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class SecureKeyTest {
    private fun raw() = ByteArray(32) { (it * 7 + 1).toByte() }
    private fun hmac(label: ByteArray) = Mac.getInstance("HmacSHA256")
        .apply { init(SecretKeySpec(raw(), "HmacSHA256")) }.doFinal(label)

    @Test
    fun derivesTheSameAsTheJavaVersion() {
        SecureKey.from(raw()).use { key ->
            listOf("krypton/kind/1", "krypton/index/v1", "", "x".repeat(1000)).forEach { label ->
                assertArrayEquals(label, hmac(label.toByteArray()), key.derive(label))
            }
        }
    }

    @Test
    fun comparesKeys() {
        SecureKey.from(raw()).use { key ->
            assertTrue(key.same(raw()))
            assertFalse(key.same(raw().also { it[31] = (it[31].toInt() xor 1).toByte() }))
            assertFalse(key.same(ByteArray(31)))
        }
    }

    @Test
    fun exportsACopy() {
        SecureKey.from(raw()).use { key ->
            val copy = key.export()
            assertArrayEquals(raw(), copy)
            copy.fill(0)
            assertArrayEquals(raw(), key.export())
        }
    }

    @Test
    fun refusesUseAfterClose() {
        val key = SecureKey.from(raw())
        key.close()
        key.close()
        assertFalse(key.isOpen)
        assertThrows(IllegalStateException::class.java) { key.derive("a") }
        assertThrows(IllegalStateException::class.java) { key.same(raw()) }
    }

    @Test
    fun closingWhileInUseDoesNotCrash() {
        repeat(20) {
            val key = SecureKey.from(raw())
            val done = AtomicInteger()
            val workers = List(4) {
                Thread {
                    repeat(2000) {
                        try {
                            key.derive("busy"); done.incrementAndGet()
                        } catch (e: IllegalStateException) {
                            return@Thread
                        }
                    }
                }.also { it.start() }
            }
            Thread.sleep(2)
            key.close()
            workers.forEach { it.join() }
        }
    }
}