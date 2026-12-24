@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package org.apwlabs.krypton

import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import org.apwlabs.krypton.crypto.PasswordPolicy

private val Lengths = listOf(8, 10, 12, 14, 16, 20)

@Composable
fun SetupFlow(vm: VaultViewModel) {
    val context = LocalContext.current
    val hasFingerprint = remember {
        BiometricManager.from(context)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    }
    var step by remember { mutableIntStateOf(0) }
    var min by remember { mutableIntStateOf(if (hasFingerprint) 14 else 12) }
    var visible by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    val first = remember { TextFieldState() }
    val second = remember { TextFieldState() }

    val issue by remember {
        derivedStateOf {
            val b = first.utf8()
            try {
                PasswordPolicy.check(b, min)
            } finally {
                b.fill(0)
            }
        }
    }
    val bits by remember {
        derivedStateOf {
            val b = first.utf8()
            try {
                PasswordPolicy.bits(b)
            } finally {
                b.fill(0)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            first.clearText()
            second.clearText()
        }
    }
    BackHandler(step > 0 && !vm.busy) {
        step--
        problem = null
    }
    LaunchedEffect(first.text.length, min) { problem = null }
    LaunchedEffect(second.text.length) {
        if (second.text.isNotEmpty()) {
            problem = null
            vm.message = null
        }
    }

    fun next() {
        when (step) {
            0, 1 -> step++
            2 -> if (issue != null) {
                problem = issue
            } else {
                problem = null
                step = 3
            }

            else -> {
                if (vm.busy) return
                val a = first.utf8();
                val b = second.utf8()
                val same = a.contentEquals(b); b.fill(0)
                if (!same) {
                    a.fill(0); problem = "The passwords don't match"; return
                }
                first.clearText(); second.clearText()
                vm.create(a)
            }
        }
    }

    val canGo = when (step) {
        2 -> first.text.isNotEmpty()
        3 -> second.text.isNotEmpty() && !vm.busy
        else -> true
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) IconButton(onClick = {
                    if (!vm.busy) {
                        step--
                        problem = null
                    }
                }) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_back),
                        contentDescription = "Back"
                    )
                } else Spacer(modifier = Modifier.width(48.dp))
                Spacer(modifier = Modifier.width(8.dp))
                StepBar(step = step, modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(56.dp))
            }

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                label = "step",
                transitionSpec = {
                    val forward = targetState > initialState
                    (fadeIn() + slideInHorizontally { if (forward) it / 4 else -it / 4 }) togetherWith (fadeOut() + slideOutHorizontally { if (forward) -it / 4 else it / 4 })
                }) { s ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(state = rememberScrollState())
                ) {
                    when (s) {
                        0 -> Welcome()
                        1 -> LengthStep(min, hasFingerprint) { min = it }
                        2 -> PasswordStep(
                            first, min, visible, { visible = !visible }, problem, issue, bits
                        ) { next() }

                        else -> ConfirmStep(
                            second, visible, { visible = !visible }, problem ?: vm.message
                        ) { next() }
                    }
                }
            }

            Button(
                onClick = { next() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(0.dp),
                enabled = canGo && !vm.busy,
                shapes = ButtonDefaults.shapes()
            ) {
                if (vm.busy) LoadingIndicator(modifier = Modifier.size(32.dp))
                else Text(
                    when (step) {
                        0 -> "Get started"
                        3 -> "Create vault"
                        else -> "Next"
                    }, style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StepBar(step: Int, modifier: Modifier) =
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(4) { i ->
            val color by animateColorAsState(
                targetValue = if (i <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                label = "segment"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .background(color, CircleShape)
            )
        }
    }

@Composable
private fun Heading(title: String, body: String) {
    Spacer(modifier = Modifier.height(16.dp))
    Text(text = title, style = MaterialTheme.typography.headlineLarge)
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = body,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(24.dp))
}

@Composable
private fun Welcome() {
    val c = MaterialTheme.colorScheme
    Spacer(modifier = Modifier.height(16.dp))
    Box(
        modifier = Modifier
            .size(112.dp)
            .background(color = c.primaryContainer, shape = MaterialShapes.Cookie9Sided.toShape()),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_lock_outline),
            contentDescription = null,
            modifier = Modifier.size(width = 33.dp, height = 40.dp),
            tint = c.onPrimaryContainer
        )
    }
    Heading(
        title = "Your private vault",
        body = "Passwords, cards and documents stay encrypted on this phone. Only your master password opens them."
    )
    Feature(
        icon = R.drawable.ic_lock_outline,
        title = "Encrypted on this phone",
        body = "Nothing is sent anywhere. The app has no internet access."
    )
    Feature(
        icon = R.drawable.ic_eye_off,
        title = "Hidden until you need it",
        body = "Secrets stay masked, and everything locks when you leave."
    )
    Feature(
        icon = R.drawable.ic_key,
        title = "One password to remember",
        body = "It can't be recovered, so choose one you won't forget."
    )
}

