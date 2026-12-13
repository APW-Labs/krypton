@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package org.apwlabs.krypton

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.apwlabs.krypton.ui.components.LockBadge
import java.nio.CharBuffer

private fun TextFieldState.utf8(): ByteArray {
    val buf = Charsets.UTF_8.newEncoder().encode(CharBuffer.wrap(text))
    return ByteArray(buf.remaining()).also { buf.get(it); if (buf.hasArray()) buf.array().fill(0) }
}

@Composable
fun VaultScreen(vm: VaultViewModel, biometric: (Boolean) -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm.message) {
        vm.message?.let { snackbar.showSnackbar(it); vm.message = null }
    }
    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Krypton") }) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (vm.screen == Screen.Unlocked) ExtendedFloatingActionButton(onClick = { vm.lock() }) {
                Text(
                    "Lock now"
                )
            }
        }) { inner ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .consumeWindowInsets(inner)
                .imePadding(),
            Alignment.TopCenter
        ) {
            AnimatedContent(vm.screen, label = "screen", transitionSpec = {
                (fadeIn() + slideInHorizontally { it / 5 }) togetherWith (fadeOut() + slideOutHorizontally { -it / 5 })
            }) { screen ->
                Column(
                    Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LockBadge(112.dp)
                    when (screen) {
                        Screen.Setup -> Setup(vm)
                        Screen.Locked -> Unlock(vm, biometric)
                        Screen.Unlocked -> Home(vm, biometric)
                    }
                }
            }
        }
    }
}

@Composable
private fun Title(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
    Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
}

@Composable
private fun PasswordField(state: TextFieldState, label: String, hint: String? = null) =
    OutlinedSecureTextField(
        state,
        Modifier.fillMaxWidth(),
        label = { Text(label) },
        supportingText = hint?.let { { Text(it) } },
        textObfuscationMode = TextObfuscationMode.Hidden
    )

@Composable
private fun Primary(text: String, busy: Boolean, enabled: Boolean, onClick: () -> Unit) {
    if (busy) LoadingIndicator(Modifier.size(56.dp))
    else Button(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        enabled = enabled
    ) { Text(text) }
}

@Composable
private fun Setup(vm: VaultViewModel) {
    val first = remember { TextFieldState() }
    val second = remember { TextFieldState() }
    val length = first.text.length
    Title("Create your vault", "A forgotten master password can't be recovered.")
    PasswordField(first, "Master password", "${length.coerceAtMost(14)} of 14 characters")
    LinearWavyProgressIndicator(
        progress = { (first.text.length / 14f).coerceAtMost(1f) },
        modifier = Modifier.fillMaxWidth()
    )
    PasswordField(second, "Confirm password")
    Primary("Create vault", vm.busy, length >= 14) {
        val a = first.utf8();
        val b = second.utf8()
        val same = a.contentEquals(b); b.fill(0)
        if (same) {
            first.clearText(); second.clearText(); vm.create(a)
        } else {
            a.fill(0); vm.message = "The passwords don't match"
        }
    }
}

@Composable
private fun Unlock(vm: VaultViewModel, biometric: (Boolean) -> Unit) {
    val pw = remember { TextFieldState() }
    Title("Welcome back", "Enter your master password to unlock.")
    PasswordField(pw, "Master password")
    Primary("Unlock", vm.busy, pw.text.isNotEmpty()) {
        val b = pw.utf8(); pw.clearText(); vm.unlock(
        b
    )
    }
    if (vm.biometricOn) FilledTonalButton(
        onClick = { biometric(false) },
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        enabled = !vm.busy
    ) { Text("Use biometrics") }
}

@Composable
private fun Home(vm: VaultViewModel, biometric: (Boolean) -> Unit) {
    Title("Vault open", "It locks as soon as you leave the app.")
    if (vm.biometricSupported) OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Biometric unlock", style = MaterialTheme.typography.titleMedium)
            Text(if (vm.biometricOn) "On" else "Unlock with your fingerprint or face.")
            if (!vm.biometricOn) FilledTonalButton(onClick = { biometric(true) }) { Text("Turn on") }
        }
    }
}