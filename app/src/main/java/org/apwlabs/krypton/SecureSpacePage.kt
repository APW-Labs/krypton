package org.apwlabs.krypton

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import org.apwlabs.krypton.root.Root
import org.apwlabs.krypton.root.SecureSpace

@Composable
fun SecureSpacePage(vm: VaultViewModel) {
    val access = vm.access
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var notice by remember { mutableStateOf<String?>(null) }
    var refused by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }

    fun open(asSeparateUser: Boolean) {
        if (working) return
        working = true
        scope.launch {
            when (val outcome = SecureSpace.open(context.packageName, asSeparateUser)) {
                is SecureSpace.Outcome.Done -> if (outcome.message.isNotEmpty()) notice = outcome.message
                is SecureSpace.Outcome.ProfileRefused -> refused = outcome.reason
            }
            working = false
        }
    }

    fun perform(action: suspend () -> String) {
        if (working) return
        working = true
        scope.launch {
            notice = action()
            working = false
        }
    }

    SubPage(vm, "Secure space") {
        Header(text = "Root")
        Group {
            SwitchRow(
                icon = R.drawable.ic_shield_check,
                title = "Use root features",
                summary = "Needs a rooted phone",
                checked = access.rootEnabled,
                onChange = { wanted ->
                    if (!wanted) access.answerRoot(false) else scope.launch {
                        val granted = Root.available()
                        access.answerRoot(granted)
                        if (!granted) notice = "Root wasn't granted"
                    }
                }
            )
        }
        if (access.rootEnabled) {
            Header(text = "Space")
            Group {
                SettingRow(
                    icon = R.drawable.ic_lock_outline,
                    title = "Open secure space",
                    summary = if (working) "Working…" else "Its own storage and its own vault",
                    trailing = { Chevron() },
                    onClick = { vm.requireAuth(always = true) { open(false) } }
                )
                SettingRow(
                    icon = R.drawable.ic_lock,
                    title = "Lock secure space",
                    summary = "Stop everything running inside it",
                    trailing = { Chevron() },
                    onClick = { perform { SecureSpace.lock() } }
                )
                SettingRow(
                    icon = R.drawable.ic_close,
                    title = "Delete secure space",
                    summary = "Erases its vault for good",
                    trailing = { Chevron() },
                    onClick = { deleting = true }
                )
            }
        }
    }

    refused?.let { reason ->
        AlertDialog(
            onDismissRequest = { refused = null },
            title = { Text("No free profile slot") },
            text = {
                Text("Android wouldn't create a work profile. A separate phone user can be tried instead. Opening it switches the whole phone to that user; switch back from the user menu or restart the phone.\n\n$reason")
            },
            confirmButton = {
                TextButton(onClick = {
                    refused = null
                    open(true)
                }) { Text("Create separate user") }
            },
            dismissButton = { TextButton(onClick = { refused = null }) { Text("Cancel") } }
        )
    }

    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Delete secure space?") },
            text = { Text("Everything saved inside it will be erased.") },
            confirmButton = {
                TextButton(onClick = {
                    deleting = false
                    vm.requireAuth(always = true) { perform { SecureSpace.delete() } }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("Cancel") } }
        )
    }

    notice?.let { Notice(it) { notice = null } }
}
