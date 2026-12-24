@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.apwlabs.krypton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
fun SettingsPage(vm: VaultViewModel, biometric: (Boolean) -> Unit) {
    val s = vm.settings
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    var confirmWipe by remember { mutableStateOf(false) }
    var wiped by remember { mutableStateOf<Int?>(null) }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection), topBar = {
            LargeTopAppBar(
                title = { Text("Settings") },
                expandedHeight = 128.dp,
                scrollBehavior = scroll,
                navigationIcon = {
                    IconButton(onClick = { vm.page = Page.Home }) {
                        Icon(
                            painterResource(id = R.drawable.ic_back), contentDescription = "Back"
                        )
                    }
                })
        }) { inner ->
        Column(
            modifier = Modifier
                .padding(paddingValues = inner)
                .verticalScroll(state = rememberScrollState())
                .padding(16.dp, 0.dp, 16.dp, 32.dp)
        ) {
            Header(text = "Security")
            Group {
                if (vm.biometricSupported) Entry(
                    title = "Biometric unlock",
                    summary = "Use your fingerprint or face",
                    onClick = { if (vm.biometricOn) vm.turnOffBiometrics() else biometric(true) },
                    trailing = { Switch(vm.biometricOn, null) })
                Choice(
                    title = "Auto-lock after", pref = Pref.AutoLock, s = s, options = listOf(
                        30 to "30 seconds",
                        60 to "1 minute",
                        120 to "2 minutes",
                        300 to "5 minutes",
                        600 to "10 minutes"
                    )
                )
                Choice(
                    title = "Hide password after",
                    pref = Pref.RevealSeconds,
                    s = s,
                    options = listOf(
                        10 to "10 seconds", 20 to "20 seconds", 30 to "30 seconds", 60 to "1 minute"
                    )
                )
                Choice(
                    title = "Ask to confirm again",
                    pref = Pref.ReauthSeconds,
                    s = s,
                    options = listOf(
                        0 to "Every time", 60 to "After 1 minute", 300 to "After 5 minutes"
                    )
                )
                Toggle(
                    title = "Confirm before showing links",
                    pref = Pref.LinkAuth,
                    s = s,
                    summary = "Ask for fingerprint or password to view or open a saved link"
                )
                Choice(
                    title = "Open links in", pref = Pref.LinkOpenMode, s = s, options = listOf(
                        0 to "Private tab (recommended)", 1 to "Browser"
                    )
                )
                Toggle(
                    title = "Save card security codes",
                    pref = Pref.StoreCVV,
                    s = s,
                    summary = "Off is safer. Anyone who gets into your vault could then use the full card."
                )
                Toggle(
                    title = "Always confirm for cards",
                    pref = Pref.CardAuthAlways,
                    s = s,
                    summary = "Ask every time, even right after confirming"
                )
                Choice(
                    title = "Close document viewer after",
                    pref = Pref.ViewerSeconds,
                    s = s,
                    options = listOf(
                        30, 60, 120, 300
                    ).map { it to if (it < 60) "$it seconds" else "${it / 60} min" })
                Entry(
                    title = "Remove saved security codes",
                    summary = "Erase codes already stored on your cards",
                    onClick = { confirmWipe = true })
                Choice(
                    title = "Clear clipboard after",
                    pref = Pref.ClipboardSeconds,
                    s = s,
                    options = listOf(10, 30, 60, 120).map { it to "$it seconds" })
                Entry(title = "Screen capture", summary = "Always blocked")
                Choice(
                    title = "Keep activity for",
                    pref = Pref.AuditDays,
                    s = s,
                    options = listOf(
                        30 to "30 days",
                        90 to "90 days",
                        365 to "1 year",
                        0 to "Forever"
                    )
                )
                Entry(
                    title = "Activity log", summary = "See what was viewed, copied or changed",
                    onClick = { vm.requireAuth(always = true) { vm.page = Page.Activity } })
                Toggle(
                    title = "Fingerprint prompt on open",
                    pref = Pref.AutoBiometric,
                    s = s,
                    summary = "Ask for your fingerprint as soon as the vault locks"
                )
            }
            Header(text = "Password generator")
            Group {
                Choice(
                    title = "Default length",
                    pref = Pref.GenLength,
                    s = s,
                    options = listOf(12, 16, 20, 24, 32, 48).map { it to "$it characters" })
                Toggle(title = "Include symbols", Pref.GenSymbols, s)
                Toggle(title = "Avoid look-alike characters", Pref.GenLookalike, s)
            }
            Header(text = "Scanner")
            Group {
                Toggle(
                    title = "Capture automatically",
                    pref = Pref.ScanAuto,
                    s = s,
                    summary = "Take the photo when the document is steady"
                )
                Choice(
                    title = "Default look",
                    pref = Pref.ScanFilter,
                    s = s,
                    options = listOf(0 to "Original", 1 to "Enhanced", 2 to "Black and white")
                )
            }
            Header(text = "Appearance")
            Group {
                Choice(
                    title = "Theme",
                    pref = Pref.Theme,
                    s = s,
                    options = listOf(0 to "System default", 1 to "Light", 2 to "Dark")
                )
                Toggle(
                    title = "Wallpaper colors",
                    pref = Pref.Dynamic,
                    s = s,
                    summary = "Android 12 or later"
                )
                Choice(
                    title = "Dark style",
                    pref = Pref.DarkStyle,
                    s = s,
                    options = listOf(0 to "Automatic", 1 to "Pure black", 2 to "Tinted")
                )
            }
            Header(text = "About")
            Group {
                Entry(
                    title = "About Krypton",
                    summary = "Version, privacy and contributors",
                    onClick = { vm.page = Page.About })
            }
        }
    }
    if (confirmWipe) AlertDialog(
        onDismissRequest = { confirmWipe = false },
        title = { Text("Remove security codes?") },
        text = { Text("Codes saved on your cards will be erased. Card numbers stay.") },
        confirmButton = {
            TextButton(onClick = {
                confirmWipe = false; vm.requireAuth(always = true) {
                wiped = vm.removeSavedCodes()
            }
            }) { Text("Remove") }
        },
        dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text("Cancel") } })
    wiped?.let {
        AlertDialog(
            onDismissRequest = { wiped = null },
            title = { Text("Done") },
            text = { Text(if (it == 1) "1 card updated" else "$it cards updated") },
            confirmButton = { TextButton(onClick = { wiped = null }) { Text("OK") } })
    }
}

@Composable
private fun Toggle(title: String, pref: Pref, s: AppSettings, summary: String? = null) = Entry(
    title = title,
    summary = summary ?: if (s.flag(pref)) "On" else "Off",
    onClick = { s[pref] = if (s.flag(pref)) 0 else 1 },
    trailing = { Switch(s.flag(pref), null) })

@Composable
private fun Choice(title: String, pref: Pref, s: AppSettings, options: List<Pair<Int, String>>) {
    var open by remember { mutableStateOf(false) }
    Entry(
        title = title,
        summary = options.firstOrNull { it.first == s[pref] }?.second ?: options.first().second,
        onClick = { open = true })
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(title) },
        confirmButton = {},
        dismissButton = { TextButton({ open = false }) { Text("Cancel") } },
        text = {
            Column(Modifier.selectableGroup()) {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = s[pref] == value,
                                role = Role.RadioButton,
                                onClick = { s[pref] = value; open = false })
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = s[pref] == value, onClick = null); Text(label)
                    }
                }
            }
        })
}