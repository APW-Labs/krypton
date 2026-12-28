package org.apwlabs.krypton

import org.apwlabs.krypton.autofill.FieldInfo
import org.apwlabs.krypton.autofill.FormGuess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormGuessTest {
    private val password = FieldInfo(emptyList(), 0x81)
    private fun text(vararg hints: String) = FieldInfo(hints.toList(), 0x1)

    @Test
    fun anAppLoginForm() {
        val g = FormGuess.guess(listOf(text("emailAddress"), password))
        assertEquals(0, g.usernameIndex); assertEquals(1, g.passwordIndex)
    }

    @Test
    fun aWebLoginForm() {
        val g = FormGuess.guess(
            listOf(
                text("username"), FieldInfo(listOf("current-password"), 0, "password")
            )
        )
        assertEquals(0, g.usernameIndex); assertEquals(1, g.passwordIndex)
    }

    @Test
    fun noPasswordMeansNoForm() {
        val g = FormGuess.guess(listOf(text("username"), text()))
        assertNull(g.usernameIndex); assertNull(g.passwordIndex)
    }

    @Test
    fun usernameIsTheNearestFieldBeforeThePassword() {
        val g = FormGuess.guess(listOf(text(), text(), password))
        assertEquals(1, g.usernameIndex)
    }

    @Test
    fun aUsernameHintBeatsPosition() {
        val g = FormGuess.guess(listOf(text("username"), text(), password))
        assertEquals(0, g.usernameIndex)
    }

    @Test
    fun signUpFormsUseTheFirstPasswordField() {
        val g = FormGuess.guess(listOf(text("emailAddress"), password, password))
        assertEquals(1, g.passwordIndex)
    }

    @Test
    fun passwordIsRecognisedByInputType() {
        assertTrue(FormGuess.isPassword(FieldInfo(emptyList(), 0x81)))
        assertTrue(FormGuess.isPassword(FieldInfo(emptyList(), 0xE1)))
        assertFalse(FormGuess.isPassword(FieldInfo(emptyList(), 0x21)))
    }
}