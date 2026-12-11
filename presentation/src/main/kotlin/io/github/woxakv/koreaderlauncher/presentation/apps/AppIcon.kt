package io.github.woxakv.koreaderlauncher.presentation.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.UserManager
import android.util.Log
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val APP_ICON_SIZE = 32.dp

/** Recently drawn icons, so scrolling the drawer back and forth doesn't reload them. */
private val iconCache = LruCache<Pair<AppId, Int>, ImageBitmap>(200)

/**
 * [app]'s icon, with the work or Private Space badge where it has one. Takes its space while
 * loading, and stays blank if the app is gone, so names stay lined up.
 */
@Composable
fun AppIcon(app: AppId, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { APP_ICON_SIZE.roundToPx() }
    val icon by produceState(iconCache.get(app to sizePx), app, sizePx) {
        value = iconCache.get(app to sizePx)
            ?: withContext(Dispatchers.IO) { loadIcon(context, app, sizePx) }
                ?.also { iconCache.put(app to sizePx, it) }
    }
    Box(modifier.size(APP_ICON_SIZE)) {
        icon?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.size(APP_ICON_SIZE)) }
    }
}

/** This launcher's own icon, which LauncherApps doesn't list. */
@Composable
fun OwnAppIcon(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { APP_ICON_SIZE.roundToPx() }
    val icon = remember(context, sizePx) {
        val drawable = context.packageManager.getApplicationIcon(context.applicationInfo)
        drawable.toIconBitmap(sizePx)
    }
    Image(bitmap = icon, contentDescription = null, modifier = modifier.size(APP_ICON_SIZE))
}

private fun Drawable.toIconBitmap(sizePx: Int): ImageBitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    setBounds(0, 0, sizePx, sizePx)
    draw(Canvas(bitmap))
    return bitmap.asImageBitmap()
}

private fun loadIcon(context: Context, app: AppId, sizePx: Int): ImageBitmap? = try {
    val user = context.getSystemService(UserManager::class.java).getUserForSerialNumber(app.userSerial)
    val intent = Intent().setComponent(ComponentName(app.packageName, app.activityName))
    val activity = user?.let { context.getSystemService(LauncherApps::class.java).resolveActivity(intent, it) }
    activity?.getBadgedIcon(context.resources.displayMetrics.densityDpi)?.toIconBitmap(sizePx)
} catch (e: RuntimeException) {
    Log.w("AppIcon", "Couldn't load the icon of ${app.packageName}", e)
    null
}
