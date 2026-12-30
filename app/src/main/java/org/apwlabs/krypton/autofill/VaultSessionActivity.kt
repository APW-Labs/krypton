package org.apwlabs.krypton.autofill

import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import org.apwlabs.krypton.Pref
import org.apwlabs.krypton.VaultViewModel
import org.apwlabs.krypton.promptBiometric
import org.apwlabs.krypton.ui.theme.KryptonTheme

/** Its own vault session, locked again the moment the screen is left. */
abstract class VaultSessionActivity : FragmentActivity() {
    protected val vm: VaultViewModel by viewModels()

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (Build.VERSION.SDK_INT >= 31) window.setHideOverlayWindows(true)
        window.decorView.filterTouchesWhenObscured = true
        if (Build.VERSION.SDK_INT >= 26) window.decorView.importantForAutofill =
            View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    }

    override fun onStart() {
        super.onStart(); vm.foreground = true
    }

    override fun onStop() {
        if (!isChangingConfigurations) {
            vm.foreground = false; vm.lock()
        }
        super.onStop()
    }

    override fun onUserInteraction() {
        super.onUserInteraction(); vm.touch()
    }

    protected fun biometric(enroll: Boolean) = promptBiometric(vm, enroll)

    protected fun showContent(content: @Composable () -> Unit) = setContent {
        val dark = when (vm.settings[Pref.Theme]) {
            1 -> false; 2 -> true; else -> isSystemInDarkTheme()
        }
        KryptonTheme(dark, vm.settings.flag(Pref.Dynamic), vm.settings[Pref.DarkStyle]) {
            Surface(Modifier.fillMaxSize()) { content() }
        }
    }
}