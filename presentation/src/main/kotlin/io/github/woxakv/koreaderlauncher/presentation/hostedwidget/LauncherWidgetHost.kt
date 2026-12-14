package io.github.woxakv.koreaderlauncher.presentation.hostedwidget

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import android.util.SizeF
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetProviderInfo
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import javax.inject.Inject
import javax.inject.Singleton

/** What the widget picker draws for one widget. */
sealed interface WidgetPreview {
    data class Picture(val drawable: Drawable) : WidgetPreview

    /** A layout in the widget app's own resources, drawn through RemoteViews. */
    data class Layout(val packageName: String, val layoutId: Int) : WidgetPreview
}

/**
 * The launcher's one [AppWidgetHost]: allocates and frees widget ids, binds them, creates the views
 * Hosted widgets are drawn with, and carries configuration-screen results back from the Activity.
 *
 * The host only receives widget updates while listening: MainActivity calls [startListening] in
 * onStart and [stopListening] in onStop.
 *
 * It implements the domain's WidgetHost port here in presentation, not in data, because the same
 * AppWidgetHost instance must create the AppWidgetHostViews the Page draws.
 */
@Singleton
class LauncherWidgetHost @Inject constructor(
    @ApplicationContext private val context: Context,
) : WidgetHost {

    private val appWidgetManager = AppWidgetManager.getInstance(context)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val host = AppWidgetHost(context, HOST_ID)
    private val configureResults = Channel<Boolean>(Channel.CONFLATED)

    fun startListening() {
        // Throws on some systems while the user is locked or the widget service restarts.
        runCatching { host.startListening() }.onFailure { Log.w(TAG, "startListening failed", it) }
    }

    fun stopListening() {
        runCatching { host.stopListening() }
    }

    override fun installedProviders(): List<WidgetProviderInfo> =
        userManager.userProfiles
            .filterNot { runCatching { userManager.isQuietModeEnabled(it) }.getOrDefault(false) }
            .flatMap { user ->
                val serial = userManager.getSerialNumberForUser(user)
                appWidgetManager.getInstalledProvidersForProfile(user)
                    .filter { it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0 }
                    .map { it.toDomain(serial) }
            }

    /**
     * What [provider]'s app offers to show of it: its preview picture, else its preview layout
     * (Android 12+), else its app icon. Null when the widget is gone. Reads resources of another
     * app, so call it off the main thread.
     */
    fun preview(provider: WidgetProvider): WidgetPreview? = runCatching {
        val user = userFor(provider) ?: return null
        val info = appWidgetManager.getInstalledProvidersForProfile(user)
            .firstOrNull { it.provider == provider.component } ?: return null
        val density = context.resources.displayMetrics.densityDpi
        // loadPreviewImage falls back to the icon by itself, which would hide a preview layout.
        val picture = if (info.previewImage != 0) info.loadPreviewImage(context, density) else null
        when {
            picture != null -> WidgetPreview.Picture(picture)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.previewLayout != 0 ->
                WidgetPreview.Layout(provider.packageName, info.previewLayout)
            else -> info.loadIcon(context, density)?.let { WidgetPreview.Picture(it) }
        }
    }.onFailure { Log.w(TAG, "Could not load a widget preview", it) }.getOrNull()

    override fun allocateId(): Int = host.allocateAppWidgetId()

    override fun deleteId(appWidgetId: Int) = host.deleteAppWidgetId(appWidgetId)

    override fun allocatedIds(): Set<Int> = host.appWidgetIds.toSet()

    override fun bindIfAllowed(appWidgetId: Int, provider: WidgetProvider): Boolean {
        val user = userFor(provider) ?: return false
        return runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, user, provider.component, null)
        }.getOrDefault(false)
    }

    override fun isBound(appWidgetId: Int): Boolean = appWidgetManager.getAppWidgetInfo(appWidgetId) != null

    // Whether it declares itself reconfigurable is not asked: Android 8 has no such flag to read.
    override fun canConfigure(appWidgetId: Int): Boolean = providerInfo(appWidgetId)?.configure != null

    /** The system screen asking the user to let this app bind [appWidgetId] to [provider]. */
    fun bindPermissionIntent(appWidgetId: Int, provider: WidgetProvider): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.component)
            .apply { userFor(provider)?.let { putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, it) } }

    /**
     * Opens [appWidgetId]'s configuration screen. The result arrives in the Activity's
     * onActivityResult with [CONFIGURE_REQUEST_CODE], which hands it to [onConfigureResult].
     * False when the screen could not be opened.
     */
    fun startConfigure(activity: Activity, appWidgetId: Int): Boolean = runCatching {
        host.startAppWidgetConfigureActivityForResult(activity, appWidgetId, 0, CONFIGURE_REQUEST_CODE, null)
    }.onFailure { Log.w(TAG, "Could not open widget configuration", it) }.isSuccess

    /** Called from the Activity's onActivityResult. True if [requestCode] was a widget configuration. */
    fun onConfigureResult(requestCode: Int, resultCode: Int): Boolean {
        if (requestCode != CONFIGURE_REQUEST_CODE) return false
        configureResults.trySend(resultCode == Activity.RESULT_OK)
        return true
    }

    /** Configuration-screen results, one per [startConfigure]. */
    val configured: Flow<Boolean> = configureResults.receiveAsFlow()

    /** The provider [appWidgetId] is bound to, or null when it is not bound (its app went away). */
    fun providerInfo(appWidgetId: Int): AppWidgetProviderInfo? = appWidgetManager.getAppWidgetInfo(appWidgetId)

    fun createView(context: Context, appWidgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView =
        host.createView(context, appWidgetId, info)

    /** Tells the widget the size it is drawn at, so it can pick a layout for it. */
    fun updateSize(view: AppWidgetHostView, widthDp: Float, heightDp: Float) {
        if (widthDp <= 0f || heightDp <= 0f) return
        // The size goes to the widget's own app, which may fail; the launcher carries on without it.
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                view.updateAppWidgetSize(Bundle(), listOf(SizeF(widthDp, heightDp)))
            } else {
                val w = widthDp.toInt()
                val h = heightDp.toInt()
                @Suppress("DEPRECATION")
                view.updateAppWidgetSize(null, w, h, w, h)
            }
        }.onFailure { Log.w(TAG, "Could not tell a widget its size", it) }
    }

    private fun userFor(provider: WidgetProvider): UserHandle? = userManager.getUserForSerialNumber(provider.userSerial)

    private fun AppWidgetProviderInfo.toDomain(userSerial: Long): WidgetProviderInfo {
        val pm = context.packageManager
        val density = context.resources.displayMetrics.density
        return WidgetProviderInfo(
            provider = WidgetProvider(provider.packageName, provider.className, userSerial),
            label = loadLabel(pm),
            appLabel = appLabel(),
            minWidthDp = (minWidth / density).toInt(),
            minHeightDp = (minHeight / density).toInt(),
            // This app's own widgets say configuration is optional for the sake of other launchers;
            // here their settings screen still opens when one is added.
            needsConfiguration = configure != null &&
                (provider.packageName == context.packageName || !configurationIsOptional()),
        )
    }

    private fun AppWidgetProviderInfo.appLabel(): String {
        val pm = context.packageManager
        val app = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activityInfo.applicationInfo
        } else {
            runCatching { pm.getApplicationInfo(provider.packageName, 0) }.getOrNull()
        }
        return app?.loadLabel(pm)?.toString() ?: provider.packageName
    }

    private fun AppWidgetProviderInfo.configurationIsOptional(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val optional = AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL or
            AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE
        return widgetFeatures and optional == optional
    }

    private val WidgetProvider.component get() = ComponentName(packageName, className)

    companion object {
        /** Identifies this launcher's widget host to the system; must never change. */
        const val HOST_ID = 1024

        const val CONFIGURE_REQUEST_CODE = 0x5711
        private const val TAG = "LauncherWidgetHost"
    }
}
