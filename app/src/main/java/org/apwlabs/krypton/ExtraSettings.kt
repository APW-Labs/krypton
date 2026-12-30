package org.apwlabs.krypton

import androidx.compose.runtime.Composable

@Composable
fun ExtraSettings(vm: VaultViewModel) {
    Header(text = "Protection and access")
    Group {
        SettingRow(
            icon = R.drawable.ic_lock,
            title = "Unlock style",
            summary = vm.unlockStyle.label,
            trailing = { Chevron() },
            onClick = { vm.page = Page.UnlockStyles }
        )
        SettingRow(
            icon = R.drawable.ic_eye_off,
            title = "App icon and hidden access",
            summary = if (vm.access.hidden) "Hidden. Open with: ${vm.access.openMethod.label}"
            else "Shown as ${vm.access.disguise.label}",
            trailing = { Chevron() },
            onClick = { vm.page = Page.HiddenAccess }
        )
        if (vm.access.mainUser) SettingRow(
            icon = R.drawable.ic_shield_check,
            title = "Secure space Experimental",
            summary = if (vm.access.rootEnabled) "Root features on" else "Off",
            trailing = { Chevron() },
            onClick = { vm.page = Page.SecureSpaces }
        )
    }
}
