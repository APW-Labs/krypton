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
fun Pages(vm: VaultViewModel, biometric: (Boolean) -> Unit, reauth: () -> Unit) {
    ReauthHost(vm, reauth)
    BackHandler(vm.page != Page.Home) {
        vm.page =
            if (vm.page == Page.About || vm.page == Page.Activity) Page.Settings else Page.Home
    }
    AnimatedContent(vm.page, label = "page", transitionSpec = {
        val forward = targetState != Page.Home
        (fadeIn() + slideInHorizontally { if (forward) it / 5 else -it / 5 }) togetherWith (fadeOut() + slideOutHorizontally { if (forward) -it / 5 else it / 5 })
    }) { page ->
        when (page) {
            Page.Home -> Dashboard(vm, biometric)
            Page.Settings -> SettingsPage(vm, biometric)
            Page.Activity -> ActivityPage(vm)
            Page.About -> AboutPage(vm)
            Page.Add -> AddPage(vm)
            is Page.Link -> LinkPage(vm, page.item)
            is Page.Card -> CardPage(vm, page.item)
            is Page.Document -> DocumentPage(vm, page.item)
            is Page.Id -> IdPage(vm, page.item)
            is Page.Password -> PasswordPage(vm, page.item)
        }
    }
}