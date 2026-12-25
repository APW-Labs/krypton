@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package org.apwlabs.krypton

import android.os.SystemClock
import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.VerticalDivider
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
import org.apwlabs.krypton.data.Item
import org.apwlabs.krypton.data.Kind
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
    val browsing = query.isEmpty() && filter == null
    val visible = if (browsing && !showAll) results.take(n = 6) else results
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(state = rememberTopAppBarState())
    LaunchedEffect(key1 = query) { vm.touch() }

    fun toggle(kind: Kind) {
        filter = if (filter == kind) null else kind
        showAll = false
    }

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
            if (query.isEmpty()) item { VaultCard(vm = vm, total = total) }

            if (total == 0 && query.isEmpty()) {
                item { EmptyState(onAdd = { vm.page = Page.Add }) }
            } else {
                if (query.isEmpty()) item {
                    Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                        Header(text = "Categories")
                        Tile(
                            kind = Kind.Password,
                            counts = counts,
                            filter = filter,
                            modifier = Modifier.fillMaxWidth(),
                            wide = true,
                            onClick = { toggle(kind = Kind.Password) }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                            Tile(
                                kind = Kind.Card,
                                counts = counts,
                                filter = filter,
                                modifier = Modifier.weight(weight = 1f),
                                onClick = { toggle(kind = Kind.Card) }
                            )
                            Tile(
                                kind = Kind.Identity,
                                counts = counts,
                                filter = filter,
                                modifier = Modifier.weight(weight = 1f),
                                onClick = { toggle(kind = Kind.Identity) }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                            Tile(
                                kind = Kind.Link,
                                counts = counts,
                                filter = filter,
                                modifier = Modifier.weight(weight = 1f),
                                onClick = { toggle(kind = Kind.Link) }
                            )
                            Tile(
                                kind = Kind.Document,
                                counts = counts,
                                filter = filter,
                                modifier = Modifier.weight(weight = 1f),
                                onClick = { toggle(kind = Kind.Document) }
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
private fun VaultCard(vm: VaultViewModel, total: Int) {
    val c = MaterialTheme.colorScheme
    val ink = c.onPrimaryContainer
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape = RoundedCornerShape(size = 24.dp))
            .background(color = c.primaryContainer)
    ) {
        Box(modifier = Modifier.matchParentSize()) {
            Box(
                modifier = Modifier
                    .size(size = 200.dp)
                    .align(alignment = Alignment.TopEnd)
                    .offset(x = 70.dp, y = (-80).dp)
                    .rotate(degrees = 14f)
                    .background(color = ink.copy(alpha = 0.07f), shape = MaterialShapes.Cookie12Sided.toShape())
            )
            Box(
                modifier = Modifier
                    .size(size = 64.dp)
                    .align(alignment = Alignment.TopEnd)
                    .offset(x = (-96).dp, y = 26.dp)
                    .border(width = 1.5.dp, color = ink.copy(alpha = 0.12f), shape = CircleShape)
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(space = 10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(size = 52.dp)
                        .background(color = ink.copy(alpha = 0.12f), shape = MaterialShapes.Cookie9Sided.toShape()),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_lock_outline),
                        contentDescription = null,
                        modifier = Modifier.size(width = 18.dp, height = 22.dp),
                        tint = ink
                    )
                }
                Column {
                    Text(text = "Vault unlocked", style = MaterialTheme.typography.titleLarge, color = ink)
                    Text(
                        text = if (total == 1) "1 item · encrypted on this phone" else "$total items · encrypted on this phone",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ink.copy(alpha = 0.8f)
                    )
                }
            }
            HorizontalDivider(color = ink.copy(alpha = 0.2f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(intrinsicSize = IntrinsicSize.Min)
            ) {
                Stat(
                    label = "Auto-lock",
                    icon = R.drawable.ic_timer,
                    value = lockCountdown(vm = vm),
                    ink = ink,
                    modifier = Modifier.weight(weight = 1f),
                    first = true
                )
                VerticalDivider(color = ink.copy(alpha = 0.2f))
                Stat(
                    label = "Fingerprint",
                    icon = R.drawable.ic_fingerprint,
                    value = if (vm.biometricOn) "On" else "Off",
                    ink = ink,
                    modifier = Modifier.weight(weight = 1f)
                )
                VerticalDivider(color = ink.copy(alpha = 0.2f))
                Stat(
                    label = "Screenshots",
                    icon = R.drawable.ic_shield_check,
                    value = "Blocked",
                    ink = ink,
                    modifier = Modifier.weight(weight = 1f)
                )
            }
        }
    }
}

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
private fun Stat(
    label: String,
    icon: Int,
    value: String,
    ink: Color,
    modifier: Modifier,
    first: Boolean = false
) =
    Column(
        modifier = modifier.padding(start = if (first) 0.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(space = 4.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.8f))
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                modifier = Modifier.size(size = 20.dp),
                tint = ink
            )
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = ink)
        }
    }

@Composable
private fun EmptyState(onAdd: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp, bottom = 32.dp),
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
private fun Tile(
    kind: Kind,
    counts: Map<Kind, Int>,
    filter: Kind?,
    modifier: Modifier,
    wide: Boolean = false,
    onClick: () -> Unit
) {
    val (container, content) = kind.colors()
    val count = counts[kind] ?: 0
    val label = if (count == 1) "1 item" else "$count items"
    Surface(
        onClick = onClick,
        modifier = modifier.height(height = if (wide) 68.dp else 96.dp),
        shape = RoundedCornerShape(size = 24.dp),
        color = container,
        contentColor = content,
        border = if (filter == kind) BorderStroke(width = 2.dp, color = content) else null
    ) {
        Box {
            Icon(
                painter = painterResource(id = kind.icon),
                contentDescription = null,
                modifier = Modifier
                    .size(size = if (wide) 84.dp else 80.dp)
                    .align(alignment = if (wide) Alignment.CenterEnd else Alignment.BottomEnd)
                    .offset(x = 18.dp, y = if (wide) 6.dp else 18.dp)
                    .alpha(alpha = 0.12f)
            )
            if (wide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TileBadge(kind = kind, content = content, size = 40.dp)
                    Column {
                        Text(text = kind.label, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.alpha(alpha = 0.8f)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(all = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    TileBadge(kind = kind, content = content, size = 36.dp)
                    Column {
                        Text(text = kind.label, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.alpha(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TileBadge(kind: Kind, content: Color, size: androidx.compose.ui.unit.Dp) =
    Box(
        modifier = Modifier
            .size(size = size)
            .background(color = content.copy(alpha = 0.16f), shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = kind.icon),
            contentDescription = null,
            modifier = Modifier.size(size = size * 0.55f)
        )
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