package org.apwlabs.krypton

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer

class MemoryProbeTest {
    private fun raw() = ByteArray(32) { "KRYPTON-PROBE-0123456789-ABCDEFG"[it].code.toByte() }
    private val pattern = MemoryProbe.scramble(raw())

    @Test
    fun findsAPlainNativeCopyAndNotAWipedOne() {
        val baseline = MemoryProbe.count(pattern)
        val direct = ByteBuffer.allocateDirect(4096).apply { put(raw()) }
        assertEquals("with a copy", baseline + 1, MemoryProbe.count(pattern))
        direct.clear(); direct.put(ByteArray(4096))
        assertEquals("after wiping", baseline, MemoryProbe.count(pattern))
        assertEquals(4096, direct.capacity())
    }
}