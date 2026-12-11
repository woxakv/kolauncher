package io.github.woxakv.koreaderlauncher.data.launcher

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.domain.launcher.DefaultLauncherChecker
import javax.inject.Inject

/**
 * Android 10+ asks RoleManager whether this app holds the home role. Older
 * versions have no role, so it resolves the Home intent and compares the
 * package that would answer it.
 */
class AndroidDefaultLauncherChecker @Inject constructor(
    @ApplicationContext private val context: Context,
) : DefaultLauncherChecker {

    override fun isDefaultLauncher(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == context.packageName
    }
}
