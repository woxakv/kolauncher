package io.github.woxakv.koreaderlauncher.app

import android.os.Build
import io.github.woxakv.koreaderlauncher.domain.language.AppLanguageRepository
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import io.github.woxakv.koreaderlauncher.data.language.AppLocale
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import androidx.compose.runtime.CompositionLocalProvider
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindings
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindingsRepository
import io.github.woxakv.koreaderlauncher.presentation.volumekeys.LocalVolumeKeys
import io.github.woxakv.koreaderlauncher.presentation.volumekeys.VolumeKeyDispatcher
import io.github.woxakv.koreaderlauncher.presentation.volumekeys.VolumeKeyRegistry
import androidx.lifecycle.lifecycleScope
import io.github.woxakv.koreaderlauncher.app.widget.WidgetAccentSync
import io.github.woxakv.koreaderlauncher.domain.appearance.RotateBackgroundImageUseCase
import io.github.woxakv.koreaderlauncher.domain.scheduler.RefreshReadingWidgetsOnReturnHomeUseCase
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.compositionContext
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.presentation.appearance.LauncherTheme
import io.github.woxakv.koreaderlauncher.presentation.apps.LocalGrayscaleIcons
import io.github.woxakv.koreaderlauncher.presentation.apps.LocalIconPack
import io.github.woxakv.koreaderlauncher.presentation.settings.SettingsViewModel
import io.github.woxakv.koreaderlauncher.presentation.appearance.ReduceAnimationsDurationScale
import io.github.woxakv.koreaderlauncher.presentation.hostedwidget.LauncherWidgetHost
import io.github.woxakv.koreaderlauncher.presentation.navigation.AppDestinations
import io.github.woxakv.koreaderlauncher.presentation.navigation.AppNavHost
import io.github.woxakv.koreaderlauncher.presentation.navigation.NavigationRequest
import io.github.woxakv.koreaderlauncher.presentation.navigation.destinationForIntent
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var widgetHost: LauncherWidgetHost

    @Inject
    lateinit var refreshOnReturnHome: RefreshReadingWidgetsOnReturnHomeUseCase

    @Inject
    lateinit var rotateBackground: RotateBackgroundImageUseCase

    @Inject
    lateinit var widgetAccentSync: WidgetAccentSync

    /**
     * The latest Intent's navigation request. This Activity is the singleTask
     * home activity, so every Home press and every Reading widget tap arrives
     * here (through [onNewIntent] once it is alive). Compose state so the
     * composition sees each new request.
     */
    private val navigationRequestState = mutableStateOf<NavigationRequest?>(null)
    private var nextRequestId = 0L

    @Inject
    lateinit var launcherSettings: LauncherSettingsRepository

    @Inject
    lateinit var appearanceSettings: AppearanceSettingsRepository

    @Inject
    lateinit var appLanguage: AppLanguageRepository

    @Inject
    lateinit var gestureBindings: GestureBindingsRepository

    private val volumeKeyRegistry = VolumeKeyRegistry()

    @Volatile
    private var currentGestures = GestureBindings()
    private val volumeKeys = VolumeKeyDispatcher(volumeKeyRegistry) { currentGestures }

    /** Read in onResume: the user may have changed it in developer options meanwhile. */
    private var systemAnimationScale = 1f
    private val animationScale = ReduceAnimationsDurationScale { systemAnimationScale }

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(AppLocale.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // On recreation the NavController restores its own back stack; replaying
        // the launch Intent would drag the user back to wherever it pointed.
        if (savedInstanceState == null) request(intent)
        applyStatusBarSetting()
        applyReduceAnimationsSetting()
        redrawOnAppLanguageChange()
        lifecycleScope.launch { gestureBindings.bindings.collect { currentGestures = it } }
        setContent {
            CompositionLocalProvider(
                LocalVolumeKeys provides volumeKeyRegistry,
            ) {
            LauncherTheme {
                val viewModel: AppStartViewModel = hiltViewModel()
                val startDestination by viewModel.startDestination.collectAsState()
                val settingsViewModel = hiltViewModel<SettingsViewModel>()
                val iconPack by settingsViewModel.iconPack.collectAsState()
                val grayscaleIcons by settingsViewModel.grayscaleIcons.collectAsState()

                // A brief blank frame while the storage grant resolves,
                // rather than flashing the wrong start destination.
                startDestination?.let { destination ->
                  CompositionLocalProvider(LocalIconPack provides iconPack, LocalGrayscaleIcons provides grayscaleIcons) {
                    AppNavHost(
                        startDestination = destination,
                        navigationRequest = navigationRequestState.value,
                        onOpenBook = { path, contentUri ->
                            startActivity(OpenBookActivity.intentFor(this@MainActivity, path, contentUri))
                        },
                        onShareBook = ::shareBook,
                    )
                  }
                }
            }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        volumeKeys.handle(window, event) || super.dispatchKeyEvent(event)

    /** Hands the book file to another app, for reading only. */
    private fun shareBook(contentUri: String, title: String) {
        val uri = Uri.parse(contentUri)
        val send = Intent(Intent.ACTION_SEND)
            .setType(contentResolver.getType(uri) ?: "application/octet-stream")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_TITLE, title)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(Intent.createChooser(send, "Share $title").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }

    /**
     * Shows or hides the status bar as the user set it. Re-applied on every resume: other apps
     * and the system can bring the bar back while the launcher is away. When hidden, a swipe from
     * the top edge reveals it briefly.
     */
    private fun applyStatusBarSetting() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launcherSettings.showStatusBar.collect { show ->
                    if (show) {
                        controller.show(WindowInsetsCompat.Type.statusBars())
                    } else {
                        controller.hide(WindowInsetsCompat.Type.statusBars())
                    }
                }
            }
        }
    }

    /**
     * Runs every Compose animation in this window, dialogs and popups included, at
     * [animationScale]: setContent picks up the decor view's composition context, so the
     * recomposer installed here carries the scale into every animation's coroutine context.
     */
    private fun applyReduceAnimationsSetting() {
        window.decorView.compositionContext =
            window.decorView.createLifecycleAwareWindowRecomposer(animationScale, lifecycle)
        lifecycleScope.launch {
            appearanceSettings.appearance.collect { animationScale.reduceAnimations = it.reduceAnimations }
        }
    }

    /** Android 13 and later recreate the activity themselves. */
    private fun redrawOnAppLanguageChange() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
        lifecycleScope.launch { appLanguage.language.distinctUntilChanged().drop(1).collect { recreate() } }
    }

    override fun onResume() {
        super.onResume()
        systemAnimationScale = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    override fun onStart() {
        super.onStart()
        widgetHost.startListening()
        syncWidgetAccent()
        refreshReadingWidgetsOnReturnHome()
        rotateBackgroundImage()
    }

    /** Opening the app is when a new wallpaper colour reaches the Reading widgets' Accent. */
    private fun syncWidgetAccent() {
        lifecycleScope.launch {
            runCatching { widgetAccentSync.sync() }
                .onFailure { Log.w("KoreaderLauncher", "Reading widget Accent sync failed", it) }
        }
    }

    /**
     * Every return to the home screen (closing KOReader, a Home press from another app) passes
     * through onStart, so closing a book and pressing Home shows current progress. Throttled in
     * the use case; the schedule and tap-to-refresh run regardless.
     */
    private fun refreshReadingWidgetsOnReturnHome() {
        lifecycleScope.launch {
            runCatching { refreshOnReturnHome() }
                .onFailure { Log.w("KoreaderLauncher", "Return-home Reading widget refresh failed", it) }
        }
    }

    /** Each time the launcher comes to the front: the Rotation moves the picture on if its interval has passed. */
    private fun rotateBackgroundImage() {
        lifecycleScope.launch {
            runCatching { rotateBackground() }
                .onFailure { Log.w("KoreaderLauncher", "Background Rotation failed", it) }
        }
    }

    override fun onStop() {
        super.onStop()
        widgetHost.stopListening()
    }

    /**
     * Hosted widget configuration screens are started with
     * AppWidgetHost.startAppWidgetConfigureActivityForResult, whose result only arrives here.
     */
    @Deprecated("Only for AppWidgetHost configuration results")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (!widgetHost.onConfigureResult(requestCode, resultCode)) {
            super.onActivityResult(requestCode, resultCode, data)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        request(intent)
    }

    /**
     * A Home press has no [EXTRA_DESTINATION], so it resolves to the Page and
     * clears whatever an earlier widget tap opened.
     */
    private fun request(intent: Intent?) {
        val destination = destinationForIntent(intent?.getStringExtra(EXTRA_DESTINATION))
        val word = intent?.getStringExtra(EXTRA_WORD)
        navigationRequestState.value = NavigationRequest(
            destination,
            nextRequestId++,
            word,
            intent?.getStringExtra(EXTRA_STACK_BY),
            intent?.getStringExtra(EXTRA_STACK_KEY),
        )
    }

    companion object {
        /**
         * Intent extra naming the destination to open on top of the Page.
         * Honoured only once onboarding is done; see destinationForIntent.
         */
        const val EXTRA_DESTINATION = "destination"

        /** Intent extra naming the word whose detail page to open in the Vocabulary section. */
        const val EXTRA_WORD = "word"

        /** Intent extras naming the Library Stack to open: a GroupBy name and the Stack's key. */
        const val EXTRA_STACK_BY = "stack_by"
        const val EXTRA_STACK_KEY = "stack_key"

        /** Intent that opens the Library tab inside the Stack with [key] of the Library grouped [by]. */
        fun libraryStackIntent(context: Context, by: String, key: String): Intent =
            destinationIntent(context, AppDestinations.LIBRARY)
                .putExtra(EXTRA_STACK_BY, by)
                .putExtra(EXTRA_STACK_KEY, key)
                // Extras alone don't make PendingIntents distinct, so each Stack has its own data.
                .setData(Uri.fromParts(AppDestinations.LIBRARY, "$by/$key", null))

        /** Intent that opens the app directly on the Stats screen. */
        fun statsIntent(context: Context): Intent = destinationIntent(context, AppDestinations.STATS)

        /** Intent that opens the Vocabulary section, on [word]'s detail page if one is given. */
        fun vocabularyIntent(context: Context, word: String? = null): Intent {
            val intent = destinationIntent(context, AppDestinations.VOCABULARY)
            // Extras alone don't make PendingIntents distinct, so each target has its own data.
            intent.data = Uri.fromParts(AppDestinations.VOCABULARY, word.orEmpty(), null)
            return if (word == null) intent else intent.putExtra(EXTRA_WORD, word)
        }

        /** Intent that opens the step where the KOReader and Books folders are granted. */
        fun readingSourcesIntent(context: Context): Intent =
            destinationIntent(context, AppDestinations.READING_SOURCES)
                .setData(Uri.fromParts(AppDestinations.SETTINGS, "sources", null))

        private fun destinationIntent(context: Context, destination: String): Intent =
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_DESTINATION, destination)
                // NEW_TASK is required because these Intents are always
                // started from outside an Activity context (a widget's
                // PendingIntent). CLEAR_TOP makes sure an already-running
                // MainActivity receives the Intent in onNewIntent.
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
