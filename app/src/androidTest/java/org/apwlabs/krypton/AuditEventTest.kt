package org.apwlabs.krypton

import org.apwlabs.krypton.data.AuditEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuditEventTest {
    @Test
    fun codesAreUniqueAndRoundTrip() {
        assertEquals(AuditEvent.entries.size, AuditEvent.entries.map { it.code }.toSet().size)
        AuditEvent.entries.forEach { assertEquals(it, AuditEvent.fromCode(it.code)) }
        assertNull(AuditEvent.fromCode(9999))
    }
}