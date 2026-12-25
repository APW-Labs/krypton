@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package org.apwlabs.krypton

import android.os.SystemClock
import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.ui.theme.colors
import kotlin.time.Duration.Companion.milliseconds

internal val Kind.icon
    get() = when (this) {
        Kind.Link -> R.drawable.ic_link
        Kind.Password -> R.drawable.ic_key
        Kind.Card -> R.drawable.ic_card
        Kind.Document -> R.drawable.ic_document
        Kind.Identity -> R.drawable.ic_id
    }
private val tileOrder = listOf(Kind.Password, Kind.Card, Kind.Link, Kind.Document, Kind.Identity)
internal val privateKeyboard =
    KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password)
internal val numberKeyboard =
    KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.NumberPassword)

@Composable
fun Dashboard(vm: VaultViewModel, biometric: (Boolean) -> Unit) {
    val index = vm.index ?: return
    val c = MaterialTheme.colorScheme
    val search = rememberTextFieldState()
    var filter by remember { mutableStateOf<Kind?>(null) }
    var showAll by remember { mutableStateOf(false) }
    val query = search.text.toString().trim()
    val counts = remember(index) { index.counts() }
    val total = counts.values.sum()
    val results = remember(index, query, filter) { index.search(query, filter) }
    val browsing = query.isEmpty() && filter == null
    val visible = if (browsing && !showAll) results.take(6) else results
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    LaunchedEffect(query) { vm.touch() }

    Scaffold(modifier = Modifier.nestedScroll(scroll.nestedScrollConnection), topBar = {
        LargeTopAppBar(
            title = { Text(text = "Krypton") }, actions = {
                IconButton(onClick = {
                    vm.page = Page.Settings
                }) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_settings),
                        contentDescription = "Settings"
                    )
                }
                IconButton(onClick = vm::lock) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_lock_outline),
                        contentDescription = "Lock vault",
                        modifier = Modifier.size(20.dp, 24.dp)
                    )
                }
            }, expandedHeight = 128.dp, colors = TopAppBarDefaults.topAppBarColors(
                containerColor = c.surface, scrolledContainerColor = c.surface
            ), scrollBehavior = scroll
        )
    }, floatingActionButton = {
        ExtendedFloatingActionButton(
            text = { Text("Add item") },
            icon = { Icon(painterResource(R.drawable.ic_add), "Add item") },
            expanded = scroll.state.collapsedFraction < 0.5f,
            onClick = { vm.page = Page.Add })
    }) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues = inner)
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { SearchField(search) }
            if (query.isEmpty()) item { VaultCard(vm, total) }

            if (total == 0 && query.isEmpty()) {
                item { EmptyState { vm.page = Page.Add } }
            } else {
                if (query.isEmpty()) item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Header(text = "Categories")
                        tileOrder.chunked(size = 2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                pair.forEach { kind ->
                                    Tile(
                                        kind, counts[kind] ?: 0, filter == kind, Modifier.weight(1f)
                                    ) {
                                        filter = if (filter == kind) null else kind
                                        showAll = false
                                    }
                                }
                            }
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
                                query.isNotEmpty() -> "Results"; f != null -> f.label; else -> "Recent"
                            }, modifier = Modifier.weight(1f)
                        )
                        if (f != null) TextButton(onClick = { filter = null }) { Text("Clear") }
                    }
                }
                if (visible.isEmpty()) item {
                    Text(
                        text = "No matches", modifier = Modifier.padding(16.dp), c.onSurfaceVariant
                    )
                }
                else item {
                    Group {
                        visible.forEach { entry ->
                            key(entry.id) {
                                val (container, content) = entry.kind.colors()
                                val whenText = DateUtils.getRelativeTimeSpanString(
                                    entry.updated,
                                    System.currentTimeMillis(),
                                    DateUtils.MINUTE_IN_MILLIS
                                ).toString()
                                Entry(
                                    title = entry.title,
                                    summary = listOfNotNull(
                                        entry.kind.label,
                                        whenText,
                                        entry.tags.ifBlank { null }).joinToString(" · "),
                                    leading = {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(color = container, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(id = entry.kind.icon),
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                                tint = content
                                            )
                                        }
                                    },
                                    onClick = {
                                        vm.page = when (entry.kind) {
                                            Kind.Password -> Page.Password(entry)
                                            Kind.Link -> Page.Link(entry)
                                            Kind.Card -> Page.Card(entry)
                                            Kind.Document -> Page.Document(entry)
                                            Kind.Identity -> Page.Id(entry)
                                        }
                                    })
                            }
                        }
                    }
                }
                if (browsing && !showAll && results.size > 6) item {
                    TextButton(
                        onClick = { showAll = true }, Modifier.fillMaxWidth()
                    ) { Text("Show all ${results.size} items") }
                }
            }
        }
    }
}

