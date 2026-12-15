package io.github.woxakv.koreaderlauncher.app.widget

import io.github.woxakv.koreaderlauncher.presentation.widget.WidgetPaperInk
import android.content.Context
import android.content.res.Configuration
import android.graphics.Typeface
import java.io.File
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFontStore
import io.github.woxakv.koreaderlauncher.domain.appearance.ThemeMode
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetAccent
import io.github.woxakv.koreaderlauncher.presentation.widget.ReadingWidgetTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** What a Reading widget says before there is anything to show. */
internal const val SETUP_MESSAGE = "Open KoLauncher to set up"

@EntryPoint
@InstallIn(SingletonComponent::class)
private interface WidgetAppearanceEntryPoint {
    fun appearanceSettings(): AppearanceSettingsRepository
    fun customFonts(): CustomFontStore
}

/** The theme and the accent resolved for the widgets, as they change. */
/** What a Reading widget is drawn from. [paperInk] differs whenever the Paper or Ink does, to redraw. */
internal data class WidgetLook(
    val theme: ThemeMode,
    val accent: WidgetAccent,
    val paperInk: String,
    val textScale: Float = 1f,
    /** The Custom font, or null for the system font. */
    val typeface: Typeface? = null,
)

/** The loaded Custom font, kept while the file is unchanged so a look compares equal. */
private object WidgetTypefaces {
    private var path: String? = null
    private var modified = 0L
    private var cached: Typeface? = null

    @Synchronized
    fun of(file: File?): Typeface? {
        if (file == null || !file.exists()) return null
        if (file.path == path && file.lastModified() == modified && cached != null) return cached
        val loaded = runCatching { Typeface.createFromFile(file) }.getOrNull()
        path = file.path
        modified = file.lastModified()
        cached = loaded
        return loaded
    }
}

private fun looks(context: Context): Flow<WidgetLook> {
    val entry = EntryPointAccessors.fromApplication(context.applicationContext, WidgetAppearanceEntryPoint::class.java)
    return entry.appearanceSettings().appearance.map {
        // The drawing code reads the Paper and Ink from here, so set them before anything draws.
        WidgetPaperInk.update(it)
        val typeface = it.customFontName?.let { WidgetTypefaces.of(entry.customFonts().storedFontFile()) }
        WidgetLook(it.theme, it.widgetAccent, WidgetPaperInk.signature, it.readingTextSize.factor, typeface)
    }
}

private fun isDark(context: Context, theme: ThemeMode): Boolean {
    val systemDark = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
        Configuration.UI_MODE_NIGHT_YES
    return theme == ThemeMode.DARK || (theme == ThemeMode.FOLLOW_SYSTEM && systemDark)
}

/** Whether a Reading widget is drawn dark now, for bitmaps made before there is a composition. */
internal suspend fun readingWidgetDark(context: Context): Boolean = isDark(context, looks(context).first().theme)

/** The Reading text size factor a Reading widget is drawn with now; for bitmaps made before a composition. */
internal suspend fun readingWidgetTextScale(context: Context): Float = looks(context).first().textScale

/** The accent (0xRRGGBB) a Reading widget is drawn with now, or null; for bitmaps made before a composition. */
internal suspend fun readingWidgetAccent(context: Context): Int? {
    val (theme, accent) = looks(context).first()
    return accent.forTheme(isDark(context, theme))
}

/**
 * [provideContent] in the launcher's theme. The theme is collected inside the composition, so a
 * widget whose Glance session is still alive restyles without being provided again. [content]'s
 * arguments say whether the widget is being drawn dark and with which accent (0xRRGGBB, or null for
 * none), for the parts drawn as bitmaps. The accent is read the same way, so changing the Accent
 * restyles a live session too.
 */
internal suspend fun GlanceAppWidget.provideReadingContent(
    context: Context,
    content: @Composable (dark: Boolean, accent: Int?) -> Unit,
): Nothing {
    val looks = looks(context)
    val initial = looks.first()

    provideContent {
        val look by looks.collectAsState(initial)
        val (theme, widgetAccent, _, textScale, typeface) = look
        val dark = isDark(context, theme)
        ReadingWidgetTheme(
            theme,
            widgetAccent,
            dark = dark.takeIf { theme != ThemeMode.FOLLOW_SYSTEM },
            textScale = textScale,
            typeface = typeface,
        ) {
            content(dark, widgetAccent.forTheme(dark))
        }
    }
}
