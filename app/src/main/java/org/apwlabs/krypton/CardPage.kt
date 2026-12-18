@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.apwlabs.krypton

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.apwlabs.krypton.crypto.CardRules
import org.apwlabs.krypton.data.Item
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.ui.theme.colors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import kotlin.math.ceil

private class Shown(
    val holder: String, val number: String, val expiry: String, val cvv: String, val notes: String
)

@Composable
fun CardPage(vm: VaultViewModel, item: Item) {
    val c = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var shown by remember(item.id) { mutableStateOf<Shown?>(null) }
    var failed by remember(item.id) { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val seconds = vm.settings[Pref.RevealSeconds]
    val clipSeconds = vm.settings[Pref.ClipboardSeconds]
    val left = remember { Animatable(1f) }
    val secondsLeft by remember { derivedStateOf { ceil(left.value * seconds).toInt() } }

    LaunchedEffect(shown) {
        if (shown != null) {
            left.snapTo(targetValue = 1f)
            left.animateTo(
                targetValue = 0f, animationSpec = tween(
                    durationMillis = seconds * 1000, easing = LinearEasing
                )
            )
            shown = null
        }
    }

    fun load(use: (Shown) -> Unit) = vm.requireAuth(vm.settings.flag(Pref.CardAuthAlways)) {
        try {
            val s = vm.revealCard(item.id)
            if (s == null) failed = true
            else {
                failed = false
                val v = Shown(
                    holder = s.holder.decodeToString(),
                    number = s.number.decodeToString(),
                    expiry = s.expiry.decodeToString(),
                    cvv = s.cvv.decodeToString(),
                    notes = s.notes.decodeToString()
                )
                s.wipe(); use(v)
            }
        } catch (e: Exception) {
            failed = true
        }
    }

    fun copy(label: String, value: String) {
        vm.copySecret(text = value, seconds = clipSeconds)
        snackbar.currentSnackbarData?.dismiss()
        scope.launch { snackbar.showSnackbar(message = "$label copied · clears in $clipSeconds s") }
    }

    val expired = shown?.let { s ->
        val now = Calendar.getInstance()
        CardRules.parseExpiry(s.expiry)?.let {
            CardRules.expired(
                it[0], it[1], now.get(Calendar.MONTH) + 1, now.get(Calendar.YEAR)
            )
        }
    } == true
    val (container, content) = Kind.Card.colors()

    Scaffold(topBar = {
        TopAppBar(title = {}, navigationIcon = {
            IconButton(onClick = { vm.page = Page.Home }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_back), contentDescription = "Back"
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
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(color = container, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(id = R.drawable.ic_card),
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                        tint = content
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = item.title, style = MaterialTheme.typography.headlineSmall)
                    Surface(shape = RoundedCornerShape(8.dp), color = c.secondaryContainer) {
                        Text(
                            text = "Cards",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            color = c.onSecondaryContainer,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.586f),
                shape = RoundedCornerShape(size = 28.dp),
                color = container,
                contentColor = content
            ) {
                Column(
                    modifier = Modifier.padding(all = 24.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(shown?.let { CardRules.brand(it.number).label } ?: "Card",
                            style = MaterialTheme.typography.titleMedium)
                        Icon(painterResource(id = R.drawable.ic_card), contentDescription = null)
                    }
                    Text(shown?.let { CardRules.format(it.number) } ?: "•••• •••• •••• ••••",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 20.sp,
                        maxLines = 1)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "CARDHOLDER", style = MaterialTheme.typography.labelSmall)
                            Text(text = shown?.holder?.ifBlank { "—" } ?: "••••••••",
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = "EXPIRES", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = shown?.expiry ?: "••/••",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
            if (expired) Text(
                text = "This card has expired",
                modifier = Modifier.padding(horizontal = 8.dp),
                color = c.error
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Block(
                    shape = RoundedCornerShape(
                        topStart = 28.dp, topEnd = 28.dp, bottomEnd = 4.dp, bottomStart = 4.dp
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(all = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (failed) Text(text = "This item couldn't be decrypted", color = c.error)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    load {
                                        copy(
                                            label = "Card number", value = it.number
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_copy),
                                    contentDescription = null,
                                    Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp)); Text(
                                text = "Copy number", maxLines = 1
                            )
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (shown != null) shown = null else load {
                                        shown = it
                                    }
                                },
                                modifier = Modifier.height(56.dp),
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Icon(
                                    painter = painterResource(id = if (shown == null) R.drawable.ic_eye else R.drawable.ic_eye_off),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp)); Text(
                                if (shown == null) "Reveal" else "Hide · ${secondsLeft}s",
                                maxLines = 1
                            )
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
                            Text(
                                text = "Security code",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.onSurfaceVariant
                            )
                            Text(shown?.let { it.cvv.ifBlank { "Not saved" } } ?: "•••",
                                style = MaterialTheme.typography.bodyLarge)
                        }
                        if (shown?.cvv?.isNotBlank() == true) IconButton(onClick = {
                            shown?.let {
                                copy(
                                    label = "Security code", value = it.cvv
                                )
                            }
                        }) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_copy),
                                contentDescription = "Copy security code"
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
                        Text(shown?.notes?.ifBlank { "No notes" } ?: "—",
                            style = MaterialTheme.typography.bodyLarge)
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

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this card?") },
        text = { Text("It will be permanently removed from this device.") },
        confirmButton = { TextButton({ vm.deleteItem(item.id) }) { Text("Delete") } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } })
}