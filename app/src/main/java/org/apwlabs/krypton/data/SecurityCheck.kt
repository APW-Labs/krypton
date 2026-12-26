package org.apwlabs.krypton.data

enum class Level { Critical, Suggestion }
enum class Fix { Settings, Activity }
class Finding(val level: Level, val title: String, val detail: String, val fix: Fix)

object SecurityCheck {
    fun assess(
        biometricSupported: Boolean,
        biometricOn: Boolean,
        autoLockSeconds: Int,
        storesCardCodes: Boolean,
        log: AuditLog.Verdict?
    ): List<Finding> = buildList {
        when (log) {
            null -> add(
                Finding(
                    Level.Critical,
                    "The activity log couldn't be checked",
                    "Open Activity to look into it",
                    Fix.Activity
                )
            )

            is AuditLog.Verdict.Altered -> add(
                Finding(
                    Level.Critical,
                    "The activity log doesn't match",
                    "An entry may have been changed",
                    Fix.Activity
                )
            )

            AuditLog.Verdict.RolledBack -> add(
                Finding(
                    Level.Critical,
                    "An older activity log was restored",
                    "Recent activity may be missing",
                    Fix.Activity
                )
            )

            AuditLog.Verdict.Intact -> {}
        }
        if (biometricSupported && !biometricOn) add(
            Finding(
                Level.Suggestion,
                "Turn on fingerprint unlock",
                "Unlock without typing your master password",
                Fix.Settings
            )
        )
        if (autoLockSeconds > 300) add(
            Finding(
                Level.Suggestion,
                "Lock sooner",
                "Auto-lock is set to ${autoLockSeconds / 60} minutes",
                Fix.Settings
            )
        )
        if (storesCardCodes) add(
            Finding(
                Level.Suggestion,
                "Card security codes are saved",
                "Turning this off in Settings is safer",
                Fix.Settings
            )
        )
    }.sortedBy { it.level }
}