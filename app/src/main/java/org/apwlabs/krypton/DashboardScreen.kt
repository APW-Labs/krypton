@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package org.apwlabs.krypton

import android.os.SystemClock
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.apwlabs.krypton.data.AuditLog
import org.apwlabs.krypton.data.Finding
import org.apwlabs.krypton.data.Fix
import org.apwlabs.krypton.data.Item
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.data.Level
import org.apwlabs.krypton.data.SecurityCheck
import org.apwlabs.krypton.ui.theme.colors

internal val Kind.icon
    get() = when (this) {
        Kind.Link -> R.drawable.ic_link
        Kind.Password -> R.drawable.ic_key
        Kind.Card -> R.drawable.ic_card
        Kind.Document -> R.drawable.ic_document
        Kind.Identity -> R.drawable.ic_id
    }
internal val privateKeyboard =
    KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password)
internal val numberKeyboard =
    KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.NumberPassword)
private val categoryOrder =
    listOf(Kind.Password, Kind.Card, Kind.Identity, Kind.Link, Kind.Document)

@Composable
fun Dashboard(vm: VaultViewModel, biometric: (Boolean) -> Unit) {
    val index = vm.index ?: return
    val c = MaterialTheme.colorScheme
    val search = rememberTextFieldState()
    var filter by remember { mutableStateOf<Kind?>(value = null) }
    var showAll by remember { mutableStateOf(value = false) }
    val query = search.text.toString().trim()
    val counts = remember(key1 = index) { index.counts() }
    val total = counts.values.sum()
    val results = remember(key1 = index, key2 = query, key3 = filter) { index.search(query = query, kind = filter) }
    val verdict = remember(key1 = index) { runCatching { index.audit.verify() }.getOrNull() }
    val today = remember(key1 = index) {
        runCatching {
            index.audit.recent(group = null, limit = 300).count { DateUtils.isToday(it.time) }
        }.getOrDefault(defaultValue = 0)
    }
    val findings = SecurityCheck.assess(
        biometricSupported = vm.biometricSupported,
        biometricOn = vm.biometricOn,
        autoLockSeconds = vm.settings[Pref.AutoLock],
        storesCardCodes = vm.settings.flag(pref = Pref.StoreCVV),
        log = verdict
    )
    val browsing = query.isEmpty() && filter == null
    val visible = if (browsing && !showAll) results.take(n = 6) else results
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(state = rememberTopAppBarState())
    LaunchedEffect(key1 = query) { vm.touch() }

    fun openActivity() = vm.requireAuth(always = true) { vm.page = Page.Activity }

    Scaffold(
        modifier = Modifier.nestedScroll(connection = scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(text = "Krypton") },
                actions = {
                    IconButton(onClick = { vm.page = Page.Settings }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_settings),
                            contentDescription = "Settings"
                        )
                    }
                    IconButton(onClick = vm::lock) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_lock_outline),
                            contentDescription = "Lock vault",
                            modifier = Modifier.size(width = 20.dp, height = 24.dp)
                        )
                    }
                },
                expandedHeight = 112.dp,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = c.surface,
                    scrolledContainerColor = c.surface
                ),
                scrollBehavior = scroll
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text(text = "Add item") },
                icon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_add),
                        contentDescription = "Add item"
                    )
                },
                expanded = scroll.state.collapsedFraction < 0.5f,
                onClick = { vm.page = Page.Add }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues = inner)
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(space = 8.dp)
        ) {
            item { SearchField(state = search) }

            if (query.isEmpty()) {
                item {
                    StatusCard(
                        vm = vm,
                        total = total,
                        findings = findings,
                        verdict = verdict,
                        onFix = { fix ->
                            if (fix == Fix.Activity) openActivity() else vm.page = Page.Settings
                        }
                    )
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(intrinsicSize = IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(space = 8.dp)
                    ) {
                        StatCard(
                            label = "Items",
                            value = "$total",
                            note = "encrypted",
                            icon = R.drawable.ic_document,
                            modifier = Modifier
                                .weight(weight = 1f)
                                .fillMaxHeight(),
                            onClick = {
                                filter = null
                                showAll = true
                            }
                        )
                        StatCard(
                            label = "Activity",
                            value = "$today",
                            note = "events today",
                            icon = R.drawable.ic_timer,
                            modifier = Modifier
                                .weight(weight = 1f)
                                .fillMaxHeight(),
                            onClick = { openActivity() }
                        )
                    }
                }
            }

            if (total == 0 && query.isEmpty()) {
                item { EmptyState(onAdd = { vm.page = Page.Add }) }
            } else {
                if (query.isEmpty()) item {
                    Header(text = "Categories")
                    Group {
                        categoryOrder.forEach { kind ->
                            val (container, content) = kind.colors()
                            val n = counts[kind] ?: 0
                            Entry(
                                title = kind.label,
                                summary = if (n == 1) "1 item" else "$n items",
                                leading = {
                                    Box(
                                        modifier = Modifier
                                            .size(size = 40.dp)
                                            .background(color = container, shape = CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(id = kind.icon),
                                            contentDescription = null,
                                            modifier = Modifier.size(size = 20.dp),
                                            tint = content
                                        )
                                    }
                                },
                                trailing = { Chevron(tint = c.onSurfaceVariant) },
                                onClick = {
                                    filter = kind
                                    showAll = false
                                }
                            )
                        }
                    }
                }
                item {
                    val f = filter
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Header(
                            text = when {
                                query.isNotEmpty() -> "Results"
                                f != null -> f.label
                                else -> "Recent"
                            },
                            modifier = Modifier.weight(weight = 1f)
                        )
                        if (f != null) {
                            TextButton(onClick = { filter = null }) {
                                Text(text = "Clear")
                            }
                        }
                    }
                }
                if (visible.isEmpty()) item {
                    Text(
                        text = "No matches",
                        modifier = Modifier.padding(all = 16.dp),
                        color = c.onSurfaceVariant
                    )
                } else item {
                    Group {
                        visible.forEach { item ->
                            key(item.id) {
                                ItemRow(vm = vm, item = item)
                            }
                        }
                    }
                }
                if (browsing && !showAll && results.size > 6) item {
                    TextButton(
                        onClick = { showAll = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Show all ${results.size} items")
                    }
                }
            }
        }
    }
}

