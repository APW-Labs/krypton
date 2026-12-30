package org.apwlabs.krypton.root

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import org.apwlabs.krypton.access.Access

@Composable
fun RootPrompt(access: Access) {
    if (!access.mainUser) return
    var checking by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (failed) {
        AlertDialog(
            onDismissRequest = { failed = false },
            title = { Text("Root not granted") },
            text = { Text("Krypton works normally without it. You can try again in Settings.") },
            confirmButton = { TextButton(onClick = { failed = false }) { Text("OK") } }
        )
    }
    if (access.rootAsked) return
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Use root features?") },
        text = { Text("On a rooted phone, Krypton can create a separate secure space with its own storage. A rooted phone is also easier for other root apps to tamper with. Choose No if your phone isn't rooted.") },
        confirmButton = {
            TextButton(
                enabled = !checking,
                onClick = {
                    checking = true
                    scope.launch {
                        val granted = Root.available()
                        failed = !granted
                        access.answerRoot(granted)
                    }
                }
            ) { Text(if (checking) "Checking…" else "Use root") }
        },
        dismissButton = {
            TextButton(enabled = !checking, onClick = { access.answerRoot(false) }) { Text("No") }
        }
    )
}
