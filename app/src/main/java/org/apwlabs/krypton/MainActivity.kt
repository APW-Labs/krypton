package org.apwlabs.krypton

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import org.apwlabs.krypton.access.Disguise
import org.apwlabs.krypton.root.RootPrompt
import org.apwlabs.krypton.share.ShareShortcut
import org.apwlabs.krypton.ui.splash.SplashScreen
import org.apwlabs.krypton.ui.theme.KryptonTheme

open class MainActivity : FragmentActivity() {
    private val vm: VaultViewModel by viewModels()

    override fun onCreate(state: Bundle?) {
        installSplashScreen()
        super.onCreate(state)
        if (vm.access.disguise == Disguise.Krypton) ShareShortcut.publish(applicationContext)
        else ShareShortcut.remove(applicationContext)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (Build.VERSION.SDK_INT >= 31) window.setHideOverlayWindows(true)
        window.decorView.filterTouchesWhenObscured = true
        if (Build.VERSION.SDK_INT >= 26) window.decorView.importantForAutofill =
            View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        setContent {
            var splash by rememberSaveable { mutableStateOf(vm.access.disguise == Disguise.Krypton) }
            LaunchedEffect(splash) {
                val dark = SystemBarStyle.dark(Color.TRANSPARENT)
                if (splash) enableEdgeToEdge(dark, dark) else enableEdgeToEdge()
            }
            val dark = when (vm.settings[Pref.Theme]) {
                1 -> false; 2 -> true; else -> isSystemInDarkTheme()
            }
            KryptonTheme(dark, vm.settings.flag(Pref.Dynamic), vm.settings[Pref.DarkStyle]) {
                Crossfade(splash, animationSpec = tween(600), label = "launch") {
                    if (it) SplashScreen { splash = false } else {
                        VaultScreen(vm, ::biometric, ::reauth)
                        if (vm.access.disguise == Disguise.Krypton) RootPrompt(vm.access)
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart(); vm.foreground = true
    }

    override fun onStop() {
        if (!isChangingConfigurations && vm.shouldLockOnLeave()) {
            vm.foreground = false
            vm.lock()
        }
        super.onStop()
    }

//    private fun biometric(enroll: Boolean) {
//        val cipher = vm.biometricCipher(enroll) ?: return
//        val callback = object : BiometricPrompt.AuthenticationCallback() {
//            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
//                result.cryptoObject?.cipher?.let { vm.onBiometric(it, enroll) }
//            }
//        }
//        val info = BiometricPrompt.PromptInfo.Builder()
//            .setTitle(if (enroll) "Turn on biometric unlock" else "Unlock vault")
//            .setAllowedAuthenticators(BIOMETRIC_STRONG).setNegativeButtonText("Cancel").build()
//        BiometricPrompt(this, ContextCompat.getMainExecutor(this), callback).authenticate(
//            info, BiometricPrompt.CryptoObject(cipher)
//        )
//    }

    private fun biometric(enroll: Boolean) = promptBiometric(vm, enroll)

    private fun reauth() {
        val cipher = vm.reauthCipher() ?: run { vm.authFallback = true; return }
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                result.cryptoObject?.cipher?.let { vm.onReauthBiometric(it) }
            }

            override fun onAuthenticationError(code: Int, message: CharSequence) {
                if (code == BiometricPrompt.ERROR_NEGATIVE_BUTTON) vm.authFallback =
                    true else vm.cancelAuth()
            }
        }
        val info = BiometricPrompt.PromptInfo.Builder().setTitle("Confirm it's you")
            .setAllowedAuthenticators(BIOMETRIC_STRONG).setNegativeButtonText("Use master password")
            .build()
        BiometricPrompt(this, ContextCompat.getMainExecutor(this), callback).authenticate(
            info, BiometricPrompt.CryptoObject(cipher)
        )
    }
}