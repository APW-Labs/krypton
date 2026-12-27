@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.apwlabs.krypton

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class Tab(val label: String, val icon: Int) {
    Home("Home", R.drawable.ic_home), Vault("Vault", R.drawable.ic_grid), Security(
        "Security",
        R.drawable.ic_shield
    ),
    Settings("Settings", R.drawable.ic_settings)
}

@Composable
fun MainShell(vm: VaultViewModel, biometric: (Boolean) -> Unit) {
    val c = MaterialTheme.colorScheme
    val keyboardOpen = WindowInsets.isImeVisible
    Scaffold(bottomBar = {
        if (!keyboardOpen) NavigationBar {
            Tab.entries.forEach { t ->
                val selected = vm.tab == t
                NavigationBarItem(
                    selected,
                    { vm.tab = t },
                    icon = { Icon(painterResource(t.icon), null, Modifier.size(24.dp)) },
                    label = {
                        Text(
                            t.label,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = c.primaryContainer,
                        selectedIconColor = c.onPrimaryContainer,
                        selectedTextColor = c.onSurface
                    )
                )
            }
        }
    }) { inner ->
        AnimatedContent(
            vm.tab,
            Modifier
                .padding(inner)
                .fillMaxSize(),
            label = "tab",
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }) { tab ->
            when (tab) {
                Tab.Home -> HomeTab(vm)
                Tab.Vault -> VaultTab(vm)
                Tab.Security -> SecurityTab(vm)
                Tab.Settings -> SettingsTab(vm, biometric)
            }
        }
    }
}