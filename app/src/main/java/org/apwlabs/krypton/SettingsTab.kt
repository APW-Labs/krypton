package org.apwlabs.krypton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

private fun seconds(vararg v: Int) =
    v.map { it to if (it < 60) "$it seconds" else if (it == 60) "1 minute" else "${it / 60} minutes" }

private val styles = listOf(0 to "Automatic", 1 to "Pure black", 2 to "Tinted")

@Composable
fun SettingsTab(vm: VaultViewModel, biometric: (Boolean) -> Unit) {
    val s = vm.settings
    var confirmWipe by remember { mutableStateOf(false) }
    var wiped by remember { mutableStateOf<Int?>(null) }

    @Composable
    fun Flag(icon: Int, title: String, summary: String, pref: Pref) =
        SwitchRow(
            icon = icon,
            title = title,
            summary = summary,
            checked = s.flag(pref),
            onChange = { s[pref] = if (it) 1 else 0 }
        )

    @Composable
    fun Pick(icon: Int, title: String, pref: Pref, options: List<Pair<Int, String>>) =
        ChoiceRow(
            icon = icon,
            title = title,
            s = s,
            pref = pref,
            options = options
        )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp)
    ) {
        item { TabHeader(title = "Settings", subtitle = "Stored only on this phone") }

        item {
            Header(text = "Unlock")
            Group {
                if (vm.biometricSupported) {
                    SwitchRow(
                        icon = R.drawable.ic_fingerprint,
                        title = "Fingerprint unlock",
                        summary = "Skip typing the master password",
                        checked = vm.biometricOn,
                        onChange = { if (it) biometric(true) else vm.turnOffBiometrics() }
                    )
                    Flag(
                        icon = R.drawable.ic_fingerprint,
                        title = "Prompt on open",
                        summary = "Ask as soon as the vault locks",
                        pref = Pref.AutoBiometric
                    )
                }
                Pick(
                    icon = R.drawable.ic_timer,
                    title = "Auto-lock",
                    pref = Pref.AutoLock,
                    options = seconds(30, 60, 120, 300, 600)
                )
                Pick(
                    icon = R.drawable.ic_key,
                    title = "Ask to confirm again",
                    pref = Pref.ReauthSeconds,
                    options = listOf(0 to "Every time") + seconds(60, 300)
                )
            }
        }

        item {
            Header(text = "Privacy")
            Group {
                InfoRow(
                    icon = R.drawable.ic_eye_off,
                    title = "Screenshot blocking",
                    summary = "Always on. Also hides the app preview."
                )
                Pick(
                    icon = R.drawable.ic_eye,
                    title = "Hide secrets after",
                    pref = Pref.RevealSeconds,
                    options = seconds(10, 20, 30, 60)
                )
                Pick(
                    icon = R.drawable.ic_copy,
                    title = "Clear clipboard after",
                    pref = Pref.ClipboardSeconds,
                    options = seconds(10, 30, 60, 120)
                )
                Flag(
                    icon = R.drawable.ic_link,
                    title = "Confirm before showing links",
                    summary = "Ask for fingerprint or password first",
                    pref = Pref.LinkAuth
                )
                Pick(
                    icon = R.drawable.ic_open,
                    title = "Open links in",
                    pref = Pref.LinkOpenMode,
                    options = listOf(0 to "Private tab (recommended)", 1 to "Browser")
                )
                Flag(
                    icon = R.drawable.ic_card,
                    title = "Save card security codes",
                    summary = "Off is safer",
                    pref = Pref.StoreCVV
                )
                Flag(
                    icon = R.drawable.ic_id,
                    title = "Always confirm for cards, IDs and documents",
                    summary = "Ask every time, even right after confirming",
                    pref = Pref.CardAuthAlways
                )
                Pick(
                    icon = R.drawable.ic_document,
                    title = "Close document viewer after",
                    pref = Pref.ViewerSeconds,
                    options = seconds(30, 60, 120, 300)
                )
                Pick(
                    icon = R.drawable.ic_timer,
                    title = "Keep activity for",
                    pref = Pref.AuditDays,
                    options = listOf(
                        30 to "30 days",
                        90 to "90 days",
                        365 to "1 year",
                        0 to "Forever"
                    )
                )
                SettingRow(
                    icon = R.drawable.ic_card,
                    title = "Remove saved security codes",
                    summary = "Erase codes already stored on your cards",
                    trailing = { Chevron() },
                    onClick = { confirmWipe = true }
                )
            }
        }

        item {
            Header(text = "Password generator")
            Group {
                Pick(
                    icon = R.drawable.ic_key,
                    title = "Default length",
                    pref = Pref.GenLength,
                    options = listOf(12, 16, 20, 24, 32, 48).map { it to "$it characters" }
                )
                Flag(
                    icon = R.drawable.ic_key,
                    title = "Include symbols",
                    summary = "Characters such as ! and @",
                    pref = Pref.GenSymbols
                )
                Flag(
                    icon = R.drawable.ic_eye,
                    title = "Avoid look-alike characters",
                    summary = "Skips 0, O, 1 and l",
                    pref = Pref.GenLookalike
                )
            }
        }

        item {
            Header(text = "Scanner")
            Group {
                Flag(
                    icon = R.drawable.ic_document,
                    title = "Capture automatically",
                    summary = "Take the photo when the document is steady",
                    pref = Pref.ScanAuto
                )
                Pick(
                    icon = R.drawable.ic_document,
                    title = "Default look",
                    pref = Pref.ScanFilter,
                    options = listOf(0 to "Original", 1 to "Enhanced", 2 to "Black and white")
                )
            }
        }

        item {
            Header(text = "Look")
            Group {
                Pick(
                    icon = R.drawable.ic_moon,
                    title = "Theme",
                    pref = Pref.Theme,
                    options = listOf(0 to "System default", 1 to "Light", 2 to "Dark")
                )
                Pick(
                    icon = R.drawable.ic_moon,
                    title = "Dark style",
                    pref = Pref.DarkStyle,
                    options = styles
                )
                Flag(
                    icon = R.drawable.ic_settings,
                    title = "Wallpaper colours",
                    summary = "Use your wallpaper's colours instead of Krypton red (Android 12 or later)",
                    pref = Pref.Dynamic
                )
            }
        }

        item {
            Header(text = "About")
            Group {
                SettingRow(
                    icon = R.drawable.ic_shield,
                    title = "About Krypton",
                    summary = "Version, privacy and contributors",
                    trailing = { Chevron() },
                    onClick = { vm.page = Page.About }
                )
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text(text = "Remove security codes?") },
            text = { Text(text = "Codes saved on your cards will be erased. Card numbers stay.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmWipe = false
                        vm.requireAuth(always = true) {
                            wiped = vm.removeSavedCodes()
                        }
                    }
                ) {
                    Text(text = "Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) {
                    Text(text = "Cancel")
                }
            }
        )
    }

    wiped?.let { count ->
        AlertDialog(
            onDismissRequest = { wiped = null },
            title = { Text(text = "Done") },
            text = { Text(text = if (count == 1) "1 card updated" else "$count cards updated") },
            confirmButton = {
                TextButton(onClick = { wiped = null }) {
                    Text(text = "OK")
                }
            }
        )
    }
}

