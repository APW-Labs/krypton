package org.apwlabs.krypton.access

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import org.apwlabs.krypton.CalculatorActivity
import org.apwlabs.krypton.MainActivity
import org.apwlabs.krypton.NotesActivity

enum class Disguise(val label: String, val alias: String, val activity: Class<*>) {
    Krypton("Krypton", "LauncherKrypton", MainActivity::class.java),
    Calculator("Calculator", "LauncherCalculator", CalculatorActivity::class.java),
    Notes("Notes", "LauncherNotes", NotesActivity::class.java)
}

enum class OpenMethod(val label: String) {
    Tile("Quick Settings tile"),
    Dialer("Dialer secret code")
}

class Access(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("access", 0)

    var disguise by mutableStateOf(Disguise.Krypton)
        private set
    var hidden by mutableStateOf(false)
        private set
    var openMethod by mutableStateOf(OpenMethod.Tile)
        private set
    var dialCode by mutableStateOf("")
        private set
    var dialVerified by mutableStateOf(false)
        private set
    var tileAdded by mutableStateOf(false)
        private set
    var rootAsked by mutableStateOf(false)
        private set
    var rootEnabled by mutableStateOf(false)
        private set

    val mainUser = Process.myUid() / 100000 == 0
    val canHide
        get() = when (openMethod) {
            OpenMethod.Tile -> tileAdded
            OpenMethod.Dialer -> dialVerified
        }

    init {
        refresh()
    }

    fun refresh() {
        disguise = Disguise.entries.getOrElse(prefs.getInt("disguise", 0)) { Disguise.Krypton }
        hidden = prefs.getBoolean("hidden", false)
        dialCode = prefs.getString("dialCode", "").orEmpty()
        dialVerified = prefs.getBoolean("dialVerified", false)
        openMethod = OpenMethod.entries.getOrElse(
            prefs.getInt("openMethod", if (dialCode.isEmpty()) 0 else 1)
        ) { OpenMethod.Tile }
        tileAdded = prefs.getBoolean("tileAdded", false)
        rootAsked = prefs.getBoolean("rootAsked", false)
        rootEnabled = prefs.getBoolean("rootEnabled", false)
    }

    fun changeDisguise(value: Disguise) {
        prefs.edit { putInt("disguise", value.ordinal) }
        disguise = value
        applyComponents()
    }

    fun changeHidden(value: Boolean) {
        if (value && !canHide) return
        prefs.edit { putBoolean("hidden", value) }
        hidden = value
        applyComponents()
    }

    fun changeOpenMethod(value: OpenMethod) {
        if (hidden) changeHidden(false)
        prefs.edit {
            putInt("openMethod", value.ordinal)
            if (value != OpenMethod.Tile) putBoolean("tileAdded", false)
        }
        openMethod = value
        if (value != OpenMethod.Tile) tileAdded = false
        applyComponents()
    }

    fun changeDialCode(value: String) {
        prefs.edit {
            putString("dialCode", value)
            putBoolean("dialVerified", false)
        }
        dialCode = value
        dialVerified = false
        if (hidden && !canHide) changeHidden(false)
    }

    fun confirmDialCode() {
        prefs.edit { putBoolean("dialVerified", true) }
        dialVerified = true
    }

    fun changeTileAdded(value: Boolean) {
        prefs.edit { putBoolean("tileAdded", value) }
        tileAdded = value
        if (hidden && !canHide) changeHidden(false)
    }

    fun answerRoot(enabled: Boolean) {
        prefs.edit {
            putBoolean("rootAsked", true)
            putBoolean("rootEnabled", enabled)
        }
        rootAsked = true
        rootEnabled = enabled
    }

    fun entry(): Intent =
        Intent(app, disguise.activity).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun applyComponents() {
        Disguise.entries.sortedByDescending { it == disguise }.forEach {
            enable("org.apwlabs.krypton.${it.alias}", !hidden && it == disguise)
        }
        enable("org.apwlabs.krypton.access.ShareImportActivity", disguise == Disguise.Krypton)
        enable("org.apwlabs.krypton.share.ShareReceiverActivity", disguise == Disguise.Krypton)
        enable("org.apwlabs.krypton.access.LaunchTileService", openMethod == OpenMethod.Tile)
        enable("org.apwlabs.krypton.access.DialCodeReceiver", openMethod == OpenMethod.Dialer)
    }

    private fun enable(name: String, on: Boolean) {
        app.packageManager.setComponentEnabledSetting(
            ComponentName(app.packageName, name),
            if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )
    }
}
