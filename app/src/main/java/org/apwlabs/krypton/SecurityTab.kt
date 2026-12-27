package org.apwlabs.krypton

import android.text.format.DateUtils
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.apwlabs.krypton.data.AuditEvent
import org.apwlabs.krypton.data.AuditGroup
import org.apwlabs.krypton.data.AuditLog
import org.apwlabs.krypton.data.Fix
import org.apwlabs.krypton.data.Level
import org.apwlabs.krypton.data.SecurityCheck
import java.text.DateFormat
import java.util.Date

private fun eventIcon(e: AuditEvent?) = when (e) {
    AuditEvent.UnlockFailed, AuditEvent.ConfirmFailed -> R.drawable.ic_alert
    AuditEvent.BiometricOn, AuditEvent.BiometricOff -> R.drawable.ic_fingerprint
    else -> R.drawable.ic_lock_outline
}

@Composable
fun SecurityTab(vm: VaultViewModel) {
    val index = vm.index ?: return
    val c = MaterialTheme.colorScheme
    val good = if (isSystemInDarkTheme()) Color(0xFF8EDFB8) else Color(0xFF1B7F5A)
    val verdict = remember(index) { runCatching { index.audit.verify() }.getOrNull() }
    val today = remember(index) {
        runCatching {
            index.audit.recent(null, 300).count { DateUtils.isToday(it.time) }
        }.getOrDefault(0)
    }
    val events = remember(index) {
        runCatching { index.audit.recent(AuditGroup.Security, 5) }.getOrDefault(emptyList())
    }
    val findings = SecurityCheck.assess(
        vm.biometricSupported,
        vm.biometricOn,
        vm.settings[Pref.AutoLock],
        vm.settings.flag(Pref.StoreCVV),
        verdict
    )
    val critical = findings.any { it.level == Level.Critical }
    val timeFormat = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }
    val dateFormat =
        remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

    fun openActivity() = vm.requireAuth(always = true) { vm.page = Page.Activity }
    fun fix(f: Fix) = if (f == Fix.Activity) openActivity() else vm.openTab(Tab.Settings)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            TabHeader(
                title = "Security", subtitle = when {
                    critical -> "Your vault needs attention"
                    findings.isNotEmpty() -> "A few ways to make it safer"
                    else -> "Your vault is protected"
                }
            )
        }
        item {
            Surface(
                onClick = { openActivity() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(
                    topStart = 32.dp, topEnd = 96.dp, bottomEnd = 96.dp, bottomStart = 32.dp
                ),
                color = if (critical) c.error else c.primaryContainer,
                contentColor = if (critical) c.onError else c.onPrimaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$today",
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Column {
                        Text(
                            text = if (today == 1) "event today" else "events today",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = when (verdict) {
                                AuditLog.Verdict.Intact -> "Activity log verified"
                                null -> "Activity log unchecked"
                                else -> "Activity log needs attention"
                            }, style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
        if (findings.isNotEmpty()) item {
            Header(text = "Suggestions")
            Group {
                findings.forEach { f ->
                    Entry(title = f.title, summary = f.detail, leading = {
                        Badge(
                            icon = R.drawable.ic_alert,
                            container = c.tertiaryContainer,
                            content = c.onTertiaryContainer
                        )
                    }, trailing = { Chevron() }, onClick = { fix(f.fix) })
                }
            }
        }
        item {
            Header(text = "Protection")
            Group {
                Entry(
                    title = "Fingerprint unlock",
                    summary = if (vm.biometricOn) "On" else "Off",
                    leading = {
                        Badge(
                            icon = R.drawable.ic_fingerprint,
                            container = c.primaryContainer,
                            content = c.onPrimaryContainer
                        )
                    },
                    trailing = {
                        if (vm.biometricOn) Icon(
                            painter = painterResource(id = R.drawable.ic_check),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = good
                        ) else Chevron()
                    },
                    onClick = if (vm.biometricOn) null else ({ vm.openTab(Tab.Settings) })
                )
                Entry(title = "Screenshot blocking", summary = "On", leading = {
                    Badge(
                        icon = R.drawable.ic_eye_off,
                        container = c.primaryContainer,
                        content = c.onPrimaryContainer
                    )
                }, trailing = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_check),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = good
                    )
                })
                val lock = vm.settings[Pref.AutoLock]
                Entry(
                    title = "Auto-lock",
                    summary = "After ${if (lock < 60) "$lock seconds" else "${lock / 60} minutes"} idle",
                    leading = {
                        Badge(
                            icon = R.drawable.ic_timer,
                            container = c.primaryContainer,
                            content = c.onPrimaryContainer
                        )
                    },
                    trailing = {
                        if (lock <= 300) Icon(
                            painter = painterResource(id = R.drawable.ic_check),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = good
                        ) else Chevron()
                    },
                    onClick = if (lock <= 300) null else ({ vm.openTab(Tab.Settings) })
                )
            }
        }
        item {
            Header(text = "Recent activity")
            if (events.isEmpty()) EmptyNote(text = "Nothing yet.")
            else Group {
                events.forEach { r ->
                    Entry(
                        title = r.event?.label ?: "Unknown event",
                        summary = if (DateUtils.isToday(r.time)) timeFormat.format(Date(r.time)) else dateFormat.format(
                            Date(r.time)
                        ),
                        leading = {
                            Badge(
                                icon = eventIcon(r.event),
                                container = c.surfaceContainerHighest,
                                content = c.primary
                            )
                        })
                }
            }
            TextButton(
                onClick = { openActivity() }, modifier = Modifier.fillMaxWidth()
            ) { Text(text = "View all activity") }
        }
    }
}