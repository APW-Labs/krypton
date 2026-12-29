@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.apwlabs.krypton.share

import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.apwlabs.krypton.Pref
import org.apwlabs.krypton.Screen
import org.apwlabs.krypton.UnlockScreen
import org.apwlabs.krypton.VaultViewModel
import org.apwlabs.krypton.autofill.Message
import org.apwlabs.krypton.autofill.VaultSessionActivity
import org.apwlabs.krypton.privateKeyboard

class ShareReceiverActivity : VaultSessionActivity() {
    private lateinit var shared: SharedText.Parsed

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        shared = SharedText.parse(
            subject = (intent.getCharSequenceExtra(Intent.EXTRA_SUBJECT)
                ?: intent.getCharSequenceExtra(Intent.EXTRA_TITLE))?.toString(),
            text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
        )
        val url = shared.url

        if (url != null && vm.screen == Screen.Locked && vm.settings.flag(Pref.ShareQuickSave) &&
            ShareQueue.add(c = this, item = ShareQueue.Item(url, shared.title, shared.notes))
        ) {
            Toast.makeText(this, "Saved. Krypton will add it when you unlock.", Toast.LENGTH_LONG)
                .show()
            finish()
            return
        }

        showContent {
            var done by rememberSaveable { mutableStateOf(false) }
            when (vm.screen) {
                Screen.Locked -> UnlockScreen(
                    vm = vm,
                    biometric = ::biometric,
                    context = "save this link"
                )

                Screen.Setup -> Message(
                    text = "Create your vault in Krypton first.",
                    action = "Close"
                ) {
                    finish()
                }

                Screen.Unlocked ->
                    if (url != null) {
                        LaunchedEffect(Unit) {
                            if (!done) {
                                done = true
                                val problem = vm.saveLink(
                                    title = shared.title,
                                    tags = "shared",
                                    address = url,
                                    shared.notes
                                )
                                Toast.makeText(
                                    this@ShareReceiverActivity,
                                    problem ?: "Saved to Krypton",
                                    Toast.LENGTH_SHORT
                                ).show()
                                finish()
                            }
                        }
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) { LoadingIndicator() }
                    } else {
                        LinkEditor(vm = vm, initial = shared.notes) {
                            Toast.makeText(
                                this@ShareReceiverActivity,
                                "Saved to Krypton",
                                Toast.LENGTH_SHORT
                            ).show()
                            finish()
                        }
                    }
            }
        }
    }
}

@Composable
private fun LinkEditor(vm: VaultViewModel, initial: String, onSaved: () -> Unit) {
    val context = LocalContext.current
    val c = MaterialTheme.colorScheme
    val address = remember { TextFieldState(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(address.text.length) { vm.touch(); error = null }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .padding(all = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Text(text = "Save a link", style = MaterialTheme.typography.headlineLarge)
        Text(text = "Paste or type a web address.", color = c.onSurfaceVariant)
        OutlinedTextField(
            state = address, modifier = Modifier.fillMaxWidth(), label = { Text("Web address") },
            isError = error != null, supportingText = error?.let { { Text(it) } },
            keyboardOptions = privateKeyboard, lineLimits = TextFieldLineLimits.SingleLine
        )
        TextButton(onClick = {
            val clip = context.getSystemService(ClipboardManager::class.java).primaryClip
            val pasted =
                clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
            if (!pasted.isNullOrBlank()) address.setTextAndPlaceCursorAtEnd(pasted.trim())
        }) { Text("Paste from clipboard") }
        Spacer(modifier = Modifier.weight(1f))
        Button(
            onClick = {
                val parsed = SharedText.fromTyped(input = address.text.toString())
                val link = parsed.url
                if (link == null) error = "That doesn't look like a web address"
                else vm.saveLink(parsed.title, "shared", link, parsed.notes)
                    .let { problem -> if (problem != null) error = problem else onSaved() }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = address.text.isNotBlank(),
            shapes = ButtonDefaults.shapes()
        ) {
            Text(text = "Save to vault", style = MaterialTheme.typography.titleMedium)
        }
    }
}