@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.apwlabs.krypton

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.apwlabs.krypton.data.Item
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.ui.theme.colors
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.ceil

private class Details(val user: String, val website: String, val notes: String)

@Composable
fun PasswordPage(vm: VaultViewModel, item: Item) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var password by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val seconds = vm.settings[Pref.RevealSeconds]
    val clipSeconds = vm.settings[Pref.ClipboardSeconds]
    val left = remember { Animatable(1f) }
    val secondsLeft by remember { derivedStateOf { ceil(left.value * seconds).toInt() } }

    val details = remember(item.id) {
        try {
            vm.reveal(item.id)?.let { e ->
                Details(
                    e.user.decodeToString(), e.website.decodeToString(), e.notes.decodeToString()
                ).also { e.wipe() }
            }
        } catch (e: Exception) {
            null
        }
    }
    LaunchedEffect(password) {
        if (password != null) {
            left.snapTo(1f); left.animateTo(
                0f, tween(seconds * 1000, easing = LinearEasing)
            ); password = null
        }
    }

    fun withPassword(use: (String) -> Unit) = vm.requireAuth {
        try {
            val e = vm.reveal(item.id)
            if (e == null) failed = true else {
                failed = false;
                val s = e.password.decodeToString()
                e.wipe()
                use(s)
            }
        } catch (e: Exception) {
            failed = true
        }
    }

    fun copy(label: String, value: String) {
        vm.copySecret(value, clipSeconds)
        snackbar.currentSnackbarData?.dismiss()
        scope.launch { snackbar.showSnackbar("$label copied · clears in $clipSeconds s") }
    }

    fun openSite(raw: String) {
        val uri = Uri.parse(if ("://" in raw) raw else "https://$raw")
        if (uri.scheme != "https" || uri.host.isNullOrEmpty()) {
            scope.launch { snackbar.showSnackbar("Only https links can be opened") }; return
        }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: ActivityNotFoundException) {
        }
    }

    Scaffold(topBar = {
        TopAppBar(title = {}, navigationIcon = {
            IconButton({ vm.page = Page.Home }) {
                Icon(
                    painterResource(R.drawable.ic_back), "Back"
                )
            }
        }, actions = {
            Box {
                IconButton({ menu = true }) {
                    Icon(
                        painterResource(R.drawable.ic_more), "More"
                    )
                }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Delete") }, { menu = false; confirmDelete = true })
                }
            }
        })
    }, snackbarHost = { SnackbarHost(snackbar) }) { inner ->
        Column(
            Modifier
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(16.dp)
        ) {
            Row(
                Modifier.padding(horizontal = 8.dp),
                Arrangement.spacedBy(16.dp),
                Alignment.CenterVertically
            ) {
                val (container, content) = Kind.Password.colors()
                Box(
                    Modifier
                        .size(56.dp)
                        .background(container, CircleShape), Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_key), null, Modifier.size(26.dp), content)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.title, style = MaterialTheme.typography.headlineSmall)
                    Surface(shape = RoundedCornerShape(8.dp), color = c.secondaryContainer) {
                        Text(
                            "Passwords",
                            Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            c.onSecondaryContainer,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Block(RoundedCornerShape(28.dp, 28.dp, 4.dp, 4.dp)) {
                    Column(Modifier.padding(24.dp), Arrangement.spacedBy(16.dp)) {
                        Text(
                            "Password",
                            style = MaterialTheme.typography.titleSmall,
                            color = c.primary
                        )
                        PasswordTiles(password)
                        password?.let {
                            val bits = strengthBits(it)
                            LinearProgressIndicator(
                                { (bits / 128).toFloat().coerceIn(0f, 1f) },
                                Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                            )
                            Text(
                                "${strengthLabel(bits)} · ${bits.toInt()} bits",
                                color = c.onSurfaceVariant
                            )
                        }
                        if (failed) Text("This item couldn't be decrypted", color = c.error)
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { withPassword { copy("Password", it) } },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                                enabled = details != null,
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_copy), null, Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp)); Text("Copy password", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (password != null) password = null else withPassword {
                                        password = it
                                    }
                                },
                                modifier = Modifier.height(56.dp),
                                enabled = details != null,
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Icon(
                                    painterResource(if (password == null) R.drawable.ic_eye else R.drawable.ic_eye_off),
                                    null,
                                    Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp)); Text(
                                if (password == null) "Reveal" else "Hide · ${secondsLeft}s",
                                maxLines = 1
                            )
                            }
                        }
                    }
                }
                val rows = buildList {
                    add(
                        Triple(
                            "Username",
                            details?.user ?: "—",
                            R.drawable.ic_copy to { details?.let { copy("Username", it.user) } })
                    )
                    details?.website?.takeIf { it.isNotBlank() }
                        ?.let { add(Triple("Website", it, R.drawable.ic_open to { openSite(it) })) }
                    add(Triple("Notes", details?.notes?.ifBlank { "No notes" } ?: "—", null))
                }
                rows.forEachIndexed { i, (label, value, action) ->
                    Block(
                        RoundedCornerShape(
                            4.dp,
                            4.dp,
                            if (i == rows.lastIndex) 28.dp else 4.dp,
                            if (i == rows.lastIndex) 28.dp else 4.dp
                        )
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                            Arrangement.spacedBy(16.dp),
                            Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.onSurfaceVariant
                                )
                                Text(value, style = MaterialTheme.typography.bodyLarge)
                            }
                            action?.let { (icon, run) ->
                                IconButton({ run() }) { Icon(painterResource(icon), label) }
                            }
                        }
                    }
                }
            }

            val fmt = SimpleDateFormat("d MMM yyyy", LocalLocale.current.platformLocale)
            val made = fmt.format(Date(if (item.created > 0) item.created else item.updated))
            Text(
                "Created $made · Updated ${fmt.format(Date(item.updated))}\nEncrypted on this device",
                Modifier.padding(horizontal = 8.dp),
                c.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this password?") },
        text = { Text("It will be permanently removed from this device.") },
        confirmButton = { TextButton({ vm.deleteItem(item.id) }) { Text("Delete") } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } })
}

@Composable
internal fun Block(shape: RoundedCornerShape, content: @Composable () -> Unit) = Surface(
    Modifier.fillMaxWidth(), shape, MaterialTheme.colorScheme.surfaceContainer, content = content
)