package org.apwlabs.krypton

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable

@Composable
fun Pages(vm: VaultViewModel, biometric: (Boolean) -> Unit) {
    BackHandler(vm.page != Page.Home) { vm.page = Page.Home }
    AnimatedContent(vm.page, label = "page", transitionSpec = {
        val forward = targetState != Page.Home
        (fadeIn() + slideInHorizontally { if (forward) it / 5 else -it / 5 }) togetherWith
                (fadeOut() + slideOutHorizontally { if (forward) -it / 5 else it / 5 })
    }) { page ->
        when (page) {
            Page.Home -> Dashboard(vm, biometric)
            is Page.Password -> PasswordPage(vm, page.item)
            Page.Settings -> SettingsPage(vm, biometric)
        }
    }
}