@Composable
private fun SearchField(state: TextFieldState) {
    val c = MaterialTheme.colorScheme
    TextField(
        state = state,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text("Search your vault") },
        leadingIcon = {
            Icon(
                painter = painterResource(id = R.drawable.ic_search), contentDescription = null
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
            .clip(shape = RoundedCornerShape(size = 28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(c.primaryContainer, c.tertiaryContainer),
                    start = Offset.Zero,
                    end = Offset.Infinite
                )
            )
            .drawBehind {
                repeat(times = 9) { i ->
                    drawCircle(
                        color = ink.copy(alpha = 0.07f - i * 0.005f),
                        radius = (24 + i * 22).dp.toPx(),
                        center = Offset(size.width * 0.92f, size.height * 0.15f),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
            .padding(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(
                            color = ink.copy(alpha = 0.12f),
                            shape = MaterialShapes.Cookie9Sided.toShape()
                        ), contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_lock_outline),
                        contentDescription = null,
                        modifier = Modifier.size(width = 20.dp, height = 24.dp),
                        tint = ink
                    )
                }
                Column {
                    Text(
                        text = "Vault unlocked",
                        style = MaterialTheme.typography.titleLarge,
                        color = ink
                    )
                    Text(
                        if (total == 1) "1 item, encrypted on this phone" else "$total items, encrypted on this phone",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ink.copy(alpha = 0.8f)
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LockChip(vm, ink)
                StatusPill(text = if (vm.biometricOn) "Fingerprint on" else "Fingerprint off", ink)
                StatusPill(text = "Screenshots blocked", ink)
            }
        }
    }
}

@Composable
private fun LockChip(vm: VaultViewModel, ink: Color) {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            delay(1000.milliseconds)
        }
    }
    val left = ((vm.lockAt - now) / 1000).coerceAtLeast(0)
    StatusPill("Locks in ${left / 60}:${(left % 60).toString().padStart(2, '0')}", ink)
}

@Composable
private fun StatusPill(text: String, ink: Color) =
    Surface(shape = CircleShape, color = ink.copy(alpha = 0.12f), contentColor = ink) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }

@Composable
private fun EmptyState(onAdd: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(
                    color = c.secondaryContainer, shape = MaterialShapes.Cookie9Sided.toShape()
                ), contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_add),
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = c.onSecondaryContainer
            )
        }
        Text(text = "Your vault is empty", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Add passwords, cards, IDs, links and documents. Everything is encrypted on this phone.",
            modifier = Modifier.padding(horizontal = 16.dp),
            color = c.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Button(
            onClick = onAdd, modifier = Modifier.height(56.dp), shapes = ButtonDefaults.shapes()
        ) { Text(text = "Add your first item") }
    }
}

@Composable
private fun Tile(
    kind: Kind, count: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit
) {
    val (container, content) = kind.colors()
    Surface(
        onClick = onClick,
        modifier = modifier.height(136.dp),
        shape = RoundedCornerShape(28.dp),
        color = container,
        contentColor = content,
        border = if (selected) BorderStroke(2.dp, content) else null
    ) {
        Box(
            modifier = Modifier.background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent, content.copy(alpha = 0.14f)
                    )
                )
            )
        ) {
            Icon(
                painter = painterResource(id = kind.icon),
                contentDescription = null,
                modifier = Modifier
                    .size(104.dp)
                    .align(Alignment.BottomEnd)
                    .offset(24.dp, 24.dp)
                    .alpha(0.13f)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(all = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(color = content.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = kind.icon),
                            contentDescription = null,
                            Modifier.size(22.dp)
                        )
                    }
                    Text(text = "$count", style = MaterialTheme.typography.headlineMedium)
                }
                Column {
                    Text(text = kind.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (count == 1) "1 item" else "$count items",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.alpha(0.8f)
                    )
                }
            }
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
internal fun Group(content: @Composable ColumnScope.() -> Unit) = Column(
    modifier = Modifier.clip(shape = RoundedCornerShape(size = 24.dp)),
    verticalArrangement = Arrangement.spacedBy(2.dp),
    content = content
)

@Composable
internal fun Entry(
    title: String,
    summary: String,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) = Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(4.dp)) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(other = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading?.invoke()
        Column(modifier = Modifier.weight(1f)) {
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