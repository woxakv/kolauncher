package io.github.woxakv.koreaderlauncher.app.widget

import androidx.compose.runtime.key
import java.util.Locale
import io.github.woxakv.koreaderlauncher.presentation.widget.WidgetTextLook
import io.github.woxakv.koreaderlauncher.domain.appearance.filesOf
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetTextOverrides
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.currentState
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.GlanceId
import androidx.datastore.preferences.core.Preferences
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
import io.github.woxakv.koreaderlauncher.domain.page.PageSpacing
import io.github.woxakv.koreaderlauncher.domain.page.resolvedFor
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import kotlinx.coroutines.flow.combine
import io.github.woxakv.koreaderlauncher.presentation.widget.WidgetSpacingLook
import io.github.woxakv.koreaderlauncher.domain.appearance.ThemeMode
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetAccent
import io.github.woxakv.koreaderlauncher.presentation.widget.ReadingWidgetTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@EntryPoint
@InstallIn(SingletonComponent::class)
private interface WidgetAppearanceEntryPoint {
    fun appearanceSettings(): AppearanceSettingsRepository
    fun customFonts(): CustomFontStore
    fun launcherSettings(): LauncherSettingsRepository
}

/** The theme and the accent resolved for the widgets, as they change. */
/** What a Reading widget is drawn from. [paperInk] differs whenever the Paper or Ink does, to redraw. */
internal data class WidgetLook(
    val theme: ThemeMode,
    val accent: WidgetAccent,
    val paperInk: String,
    val textScale: Float = 1f,
    val fonts: FontSettings = FontSettings(),
    /** The loaded Custom fonts by id. */
    val typefaces: Map<String, Typeface> = emptyMap(),
    /** The Page's global spacing; a widget's own values replace it. */
    val spacing: PageSpacing = PageSpacing(),
) {
    /** What a widget of [kind] with [overrides] draws its text in. */
    fun textLook(kind: ReadingWidgetKind, overrides: WidgetTextOverrides) = WidgetTextLook(
        typefaces = kind.sizes.keys.mapNotNull { role ->
            fonts.resolve(role, typefaces.keys, overrides.fonts[role])?.let(typefaces::get)?.let { role to it }
        }.toMap(),
        factors = kind.sizes.keys.associateWith { overrides.sizeFactor(kind, it) },
    )
}

/** The loaded Custom fonts, each kept while its file is unchanged so a look compares equal. */
private object WidgetTypefaces {
    private val cached = mutableMapOf<String, Pair<Long, Typeface>>()

    @Synchronized
    fun of(file: File): Typeface? {
        if (!file.exists()) return null
        val modified = file.lastModified()
        cached[file.path]?.takeIf { it.first == modified }?.let { return it.second }
        val loaded = runCatching { Typeface.createFromFile(file) }.getOrNull() ?: return null
        cached[file.path] = modified to loaded
        return loaded
    }
}

private fun looks(context: Context): Flow<WidgetLook> {
    val entry = EntryPointAccessors.fromApplication(context.applicationContext, WidgetAppearanceEntryPoint::class.java)
    return combine(entry.appearanceSettings().appearance, entry.launcherSettings().pageSpacing) { it, spacing ->
        // The drawing code reads the Paper and Ink from here, so set them before anything draws.
        WidgetPaperInk.update(it)
        val typefaces = entry.customFonts().filesOf(it.fonts)
            .mapNotNull { (id, file) -> WidgetTypefaces.of(file)?.let { face -> id to face } }
            .toMap()
        WidgetLook(it.theme, it.widgetAccent, WidgetPaperInk.signature, it.readingTextSize.factor, it.fonts, typefaces, spacing)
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

/** What the placed widget [id] draws its text in now; for bitmaps made before a composition. */
internal suspend fun readingWidgetText(context: Context, id: GlanceId, kind: ReadingWidgetKind): WidgetTextLook {
    val state: Preferences = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)
    return looks(context).first().textLook(kind, state.toTextOverrides())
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
    kind: ReadingWidgetKind,
    content: @Composable (dark: Boolean, accent: Int?) -> Unit,
): Nothing {
    val looks = looks(context)
    val initial = looks.first()

    provideContent {
        val look by looks.collectAsState(initial)
        val (theme, widgetAccent, _, textScale) = look
        val dark = isDark(context, theme)
        val state = currentState<Preferences>()
        val text = look.textLook(kind, state.toTextOverrides())
        val spacing = look.spacing.resolvedFor(state.toWidgetSpacing())
        ReadingWidgetTheme(
            theme,
            widgetAccent,
            dark = dark.takeIf { theme != ThemeMode.FOLLOW_SYSTEM },
            textScale = textScale,
            text = text,
            spacing = WidgetSpacingLook(spacing.externalHorizontalDp, spacing.externalVerticalDp, spacing.gapDp),
        ) {
            // Texts are read as the content is composed, so a change of App language starts it again.
            key(Locale.getDefault().toLanguageTag()) { content(dark, widgetAccent.forTheme(dark)) }
        }
    }
}
