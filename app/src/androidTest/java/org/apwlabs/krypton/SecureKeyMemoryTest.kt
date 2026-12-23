package org.apwlabs.krypton

import org.apwlabs.krypton.crypto.SecureKey
import org.junit.Assert.assertEquals
import org.junit.Test

class SecureKeyMemoryTest {
    private fun raw() = ByteArray(32) { "KRYPTON-PROBE-0123456789-ABCDEFG"[it].code.toByte() }
    private val pattern = MemoryProbe.scramble(raw())

    @Test
    fun leavesNoReadableNativeCopy() {
        val baseline = MemoryProbe.count(pattern)
        val key = SecureKey.from(raw())
        key.derive("krypton/kind/1"); key.same(raw()); key.export().fill(0)
        assertEquals("while open", baseline, MemoryProbe.count(pattern))
        key.close()
        assertEquals("after closing", baseline, MemoryProbe.count(pattern))
    }
}