/** One flat colour that follows the state. A big faded icon behind it adds depth without a gradient. */
@Composable
private fun StatusCard(
    vm: VaultViewModel,
    total: Int,
    findings: List<Finding>,
    verdict: AuditLog.Verdict?,
    onFix: (Fix) -> Unit
) {
    val c = MaterialTheme.colorScheme
    val critical = findings.any { it.level == Level.Critical }
    val (container, ink) = when {
        critical -> c.errorContainer to c.onErrorContainer
        findings.isNotEmpty() -> c.tertiaryContainer to c.onTertiaryContainer
        else -> c.primaryContainer to c.onPrimaryContainer
    }
    val title = when {
        critical -> "Needs attention"
        findings.size == 1 -> "1 suggestion"
        findings.isNotEmpty() -> "${findings.size} suggestions"
        else -> "Vault is secure"
    }
    val facts = listOf(
        if (total == 1) "1 item" else "$total items",
        if (vm.biometricOn) "Fingerprint on" else "Fingerprint off",
        "Screenshots blocked",
        when (verdict) {
            AuditLog.Verdict.Intact -> "Log verified"
            null -> "Log unchecked"
            else -> "Log needs attention"
        }
    ).joinToString(separator = " · ")

    Surface(
        shape = RoundedCornerShape(size = 28.dp),
        color = container,
        contentColor = ink
    ) {
        Box {
            Icon(
                painter = painterResource(id = R.drawable.ic_shield_check),
                contentDescription = null,
                modifier = Modifier
                    .size(size = 170.dp)
                    .align(alignment = Alignment.TopEnd)
                    .offset(x = 44.dp, y = (-30).dp)
                    .alpha(alpha = 0.08f)
            )
            Column(
                modifier = Modifier.padding(all = 20.dp),
                verticalArrangement = Arrangement.spacedBy(space = 16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(size = 56.dp)
                            .background(color = ink.copy(alpha = 0.12f), shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = if (critical) R.drawable.ic_alert else R.drawable.ic_shield_check),
                            contentDescription = null,
                            modifier = Modifier.size(size = 28.dp)
                        )
                    }
                    Column {
                        Text(text = title, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "Unlocked · locks in ${lockCountdown(vm = vm)}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.alpha(alpha = 0.8f)
                        )
                    }
                }
                Text(
                    text = facts,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.alpha(alpha = 0.8f)
                )
                if (findings.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                        findings.forEach { finding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape = RoundedCornerShape(size = 16.dp))
                                    .background(color = ink.copy(alpha = 0.10f))
                                    .clickable { onFix(finding.fix) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(weight = 1f)) {
                                    Text(text = finding.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = finding.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.alpha(alpha = 0.8f)
                                    )
                                }
                                Chevron(tint = ink)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    note: String,
    icon: Int,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(size = 24.dp),
        color = c.secondaryContainer,
        contentColor = c.onSecondaryContainer
    ) {
        Column(
            modifier = Modifier.padding(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = label, style = MaterialTheme.typography.titleSmall)
                Icon(
                    painter = painterResource(id = icon),
                    contentDescription = null,
                    modifier = Modifier.size(size = 20.dp)
                )
            }
            Text(text = value, style = MaterialTheme.typography.displaySmall)
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.alpha(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun Chevron(tint: Color) =
    Icon(
        painter = painterResource(id = R.drawable.ic_back),
        contentDescription = null,
        modifier = Modifier
            .size(size = 18.dp)
            .rotate(degrees = 180f),
        tint = tint
    )

@Composable
private fun lockCountdown(vm: VaultViewModel): String {
    var now by remember { mutableLongStateOf(value = SystemClock.elapsedRealtime()) }
    LaunchedEffect(key1 = Unit) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            delay(timeMillis = 1000)
        }
    }
    val left = ((vm.lockAt - now) / 1000).coerceAtLeast(minimumValue = 0)
    return "${left / 60}:${(left % 60).toString().padStart(length = 2, padChar = '0')}"
}

@Composable
private fun ItemRow(vm: VaultViewModel, item: Item) {
    val (container, content) = item.kind.colors()
    val age = if (System.currentTimeMillis() - item.updated < 60_000) "Just now"
    else DateUtils.getRelativeTimeSpanString(
        item.updated,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS
    ).toString()
    Entry(
        title = item.title,
        summary = listOfNotNull(item.kind.label, age, item.tags.ifBlank { null }).joinToString(separator = " · "),
        leading = {
            Box(
                modifier = Modifier
                    .size(size = 40.dp)
                    .background(color = container, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = item.kind.icon),
                    contentDescription = null,
                    modifier = Modifier.size(size = 20.dp),
                    tint = content
                )
            }
        },
        onClick = {
            vm.page = when (item.kind) {
                Kind.Password -> Page.Password(item = item)
                Kind.Link -> Page.Link(item = item)
                Kind.Card -> Page.Card(item = item)
                Kind.Document -> Page.Document(item = item)
                Kind.Identity -> Page.Id(item = item)
            }
        }
    )
}

@Composable
private fun SearchField(state: TextFieldState) {
    val c = MaterialTheme.colorScheme
    TextField(
        state = state,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(text = "Search your vault") },
        leadingIcon = {
            Icon(
                painter = painterResource(id = R.drawable.ic_search),
                contentDescription = null
            )
        },
        keyboardOptions = privateKeyboard,
        lineLimits = TextFieldLineLimits.SingleLine,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = c.surfaceContainerHigh,
            unfocusedContainerColor = c.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        )
    )
}

