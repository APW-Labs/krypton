package org.apwlabs.krypton

import org.apwlabs.krypton.crypto.PasswordPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PasswordPolicyTest {
    private fun check(pw: String, min: Int = 14) = PasswordPolicy.check(pw.toByteArray(), min)

    @Test
    fun countsCharactersNotBytes() {
        assertEquals(3, PasswordPolicy.length("रवि".toByteArray()))
        assertEquals(5, PasswordPolicy.length("abcde".toByteArray()))
    }

    @Test
    fun lengthIsWhatTheUserChose() {
        assertNull(check("correct horse battery"))
        assertEquals("Use at least 14 characters", check("Tr0ub4dor&3"))
        assertNull(check("Tr0ub4dor&3", min = 10))
        assertEquals("Use at least 10 characters", check("Ab1!xyz", min = 10))
        assertEquals("Use at least 16 characters", check("Tr0ub4dor&3xyzw", min = 16))
        assertEquals("Use at least 8 characters", check("Ab1!xyz", min = 3))
    }

    @Test
    fun shortPasswordsMustLookStrong() {
        assertEquals(
            "Mix capitals, numbers and symbols, or make it longer",
            check("abcdefgz", min = 8)
        )
        assertNull(check("kP7!mQ2z", min = 8))
        assertNull(check("horsebatterycorrect"))
    }

    @Test
    fun commonAndPatternedPasswordsAreRefused() {
        assertEquals("That password is too common", check("password", min = 8))
        assertEquals("That password is too common", check("Password1", min = 8))
        assertEquals("That password is too common", check("QWERTYuiop", min = 8))
        assertEquals("That password is too common", check("password123456"))
        assertEquals("Avoid repeated or sequential characters", check("abcdefgh", min = 8))
        assertEquals("Avoid repeated or sequential characters", check("aaaaaaaaaaaaaa"))
    }
}