@Composable
private fun Feature(icon: Int, title: String, body: String) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 10.dp),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(color = MaterialTheme.colorScheme.secondaryContainer, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
    Column {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LengthStep(min: Int, hasFingerprint: Boolean, onPick: (Int) -> Unit) {
    val c = MaterialTheme.colorScheme
    Heading(
        title = "How long should your password be?",
        body = "Longer is safer. You'll type it whenever the vault locks, unless you use your fingerprint."
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Lengths.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { n ->
                    val chosen = n == min
                    Surface(
                        onClick = { onPick(n) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(size = 20.dp),
                        color = if (chosen) c.primaryContainer else c.surfaceContainerHigh,
                        border = if (chosen) BorderStroke(width = 2.dp, color = c.primary) else null
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(vertical = 16.dp)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = "$n", style = MaterialTheme.typography.headlineMedium)
                            Text(text = "characters", style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = when (n) {
                                    8 -> "Shortest"; 14 -> "Recommended"; 20 -> "Strongest"; else -> " "
                                }, style = MaterialTheme.typography.labelSmall, color = c.primary
                            )
                        }
                    }
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(16.dp))
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = c.secondaryContainer,
        contentColor = c.onSecondaryContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = when {
                    min < 12 -> "Shorter passwords need a mix of capitals, numbers and symbols, and are easier to guess if someone gets hold of your phone."
                    min < 14 -> "A fair balance. Mix letters, numbers and symbols."
                    min < 16 -> "Recommended. Three or four random words is easy to remember and strong."
                    else -> "Very strong. A sentence of random words works well."
                }
            )
            if (!hasFingerprint) Text("Fingerprint unlock isn't available on this phone right now, so you'll type this each time. 10 to 12 characters is a reasonable balance.")
        }
    }
}

@Composable
private fun PasswordStep(
    state: TextFieldState,
    min: Int,
    visible: Boolean,
    onToggle: () -> Unit,
    problem: String?,
    issue: String?,
    bits: Double,
    onDone: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Heading("Create a password", "Use at least $min characters.")
    SecretField(state, "Master password", visible, onToggle, problem, focus, onDone)
    if (state.text.isNotEmpty()) {
        Spacer(modifier = Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { (bits / 100).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = when {
                bits < 45 -> c.error; bits < 75 -> c.tertiary; else -> c.primary
            }
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${strengthLabel(bits)} · ${bits.toInt()} bits",
            style = MaterialTheme.typography.bodySmall,
            color = c.onSurfaceVariant
        )
    }
    Spacer(modifier = Modifier.height(16.dp))
    val longEnough = state.text.length >= min
    Rule(text = "At least $min characters", ok = longEnough)
    Rule(text = "Not a common or predictable password", ok = longEnough && issue == null)
}

@Composable
private fun ConfirmStep(
    state: TextFieldState,
    visible: Boolean,
    onToggle: () -> Unit,
    error: String?,
    onDone: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Heading(title = "Confirm your password", body = "Type it once more to make sure it's right.")
    SecretField(state, "Confirm password", visible, onToggle, error, focus, onDone)
    Spacer(modifier = Modifier.height(24.dp))
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = c.tertiaryContainer,
        contentColor = c.onTertiaryContainer
    ) {
        Text(
            text = "If you forget this password, your data can't be recovered. Write it down and keep it somewhere safe.",
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}

@Composable
internal fun SecretField(
    state: TextFieldState,
    label: String,
    visible: Boolean,
    onToggle: () -> Unit,
    error: String?,
    focus: FocusRequester,
    onDone: () -> Unit
) = OutlinedSecureTextField(
    state = state,
    modifier = Modifier
        .fillMaxWidth()
        .focusRequester(focus),
    label = { Text(label) },
    isError = error != null,
    supportingText = error?.let { { Text(it) } },
    textObfuscationMode = if (visible) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
    trailingIcon = {
        IconButton(onClick = onToggle) {
            Icon(
                painter = painterResource(id = if (visible) R.drawable.ic_eye_off else R.drawable.ic_eye),
                contentDescription = if (visible) "Hide password" else "Show password"
            )
        }
    },
    shape = RoundedCornerShape(size = 8.dp),
    onKeyboardAction = { onDone() })

@Composable
private fun Rule(text: String, ok: Boolean) = Row(
    modifier = Modifier.padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    val c = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        targetValue = if (ok) c.primary else c.surfaceContainerHighest, label = "rule"
    )
    Box(
        modifier = Modifier
            .size(20.dp)
            .background(color = fill, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (ok) Icon(
            painter = painterResource(id = R.drawable.ic_check),
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = c.onPrimary
        )
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (ok) c.onSurface else c.onSurfaceVariant
    )
}