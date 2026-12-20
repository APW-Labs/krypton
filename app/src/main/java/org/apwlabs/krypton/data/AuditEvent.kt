package org.apwlabs.krypton.data

enum class AuditEvent(val code: Int, val label: String) {
    Unlocked(1, "Vault unlocked"),
    UnlockFailed(2, "Failed unlock attempt"),
    Locked(3, "Vault locked"),
    BiometricOn(4, "Biometric unlock turned on"),
    BiometricOff(5, "Biometric unlock turned off"),
    ConfirmFailed(6, "Failed confirmation"),
    ItemAdded(10, "Item added"),
    ItemViewed(11, "Item revealed"),
    ItemCopied(12, "Item copied"),
    LinkOpened(13, "Link opened"),
    PhotoViewed(14, "Photo viewed"),
    ItemDeleted(15, "Item deleted"),
    LogCleared(30, "Activity log cleared");

    companion object {
        fun fromCode(code: Int) = entries.firstOrNull { it.code == code }
    }
}