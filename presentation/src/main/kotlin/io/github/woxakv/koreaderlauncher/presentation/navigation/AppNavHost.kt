package io.github.woxakv.koreaderlauncher.presentation.navigation

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoDarkTheme
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalReduceAnimations
import io.github.woxakv.koreaderlauncher.presentation.appearance.ScreenBackground
import io.github.woxakv.koreaderlauncher.presentation.appearance.ScreenBackgroundKind
import io.github.woxakv.koreaderlauncher.presentation.drawer.AppDrawerEvent
import io.github.woxakv.koreaderlauncher.presentation.drawer.AppDrawerScreen
import io.github.woxakv.koreaderlauncher.presentation.drawer.AppDrawerViewModel
import io.github.woxakv.koreaderlauncher.presentation.drawer.DrawerScreen
import io.github.woxakv.koreaderlauncher.presentation.drawer.HiddenAppsScreen
import io.github.woxakv.koreaderlauncher.presentation.drawer.HiddenAppsViewModel
import io.github.woxakv.koreaderlauncher.presentation.onboarding.OnboardingScreen
import io.github.woxakv.koreaderlauncher.presentation.onboarding.OnboardingViewModel
import io.github.woxakv.koreaderlauncher.presentation.page.PageScreen
import io.github.woxakv.koreaderlauncher.presentation.page.PageGesturesViewModel
import io.github.woxakv.koreaderlauncher.presentation.page.onVerticalSwipes
import io.github.woxakv.koreaderlauncher.presentation.settings.AppearanceSettingsRoute
import io.github.woxakv.koreaderlauncher.presentation.settings.LanguageSettingsRoute
import io.github.woxakv.koreaderlauncher.presentation.settings.GestureSettingsSection
import io.github.woxakv.koreaderlauncher.presentation.settings.PageSettingsSection
import io.github.woxakv.koreaderlauncher.presentation.settings.PageSettingsViewModel
import io.github.woxakv.koreaderlauncher.presentation.settings.NavBarSettingsSection
import io.github.woxakv.koreaderlauncher.presentation.settings.PagesSettingsSection
import io.github.woxakv.koreaderlauncher.presentation.settings.PagesSettingsViewModel
import io.github.woxakv.koreaderlauncher.presentation.settings.SettingsScreen
import io.github.woxakv.koreaderlauncher.presentation.settings.AboutSection
import io.github.woxakv.koreaderlauncher.presentation.settings.BackupSettingsRoute
import io.github.woxakv.koreaderlauncher.presentation.settings.HowToUseSection
import io.github.woxakv.koreaderlauncher.presentation.settings.AppDrawerSettings
import io.github.woxakv.koreaderlauncher.presentation.settings.ReadingSourcesSettings
import io.github.woxakv.koreaderlauncher.presentation.settings.SettingsSection
import io.github.woxakv.koreaderlauncher.presentation.settings.SettingsSubPage
import io.github.woxakv.koreaderlauncher.presentation.settings.SettingsViewModel
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.presentation.library.LibraryScreen
import io.github.woxakv.koreaderlauncher.domain.page.PageTurn
import io.github.woxakv.koreaderlauncher.presentation.library.LibraryViewModel
import io.github.woxakv.koreaderlauncher.presentation.library.ReceiveBookDialog
import io.github.woxakv.koreaderlauncher.presentation.library.ReceiveBookViewModel
import io.github.woxakv.koreaderlauncher.presentation.stats.StatsScreen
import io.github.woxakv.koreaderlauncher.presentation.stats.StatsViewModel
import io.github.woxakv.koreaderlauncher.presentation.vocabulary.VocabularyDeckScreen
import io.github.woxakv.koreaderlauncher.presentation.vocabulary.VocabularyReviewScreen
import io.github.woxakv.koreaderlauncher.presentation.vocabulary.VocabularyViewModel
import io.github.woxakv.koreaderlauncher.presentation.vocabulary.VocabularyWordDetailScreen

object AppDestinations {
    const val ONBOARDING = "onboarding"

    /** The home screen. The bottom of the back stack once onboarding is done. */
    const val PAGE = "page"
    const val DRAWER = "drawer"
    const val SETTINGS = "settings"
    const val HIDDEN_APPS = "hidden_apps"
    const val STATS = "stats"
    const val VOCABULARY = "vocabulary"
    const val LIBRARY = "library"

