@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.apwlabs.krypton

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class Tab(
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int
) {
    Home(labelRes = R.string.tab_home, iconRes = R.drawable.ic_home),
    Vault(labelRes = R.string.tab_vault, iconRes = R.drawable.ic_grid),
    Security(labelRes = R.string.tab_security, iconRes = R.drawable.ic_shield),
    Settings(labelRes = R.string.tab_settings, iconRes = R.drawable.ic_settings)
}

@Composable
fun MainShell(vm: VaultViewModel, biometric: (Boolean) -> Unit) {
    val c = MaterialTheme.colorScheme
    val keyboardOpen = WindowInsets.isImeVisible
    Scaffold(
        bottomBar = {
            if (!keyboardOpen)
                NavigationBar {
                    Tab.entries.forEach { t ->
                        val selected = vm.tab == t
                        NavigationBarItem(
                            selected = selected,
                            onClick = { vm.tab = t },
                            icon = {
                                Icon(
                                    painter = painterResource(id = t.iconRes),
                                    contentDescription = stringResource(id = t.labelRes),
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(id = t.labelRes),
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
            targetState = vm.tab,
            modifier = Modifier
                .padding(paddingValues = inner)
                .fillMaxSize(),
            label = "tab",
            transitionSpec = {
                fadeIn(animationSpec = tween(durationMillis = 220)) togetherWith fadeOut(
                    animationSpec = tween(durationMillis = 120)
                )
            }) { tab ->
            when (tab) {
                Tab.Home -> HomeTab(vm)
                Tab.Vault -> VaultTab(vm)
                Tab.Security -> SecurityTab(vm)
                Tab.Settings -> SettingsTab(vm, biometric)
            }
        }
    }
}