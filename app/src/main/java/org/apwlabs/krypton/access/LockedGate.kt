@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package org.apwlabs.krypton.access

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.apwlabs.krypton.UnlockScreen
import org.apwlabs.krypton.VaultViewModel
import org.apwlabs.krypton.crypto.QuickUnlock

@Composable
fun LockedGate(vm: VaultViewModel, biometric: (Boolean) -> Unit) {
    var master by rememberSaveable { mutableStateOf(false) }
    if (vm.access.disguise != Disguise.Calculator) {
        UnlockScreen(vm, biometric)
    } else if (master) {
        BackHandler { master = false }
        UnlockScreen(vm, biometric)
    } else {
        CalculatorScreen(vm) { master = true }
    }
}

@Composable
fun PictureUnlockButton(vm: VaultViewModel) {
    var open by remember { mutableStateOf(false) }
    if (!vm.quickEnabled(QuickUnlock.Method.Picture)) return
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedButton(
        onClick = { open = true },
        modifier = Modifier.fillMaxWidth().height(56.dp),
        enabled = !vm.busy
    ) { Text(text = "Use picture password", style = MaterialTheme.typography.titleMedium) }
    if (open) PictureUnlock(vm) { open = false }
}

@Composable
private fun PictureUnlock(vm: VaultViewModel, onClose: () -> Unit) {
    val bitmap = remember { vm.quickImage()?.let(::decodePicture) } ?: return
    PicturePad(bitmap, "Tap your points in order", onClose) { points ->
        vm.quickOffsets()?.let {
            vm.quickUnlock(QuickUnlock.Method.Picture, PicturePoints.secret(points, it))
        }
        onClose()
    }
}

private val keypad = listOf(
    listOf("C", "⌫", "%", "÷"),
    listOf("7", "8", "9", "×"),
    listOf("4", "5", "6", "−"),
    listOf("1", "2", "3", "+"),
    listOf("00", "0", ".", "=")
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CalculatorScreen(vm: VaultViewModel, onMaster: () -> Unit) {
    var expression by remember { mutableStateOf("") }
    var finished by remember { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme

    fun press(key: String) {
        when (key) {
            "C" -> expression = ""
            "⌫" -> expression = if (finished) "" else expression.dropLast(1)
            "=" -> {
                if (expression.length in 6..12 && expression.all { it.isDigit() }) {
                    vm.quickUnlock(QuickUnlock.Method.Code, expression.toByteArray(), quiet = true)
                }
                if (expression.isNotEmpty()) expression = Calculator.evaluate(expression)
                finished = true
                return
            }

            else -> {
                val operator = key == "%" || (key.length == 1 && key[0] in Calculator.OPERATORS)
                if (expression == "Error" || (finished && !operator)) expression = ""
                val last = expression.takeLastWhile { it !in Calculator.OPERATORS }
                val allowed = when {
                    key == "." -> '.' !in last && '%' !in last
                    operator -> last.isNotEmpty() && last != "."
                    else -> '%' !in last
                }
                if (allowed && expression.length < 40) expression += key
            }
        }
        finished = false
    }

    Box(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = expression.ifEmpty { "0" },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                style = MaterialTheme.typography.displayMedium,
                textAlign = TextAlign.End,
                maxLines = 3
            )
            keypad.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { key ->
                        val accent = key == "=" || (key.length == 1 && key[0] in Calculator.OPERATORS)
                        Surface(
                            color = if (accent) c.primaryContainer else c.surfaceContainerHigh,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).aspectRatio(1.2f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = { press(key) },
                                        onLongClick = if (key == "=") onMaster else null
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = key, style = MaterialTheme.typography.headlineSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