    /** The Settings sub-page where folder access is granted. */
    const val READING_SOURCES = "settings/sources"
}

/**
 * [startDestination] is ONBOARDING or PAGE. [navigationRequest] is the latest
 * Intent delivered to MainActivity (a Home press or a Reading widget tap); it
 * is ignored while onboarding is still showing.
 */
@Composable
fun AppNavHost(
    startDestination: String,
    navigationRequest: NavigationRequest?,
    modifier: Modifier = Modifier,
    onOpenBook: (path: String, contentUri: String) -> Unit = { _, _ -> },
    onShareBook: (contentUri: String, title: String) -> Unit = { _, _ -> },
) {
    val navController = rememberNavController()
    val transitions = screenTransitions(reduceAnimations = LocalReduceAnimations.current)
    // The word a widget tap asked for, until the Vocabulary screen has taken it.
    var wordToOpen by remember { mutableStateOf<String?>(null) }
    // The Stack a widget tap asked for, until the Library tab has taken it.
    var stackToOpen by remember { mutableStateOf<Pair<GroupBy, String>?>(null) }
    // Counts Home presses, so the Page can close the dialogs it has open.
    var homePresses by remember { mutableStateOf(0) }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { transitions.enter },
        exitTransition = { transitions.exit },
        popEnterTransition = { transitions.enter },
        popExitTransition = { transitions.exit },
        modifier = modifier.fillMaxSize(),
    ) {
        screenComposable(AppDestinations.ONBOARDING, ScreenBackgroundKind.SOLID) {
            val viewModel: OnboardingViewModel = hiltViewModel()
            val state by viewModel.state.collectAsState()
            val isDefaultLauncher by viewModel.isDefaultLauncher.collectAsState()
            val einkPresetSelected by viewModel.einkPresetSelected.collectAsState()

            OnboardingScreen(
                state = state,
                isDefaultLauncher = isDefaultLauncher,
                einkPresetSelected = einkPresetSelected,
                onEinkPresetSelectedChange = viewModel::onEinkPresetSelectedChange,
                onTreeSelected = viewModel::onTreeSelected,
                onResumed = viewModel::onResumed,
                onContinue = {
                    viewModel.onContinue {
                        navController.navigate(AppDestinations.PAGE) {
                            popUpTo(AppDestinations.ONBOARDING) { inclusive = true }
                        }
                    }
                },
            )
        }

        screenComposable(AppDestinations.PAGE, ScreenBackgroundKind.HOME) {
            val gestures: PageGesturesViewModel = hiltViewModel()
            val openDrawer: () -> Unit = remember(navController, gestures) {
                {
                    gestures.onDrawerOpened()
                    navController.navigate(AppDestinations.DRAWER) { launchSingleTop = true }
                }
            }
            val koreaderAccess: KoreaderAccessViewModel = hiltViewModel()
            LaunchedEffect(Unit) { koreaderAccess.refresh() }
            val koreaderGranted by koreaderAccess.granted.collectAsState()
            val booksAccess: BooksAccessViewModel = hiltViewModel()
            LaunchedEffect(Unit) { booksAccess.refresh() }
            val booksGranted by booksAccess.granted.collectAsState()
            val swipePastEdge: (PageTurn) -> Unit = remember(navController, gestures) {
                { turn -> gestures.onSwipePastEdge(turn) { tab -> navController.openTab(HubTab.valueOf(tab.name)) } }
            }
            HubScaffold(HubTab.HOME, navController::openTab, showTabs = !koreaderGranted.needsKoreaderFolder()) {
            PageScreen(
                homePresses = homePresses,
                onOpenSettings = {
                    navController.navigate(AppDestinations.SETTINGS) { launchSingleTop = true }
                },
                onOpenPageSettings = {
                    navController.navigate(SettingsSection.PAGES.route) { launchSingleTop = true }
                },
                modifier = Modifier.onVerticalSwipes(
                    upLabel = stringResource(R.string.open_app_drawer),
                    onSwipeUp = openDrawer,
                    downLabel = stringResource(R.string.swipe_down_action),
                    onSwipeDown = gestures::onSwipeDown,
                ),
                onSwipePastEdge = swipePastEdge,
                onOpenLibrary = if (booksGranted == true) ({ navController.openTab(HubTab.LIBRARY) }) else null,
                onDoubleTap = gestures::onDoubleTap,
            )
            }
        }

        screenComposable(AppDestinations.DRAWER, ScreenBackgroundKind.DRAWER) {
            val viewModel: AppDrawerViewModel = hiltViewModel()
            val query by viewModel.query.collectAsState()
            val state by viewModel.state.collectAsState()

            LaunchedEffect(viewModel) {
                viewModel.events.collect { event ->
                    when (event) {
                        AppDrawerEvent.Close -> navController.popBackStack(AppDestinations.PAGE, inclusive = false)
                        is AppDrawerEvent.OpenScreen -> navController.navigate(event.screen.route) {
                            popUpTo(AppDestinations.PAGE)
                            launchSingleTop = true
                        }
                    }
                }
            }

            AppDrawerScreen(
                query = query,
                state = state,
                onQueryChange = viewModel::onQueryChange,
                onSubmit = viewModel::onSearchSubmitted,
                onEntrySelected = viewModel::onEntrySelected,
                onAppInfo = viewModel::onAppInfo,
                onUninstall = viewModel::onUninstall,
                onHide = viewModel::onHide,
                onRename = viewModel::onRename,
                onTogglePaused = viewModel::onTogglePaused,
                onUnpin = viewModel::onUnpin,
                onTabSelected = viewModel::onTabSelected,
            )
        }

        screenComposable(AppDestinations.SETTINGS, ScreenBackgroundKind.SOLID) {
            val viewModel: SettingsViewModel = hiltViewModel()
            val state by viewModel.state.collectAsState()
            // A grant made on the Reading sources sub-page must clear the prompt here.
            LaunchedEffect(viewModel) { viewModel.refreshGrants() }

            HubScaffold(HubTab.SETTINGS, navController::openTab, showTabs = state.hasKoreaderFolder()) {
                SettingsScreen(
                    state = state,
                    onOpenSection = { section ->
                        navController.navigate(section.route) { launchSingleTop = true }
                    },
                )
            }
        }

        SettingsSection.entries.forEach { section ->
            screenComposable(section.route, ScreenBackgroundKind.SOLID) {
                val settings: SettingsViewModel = hiltViewModel()
                val grants by settings.state.collectAsState()
                HubScaffold(HubTab.SETTINGS, navController::openTab, showTabs = grants.hasKoreaderFolder()) {
                    SettingsSubPage(onBack = { navController.popBackStack() }) {
                        SettingsSectionContent(section, navController)
                    }
                }
            }
        }

        screenComposable(AppDestinations.HIDDEN_APPS, ScreenBackgroundKind.SOLID) {
            val viewModel: HiddenAppsViewModel = hiltViewModel()
            val query by viewModel.query.collectAsState()
            val state by viewModel.state.collectAsState()

            HiddenAppsScreen(
                query = query,
                state = state,
                onQueryChange = viewModel::onQueryChange,
                onUnhide = viewModel::onUnhide,
            )
        }

        screenComposable(AppDestinations.LIBRARY, ScreenBackgroundKind.SOLID) {
            val viewModel: LibraryViewModel = hiltViewModel()
            val state by viewModel.state.collectAsState()
            val booksAccess: BooksAccessViewModel = hiltViewModel()
            LaunchedEffect(Unit) { booksAccess.refresh() }
            LaunchedEffect(stackToOpen) {
                stackToOpen?.let { (by, key) ->
                    viewModel.onOpenStackFrom(by, key)
                    stackToOpen = null
                }
            }
            val koreaderAccess: KoreaderAccessViewModel = hiltViewModel()
            LaunchedEffect(Unit) { koreaderAccess.refresh() }
            val koreaderGranted by koreaderAccess.granted.collectAsState()
            var receiving by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }

            HubScaffold(HubTab.LIBRARY, navController::openTab, showTabs = !koreaderGranted.needsKoreaderFolder()) {
                LibraryScreen(
                    state = state,
                    onQueryChange = viewModel::onQueryChange,
                    onSortChange = viewModel::onSortChange,
                    onGroupByChange = viewModel::onGroupByChange,
                    onOpenStack = viewModel::onOpenStack,
                    onBack = viewModel::onBack,
                    onOpenBook = { onOpenBook(it.path, it.contentUri) },
                    onShareBook = { onShareBook(it.contentUri, it.displayTitle) },
                    onReceive = { receiving = true },
                )
                if (receiving) {
                    val receive: ReceiveBookViewModel = hiltViewModel()
                    ReceiveBookDialog(
                        receive,
                        onDismiss = { receiving = false },
                        onOpenSources = { navController.navigate(AppDestinations.READING_SOURCES) { launchSingleTop = true } },
                    )
                }
            }
        }

        screenComposable(AppDestinations.STATS, ScreenBackgroundKind.SOLID) {
            val viewModel: StatsViewModel = hiltViewModel()
            val dark = LocalKoDarkTheme.current
            // The Paper and Ink are part of the key: the heatmap's grays are drawn from them.
            val background = MaterialTheme.colorScheme.background
            LaunchedEffect(dark, background) { viewModel.onDarkThemeChanged(dark) }
            LaunchedEffect(Unit) { viewModel.refresh() }
            val summary by viewModel.summary.collectAsState()
            val buckets by viewModel.buckets.collectAsState()
            val granularity by viewModel.granularity.collectAsState()
            val heatmapBitmap by viewModel.heatmapBitmap.collectAsState()
            val heatmapMetric by viewModel.heatmapMetric.collectAsState()
            val access: KoreaderAccessViewModel = hiltViewModel()
            LaunchedEffect(Unit) { access.refresh() }
            val koreaderGranted by access.granted.collectAsState()

            HubScaffold(HubTab.STATS, navController::openTab, showTabs = !koreaderGranted.needsKoreaderFolder()) {
                if (koreaderGranted.needsKoreaderFolder()) KoreaderFolderNeeded() else StatsScreen(
                    summary = summary,
                    buckets = buckets,
                    granularity = granularity,
                    heatmapBitmap = heatmapBitmap,
                    heatmapMetric = heatmapMetric,
                    onGranularitySelected = viewModel::onGranularitySelected,
                    onHeatmapMetricSelected = viewModel::onHeatmapMetricSelected,
                    onRefresh = viewModel::forceRefresh,
                )
            }
        }

        screenComposable(AppDestinations.VOCABULARY, ScreenBackgroundKind.SOLID) {
            val viewModel: VocabularyViewModel = hiltViewModel()
            LaunchedEffect(Unit) { viewModel.refresh() }
            LaunchedEffect(wordToOpen) {
                wordToOpen?.let {
                    viewModel.openWord(it)
                    wordToOpen = null
                }
            }
            val deck by viewModel.deck.collectAsState()
            val filterOptions by viewModel.filterOptions.collectAsState()
            val filterSelection by viewModel.filterSelection.collectAsState()
            val currentCardIndex by viewModel.currentCardIndex.collectAsState()
            val showAnswer by viewModel.showAnswer.collectAsState()
            val wordList by viewModel.wordList.collectAsState()
            val sortOrder by viewModel.sortOrder.collectAsState()
            val sortReversed by viewModel.sortReversed.collectAsState()
            val browsingWordIndex by viewModel.browsingWordIndex.collectAsState()
            val dictionaryOptions by viewModel.dictionaryOptions.collectAsState()
            val dictionaryIndex by viewModel.dictionaryIndex.collectAsState()
            val dictionaryNote by viewModel.dictionaryNote.collectAsState()
            val dictionaries by viewModel.dictionaries.collectAsState()
            val skippedNote by viewModel.skippedNote.collectAsState()
            val isLoading by viewModel.isLoading.collectAsState()

            val showingReview = remember { mutableStateOf(false) }
            val access: KoreaderAccessViewModel = hiltViewModel()
            LaunchedEffect(Unit) { access.refresh() }
            val koreaderGranted by access.granted.collectAsState()

            // getOrNull, not [index]: a refresh triggered by returning to
            // this screen can shrink the list under a browsing index that
            // was valid when it was set - falling back to the list is the
            // safe read either way.
            val browsedWord = browsingWordIndex?.let { wordList.getOrNull(it) }

            if (browsedWord != null) {
                VocabularyWordDetailScreen(
                    item = browsedWord,
                    hasPrevious = (browsingWordIndex ?: 0) > 0,
                    hasNext = (browsingWordIndex ?: 0) < wordList.lastIndex,
                    dictionaryOptions = dictionaryOptions,
                    dictionaryNote = dictionaryNote,
                    dictionaryIndex = dictionaryIndex,
                    onPrevious = viewModel::onBrowsePrevious,
                    onNext = viewModel::onBrowseNext,
                    onPreviousDictionary = viewModel::onPreviousDictionary,
                    onNextDictionary = viewModel::onNextDictionary,
                    onWordShown = viewModel::onWordShown,
                    onClose = viewModel::onCloseBrowse,
                )
            } else if (showingReview.value) {
                VocabularyReviewScreen(
                    card = deck?.queue?.getOrNull(currentCardIndex),
                    showAnswer = showAnswer,
                    dictionaryOptions = dictionaryOptions,
                    dictionaryNote = dictionaryNote,
                    dictionaryIndex = dictionaryIndex,
                    onReveal = viewModel::onRevealAnswer,
                    onGrade = viewModel::onGrade,
                    onPreviousDictionary = viewModel::onPreviousDictionary,
                    onNextDictionary = viewModel::onNextDictionary,
                    onWordShown = viewModel::onWordShown,
                    onBack = { showingReview.value = false },
                )
            } else {
                HubScaffold(HubTab.VOCABULARY, navController::openTab, showTabs = !koreaderGranted.needsKoreaderFolder()) {
                    if (koreaderGranted.needsKoreaderFolder()) KoreaderFolderNeeded() else VocabularyDeckScreen(
                        deck = deck,
                        filterOptions = filterOptions,
                        filterSelection = filterSelection,
                        wordList = wordList,
                        sortOrder = sortOrder,
                        sortReversed = sortReversed,
                        onBookFilterToggled = viewModel::onBookFilterToggled,
                        onLanguageFilterToggled = viewModel::onLanguageFilterToggled,
                        onSelectAllBooks = viewModel::onSelectAllBooks,
                        onDeselectAllBooks = viewModel::onDeselectAllBooks,
                        onSelectAllLanguages = viewModel::onSelectAllLanguages,
                        onDeselectAllLanguages = viewModel::onDeselectAllLanguages,
                        onSortOrderChanged = viewModel::onSortOrderChanged,
                        onSortReversed = viewModel::onSortReversed,
                        onWordSelected = viewModel::onWordSelected,
                        onStudy = { showingReview.value = true },
                        isLoading = isLoading,
                        onRefresh = viewModel::forceRefresh,
                        dictionaries = dictionaries,
                        skippedDictionaries = skippedNote,
                        onDictionariesOpened = viewModel::onDictionariesOpened,
                        onDictionaryToggled = viewModel::onDictionaryToggled,
                    )
                }
            }
        }
    }

    LaunchedEffect(navigationRequest) {
        navigationRequest?.let { request ->
            wordToOpen = request.word.takeIf { request.destination == AppDestinations.VOCABULARY }
            stackToOpen = if (request.destination == AppDestinations.LIBRARY && request.stackKey != null) {
                GroupBy.entries.firstOrNull { it.name == request.stackBy }?.let { it to request.stackKey }
            } else {
                null
            }
            if (request.destination == AppDestinations.PAGE) homePresses++
            navController.handle(request)
        }
    }
}

