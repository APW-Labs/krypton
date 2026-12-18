package org.apwlabs.krypton

import org.apwlabs.krypton.crypto.IdRules
import org.apwlabs.krypton.crypto.IdRules.Type
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IdRulesTest {
    @Test
    fun checksum() {
        assertTrue(IdRules.verhoeff("2363"))
        assertTrue(IdRules.verhoeff("123451"))
        assertFalse(IdRules.verhoeff("2364"))
        assertEquals(3, IdRules.checkDigit("236"))
        assertEquals(4, IdRules.checkDigit("23456789012"))
        assertFalse(IdRules.verhoeff("234567980124"))
    }

    @Test
    fun aadhaar() {
        assertTrue(IdRules.valid(Type.AADHAAR, "2345 6789 0124"))
        assertFalse(IdRules.valid(Type.AADHAAR, "234567890125"))
        val base = "12345678901"
        assertFalse(
            IdRules.valid(
                Type.AADHAAR, base + IdRules.checkDigit(base)
            )
        )
        assertEquals("2345 6789 0124", IdRules.format(Type.AADHAAR, "234567890124"))
        assertEquals("XXXX XXXX 0124", IdRules.mask(Type.AADHAAR, "234567890124"))
    }

    @Test
    fun otherTypes() {
        assertTrue(IdRules.valid(Type.PAN, "abcpe1234f"))
        assertFalse(
            IdRules.valid(
                Type.PAN, "ABCXE1234F"
            )
        )
        assertTrue(IdRules.valid(Type.LICENCE, "MH12-2011-0012345"))
        assertEquals("MH12 2011 0012345", IdRules.format(Type.LICENCE, "MH1220110012345"))
        assertTrue(IdRules.valid(Type.PASSPORT, "K1234567"))
        assertFalse(IdRules.valid(Type.PASSPORT, "Q1234567"))
        assertTrue(IdRules.valid(Type.VOTER, "ABC1234567"))
        assertEquals("••••••4567", IdRules.mask(Type.VOTER, "ABC1234567"))
    }

    @Test
    fun suggestsTypeFromNumber() {
        assertEquals(Type.AADHAAR, IdRules.suggest("2345 6789 0124"))
        assertEquals(Type.PAN, IdRules.suggest("ABCPE1234F"))
        assertEquals(Type.PASSPORT, IdRules.suggest("K1234567"))
        assertEquals(Type.VOTER, IdRules.suggest("ABC1234567"))
        assertEquals(Type.LICENCE, IdRules.suggest("MH12 2011 0012345"))
        assertNull(IdRules.suggest("123456789012"))
        assertNull(IdRules.suggest("4111111111111111"))
    }

    @Test
    fun blocking() {
        assertTrue(IdRules.blocking(Type.AADHAAR))
        assertTrue(IdRules.blocking(Type.PAN))
        assertFalse(IdRules.blocking(Type.LICENCE))
    }
}