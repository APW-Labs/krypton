package org.apwlabs.krypton.access

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DialCodeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.data?.scheme != "android_secret_code") return
        val access = Access(context)
        if (access.dialCode.isEmpty() || intent.data?.host != access.dialCode) return
        access.confirmDialCode()
        runCatching { context.startActivity(access.entry()) }
    }
}
