package org.apwlabs.krypton.access

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import org.apwlabs.krypton.R

class LaunchTileService : TileService() {
    override fun onTileAdded() {
        super.onTileAdded()
        Access(this).changeTileAdded(true)
    }

    override fun onTileRemoved() {
        Access(this).changeTileAdded(false)
        super.onTileRemoved()
    }

    override fun onStartListening() {
        super.onStartListening()
        val access = Access(this)
        if (!access.tileAdded) access.changeTileAdded(true)
        qsTile?.apply {
            label = if (access.disguise == Disguise.Krypton) "Quick open" else access.disguise.label
            icon = Icon.createWithResource(this@LaunchTileService, R.drawable.ic_open)
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) unlockAndRun { launch() } else launch()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun launch() {
        val intent = Access(this).entry()
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            )
        } else {
            startActivityAndCollapse(intent)
        }
    }
}
