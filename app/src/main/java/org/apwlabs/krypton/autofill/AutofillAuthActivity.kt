package org.apwlabs.krypton.autofill

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.autofill.Dataset
import android.view.autofill.AutofillId
import android.view.autofill.AutofillManager
import android.view.autofill.AutofillValue
import androidx.annotation.RequiresApi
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import org.apwlabs.krypton.Badge
import org.apwlabs.krypton.Chevron
import org.apwlabs.krypton.Entry
import org.apwlabs.krypton.Group
import org.apwlabs.krypton.R
import org.apwlabs.krypton.Screen
import org.apwlabs.krypton.UnlockScreen
import org.apwlabs.krypton.VaultViewModel
import org.apwlabs.krypton.data.AuditEvent
import org.apwlabs.krypton.data.Item
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.icon
import org.apwlabs.krypton.ui.theme.colors

class AutofillAuthActivity : VaultSessionActivity() {
    private var usernameId: AutofillId? = null
    private var passwordId: AutofillId? = null

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val host = intent.getStringExtra(EXTRA_HOST)
        val label = intent.getStringExtra(EXTRA_LABEL) ?: host
        usernameId =
            IntentCompat.getParcelableExtra(intent, EXTRA_USERNAME_ID, AutofillId::class.java)
        passwordId =
            IntentCompat.getParcelableExtra(intent, EXTRA_PASSWORD_ID, AutofillId::class.java)
        if (host == null || label == null || passwordId == null) {
            setResult(RESULT_CANCELED); finish(); return
        }

        showContent {
            when (vm.screen) {
                Screen.Locked -> UnlockScreen(
                    vm = vm, biometric = ::biometric, context = "fill in $label"
                )

                Screen.Setup -> Message(
                    text = "Create your vault in Krypton first.", action = "Close"
                ) { cancel() }

                Screen.Unlocked -> Chooser(
                    vm = vm, host = host, label = label, onPick = ::complete, onCancel = ::cancel
                )
            }
        }
    }

    private fun cancel() {
        setResult(RESULT_CANCELED); finish()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun complete(item: Item) {
        val creds = try {
            vm.reveal(item.id)
        } catch (e: Exception) {
            null
        }
        val password = passwordId
        if (creds == null || password == null) {
            cancel(); return
        }
        val dataset = Dataset.Builder().apply {
            usernameId?.let { setValue(it, AutofillValue.forText(creds.user.decodeToString())) }
            setValue(password, AutofillValue.forText(creds.password.decodeToString()))
        }.build()
        creds.wipe()
        vm.log(AuditEvent.Autofilled, Kind.Password, item.id)
        setResult(
            RESULT_OK, Intent().putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT, dataset)
        )
        finish()
    }

    companion object {
        const val EXTRA_HOST = "host"
        const val EXTRA_LABEL = "label"
        const val EXTRA_USERNAME_ID = "usernameId"
        const val EXTRA_PASSWORD_ID = "passwordId"
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Chooser(
    vm: VaultViewModel, host: String, label: String, onPick: (Item) -> Unit, onCancel: () -> Unit
) {
    val matches = remember(vm.index) { vm.index?.matching(host).orEmpty() }
    LaunchedEffect(matches) { if (matches.size == 1) onPick(matches.first()) }
    when {
        matches.size == 1 -> Box(
            modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center
        ) { LoadingIndicator() }

        matches.isEmpty() -> Message(
            text = "No saved passwords for $label.", action = "Close", onAction = onCancel
        )

        else -> Column(
            modifier = Modifier
                .safeDrawingPadding()
                .padding(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Choose a login",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(all = 8.dp)
            )
            Text(
                text = "For $label",
                modifier = Modifier.padding(horizontal = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Group {
                matches.forEach { item ->
                    val (container, content) = item.kind.colors()
                    Entry(
                        title = item.title,
                        summary = item.tags.ifBlank { "Password" },
                        leading = { Badge(item.kind.icon, container, content) },
                        trailing = { Chevron() },
                        onClick = { onPick(item) })
                }
            }
            TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
        }
    }
}

@Composable
internal fun Message(text: String, action: String, onAction: () -> Unit) = Column(
    modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .padding(all = 32.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally
) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .background(color = MaterialTheme.colorScheme.secondaryContainer, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_lock_outline),
            contentDescription = null,
            modifier = Modifier.size(width = 24.dp, height = 28.dp),
            tint = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
    Spacer(modifier = Modifier.height(16.dp))
    Text(text = text, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
    Spacer(modifier = Modifier.height(16.dp))
    FilledTonalButton(onClick = onAction) { Text(action) }
}