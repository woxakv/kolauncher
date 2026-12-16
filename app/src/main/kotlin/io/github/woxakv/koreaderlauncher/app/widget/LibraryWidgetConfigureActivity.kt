package io.github.woxakv.koreaderlauncher.app.widget

import io.github.woxakv.koreaderlauncher.data.language.AppLocale
import android.content.Context
import io.github.woxakv.koreaderlauncher.presentation.library.LocalAdvancedAppearance
import io.github.woxakv.koreaderlauncher.presentation.library.AdvancedAppearanceSection
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetTextOverrides
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingWidgetKind
import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import kotlinx.coroutines.flow.map
import androidx.compose.runtime.CompositionLocalProvider
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.ViewModel
import androidx.lifecycle.lifecycleScope
import io.github.woxakv.koreaderlauncher.domain.library.GetLibraryNamesUseCase
import io.github.woxakv.koreaderlauncher.domain.library.LibraryNames
import io.github.woxakv.koreaderlauncher.domain.library.LibraryRepository
import io.github.woxakv.koreaderlauncher.presentation.appearance.LauncherTheme
import io.github.woxakv.koreaderlauncher.presentation.appearance.ScreenBackground
import io.github.woxakv.koreaderlauncher.presentation.appearance.ScreenBackgroundKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What a settings screen shows before it is saved; kept across rotation. Null until read. */
class WidgetSettingsDraft : ViewModel() {
    var settings by mutableStateOf<Any?>(null)
    var text by mutableStateOf<WidgetTextOverrides?>(null)
}

/**
 * A Library widget's settings screen, opened by a launcher when the widget is added or
 * reconfigured. Save answers RESULT_OK; leaving any other way answers RESULT_CANCELED, which makes
 * the launcher drop a widget it was adding and changes nothing about a placed one.
 *
 * Each kind of widget says how its settings [S] are kept, shown and drawn.
 */
abstract class LibraryWidgetConfigureActivity<S : Any> : ComponentActivity() {
    @Inject
    lateinit var getLibraryNames: GetLibraryNamesUseCase

    @Inject
    lateinit var library: LibraryRepository

    @Inject
    lateinit var scheduler: WidgetUpdateScheduler

    @Inject
    lateinit var appearanceSettings: AppearanceSettingsRepository

    /** Which Reading widget this configures, for its Advanced Appearance. */
    protected abstract val kind: ReadingWidgetKind

    private val draft: WidgetSettingsDraft by viewModels()

    /** Whether adding this widget checks the Books folder for a first scan; false for a widget that shows no Library. */
    protected open val scansLibrary: Boolean = true

    protected abstract fun read(state: Preferences): S

    protected abstract fun write(state: MutablePreferences, settings: S)

    protected abstract suspend fun redraw(glanceId: GlanceId)

    @Composable
    protected abstract fun SettingsScreen(
        settings: S,
        names: LibraryNames,
        onChange: (S) -> Unit,
        onSave: () -> Unit,
        onCancel: () -> Unit,
        onRescan: () -> Unit,
    )

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(AppLocale.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_CANCELED, result)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val glanceId = GlanceAppWidgetManager(this).getGlanceIdBy(appWidgetId)
        // The widget being added may be the first, with no scan under way to fill the name lists.
        if (savedInstanceState == null && scansLibrary) {
            lifecycleScope.launch {
                if (!library.status.first().scanned) scheduler.requestLibraryRescan()
            }
        }
        if (draft.settings == null) {
            lifecycleScope.launch {
                val state: Preferences = getAppWidgetState(
                    this@LibraryWidgetConfigureActivity,
                    PreferencesGlanceStateDefinition,
                    glanceId,
                )
                draft.settings = read(state)
                draft.text = state.toTextOverrides()
            }
        }
        setContent {
            LauncherTheme {
                ScreenBackground(ScreenBackgroundKind.SOLID) {
                    val names by remember { getLibraryNames().flowOn(Dispatchers.Default) }
                        .collectAsState(LibraryNames())
                    // Only this activity writes the draft, and only with its own settings type.
                    @Suppress("UNCHECKED_CAST")
                    val drafted = draft.settings as S?
                    val fonts by remember { appearanceSettings.appearance.map { it.fonts } }
                        .collectAsState(FontSettings())
                    drafted?.let { settings ->
                        val text = draft.text ?: WidgetTextOverrides()
                        CompositionLocalProvider(
                            LocalAdvancedAppearance provides { AdvancedAppearanceSection(kind, text, fonts) { draft.text = it } },
                        ) {
                            SettingsScreen(
                                settings = settings,
                                names = names,
                                onChange = { draft.settings = it },
                                onSave = { save(glanceId, settings, result) },
                                onCancel = ::finish,
                                onRescan = scheduler::requestLibraryRescan,
                            )
                        }
                    }
                }
            }
        }
    }

    /** Stores the settings and redraws the widget now, not at the next scheduled refresh. */
    private fun save(glanceId: GlanceId, settings: S, result: Intent) {
        lifecycleScope.launch {
            updateAppWidgetState(this@LibraryWidgetConfigureActivity, glanceId) {
                write(it, settings)
                draft.text?.let(it::putTextOverrides)
            }
            // The settings are stored either way; a failed redraw is made good by the next one.
            runCatching { redraw(glanceId) }
                .onFailure { Log.w("WidgetConfigure", "Could not redraw the widget", it) }
            setResult(RESULT_OK, result)
            finish()
        }
    }
}
