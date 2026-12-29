package org.apwlabs.krypton

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import androidx.core.content.edit

enum class Pref(
    val default: Int
) {
    AutoLock(120), RevealSeconds(20), Theme(0), Dynamic(1), GenLength(20), GenSymbols(1), GenLookalike(
        1
    ),
    ClipboardSeconds(30), ReauthSeconds(60), LinkAuth(0), LinkOpenMode(0), StoreCVV(0), CardAuthAlways(
        1
    ),
    ViewerSeconds(60), ScanAuto(1), ScanFilter(1), AuditDays(90), DarkStyle(0), AutoBiometric(1),
    AutofillSave(1), ShareQuickSave(0)
}

class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", 0)
    private val values = mutableStateMapOf<String, Int>().apply {
        prefs.all.forEach { string, any ->
            if (any is Int) {
                put(string, any)
            }
        }
    }

    operator fun get(pref: Pref): Int = values[pref.name] ?: pref.default
    operator fun set(pref: Pref, value: Int) {
        values[pref.name] = value
        prefs.edit {
            putInt(pref.name, value)
        }
    }

    fun flag(pref: Pref) = get(pref) != 0
}