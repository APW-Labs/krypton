@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package org.apwlabs.krypton

import android.os.SystemClock
import android.text.format.DateUtils
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.apwlabs.krypton.data.AuditLog
import org.apwlabs.krypton.data.Finding
import org.apwlabs.krypton.data.Fix
import org.apwlabs.krypton.data.Level
import org.apwlabs.krypton.data.SecurityCheck

@Composable
fun HomeTab(vm: VaultViewModel) {
    val index = vm.index ?: return
    val c = MaterialTheme.colorScheme
    val search = rememberTextFieldState()
    val query = search.text.toString().trim()
    val version = vm.dataVersion
    val counts = remember(index, version) { index.counts() }
    val total = counts.values.sum()
    val results = remember(index, query, version) { index.search(query, null) }
    val verdict = remember(index) { runCatching { index.audit.verify() }.getOrNull() }
    val today = remember(index) {
        runCatching {
            index.audit.recent(null, 300).count { DateUtils.isToday(it.time) }
        }.getOrDefault(0)
    }
    val findings = SecurityCheck.assess(
        vm.biometricSupported,
        vm.biometricOn,
        vm.settings[Pref.AutoLock],
        vm.settings.flag(Pref.StoreCVV),
        verdict
    )
    LaunchedEffect(query) { vm.touch() }

    fun openActivity() = vm.requireAuth(always = true) { vm.page = Page.Activity }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 112.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { HomeHeader(vm) }
            item { SearchField(search) }

            if (query.isEmpty()) {
                item {
                    StatusCard(
                        vm,
                        findings,
                        verdict
                    ) { fix -> if (fix == Fix.Activity) openActivity() else vm.openTab(Tab.Settings) }
                }
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        Arrangement.spacedBy(8.dp)
                    ) {
                        StatCard(
                            "$total",
                            if (total == 1) "encrypted item" else "encrypted items",
                            RoundedCornerShape(28.dp, 12.dp, 12.dp, 28.dp),
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) { vm.openTab(Tab.Vault) }
                        StatCard(
                            "$today",
                            if (today == 1) "event today" else "events today",
                            RoundedCornerShape(12.dp, 28.dp, 28.dp, 12.dp),
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) { openActivity() }
                    }
                }
            }

            if (total == 0 && query.isEmpty()) {
                item { EmptyState { vm.page = Page.Add } }
            } else {
                val shown = if (query.isEmpty()) results.take(5) else results
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Header(if (query.isEmpty()) "Recent" else "Results", Modifier.weight(1f))
                        if (query.isEmpty() && results.size > 5) TextButton({ vm.openTab(Tab.Vault) }) {
                            Text(
                                "See all"
                            )
                        }
                    }
                }
                if (shown.isEmpty()) item { EmptyNote("No matches") }
                else item {
                    Group {
                        shown.forEach {
                            key(it.id) {
                                ItemRow(
                                    vm,
                                    it,
                                    star = false
                                )
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            { vm.page = Page.Add },
            Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .size(72.dp),
            shape = RoundedCornerShape(24.dp),
            containerColor = c.tertiary,
            contentColor = c.onTertiary
        ) { Icon(painterResource(R.drawable.ic_add), "Add item", Modifier.size(28.dp)) }
    }
}

@Composable
private fun HomeHeader(vm: VaultViewModel) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
        ) {
            Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.fillMaxSize())
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(12.dp))
        Text(
            "Krypton",
            Modifier.weight(1f),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
        )
        FilledIconButton(
            vm::lock, Modifier.size(56.dp, 44.dp), shape = RoundedCornerShape(22.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = c.primary,
                contentColor = c.onPrimary
            )
        ) {
            Icon(
                painterResource(R.drawable.ic_lock_outline),
                "Lock vault",
                Modifier.size(18.dp, 22.dp)
            )
        }
    }
}

@Composable
private fun rememberLockLeft(vm: VaultViewModel): Long {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = SystemClock.elapsedRealtime(); delay(1000)
        }
    }
    return ((vm.lockAt - now) / 1000).coerceAtLeast(0)
}

