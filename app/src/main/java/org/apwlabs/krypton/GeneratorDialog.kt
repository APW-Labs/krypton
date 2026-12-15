@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package org.apwlabs.krypton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import org.apwlabs.krypton.crypto.PasswordGenerator

@Composable
fun GeneratorDialog(settings: AppSettings, onDismiss: () -> Unit, onUse: (CharArray) -> Unit) {
    var length by remember { mutableFloatStateOf(settings[Pref.GenLength].toFloat()) }
    var lower by remember { mutableStateOf(true) }
    var upper by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(settings.flag(Pref.GenSymbols)) }
    var clear by remember { mutableStateOf(settings.flag(Pref.GenLookalike)) }
    var nonce by remember { mutableIntStateOf(0) }
    val pw = remember(length.toInt(), lower, upper, digits, symbols, clear, nonce) {
        String(PasswordGenerator.generate(length.toInt(), lower, upper, digits, symbols, clear))
    }
    val bits = strengthBits(pw)
    val c = MaterialTheme.colorScheme
    val chosen = listOf(lower, upper, digits, symbols).count { it }

    @Composable
    fun TypeChip(label: String, on: Boolean, set: (Boolean) -> Unit) =
        FilterChip(selected = on, onClick = { if (!on || chosen > 1) set(!on) }, { Text(label) })

    Dialog(
        onDismissRequest = onDismiss, properties = DialogProperties(
            usePlatformDefaultWidth = false, securePolicy = SecureFlagPolicy.SecureOn
        )
    ) {
        Surface(Modifier.fillMaxSize()) {
            Scaffold(
                topBar = {
                    TopAppBar(title = { Text("Generate password") }, navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                painterResource(id = R.drawable.ic_close),
                                contentDescription = "Close"
                            )
                        }
                    })
                }) { inner ->
                Column(
                    modifier = Modifier
                        .padding(paddingValues = inner)
                        .verticalScroll(state = rememberScrollState())
                        .padding(all = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(size = 28.dp), color = c.surfaceContainerHigh
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(all = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            PasswordTiles(text = pw)
                            LinearWavyProgressIndicator(
                                progress = { (bits / 128).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "${strengthLabel(bits)} · ${bits.toInt()} bits",
                                color = c.onSurfaceVariant
                            )
                            FilledTonalButton(onClick = { nonce++ }) {
                                Icon(
                                    painterResource(id = R.drawable.ic_refresh),
                                    contentDescription = null
                                ); Spacer(Modifier.width(8.dp)); Text("Regenerate")
                            }
                        }
                    }
                    Text(
                        text = "Length: ${length.toInt()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = c.primary
                    )
                    Slider(
                        value = length,
                        onValueChange = { length = it },
                        valueRange = 8f..64f,
                        steps = 55
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TypeChip(label = "a–z", on = lower) { lower = it }; TypeChip(
                        label = "A–Z", on = upper
                    ) { upper = it }
                        TypeChip(label = "0–9", on = digits) { digits = it }; TypeChip(
                        label = "!@#", on = symbols
                    ) { symbols = it }
                    }
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("Avoid look-alike characters", Modifier.weight(1f)); Switch(
                        checked = clear, onCheckedChange = { clear = it })
                    }
                    Button(
                        onClick = { onUse(pw.toCharArray()) }, Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) { Text("Use this password") }
                }
            }
        }
    }
}