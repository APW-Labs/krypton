package org.apwlabs.krypton.crypto

import org.apwlabs.krypton.MemoryProbe
import org.junit.Assert.assertEquals
import org.junit.Test

class PasswordHashingMemoryTest {
    @Test
    fun leavesNoNativeCopyOfThePassword() {
        val password = "KRYPTON-PROBE-0123456789-ABCDEFG".toByteArray()
        val pattern = MemoryProbe.scramble(password)
        val baseline = MemoryProbe.count(pattern)
        Argon2.derive(password, ByteArray(16), 3, 64 shl 20).fill(0)
        assertEquals(baseline, MemoryProbe.count(pattern))
    }
}