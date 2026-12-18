package io.github.woxakv.koreaderlauncher.presentation.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val APP_ICON_SIZE = 32.dp

/** Recently drawn icons, so scrolling the drawer back and forth doesn't reload them. */
private data class IconKey(val app: AppId, val pack: String?, val sizePx: Int, val gray: Boolean)

private val iconCache = LruCache<IconKey, ImageBitmap>(200)

/**
 * [app]'s icon, with the work or Private Space badge where it has one. Takes its space while
 * loading, and stays blank if the app is gone, so names stay lined up.
 */
@Composable
fun AppIcon(app: AppId, modifier: Modifier = Modifier, size: Dp = APP_ICON_SIZE) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { size.roundToPx() }
    val pack = LocalIconPack.current
    val gray = LocalGrayscaleIcons.current
    val key = IconKey(app, pack, sizePx, gray)
    val icon by produceState(iconCache.get(key), key) {
        value = iconCache.get(key)
            ?: withContext(Dispatchers.IO) { loadIcon(context, app, pack, sizePx, gray) }
                ?.also { iconCache.put(key, it) }
    }
    Box(modifier.size(size)) {
        icon?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.size(size)) }
    }
}

/** This launcher's own icon, which LauncherApps doesn't list. */
@Composable
fun OwnAppIcon(modifier: Modifier = Modifier, size: Dp = APP_ICON_SIZE) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { size.roundToPx() }
    val gray = LocalGrayscaleIcons.current
    val icon = remember(context, sizePx, gray) {
        val drawable = context.packageManager.getApplicationIcon(context.applicationInfo)
        drawable.toIconBitmap(sizePx, gray)
    }
    Image(bitmap = icon, contentDescription = null, modifier = modifier.size(size))
}

/** Every app icon is drawn through this, so grays are applied here, in one place. */
private fun Drawable.toIconBitmap(sizePx: Int, gray: Boolean = false): ImageBitmap {
    if (gray) colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    setBounds(0, 0, sizePx, sizePx)
    draw(Canvas(bitmap))
    return bitmap.asImageBitmap()
}

private fun loadIcon(context: Context, app: AppId, pack: String?, sizePx: Int, gray: Boolean): ImageBitmap? =
    pack?.let { IconPacks.icon(context, it, app, context.resources.displayMetrics.densityDpi)?.toIconBitmap(sizePx, gray) }
        ?: loadOwnIcon(context, app, sizePx, gray)

private fun loadOwnIcon(context: Context, app: AppId, sizePx: Int, gray: Boolean): ImageBitmap? = try {
    val user = context.getSystemService(UserManager::class.java).getUserForSerialNumber(app.userSerial)
    val intent = Intent().setComponent(ComponentName(app.packageName, app.activityName))
    val activity = user?.let { context.getSystemService(LauncherApps::class.java).resolveActivity(intent, it) }
    activity?.getBadgedIcon(context.resources.displayMetrics.densityDpi)?.toIconBitmap(sizePx, gray)
} catch (e: RuntimeException) {
    Log.w("AppIcon", "Couldn't load the icon of ${app.packageName}", e)
    null
}
