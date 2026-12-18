package org.apwlabs.krypton

import org.apwlabs.krypton.crypto.CardRules
import org.apwlabs.krypton.crypto.CardRules.Brand
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardRulesTest {
    @Test
    fun checksumAndLength() {
        listOf(
            "4111111111111111", "5555555555554444", "378282246310005", "6011111111111117"
        ).forEach { assertTrue(it, CardRules.valid(it)) }
        assertFalse(CardRules.valid("4111111111111112"))
        assertFalse(CardRules.valid("37828224631000"))
        assertFalse(CardRules.valid("4111 1111"))
        assertFalse(CardRules.valid("41111111111111a1"))
    }

    @Test
    fun brands() {
        assertEquals(Brand.VISA, CardRules.brand("4111111111111111"))
        assertEquals(Brand.MASTERCARD, CardRules.brand("5555555555554444"))
        assertEquals(Brand.MASTERCARD, CardRules.brand("2221000000000009"))
        assertEquals(Brand.AMEX, CardRules.brand("378282246310005"))
        assertEquals(Brand.DISCOVER, CardRules.brand("6011111111111117"))
        assertEquals(4, Brand.AMEX.cvvLength)
        assertEquals(Brand.UNKNOWN, CardRules.brand("9999"))
    }

    @Test
    fun formattingAndMasking() {
        assertEquals("4111 1111 1111 1111", CardRules.format("4111111111111111"))
        assertEquals("3782 822463 10005", CardRules.format("378282246310005"))
        assertEquals("•••• •••• •••• 1111", CardRules.mask("4111111111111111"))
        assertEquals("•••• •••••• •0005", CardRules.mask("378282246310005"))
        assertEquals("4111 11", CardRules.format("411111"))
        assertEquals("4111111111111111", CardRules.normalize("4111 1111-1111 1111"))
    }

    @Test
    fun expiry() {
        assertArrayEquals(intArrayOf(8, 2027), CardRules.parseExpiry("08/27"))
        assertArrayEquals(intArrayOf(8, 2027), CardRules.parseExpiry("8 / 2027"))
        assertNull(CardRules.parseExpiry("13/27"))
        assertNull(CardRules.parseExpiry("0827"))
        assertFalse(CardRules.expired(12, 2026, 12, 2026))
        assertTrue(CardRules.expired(11, 2026, 12, 2026))
        assertTrue(CardRules.expired(12, 2025, 1, 2026))
    }
}