/**
 * A destination drawn on its own [ScreenBackground]. The backdrop fills the whole window, behind
 * the system bars; the content sits inside them and the display cutout (the camera hole).
 * targetSdk 35 makes edge-to-edge the enforced default on Android 15+, so without that padding
 * content draws under the status bar, the gesture nav bar and the camera. The cutout is listed
 * on its own because it is not part of the status bar when the user hides the bar.
 */
private fun NavGraphBuilder.screenComposable(
    route: String,
    kind: ScreenBackgroundKind,
    content: @Composable (NavBackStackEntry) -> Unit,
) {
    composable(route) { entry ->
        ScreenBackground(kind) {
            Box(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)),
            ) {
                content(entry)
            }
        }
    }
}

/** What each Settings sub-page shows, wired to its ViewModel. */
@Composable
private fun SettingsSectionContent(section: SettingsSection, navController: NavHostController) {
    when (section) {
        SettingsSection.SOURCES -> {
            val viewModel: SettingsViewModel = hiltViewModel()
            val state by viewModel.state.collectAsState()
            ReadingSourcesSettings(state, viewModel::onTreeSelected, viewModel::onRevoke)
        }
        SettingsSection.APPEARANCE -> AppearanceSettingsRoute()
        SettingsSection.LANGUAGE -> LanguageSettingsRoute()
        SettingsSection.PAGES -> {
            val pageSettings: PageSettingsViewModel = hiltViewModel()
            val cellSizeDp by pageSettings.cellSizeDp.collectAsState()
            val pageSpacing by pageSettings.pageSpacing.collectAsState()
            val pagesSettings: PagesSettingsViewModel = hiltViewModel()
            val pages by pagesSettings.pages.collectAsState()
            val skippedWidgets by pagesSettings.skippedWidgets.collectAsState()
            PageSettingsSection(
                cellSizeDp = cellSizeDp,
                onCellSizeStep = pageSettings::onCellSizeStep,
                spacing = pageSpacing,
                onExternalSpacingStep = pageSettings::onExternalSpacingStep,
                onGapSpacingStep = pageSettings::onGapSpacingStep,
                onAddLauncherWidget = { kind ->
                    pageSettings.onAddLauncherWidget(kind.create()) {
                        navController.popBackStack(AppDestinations.PAGE, inclusive = false)
                    }
                },
            )
            PagesSettingsSection(
                pages = pages,
                onAddPage = pagesSettings::onAddPage,
                onAddPreset = pagesSettings::onAddPreset,
                skippedWidgets = skippedWidgets,
                onRenamePage = pagesSettings::onRenamePage,
                onMovePage = pagesSettings::onMovePage,
                onRemovePage = pagesSettings::onRemovePage,
                modifier = Modifier.padding(top = KoSpacing.XL),
            )
        }
        SettingsSection.NAVIGATION -> {
            val navBar: NavBarViewModel = hiltViewModel()
            val settings by navBar.settings.collectAsState()
            NavBarSettingsSection(settings, navBar::onShowOnHomeChange, navBar::onMove, navBar::onShownChange, navBar::onRename)
        }
        SettingsSection.GESTURES -> GestureSettingsSection()
        SettingsSection.APP_DRAWER -> {
            val viewModel: SettingsViewModel = hiltViewModel()
            val autoOpenKeyboard by viewModel.autoOpenKeyboard.collectAsState()
            val arrangement by viewModel.drawerArrangement.collectAsState()
            val openSingleSearchMatch by viewModel.openSingleSearchMatch.collectAsState()
            val verticalAlignment by viewModel.drawerVerticalAlignment.collectAsState()
            AppDrawerSettings(
                arrangement = arrangement,
                onArrangementChange = viewModel::onDrawerArrangementChange,
                autoOpenKeyboard = autoOpenKeyboard,
                onAutoOpenKeyboardChange = viewModel::onAutoOpenKeyboardChange,
                verticalAlignment = verticalAlignment,
                onVerticalAlignmentSelected = viewModel::onDrawerVerticalAlignmentSelected,
                openSingleSearchMatch = openSingleSearchMatch,
                onOpenSingleSearchMatchChange = viewModel::onOpenSingleSearchMatchChange,
                onOpenHiddenApps = {
                    navController.navigate(AppDestinations.HIDDEN_APPS) { launchSingleTop = true }
                },
            )
        }
        SettingsSection.HOW_TO_USE -> HowToUseSection(
            onOpenSection = { target -> navController.navigate(target.route) { launchSingleTop = true } },
        )
        SettingsSection.BACKUP -> BackupSettingsRoute()
        SettingsSection.ABOUT -> AboutSection()
    }
}

