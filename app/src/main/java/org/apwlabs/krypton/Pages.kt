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
    BackHandler(vm.page != Page.Home) { vm.page = Page.Home }
    BackHandler(vm.page == Page.Home && vm.tab != Tab.Home) { vm.tab = Tab.Home }
    AnimatedContent(vm.page, label = "page", transitionSpec = {
        val forward = targetState != Page.Home
        (fadeIn() + slideInHorizontally { if (forward) it / 5 else -it / 5 }) togetherWith (fadeOut() + slideOutHorizontally { if (forward) -it / 5 else it / 5 })
    }) { page ->
        when (page) {
            Page.Home -> MainShell(vm, biometric)
            is Page.Password -> PasswordPage(vm, page.item)
            is Page.Link -> LinkPage(vm, page.item)
            is Page.Card -> CardPage(vm, page.item)
            is Page.Document -> DocumentPage(vm, page.item)
            is Page.Id -> IdPage(vm, page.item)
            is Page.Category -> CategoryPage(vm, page.kind)
            Page.Add -> AddPage(vm)
            Page.About -> AboutPage(vm)
            Page.UnlockStyles -> UnlockStylePage(vm)
            Page.HiddenAccess -> HiddenAccessPage(vm)
            Page.SecureSpaces -> SecureSpacePage(vm)
            Page.Activity -> ActivityPage(vm)
        }
    }
}