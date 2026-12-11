package io.github.woxakv.koreaderlauncher.data.eink

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import io.github.woxakv.koreaderlauncher.domain.eink.DeviceInfo
import io.github.woxakv.koreaderlauncher.domain.eink.DeviceInfoProvider

/** Reads [DeviceInfo] from Build, the default display and the boot classpath. */
class AndroidDeviceInfoProvider(private val context: Context) : DeviceInfoProvider {

    override fun deviceInfo(): DeviceInfo = DeviceInfo(
        brand = Build.BRAND.orEmpty(),
        manufacturer = Build.MANUFACTURER.orEmpty(),
        model = Build.MODEL.orEmpty(),
        maxRefreshRate = maxRefreshRate(),
        hasOnyxClass = hasOnyxClass(),
    )

    // The highest supported mode, not the current one: adaptive LCDs can idle at 30 Hz or less.
    private fun maxRefreshRate(): Float? = try {
        context.getSystemService(DisplayManager::class.java)
            ?.getDisplay(Display.DEFAULT_DISPLAY)
            ?.supportedModes
            ?.maxOfOrNull { it.refreshRate }
    } catch (_: RuntimeException) {
        null
    }

    // Onyx firmware ships its e-ink SDK in the boot classpath.
    private fun hasOnyxClass(): Boolean = try {
        Class.forName(ONYX_SDK_CLASS)
        true
    } catch (_: Throwable) {
        false
    }

    private companion object {
        const val ONYX_SDK_CLASS = "android.onyx.ViewUpdateHelper"
    }
}
