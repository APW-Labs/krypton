@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.apwlabs.krypton

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import org.apwlabs.krypton.data.AuditEvent
import org.apwlabs.krypton.data.AuditGroup
import org.apwlabs.krypton.data.AuditLog
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.ui.theme.colors
import java.text.DateFormat
import java.util.Date

@Composable
fun ActivityPage(vm: VaultViewModel) {
    val index = vm.index ?: return
    val audit = index.audit
    val c = MaterialTheme.colorScheme
    var group by remember { mutableStateOf<AuditGroup?>(null) }
    var version by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    LaunchedEffect(Unit) { vm.log(AuditEvent.LogViewed) }

    val verdict = remember(version) { audit.verify() }
    val rows = remember(group, version) { audit.recent(group) }
    val titles = remember(rows) {
        rows.map { it.itemId }.filter { it > 0 }.distinct().associateWith { index.titleOf(it) }
    }
    val days = remember(rows) { rows.groupBy { dayLabel(it.time) } }
    val timeFormat = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }

    Scaffold(Modifier.nestedScroll(scroll.nestedScrollConnection), topBar = {
        LargeTopAppBar(
            title = { Text("Activity") }, expandedHeight = 128.dp, scrollBehavior = scroll,
            navigationIcon = {
                IconButton(onClick = {
                    vm.page = Page.Settings
                }) { Icon(painterResource(id = R.drawable.ic_back), contentDescription = "Back") }
            },
            actions = {
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(
                            painterResource(id = R.drawable.ic_more),
                            contentDescription = "More"
                        )
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Clear log") },
                            onClick = {
                                menu = false
                                confirmClear = true
                            })
                    }
                }
            })
    }) { inner ->
        LazyColumn(
            Modifier.padding(paddingValues = inner),
            contentPadding = PaddingValues(start = 16.dp, top = 0.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { Integrity(verdict) }
            item {
                Row(
                    Modifier.horizontalScroll(state = rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = group == null,
                        onClick = { group = null },
                        label = { Text("All") })
                    AuditGroup.entries.forEach { g ->
                        FilterChip(
                            selected = group == g,
                            onClick = { group = if (group == g) null else g },
                            label = { Text(g.label) })
                    }
                }
            }
            if (rows.isEmpty()) item {
                Text(
                    text = "No activity",
                    modifier = Modifier.padding(16.dp),
                    color = c.onSurfaceVariant
                )
            }
            days.forEach { (label, list) ->
                item(key = label) {
                    Header(label)
                    Group {
                        list.forEach { r ->
                            key(r.seq) {
                                val kind = Kind.entries.getOrNull(r.kind)
                                val (container, content) = kind?.colors()
                                    ?: (c.secondaryContainer to c.onSecondaryContainer)
                                val name =
                                    if (r.itemId > 0) titles[r.itemId] ?: "Deleted item" else null
                                Entry(
                                    title = r.event?.label ?: "Unknown event",
                                    summary = listOfNotNull(
                                        name,
                                        timeFormat.format(Date(r.time))
                                    ).joinToString(" · "),
                                    leading = {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(color = container, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (kind != null) Icon(
                                                painter = painterResource(id = kind.icon),
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                                tint = content
                                            )
                                            else Icon(
                                                painter = painterResource(id = R.drawable.ic_lock_outline),
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp, 20.dp),
                                                tint = content
                                            )
                                        }
                                    })
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear the activity log?") },
            text = { Text("Every entry will be removed. A note that the log was cleared stays.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    vm.requireAuth(always = true) {
                        vm.clearActivity()
                        version++
                    }
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } })
    }
}

@Composable
private fun Integrity(verdict: AuditLog.Verdict) {
    val c = MaterialTheme.colorScheme
    val (text, bg, fg) = when (verdict) {
        AuditLog.Verdict.Intact -> Triple(
            "Log verified. No entry was changed or removed.",
            c.secondaryContainer,
            c.onSecondaryContainer
        )

        is AuditLog.Verdict.Altered -> Triple(
            "Entry ${verdict.seq} doesn't match the rest of the log. It may have been changed.",
            c.errorContainer,
            c.onErrorContainer
        )

        AuditLog.Verdict.RolledBack -> Triple(
            "An older copy of the log was restored. Recent activity may be missing.",
            c.errorContainer,
            c.onErrorContainer
        )
    }
    Surface(shape = RoundedCornerShape(16.dp), color = bg, contentColor = fg) {
        Text(
            text = text,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}

private fun dayLabel(time: Long) = when {
    DateUtils.isToday(time) -> "Today"
    DateUtils.isToday(time + DateUtils.DAY_IN_MILLIS) -> "Yesterday"
    else -> DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(time))
}