package org.apwlabs.krypton

import org.apwlabs.krypton.data.AuditLog
import org.apwlabs.krypton.data.Fix
import org.apwlabs.krypton.data.Level
import org.apwlabs.krypton.data.SecurityCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityCheckTest {
    private fun assess(
        supported: Boolean = true, on: Boolean = true, lock: Int = 120, codes: Boolean = false,
        log: AuditLog.Verdict? = AuditLog.Verdict.Intact
    ) = SecurityCheck.assess(supported, on, lock, codes, log)

    @Test
    fun nothingToReportWhenAllIsWell() = assertTrue(assess().isEmpty())

    @Test
    fun suggestsFingerprintOnlyWhenItCouldBeUsed() {
        assertEquals("Turn on fingerprint unlock", assess(on = false).single().title)
        assertTrue(assess(supported = false, on = false).isEmpty())
    }

    @Test
    fun flagsLongAutoLockOnly() {
        assertTrue(assess(lock = 300).isEmpty())
        assertEquals("Auto-lock is set to 10 minutes", assess(lock = 600).single().detail)
    }

    @Test
    fun flagsSavedCardCodes() = assertEquals(Level.Suggestion, assess(codes = true).single().level)

    @Test
    fun logProblemsAreCriticalAndComeFirst() {
        val found = assess(on = false, log = AuditLog.Verdict.Altered(7))
        assertEquals(2, found.size)
        assertEquals(Level.Critical, found.first().level)
        assertEquals(Fix.Activity, found.first().fix)
        assertEquals(Level.Critical, assess(log = AuditLog.Verdict.RolledBack).single().level)
        assertEquals(Level.Critical, assess(log = null).single().level)
    }
}