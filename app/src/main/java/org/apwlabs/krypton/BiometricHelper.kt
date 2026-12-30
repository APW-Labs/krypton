package org.apwlabs.krypton

import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

fun FragmentActivity.promptBiometric(vm: VaultViewModel, enroll: Boolean) {
    val cipher = vm.biometricCipher(enroll) ?: return
    val callback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            result.cryptoObject?.cipher?.let { vm.onBiometric(it, enroll) }
        }

        override fun onAuthenticationError(code: Int, message: CharSequence) {
            val dismissed = code == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                    code == BiometricPrompt.ERROR_USER_CANCELED ||
                    code == BiometricPrompt.ERROR_CANCELED
            if (!dismissed) vm.message = message.toString()
        }
    }
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(if (enroll) "Turn on biometric unlock" else "Unlock vault")
        .setAllowedAuthenticators(BIOMETRIC_STRONG).setNegativeButtonText("Cancel").build()
    BiometricPrompt(this, ContextCompat.getMainExecutor(this), callback).authenticate(
        info, BiometricPrompt.CryptoObject(cipher)
    )
}