private val SettingsSection.route: String
    get() = "${AppDestinations.SETTINGS}/${name.lowercase()}"

/** Switching tabs keeps the Page as the only thing underneath, so Back always goes home. */
private fun NavHostController.openTab(tab: HubTab) {
    if (tab == HubTab.HOME) {
        popBackStack(AppDestinations.PAGE, inclusive = false)
        return
    }
    navigate(tab.route) {
        popUpTo(AppDestinations.PAGE)
        launchSingleTop = true
    }
}

private val DrawerScreen.route: String
    get() = when (this) {
        DrawerScreen.LIBRARY -> AppDestinations.LIBRARY
        DrawerScreen.VOCABULARY -> AppDestinations.VOCABULARY
        DrawerScreen.STATS -> AppDestinations.STATS
        DrawerScreen.SETTINGS -> AppDestinations.SETTINGS
    }

private fun NavHostController.handle(request: NavigationRequest) {
    // Onboarding has to finish first: a widget tap or Home press must not
    // skip the storage grants and land on screens with no data.
    if (currentDestination?.route == AppDestinations.ONBOARDING) return
    if (request.destination == AppDestinations.PAGE) {
        popBackStack(AppDestinations.PAGE, inclusive = false)
    } else {
        navigate(request.destination) {
            popUpTo(AppDestinations.PAGE)
            launchSingleTop = true
        }
    }
}
