package org.apwlabs.krypton.autofill

class FieldInfo(val hints: List<String>, val inputType: Int, val htmlType: String? = null)
class Guess(val usernameIndex: Int?, val passwordIndex: Int?)

object FormGuess {
    private const val CLASS_MASK = 0xF
    private const val VARIATION_MASK = 0xFF0
    private const val CLASS_TEXT = 1
    private val passwordVariations = setOf(0x80, 0x90, 0xE0)

    fun isPassword(f: FieldInfo): Boolean =
        f.hints.any { it.contains(other = "password", ignoreCase = true) } || f.htmlType.equals(
            other = "password", ignoreCase = true
        ) || ((f.inputType and CLASS_MASK) == CLASS_TEXT && (f.inputType and VARIATION_MASK) in passwordVariations)

    private fun looksLikeUsername(f: FieldInfo) = f.hints.any {
        it.contains(other = "user", ignoreCase = true) || it.contains(
            other = "email", ignoreCase = true
        ) || it.contains(other = "phone", ignoreCase = true)
    }

    fun guess(fields: List<FieldInfo>): Guess {
        val password = fields.indexOfFirst(predicate = ::isPassword)
        if (password < 0) return Guess(usernameIndex = null, passwordIndex = null)
        val byHint = fields.indexOfFirst { !isPassword(f = it) && looksLikeUsername(f = it) }
        val before = (password - 1 downTo 0).firstOrNull { !isPassword(fields[it]) }
        return Guess(usernameIndex = if (byHint >= 0) byHint else before, passwordIndex = password)
    }
}