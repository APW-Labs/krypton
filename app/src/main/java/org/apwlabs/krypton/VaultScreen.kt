@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.apwlabs.krypton

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import java.nio.CharBuffer

private fun TextFieldState.utf8(): ByteArray {
    val buf = Charsets.UTF_8.newEncoder().encode(CharBuffer.wrap(text))
    return ByteArray(buf.remaining()).also { buf.get(it); if (buf.hasArray()) buf.array().fill(0) }
}

@Composable
fun VaultScreen(vm: VaultViewModel, biometric: (Boolean) -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        AnimatedContent(vm.screen, label = "screen", transitionSpec = {
            (fadeIn() + slideInHorizontally { it / 6 }) togetherWith fadeOut()
        }) { screen ->
            when (screen) {
                Screen.Setup -> Setup(vm)
                Screen.Locked -> Unlock(vm, biometric)
                Screen.Unlocked -> Home(vm, biometric)
            }
        }
    }
}

/** Heading and content scroll; actions stay at the bottom, above the keyboard. */
@Composable
private fun Page(
    title: String,
    body: String,
    actions: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) = Box(
    Modifier
        .fillMaxSize()
        .safeDrawingPadding(), Alignment.TopCenter
) {
    Column(
        Modifier
            .widthIn(max = 480.dp)
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(48.dp))
            Icon(
                painterResource(R.drawable.ic_lock),
                null,
                Modifier.size(40.dp),
                MaterialTheme.colorScheme.primary
            )
            Text(title, style = MaterialTheme.typography.displaySmall)
            Text(
                body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))
            content()
        }
        Column(Modifier.padding(vertical = 16.dp), Arrangement.spacedBy(8.dp), content = actions)
    }
}

@Composable
private fun PasswordField(
    state: TextFieldState,
    label: String,
    hint: String? = null,
    error: String? = null,
    onDone: () -> Unit = {}
) = OutlinedSecureTextField(
    state,
    Modifier.fillMaxWidth(),
    label = { Text(label) },
    isError = error != null,
    supportingText = (error ?: hint)?.let { { Text(it) } },
    textObfuscationMode = TextObfuscationMode.Hidden,
    onKeyboardAction = { onDone() })

@Composable
private fun Primary(text: String, enabled: Boolean, busy: Boolean = false, onClick: () -> Unit) =
    Button(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        enabled = enabled && !busy
    ) {
        if (busy) LoadingIndicator(Modifier.size(32.dp)) else Text(
            text, style = MaterialTheme.typography.titleMedium
        )
    }

@Composable
private fun Setup(vm: VaultViewModel) {
    val first = remember { TextFieldState() }
    val second = remember { TextFieldState() }
    val length = first.text.length
    val submit = {
        if (!vm.busy && first.text.length >= 14) {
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
    LaunchedEffect(second.text.length) { if (second.text.isNotEmpty()) vm.message = null }
    Page(
        "Create your vault",
        "Choose a master password. It can't be recovered if you forget it.",
        actions = { Primary("Create vault", length >= 14, vm.busy, submit) }) {
        PasswordField(
            first, "Master password", hint = "${length.coerceAtMost(14)} of 14 characters"
        )
        LinearWavyProgressIndicator(
            progress = { (first.text.length / 14f).coerceAtMost(1f) },
            modifier = Modifier.fillMaxWidth()
        )
        PasswordField(second, "Confirm password", error = vm.message, onDone = submit)
    }
}

@Composable
private fun Unlock(vm: VaultViewModel, biometric: (Boolean) -> Unit) {
    val pw = remember { TextFieldState() }
    val submit = {
        if (!vm.busy && pw.text.isNotEmpty()) {
            val b = pw.utf8(); pw.clearText(); vm.unlock(b)
        }
    }
    LaunchedEffect(pw.text.length) { if (pw.text.isNotEmpty()) vm.message = null }
    Page("Unlock Krypton", "Enter your master password to continue.", actions = {
        Primary("Unlock", pw.text.isNotEmpty(), vm.busy, submit)
        if (vm.biometricOn) OutlinedButton(
            onClick = { biometric(false) },
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = !vm.busy
        ) { Text("Use biometrics") }
    }) {
        PasswordField(pw, "Master password", error = vm.message, onDone = submit)
    }
}

@Composable
private fun Home(vm: VaultViewModel, biometric: (Boolean) -> Unit) {
    Page(
        "Vault open",
        "Your vault locks as soon as you leave the app.",
        actions = { Primary("Lock vault", true) { vm.lock() } }) {
        Text(
            "Security",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (vm.biometricSupported) Setting(
                "Biometric unlock", "Use your fingerprint or face", first = true
            ) {
                Switch(vm.biometricOn, { if (it) biometric(true) else vm.turnOffBiometrics() })
            }
            Setting(
                "Screen capture",
                "Screenshots and recent previews are blocked",
                first = !vm.biometricSupported
            )
            Setting("Master password", "Protected with Argon2id", last = true)
        }
        vm.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

/** Grouped rows, as in Android Settings. */
@Composable
private fun Setting(
    title: String,
    summary: String,
    first: Boolean = false,
    last: Boolean = false,
    trailing: @Composable () -> Unit = {}
) {
    val top = if (first) 24.dp else 4.dp
    val bottom = if (last) 24.dp else 4.dp
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(
            topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom
        )
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(20.dp),
            Arrangement.spacedBy(16.dp),
            Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            trailing()
        }
    }
}