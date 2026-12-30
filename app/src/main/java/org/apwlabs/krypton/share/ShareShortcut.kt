package org.apwlabs.krypton.share

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import org.apwlabs.krypton.R

object ShareShortcut {
    const val CATEGORY = "org.apwlabs.krypton.category.SHARE_LINK"

    private const val ID = "save_to_krypton"

    fun remove(context: Context) {
        runCatching { ShortcutManagerCompat.removeLongLivedShortcuts(context, listOf(ID)) }
    }

    fun publish(context: Context) {
        runCatching {
            val open = Intent(context, ShareReceiverActivity::class.java).setAction(Intent.ACTION_VIEW)
            val shortcut = ShortcutInfoCompat.Builder(context, ID)
                .setShortLabel("Krypton").setLongLabel("Save to Krypton")
                .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                .setIntent(open).setCategories(setOf(CATEGORY)).setLongLived(true).build()
            ShortcutManagerCompat.pushDynamicShortcut(context, shortcut)
        }
    }
}