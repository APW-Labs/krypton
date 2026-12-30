package org.apwlabs.krypton

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import org.apwlabs.krypton.access.Disguise
import org.apwlabs.krypton.access.OpenMethod

@Composable
fun HiddenAccessPage(vm: VaultViewModel) {
    val access = vm.access
    val context = LocalContext.current
    var notice by remember { mutableStateOf<String?>(null) }
    var dialing by remember { mutableStateOf(false) }

    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) { access.refresh() }

    SubPage(vm, "Icon and access") {
        Header(text = "App name and icon")
        Group {
            if (access.disguise == Disguise.Calculator) {
                SettingRow(
                    icon = R.drawable.ic_grid,
                    title = "Calculator",
                    summary = "Set by your unlock style",
                    trailing = {},
                    onClick = null
                )
            } else {
                listOf(Disguise.Krypton, Disguise.Notes).forEach { option ->
                    OptionRow(
                        icon = R.drawable.ic_grid,
                        title = option.label,
                        summary = if (option == Disguise.Krypton) "Original name and icon" else "Looks like a notes app",
                        selected = access.disguise == option,
                        onClick = { vm.requireAuth(always = true) { access.changeDisguise(option) } }
                    )
                }
            }
        }

        Header(text = "Open a hidden app with (choose one)")
        Group {
            OpenMethod.entries.forEach { method ->
                OptionRow(
                    icon = if (method == OpenMethod.Tile) R.drawable.ic_open else R.drawable.ic_key,
                    title = method.label,
                    summary = if (method == OpenMethod.Tile) "Add Quick open to your Quick Settings"
                    else "Dial *#*#code#*#*. Not every dialer supports it.",
                    selected = access.openMethod == method,
                    onClick = { vm.requireAuth(always = true) { access.changeOpenMethod(method) } }
                )
            }
        }

        if (access.openMethod == OpenMethod.Dialer) {
            Header(text = "Dialer code")
            Group {
                SettingRow(
                    icon = R.drawable.ic_key,
                    title = if (access.dialCode.isEmpty()) "Set code" else "Change code",
                    summary = when {
                        access.dialCode.isEmpty() -> "Not set"
                        access.dialVerified -> "Set and tested"
                        else -> "Dial it once to test it"
                    },
                    trailing = { Chevron() },
                    onClick = { vm.requireAuth(always = true) { dialing = true } }
                )
                if (access.dialCode.isNotEmpty()) SettingRow(
                    icon = R.drawable.ic_copy,
                    title = "Copy dialer code",
                    summary = "Copy the full code to the clipboard",
                    trailing = { Chevron() },
                    onClick = {
                        vm.requireAuth {
                            context.getSystemService(ClipboardManager::class.java).setPrimaryClip(
                                ClipData.newPlainText("code", "*#*#${access.dialCode}#*#*")
                            )
                            notice = "Copied. If pasting doesn't open the app, type the code in the dialer."
                        }
                    }
                )
            }
        }

        Header(text = "Visibility")
        Group {
            SwitchRow(
                icon = R.drawable.ic_eye_off,
                title = "Hide app icon",
                summary = when {
                    access.canHide -> "Some phones still list an app info shortcut"
                    access.openMethod == OpenMethod.Tile -> "Add the Quick open tile first"
                    else -> "Set and test your dialer code first"
                },
                checked = access.hidden,
                onChange = {
                    if (it && !access.canHide) notice = "Set up your chosen way to open the app first."
                    else vm.requireAuth(always = true) { access.changeHidden(it) }
                }
            )
        }
    }

    if (dialing) {
        DigitsDialog(
            title = "Dialer code",
            help = "3 to 12 digits.",
            range = 3..12,
            secret = false,
            onSave = { access.changeDialCode(it) },
            onClose = { dialing = false }
        )
    }

    notice?.let { Notice(it) { notice = null } }
}
