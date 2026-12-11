package io.github.woxakv.koreaderlauncher.presentation.onboarding

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

/**
 * The intent that lets the user make this app their home app: the system's
 * role dialog on Android 10+, or the "Home app" settings page on older
 * versions (and when the role isn't available). The role dialog must be
 * started for a result, or it finishes without showing anything.
 */
fun homeAppRequestIntent(context: Context): Intent {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roleManager = context.getSystemService(RoleManager::class.java)
        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
            return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
        }
    }
    return Intent(Settings.ACTION_HOME_SETTINGS)
}