@Composable
private fun EmptyState(onAdd: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 40.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(size = 110.dp)
                .background(color = c.secondaryContainer, shape = MaterialShapes.Cookie12Sided.toShape()),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_add),
                contentDescription = null,
                modifier = Modifier.size(size = 32.dp),
                tint = c.onSecondaryContainer
            )
        }
        Spacer(modifier = Modifier.height(height = 16.dp))
        Text(text = "Your vault is empty", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Add passwords, cards, IDs, links and documents. Everything stays encrypted on this phone.",
            modifier = Modifier.padding(horizontal = 16.dp),
            color = c.onSurfaceVariant,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(modifier = Modifier.height(height = 8.dp))
        Button(
            onClick = onAdd,
            modifier = Modifier.height(height = 56.dp),
            shapes = ButtonDefaults.shapes()
        ) {
            Text(text = "Add your first item")
        }
    }
}

@Composable
internal fun Header(text: String, modifier: Modifier = Modifier) = Text(
    text = text,
    modifier = modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp),
    color = MaterialTheme.colorScheme.primary,
    style = MaterialTheme.typography.titleSmall
)

@Composable
internal fun Group(content: @Composable ColumnScope.() -> Unit) =
    Column(
        modifier = Modifier.clip(shape = RoundedCornerShape(size = 24.dp)),
        verticalArrangement = Arrangement.spacedBy(space = 2.dp),
        content = content
    )

@Composable
internal fun Entry(
    title: String,
    summary: String,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) = Surface(
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(size = 4.dp)
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(other = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading?.invoke()
        Column(modifier = Modifier.weight(weight = 1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        trailing?.invoke()
    }
}