@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.apwlabs.krypton

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.apwlabs.krypton.crypto.UrlGuard
import org.apwlabs.krypton.data.Item
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.ui.theme.colors
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun LinkPage(vm: VaultViewModel, item: Item) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var url by remember(item.id) { mutableStateOf<String?>(null) }
    var notes by remember(item.id) { mutableStateOf("") }
    var failed by remember(item.id) { mutableStateOf(false) }
    var full by remember(item.id) { mutableStateOf(false) }
    var confirmOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val privateTabs = remember {
        try {
            CustomTabsClient.getPackageName(context, null)?.let {
                CustomTabsClient.isEphemeralBrowsingSupported(context, it)
            } == true
        } catch (e: Throwable) {
            false
        }
    }
    val wantPrivate = vm.settings[Pref.LinkOpenMode] == 0
    val inPrivate = wantPrivate && privateTabs

    LaunchedEffect(url, full) {
        if (url != null) {
            delay((vm.settings[Pref.RevealSeconds] * 1000L).milliseconds)
            url = null
            notes = ""
            full = false
        }
    }

    fun load() {
        try {
            val secret = vm.revealLink(item.id)
            if (secret == null) failed = true
            else {
                url = secret.url.decodeToString(); notes =
                    secret.notes.decodeToString(); secret.wipe()
            }
        } catch (e: Exception) {
            failed = true
        }
    }

    fun show() {
        if (vm.settings.flag(Pref.LinkAuth)) vm.requireAuth { load() } else load()
    }
    LaunchedEffect(item.id) { show() }

    fun say(text: String) =
        scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(text) }

    val checked = remember(url) { url?.let { runCatching { UrlGuard.check(it) }.getOrNull() } }
    val after = url?.substringAfter("://").orEmpty()
    val hostPart = after.substringBefore('/').substringBefore('?').substringBefore('#')
    val rest = after.removePrefix(hostPart)

    fun open() {
        confirmOpen = false
        val safe = try {
            UrlGuard.check(url ?: return)
        } catch (e: IllegalArgumentException) {
            say(e.message ?: "Can't open this address"); return
        }
        val uri = Uri.parse(safe.url)
        try {
            if (inPrivate) CustomTabsIntent.Builder().setEphemeralBrowsingEnabled(true)
                .setShareState(CustomTabsIntent.SHARE_STATE_OFF).build().launchUrl(context, uri)
            else context.startActivity(
                Intent(
                    Intent.ACTION_VIEW, uri
                ).addCategory(Intent.CATEGORY_BROWSABLE)
            )
        } catch (e: ActivityNotFoundException) {
            say("No browser found")
        }
    }

    Scaffold(topBar = {
        TopAppBar(title = {}, navigationIcon = {
            IconButton(onClick = { vm.page = Page.Home }) {
                Icon(
                    painterResource(id = R.drawable.ic_back), contentDescription = "Back"
                )
            }
        }, actions = {
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(
                        painterResource(id = R.drawable.ic_more), contentDescription = "More"
                    )
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        onClick = { menu = false; confirmDelete = true })
                }
            }
        })
    }, snackbarHost = { SnackbarHost(hostState = snackbar) }) { inner ->
        Column(
            modifier = Modifier
                .padding(paddingValues = inner)
                .verticalScroll(state = rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (container, content) = Kind.Link.colors()
                Box(
                    Modifier
                        .size(56.dp)
                        .background(color = container, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(id = R.drawable.ic_link),
                        contentDescription = null,
                        Modifier.size(26.dp),
                        tint = content
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = item.title, style = MaterialTheme.typography.headlineSmall)
                    Surface(shape = RoundedCornerShape(size = 8.dp), color = c.secondaryContainer) {
                        Text(
                            text = "Links",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            color = c.onSecondaryContainer,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Block(
                    shape = RoundedCornerShape(
                        topStart = 28.dp, topEnd = 28.dp, bottomEnd = 4.dp, bottomStart = 4.dp
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Address",
                            style = MaterialTheme.typography.titleSmall,
                            color = c.primary
                        )
                        if (url == null) {
                            Text(
                                text = if (failed) "This item couldn't be decrypted" else "Locked",
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (failed) c.error else c.onSurfaceVariant
                            )
                            if (!failed) FilledTonalButton(
                                onClick = { show() }, shapes = ButtonDefaults.shapes()
                            ) { Text("Show link") }
                        } else {
                            Text(text = hostPart, style = MaterialTheme.typography.headlineSmall)
                            if (rest.isNotEmpty()) Text(
                                text = if (full) rest else "/••••••••",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodyLarge,
                                color = c.onSurfaceVariant
                            )
                            if (checked?.insecure == true) Text(
                                text = "Not encrypted (http)",
                                color = c.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (checked?.lookalike == true) Text(
                                text = "This host may imitate another site",
                                color = c.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { confirmOpen = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp),
                                    shapes = ButtonDefaults.shapes()
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_open),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp)); Text("Open link", maxLines = 1)
                                }
                                if (rest.isNotEmpty()) FilledTonalButton(
                                    onClick = { full = !full },
                                    modifier = Modifier.height(56.dp),
                                    shapes = ButtonDefaults.shapes()
                                ) {
                                    Icon(
                                        painterResource(id = if (full) R.drawable.ic_eye_off else R.drawable.ic_eye),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp)); Text(
                                    text = if (full) "Hide" else "Show full", maxLines = 1
                                )
                                }
                            }
                        }
                    }
                }
                Block(shape = RoundedCornerShape(4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Copy address", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Clears in ${vm.settings[Pref.ClipboardSeconds]} s",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            url?.let {
                                vm.copySecret(
                                    text = it, seconds = vm.settings[Pref.ClipboardSeconds]
                                ); say(text = "Address copied")
                            }
                        }, enabled = url != null) {
                            Icon(
                                painterResource(id = R.drawable.ic_copy),
                                contentDescription = "Copy address"
                            )
                        }
                    }
                }
                Block(
                    shape = RoundedCornerShape(
                        topStart = 4.dp, topEnd = 4.dp, bottomEnd = 28.dp, bottomStart = 28.dp
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                    ) {
                        Text(
                            text = "Notes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.onSurfaceVariant
                        )
                        Text(
                            text = if (url == null) "—" else notes.ifBlank { "No notes" },
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }

            val fmt = SimpleDateFormat("d MMM yyyy", LocalLocale.current.platformLocale)
            val made = fmt.format(Date(if (item.created > 0) item.created else item.updated))
            Text(
                text = "Created $made · Updated ${fmt.format(Date(item.updated))}\nEncrypted on this device",
                modifier = Modifier.padding(horizontal = 8.dp),
                color = c.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    if (confirmOpen) AlertDialog(
        onDismissRequest = { confirmOpen = false },
        title = { Text("Open this link?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(hostPart, style = MaterialTheme.typography.titleLarge)
                if (checked?.insecure == true) Text(
                    "This site doesn't use encryption.", color = c.error
                )
                if (checked?.lookalike == true) Text(
                    "Check the spelling carefully. This host may imitate another site.",
                    color = c.error
                )
                Text(
                    when {
                        inPrivate -> "Opens in a private tab. Your browser won't keep it in its history."
                        wantPrivate -> "Your browser can't open private tabs, so it may keep this address in its history."
                        else -> "It opens in your browser, which may keep the address in its history."
                    }, color = c.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = { open() }) { Text(if (wantPrivate && !privateTabs) "Open anyway" else "Open") } },
        dismissButton = { TextButton(onClick = { confirmOpen = false }) { Text("Cancel") } })

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this link?") },
            text = { Text("It will be permanently removed from this device.") },
            confirmButton = { TextButton({ vm.deleteItem(item.id) }) { Text("Delete") } },
            dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } })
    }
}