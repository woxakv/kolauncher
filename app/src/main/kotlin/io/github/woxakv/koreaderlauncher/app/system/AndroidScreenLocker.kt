package io.github.woxakv.koreaderlauncher.app.system

import io.github.woxakv.koreaderlauncher.R
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.domain.gestures.ScreenLocker
import javax.inject.Inject

/**
 * Android 9+: [LockAccessibilityService] performs GLOBAL_ACTION_LOCK_SCREEN. Android 8: device admin
 * lockNow(), which unlike the accessibility action also forces the PIN on the next unlock.
 */
class AndroidScreenLocker @Inject constructor(
    @ApplicationContext private val context: Context,
) : ScreenLocker {

    private val adminComponent = ComponentName(context, LockDeviceAdminReceiver::class.java)
    private val devicePolicyManager = context.getSystemService(DevicePolicyManager::class.java)

    override fun canLock(): Boolean =
        if (usesAccessibility) LockAccessibilityService.isConnected else devicePolicyManager.isAdminActive(adminComponent)

    override fun lock(): Boolean {
        if (usesAccessibility) return LockAccessibilityService.lockScreen()
        if (!devicePolicyManager.isAdminActive(adminComponent)) return false
        return runCatching { devicePolicyManager.lockNow() }
            .onFailure { Log.w(TAG, "Device admin could not lock", it) }
            .isSuccess
    }

    override fun requestPermission() {
        val intent = if (usesAccessibility) {
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        } else {
            Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, context.getString(R.string.lock_admin_explanation))
        }
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { Log.w(TAG, "Could not open the lock permission screen", it) }
    }

    private val usesAccessibility: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

    private companion object {
        const val TAG = "ScreenLocker"
    }
}
