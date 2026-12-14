@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.apwlabs.krypton

import android.os.Build
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.apwlabs.krypton.data.Item
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun NoAutofill() {
    val view = LocalView.current
    SideEffect {
        if (Build.VERSION.SDK_INT >= 26) {
            view.rootView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }
    }
}

@Composable
fun PasswordSheet(vm: VaultViewModel, item: Item, onDismiss: () -> Unit) {
    var shown by remember(item.id) { mutableStateOf<Pair<String, String>?>(null) }
    var error by remember(item.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(shown) {
        if (shown != null) {
            delay(20_000.milliseconds)
            shown = null
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        NoAutofill()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(item.title, style = MaterialTheme.typography.headlineSmall)
            Field("Username", shown?.first ?: "••••••••")
            Field("Password", shown?.second ?: "••••••••••••")
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    vm.touch()
                    if (shown != null) shown = null
                    else try {
                        val entry = vm.reveal(item.id)
                        if (entry == null) {
                            error = "No password stored for this item"
                        } else {
                            shown = entry.user.decodeToString() to entry.password.decodeToString()
                            entry.wipe()
                        }
                    } catch (e: Exception) {
                        error = "This item couldn't be decrypted"
                    }
                }, modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) { Text(if (shown == null) "Show" else "Hide") }
        }
    }
}

@Composable
private fun Field(label: String, value: String) = Column {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
        text = value, style = MaterialTheme.typography.titleLarge, fontFamily = FontFamily.Monospace
    )
}