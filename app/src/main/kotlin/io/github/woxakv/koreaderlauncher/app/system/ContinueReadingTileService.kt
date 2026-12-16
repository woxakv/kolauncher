package io.github.woxakv.koreaderlauncher.app.system

import io.github.woxakv.koreaderlauncher.data.language.AppLocale
import android.content.Context
import android.app.PendingIntent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.woxakv.koreaderlauncher.app.ContinueReadingActivity

/** A Quick Settings tile that opens the current book in KOReader. */
class ContinueReadingTileService : TileService() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(AppLocale.wrap(newBase))


    override fun onStartListening() {
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    @Suppress("DEPRECATION")
    override fun onClick() {
        val intent = ContinueReadingActivity.intent(this)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE),
            )
        } else {
            startActivityAndCollapse(intent)
        }
    }
}
