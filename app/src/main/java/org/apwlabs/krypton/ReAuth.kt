package org.apwlabs.krypton

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.apwlabs.krypton.ui.theme.KryptonTheme

@Composable
fun ReauthHost(vm: VaultViewModel, reauth: () -> Unit) {
    val action = vm.authAction ?: return
    ReauthHostContent(
        action = action,
        biometricOn = vm.biometricOn,
        authFallback = vm.authFallback,
        authError = vm.authError,
        verifying = vm.verifying,
        onReauth = reauth,
        onCancelAuth = vm::cancelAuth,
        onVerifyPassword = vm::verifyPassword
    )
}

@Composable
fun ReauthHostContent(
    action: Any?,
    biometricOn: Boolean,
    authFallback: Boolean,
    authError: String?,
    verifying: Boolean,
    onReauth: () -> Unit,
    onCancelAuth: () -> Unit,
    onVerifyPassword: (ByteArray) -> Unit
) {
    if (action == null) return
    if (biometricOn && !authFallback) {
        LaunchedEffect(action) { onReauth() }
        return
    }
    val pw = remember { TextFieldState() }
    AlertDialog(onDismissRequest = onCancelAuth, title = { Text("Confirm it's you") }, text = {
        Column {
            NoAutofill()
            Text("Enter your master password to continue.")
            OutlinedSecureTextField(
                state = pw,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Master password") },
                isError = authError != null,
                supportingText = authError?.let { { Text(it) } },
                textObfuscationMode = TextObfuscationMode.Hidden
            )
        }
    }, confirmButton = {
        TextButton(
            onClick = { val b = pw.utf8(); pw.clearText(); onVerifyPassword(b) },
            enabled = pw.text.isNotEmpty() && !verifying
        ) { Text(if (verifying) "Checking…" else "Confirm") }
    }, dismissButton = { TextButton(onClick = onCancelAuth) { Text("Cancel") } })
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ReauthHostPreview() {
    KryptonTheme {
        ReauthHostContent(
            action = {},
            biometricOn = false,
            authFallback = false,
            authError = null,
            verifying = false,
            onReauth = {},
            onCancelAuth = {},
            onVerifyPassword = {}
        )
    }
}