@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.apwlabs.krypton

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import org.apwlabs.krypton.data.Kind
import org.apwlabs.krypton.ui.theme.colors
import kotlin.math.abs

private class Contributor(val name: String, val role: String)

private val contributors = listOf(
    Contributor("Shabd Vasudeva", "Developer"),
)

private val libraries = listOf(
    "libsodium" to "Argon2id key derivation · ISC license",
    "SQLCipher" to "Encrypted database · BSD-style license",
    "Jetpack Compose and Material 3" to "User interface · Apache 2.0",
    "AndroidX Biometric" to "Fingerprint and face unlock · Apache 2.0",
)

@Composable
fun AboutPage(vm: VaultViewModel) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val info = remember { context.packageManager.getPackageInfo(context.packageName, 0) }
    val version = "${info.versionName ?: "1.0"} (${PackageInfoCompat.getLongVersionCode(info)})"
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(Modifier.nestedScroll(scroll.nestedScrollConnection), topBar = {
        LargeTopAppBar(
            title = { Text("About") },
            expandedHeight = 128.dp,
            scrollBehavior = scroll,
            navigationIcon = {
                IconButton(onClick = { vm.page = Page.Settings }) {
                    Icon(
                        painterResource(id = R.drawable.ic_back), contentDescription = "Back"
                    )
                }
            })
    }) { inner ->
        Column(
            modifier = Modifier
                .padding(paddingValues = inner)
                .verticalScroll(state = rememberScrollState())
                .padding(start = 16.dp, top = 0.dp, end = 16.dp, bottom = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .background(color = c.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(id = R.drawable.ic_lock_outline),
                        contentDescription = null,
                        modifier = Modifier.size(width = 33.dp, height = 40.dp),
                        tint = c.onPrimaryContainer
                    )
                }
                Text("Krypton", style = MaterialTheme.typography.titleLarge)
                Text("Your private vault", color = c.onSurfaceVariant)
            }
            Header(text = "App")
            Group {
                Entry(title = "Version", summary = version)
                Entry(title = "Package", summary = context.packageName)
            }
            Header(text = "Privacy and security")
            Group {
                Entry(
                    title = "No internet access", summary = "This app can't send your data anywhere"
                )
                Entry(title = "Encryption", summary = "Argon2id, AES-256-GCM and SQLCipher")
                Entry(
                    title = "Screen capture",
                    summary = "Screenshots and recent previews are blocked"
                )
            }
            Header(text = "Contributors")
            Group {
                contributors.forEach { person ->
                    Entry(
                        title = person.name,
                        summary = person.role,
                        leading = { Avatar(person.name) })
                }
            }
            Header(text = "Open-source components")
            Group { libraries.forEach { (name, what) -> Entry(title = name, summary = what) } }
        }
    }
}

@Composable
private fun Avatar(name: String) {
    val (container, content) = Kind.entries[abs(name.hashCode()) % Kind.entries.size].colors()
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(color = container, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.first().uppercase(),
            color = content,
            style = MaterialTheme.typography.titleMedium
        )
    }
}