/** One flat colour that follows the state. The shape is asymmetric on purpose, as in Material 3 Expressive. */
@Composable
private fun StatusCard(
    vm: VaultViewModel,
    findings: List<Finding>,
    verdict: AuditLog.Verdict?,
    onFix: (Fix) -> Unit
) {
    val c = MaterialTheme.colorScheme
    val critical = findings.any { it.level == Level.Critical }
    val container = when {
        critical -> c.error; findings.isNotEmpty() -> c.tertiaryContainer; else -> c.primaryContainer
    }
    val ink = when {
        critical -> c.onError; findings.isNotEmpty() -> c.onTertiaryContainer; else -> c.onPrimaryContainer
    }
    val badge = when {
        critical -> c.onError; findings.isNotEmpty() -> c.tertiary; else -> c.primary
    }
    val onBadge = when {
        critical -> c.error; findings.isNotEmpty() -> c.onTertiary; else -> c.onPrimary
    }
    val title = when {
        critical -> "Needs attention"
        findings.size == 1 -> "1 suggestion"
        findings.isNotEmpty() -> "${findings.size} suggestions"
        else -> "Vault is secure"
    }
    val left = rememberLockLeft(vm)
    val total = vm.settings[Pref.AutoLock].coerceAtLeast(1)
    val fraction by animateFloatAsState(
        (left.toFloat() / total).coerceIn(0f, 1f),
        tween(900, easing = LinearEasing),
        label = "lock"
    )

    Surface(
        shape = RoundedCornerShape(28.dp, 28.dp, 56.dp, 16.dp),
        color = container,
        contentColor = ink
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                Box(
                    Modifier
                        .size(88.dp)
                        .background(badge, MaterialShapes.Cookie12Sided.toShape()),
                    Alignment.Center
                ) {
                    Icon(
                        painterResource(if (findings.isEmpty()) R.drawable.ic_check else R.drawable.ic_alert),
                        null,
                        Modifier.size(40.dp),
                        onBadge
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LinearWavyProgressIndicator(
                    { fraction },
                    Modifier.weight(1f),
                    color = badge,
                    trackColor = ink.copy(alpha = 0.25f)
                )
                Text(
                    "Locks in ${left / 60}:${(left % 60).toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.labelLarge
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Pill(if (vm.biometricOn) "Fingerprint on" else "Fingerprint off", ink)
                Pill("No screenshots", ink)
                Pill(
                    when (verdict) {
                        AuditLog.Verdict.Intact -> "Log verified"; null -> "Log unchecked"; else -> "Log needs attention"
                    }, ink
                )
            }
            findings.forEach { f ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.18f))
                        .clickable { onFix(f.fix) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(f.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            f.detail,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.alpha(0.8f)
                        )
                    }
                    Chevron(ink)
                }
            }
        }
    }
}

@Composable
private fun Pill(text: String, ink: Color) =
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.Black.copy(alpha = 0.22f),
        contentColor = ink
    ) {
        Text(
            text,
            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge
        )
    }

@Composable
private fun StatCard(
    value: String,
    label: String,
    shape: Shape,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    Surface(onClick, modifier, shape = shape, color = c.surfaceContainerHigh) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                value,
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = c.tertiary
            )
            Text(label, style = MaterialTheme.typography.bodyLarge, color = c.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyState(onAdd: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 32.dp, bottom = 24.dp),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(110.dp)
                .background(c.secondaryContainer, MaterialShapes.Cookie12Sided.toShape()),
            Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_add),
                null,
                Modifier.size(32.dp),
                c.onSecondaryContainer
            )
        }
        Spacer(Modifier.height(12.dp))
        Text("Your vault is empty", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Add passwords, cards, IDs, links and documents. Everything stays encrypted on this phone.",
            Modifier.padding(horizontal = 16.dp),
            c.onSurfaceVariant,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onAdd,
            Modifier.height(56.dp),
            shapes = ButtonDefaults.shapes()
        ) { Text("Add your first item") }
    }
}