@Composable
private fun SettingRow(
    icon: Int,
    title: String,
    summary: String,
    trailing: @Composable () -> Unit,
    onClick: (() -> Unit)?
) {
    val colorScheme = MaterialTheme.colorScheme
    Entry(
        title = title,
        summary = summary,
        leading = {
            Badge(
                icon = icon,
                container = colorScheme.surfaceContainerHighest,
                content = colorScheme.primary
            )
        },
        trailing = trailing,
        onClick = onClick
    )
}

@Composable
private fun InfoRow(icon: Int, title: String, summary: String) = SettingRow(
    icon = icon,
    title = title,
    summary = summary,
    trailing = {
        Icon(
            painter = painterResource(id = R.drawable.ic_check),
            contentDescription = null,
            modifier = Modifier.size(size = 24.dp),
            tint = MaterialTheme.colorScheme.primary
        )
    },
    onClick = null
)

@Composable
private fun SwitchRow(
    icon: Int,
    title: String,
    summary: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) = SettingRow(
    icon = icon,
    title = title,
    summary = summary,
    trailing = { Switch(checked = checked, onCheckedChange = null) },
    onClick = { onChange(!checked) }
)

@Composable
private fun ChoiceRow(
    icon: Int,
    title: String,
    s: AppSettings,
    pref: Pref,
    options: List<Pair<Int, String>>
) {
    var open by remember { mutableStateOf(false) }
    SettingRow(
        icon = icon,
        title = title,
        summary = options.firstOrNull { it.first == s[pref] }?.second ?: options.first().second,
        trailing = { Chevron() },
        onClick = { open = true }
    )
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(text = title) },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { open = false }) {
                    Text(text = "Cancel")
                }
            },
            text = {
                Column(modifier = Modifier.selectableGroup()) {
                    options.forEach { (value, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = (s[pref] == value),
                                    role = Role.RadioButton,
                                    onClick = {
                                        s[pref] = value
                                        open = false
                                    }
                                )
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = (s[pref] == value), onClick = null)
                            Text(text = label)
                        }
                    }
                }
            }
        )
    }
}