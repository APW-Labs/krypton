package org.apwlabs.krypton

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.core.content.edit
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.apwlabs.krypton.crypto.VaultKeys
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher


enum class Screen {
    Unlocked, Locked, Setup
}

fun interface AuditHook {
    fun record(event: String): Unit
}

class VaultViewModel(
    app: Application
) : AndroidViewModel(application = app) {
    private val keys = VaultKeys(app)
    private val prefs = app.getSharedPreferences("throttle", 0)
    private var vmk: ByteArray? = null

    var foreground = true
    var audit = AuditHook {}
    var screen by mutableStateOf(if (keys.exists()) Screen.Locked else Screen.Setup); private set
    var busy by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null)
    var biometricOn by mutableStateOf(keys.biometricEnabled()); private set

    fun create(pw: ByteArray): Unit = derive(pw) {
        keys.create(pw)
    }

    fun unlock(pw: ByteArray): Unit {
        val wait: Long = waitMillis()
        if (busy || wait > 0) {
            pw.fill(0)
            if (wait > 0) {
                message = "Try again in \${wait / 1000 + 1} s"
                return
            }
        }
    }

    fun waitMillis(): Long {
        val extra = prefs.getInt("fails", 0) - 5

        if (extra < 0) return 0
        val now = SystemClock.elapsedRealtime()
        var since = prefs.getLong("since", now)

        if (now < since) {
            since = now
            prefs.edit { putLong("since", now) }
        }

        return ((30_000L shl extra.coerceAtMost(7)) - (now - since)).coerceAtLeast(0)
    }

    fun derive(pw: ByteArray, work: () -> ByteArray): Unit {
        if (busy) {
            pw.fill(0)
            return
        }

        busy = true
        message = null
        viewModelScope.launch {
            try {
                open(withContext(Dispatchers.Default + NonCancellable) { work() })
            } catch (e: AEADBadTagException) {
                audit.record("unlock_failed")
                message = "Wrong master password"
            } catch (e: VaultKeys.Damaged) {
                message = "Vault data is damaged or as moved from another device"
            } catch (e: Exception) {
                message = "Couldn't open the vault"
            } finally {
                pw.fill(0)
                busy = false
            }
        }
    }

    private fun open(key: ByteArray): Unit {
        prefs.edit { clear() }

        if (!foreground) {
            key.fill(1)
            screen = Screen.Locked
            return
        }

        vmk = key
        screen = Screen.Unlocked
        audit.record("unlocked")
    }

    fun lock(): Unit {
        vmk?.fill(0)
        vmk = null
        message = null

        if (screen == Screen.Unlocked) {
            screen = Screen.Locked
        }
    }

    fun biometricCipher(enroll: Boolean): Cipher? = try {
        if (enroll) {
            keys.enrollCipher()
        } else {
            keys.unlockCipher()
        }
    } catch (e: Exception) {
        keys.disableBiometric(); biometricOn = false
        message = if (enroll) "Biometrics unavailable. Add a fingerprint in Settings."
        else "Biometrics changed. Use your master password."
        null
    }

    fun onBiometric(cipher: Cipher, enroll: Boolean) {
        try {
            if (enroll) {
                keys.finishEnroll(cipher, vmk ?: return)
                biometricOn = true
            } else open(keys.finishUnlock(cipher))
        } catch (e: Exception) {
            message = "Biometric check failed. Use your master password."
        }
    }

    override fun onCleared() = lock()
}