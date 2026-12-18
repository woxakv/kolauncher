package io.github.woxakv.koreaderlauncher.presentation.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Log
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.apps.IconPackMapping
import org.xmlpull.v1.XmlPullParser

/** An installed Icon pack, to choose from. */
data class IconPackApp(val packageName: String, val label: String)

/** Whether app icons are drawn in grays. */
val LocalGrayscaleIcons = staticCompositionLocalOf { false }

/** The package name of the chosen Icon pack, or null for the apps' own icons. */
val LocalIconPack = staticCompositionLocalOf<String?> { null }

/** Finds the Icon packs on the device and draws app icons from one. A pack that is gone draws nothing. */
object IconPacks {
    // The intents the ADW, Nova and GO launcher icon packs answer to; Arcticons and most packs answer to several.
    private val actions = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME", "com.gau.go.launcherex.theme")

    fun installed(context: Context): List<IconPackApp> {
        val pm = context.packageManager
        return actions
            .flatMap { pm.queryIntentActivities(Intent(it), 0) }
            .map { it.activityInfo.packageName }
            .distinct()
            .mapNotNull { pkg ->
                runCatching { IconPackApp(pkg, pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()) }.getOrNull()
            }
            .sortedBy { it.label.lowercase() }
    }

    /** [app]'s icon in [pack], or null when the pack is gone or doesn't draw that app. */
    fun icon(context: Context, pack: String, app: AppId, densityDpi: Int): Drawable? = try {
        val loaded = loaded(context, pack)
        val name = loaded.mapping.drawableFor(app)
        val id = name?.let { loaded.resources.getIdentifier(it, "drawable", pack) } ?: 0
        if (id == 0) null else loaded.resources.getDrawableForDensity(id, densityDpi, null)
    } catch (e: PackageManager.NameNotFoundException) {
        forget(pack)
        null
    } catch (e: RuntimeException) {
        Log.w("IconPacks", "Couldn't draw $app from $pack", e)
        null
    }

    private class Loaded(val resources: Resources, val mapping: IconPackMapping)

    private val cache = HashMap<String, Loaded>()

    // Reading a pack's appfilter takes a moment and many icons ask at once, so it is read once.
    @Synchronized
    private fun loaded(context: Context, pack: String): Loaded = cache.getOrPut(pack) {
        val resources = context.packageManager.getResourcesForApplication(pack)
        Loaded(resources, readMapping(resources, pack))
    }

    @Synchronized
    private fun forget(pack: String) {
        cache.remove(pack)
    }

    /** The pack's appfilter, from its compiled `xml` resource or its assets, whichever it ships. */
    private fun readMapping(resources: Resources, pack: String): IconPackMapping {
        val parser = resources.getIdentifier("appfilter", "xml", pack).takeIf { it != 0 }?.let { resources.getXml(it) }
            ?: runCatching {
                android.util.Xml.newPullParser().also {
                    it.setInput(resources.assets.open("appfilter.xml"), null)
                }
            }.getOrNull()
        val entries = mutableListOf<Pair<String, String>>()
        if (parser != null) {
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "item") {
                    val component = parser.getAttributeValue(null, "component")
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (component != null && drawable != null) entries += component to drawable
                }
                event = parser.next()
            }
        }
        return IconPackMapping.of(entries)
    }
}
