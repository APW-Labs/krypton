@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.apwlabs.krypton.autofill

import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import org.apwlabs.krypton.R
import org.apwlabs.krypton.Screen
import org.apwlabs.krypton.UnlockScreen
import org.apwlabs.krypton.data.Credentials

class AutofillSaveActivity : VaultSessionActivity() {
    private var id: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        id = intent.getStringExtra(EXTRA_ID)
        val pending = PendingSave.read(this, id)
        if (pending == null) {
            finish(); return
        }
        val name = pending.host.removePrefix("android:")

        showContent {
            when (vm.screen) {
                Screen.Locked -> UnlockScreen(
                    vm = vm,
                    biometric = ::biometric,
                    context = "save this password for $name"
                )

                Screen.Setup -> Message(
                    text = "Create your vault in Krypton first.",
                    action = "Close"
                ) { finish() }

                Screen.Unlocked -> Confirm(name = name, username = pending.username, onSave = {
                    vm.savePassword(
                        title = name, tags = "", entry = Credentials(
                            user = pending.username.toByteArray(),
                            password = pending.password.toByteArray(),
                            website = pending.host.toByteArray(),
                            notes = ByteArray(size = 0)
                        )
                    )
                    Toast.makeText(this, "Saved to Krypton", Toast.LENGTH_SHORT).show()
                    finish()
                }, onCancel = { finish() })
            }
        }
    }

    override fun onDestroy() {
        PendingSave.delete(this, id)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ID = "pendingId"
    }
}

@Composable
private fun Confirm(name: String, username: String, onSave: () -> Unit, onCancel: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(all = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(
                    color = c.primaryContainer,
                    shape = MaterialShapes.Cookie9Sided.toShape()
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_key),
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = c.onPrimaryContainer
            )
        }
        Text(text = "Save to Krypton?", style = MaterialTheme.typography.headlineLarge)
        Surface(shape = RoundedCornerShape(size = 24.dp), color = c.surfaceContainerHigh) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(all = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Fact(label = "Website or app", value = name)
                Fact(label = "Username", value = username.ifBlank { "None" })
                Fact(label = "Password", value = "••••••••••")
            }
        }
        Text(
            text = "It will be encrypted like everything else in your vault.",
            color = c.onSurfaceVariant
        )
        Spacer(modifier = Modifier.weight(1f))
        Button(
            onClick = onSave,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shapes = ButtonDefaults.shapes()
        ) { Text("Save") }
        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shapes = ButtonDefaults.shapes()
        ) { Text("Not now") }
    }
}

@Composable
private fun Fact(label: String, value: String) = Column {
    Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(text = value, style = MaterialTheme.typography.titleMedium)
}