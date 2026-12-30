@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.apwlabs.krypton

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.apwlabs.krypton.access.PictureUnlockButton
import java.util.Calendar
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun UnlockScreen(
    vm: VaultViewModel,
    biometric: (Boolean) -> Unit,
    context: String? = null
) {
    val c = MaterialTheme.colorScheme
    val pw = remember { TextFieldState() }
    var visible by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"; in 12..16 -> "Good afternoon"; in 17..21 -> "Good evening"; else -> "Welcome back"
        }
    }
    val submit = {
        if (!vm.busy && pw.text.isNotEmpty()) {
            val b = pw.utf8(); pw.clearText(); vm.unlock(b)
        }
    }

    DisposableEffect(Unit) { onDispose { pw.clearText() } }
    LaunchedEffect(pw.text.length) { if (pw.text.isNotEmpty()) vm.message = null }
    LaunchedEffect(Unit) {
        if (vm.biometricOn && vm.settings.flag(Pref.AutoBiometric)) {
            delay(duration = 350.milliseconds); runCatching { biometric(false) }
        } else runCatching { focus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxSize()
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(state = rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(48.dp))
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .background(
                            color = c.primaryContainer,
                            shape = MaterialShapes.Cookie9Sided.toShape()
                        ), contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(targetState = vm.busy, label = "badge") { busy ->
                        if (busy) LoadingIndicator(modifier = Modifier.size(56.dp))
                        else Icon(
                            painter = painterResource(id = R.drawable.ic_lock_outline),
                            contentDescription = null,
                            modifier = Modifier.size(width = 28.dp, height = 34.dp),
                            tint = c.onPrimaryContainer
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(text = greeting, style = MaterialTheme.typography.headlineLarge)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    if (context != null) "Unlock to $context." else "Enter your master password to open your vault.",
                    style = MaterialTheme.typography.bodyLarge, color = c.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(32.dp))
                SecretField(
                    state = pw,
                    label = "Master password",
                    visible = visible,
                    onToggle = { visible = !visible },
                    error = vm.message,
                    focus = focus,
                    onDone = submit
                )
            }
            Button(
                onClick = submit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = pw.text.isNotEmpty() && !vm.busy,
                shapes = ButtonDefaults.shapes()
            ) { Text(text = "Unlock", style = MaterialTheme.typography.titleMedium) }
            if (vm.biometricOn) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { biometric(false) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    enabled = !vm.busy,
                    shapes = ButtonDefaults.shapes()
                ) { Text(text = "Use biometrics", style = MaterialTheme.typography.titleMedium) }
            }
            PictureUnlockButton(vm)
            Text(
                text = "Encrypted on this phone. No internet access.",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                color = c.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}