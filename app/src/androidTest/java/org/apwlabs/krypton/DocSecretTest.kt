package org.apwlabs.krypton

import org.apwlabs.krypton.data.DocSecret
import org.junit.Assert.assertEquals
import org.junit.Test

class DocSecretTest {
    @Test
    fun roundTrip() {
        val back =
            DocSecret.unpack(DocSecret("आधार.jpg", "image/jpeg", 123_456L, "front side").pack())
        assertEquals("आधार.jpg", back.name)
        assertEquals("image/jpeg", back.mime)
        assertEquals(123_456L, back.size)
        assertEquals("front side", back.notes)
    }
}