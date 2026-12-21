package org.apwlabs.krypton.data

enum class AuditGroup(val label: String) { Security("Security"), Access("Access"), Changes("Changes") }

enum class AuditEvent(val code: Int, val label: String, val group: AuditGroup) {
    Unlocked(1, "Vault unlocked", AuditGroup.Security), UnlockFailed(
        2,
        "Failed unlock attempt",
        AuditGroup.Security
    ),
    Locked(3, "Vault locked", AuditGroup.Security), BiometricOn(
        4,
        "Biometric unlock turned on",
        AuditGroup.Security
    ),
    BiometricOff(5, "Biometric unlock turned off", AuditGroup.Security), ConfirmFailed(
        6,
        "Failed confirmation",
        AuditGroup.Security
    ),
    ItemAdded(10, "Item added", AuditGroup.Changes), ItemViewed(
        11,
        "Item revealed",
        AuditGroup.Access
    ),
    ItemCopied(12, "Item copied", AuditGroup.Access), LinkOpened(
        13,
        "Link opened",
        AuditGroup.Access
    ),
    PhotoViewed(14, "Photo viewed", AuditGroup.Access), ItemDeleted(
        15,
        "Item deleted",
        AuditGroup.Changes
    ),
    LogCleared(30, "Activity log cleared", AuditGroup.Changes), LogViewed(
        31,
        "Activity log viewed",
        AuditGroup.Access
    );

    companion object {
        fun fromCode(code: Int) = entries.firstOrNull { it.code == code }
    }
}