package io.github.woxakv.koreaderlauncher.app.system

import android.app.admin.DeviceAdminReceiver

/** Device admin with only the force-lock policy: double-tap to lock below Android 9. */
class LockDeviceAdminReceiver : DeviceAdminReceiver()
