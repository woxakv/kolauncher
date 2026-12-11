package io.github.woxakv.koreaderlauncher.app.system

import android.annotation.SuppressLint
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.domain.gestures.SystemPanels
import javax.inject.Inject

class AndroidSystemPanels @Inject constructor(
    @ApplicationContext private val context: Context,
) : SystemPanels {

    /**
     * StatusBarManager.expandNotificationsPanel is hidden API, reached by reflection as launchers
     * commonly do; it needs the EXPAND_STATUS_BAR permission.
     */
    @SuppressLint("WrongConstant", "PrivateApi")
    override fun expandNotifications() {
        runCatching {
            val statusBarService = context.getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(statusBarService)
        }.onFailure { Log.w(TAG, "Could not expand notifications", it) }
    }

    override fun openSearch() {
        val intent = Intent(Intent.ACTION_WEB_SEARCH)
            .putExtra(SearchManager.QUERY, "")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure { Log.w(TAG, "No search app", it) }
    }

    private companion object {
        const val TAG = "SystemPanels"
    }
}
