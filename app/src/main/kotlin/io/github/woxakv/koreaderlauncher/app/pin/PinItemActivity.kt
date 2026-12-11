package io.github.woxakv.koreaderlauncher.app.pin

import android.appwidget.AppWidgetManager
import android.content.pm.LauncherApps
import android.os.Bundle
import android.os.UserManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.os.bundleOf
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import io.github.woxakv.koreaderlauncher.domain.widgets.PinWidgetUseCase
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Receives another app's request to pin a shortcut (CONFIRM_PIN_SHORTCUT, such as a browser's "Add
 * to home screen") or a widget (CONFIRM_PIN_APPWIDGET). Shortcuts are accepted at once and then
 * show in the app drawer, where they can also be bound to a swipe. Widgets are placed on the
 * current Page at the first free cell. Translucent, so the user never sees a screen of its own.
 */
@AndroidEntryPoint
class PinItemActivity : ComponentActivity() {

    @Inject
    lateinit var pinWidget: PinWidgetUseCase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val request = getSystemService(LauncherApps::class.java).getPinItemRequest(intent)
        if (request == null || !request.isValid) {
            finishWith("This pin request is no longer valid.")
            return
        }
        when (request.requestType) {
            LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT -> finishWith(
                if (runCatching { request.accept() }.getOrDefault(false)) {
                    "Shortcut added to the app drawer."
                } else {
                    "Could not add the shortcut."
                },
            )
            LauncherApps.PinItemRequest.REQUEST_TYPE_APPWIDGET -> pinWidget(request)
            else -> finishWith("This can't be pinned here.")
        }
    }

    private fun pinWidget(request: LauncherApps.PinItemRequest) {
        val info = request.getAppWidgetProviderInfo(this)
        if (info == null) {
            finishWith("Could not add the widget.")
            return
        }
        val density = resources.displayMetrics.density
        val provider = WidgetProvider(
            packageName = info.provider.packageName,
            className = info.provider.className,
            userSerial = getSystemService(UserManager::class.java).getSerialNumberForUser(info.profile),
        )
        lifecycleScope.launch {
            val pinned = pinWidget(
                provider = provider,
                minWidthDp = (info.minWidth / density).toInt(),
                minHeightDp = (info.minHeight / density).toInt(),
            ) { appWidgetId ->
                runCatching { request.accept(bundleOf(AppWidgetManager.EXTRA_APPWIDGET_ID to appWidgetId)) }
                    .getOrDefault(false)
            }
            finishWith(if (pinned) "Widget added to the Page." else "Could not add the widget: the Page may be full.")
        }
    }

    private fun finishWith(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        finish()
    }
}
