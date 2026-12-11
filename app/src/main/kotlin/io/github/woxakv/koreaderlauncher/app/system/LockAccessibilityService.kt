package io.github.woxakv.koreaderlauncher.app.system

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import androidx.annotation.RequiresApi

/**
 * Locks the screen for double-tap to lock, on Android 9 and later. It reads no screen content and
 * listens to no other app: the launcher calls [lockScreen] directly. It runs in the app's own
 * process, so [connected] is visible to the launcher.
 */
class LockAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        connected = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (connected === this) connected = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (connected === this) connected = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    companion object {
        @Volatile
        private var connected: LockAccessibilityService? = null

        /** Whether the user has turned the service on and the system has bound it. */
        val isConnected: Boolean get() = connected != null

        /** Returns false when the service isn't connected. */
        @RequiresApi(Build.VERSION_CODES.P)
        fun lockScreen(): Boolean =
            connected?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) ?: false
    }
}
