package io.github.woxakv.koreaderlauncher.data.backup

import io.github.woxakv.koreaderlauncher.domain.backup.BackupWidget
import io.github.woxakv.koreaderlauncher.domain.backup.WidgetSettingsStore
import io.github.woxakv.koreaderlauncher.domain.backup.WIDGET_FONT_KEY_PREFIX
import io.github.woxakv.koreaderlauncher.domain.backup.AppOverridesRestore
import io.github.woxakv.koreaderlauncher.domain.backup.DisabledDictionaries
import io.github.woxakv.koreaderlauncher.domain.backup.VocabReviewBackup
import io.github.woxakv.koreaderlauncher.domain.apps.AppOverrides
import io.github.woxakv.koreaderlauncher.domain.apps.AppOverridesRepository
import io.github.woxakv.koreaderlauncher.domain.apps.Arrangement
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.domain.library.LibrarySort
import io.github.woxakv.koreaderlauncher.domain.apps.ArrangementKind
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import io.github.woxakv.koreaderlauncher.domain.apps.IconSize
import io.github.woxakv.koreaderlauncher.domain.apps.ProfileType
import io.github.woxakv.koreaderlauncher.domain.apps.UserProfilesRepository
import io.github.woxakv.koreaderlauncher.domain.navigation.NavBarSettings
import io.github.woxakv.koreaderlauncher.domain.page.VerticalAlignment
import io.github.woxakv.koreaderlauncher.domain.page.PageItem
import io.github.woxakv.koreaderlauncher.domain.page.WidgetSpacing
import io.github.woxakv.koreaderlauncher.domain.page.PageSpacing
import io.github.woxakv.koreaderlauncher.domain.page.WidgetProvider
import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.repository.VocabFilterRepository
import io.github.woxakv.koreaderlauncher.domain.model.VocabFilterSelection
import io.github.woxakv.koreaderlauncher.domain.model.VocabCardState
import io.github.woxakv.koreaderlauncher.domain.model.VocabCardDirection
import io.github.woxakv.koreaderlauncher.domain.widgets.WidgetHost
import io.github.woxakv.koreaderlauncher.domain.language.AppLanguage
import io.github.woxakv.koreaderlauncher.domain.language.AppLanguageRepository
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import io.github.woxakv.koreaderlauncher.domain.appearance.DrawerText
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetTextOverrides
import io.github.woxakv.koreaderlauncher.data.local.datastore.PageLayoutDto
import io.github.woxakv.koreaderlauncher.data.repository.SavedPresetDto
import io.github.woxakv.koreaderlauncher.data.repository.toDomain
import io.github.woxakv.koreaderlauncher.data.repository.toDto
import io.github.woxakv.koreaderlauncher.data.local.datastore.decodePageLayout
import io.github.woxakv.koreaderlauncher.data.local.datastore.pageLayoutJson
import io.github.woxakv.koreaderlauncher.data.local.datastore.toDto
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentMode
import io.github.woxakv.koreaderlauncher.domain.appearance.AccentResolver
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.BackgroundRotation
import io.github.woxakv.koreaderlauncher.domain.appearance.RotationOrder
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingTextSize
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFontStore
import io.github.woxakv.koreaderlauncher.domain.appearance.fontNameOf
import io.github.woxakv.koreaderlauncher.domain.appearance.FontSettings
import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.domain.appearance.ShadowStyle
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.TextSizes
import io.github.woxakv.koreaderlauncher.domain.appearance.ThemeMode
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.backup.BackupImportResult
import io.github.woxakv.koreaderlauncher.domain.backup.BackupManager
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindings
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureBindingsRepository
import io.github.woxakv.koreaderlauncher.domain.gestures.GestureTarget
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeDownAction
import io.github.woxakv.koreaderlauncher.domain.gestures.SwipeSide
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidgetIdReleaser
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.PageLayoutRepository
import io.github.woxakv.koreaderlauncher.domain.shortcuts.ShortcutId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.int
import java.util.UUID

/**
 * Reads and writes the Backup file: one JSON object, `{"app":"KoLauncher","version":2,...}`. Pages
 * use the same shape as the stored layout, so they are read by the same decoder and old Date &
 * Screen Time items convert here as well.
 *
 * Hosted widgets are listed apart from the Pages, since an id means nothing on another install.
 * Importing removes this device's and returns the Backup's for the caller to bind. A version 1 file
 * lists none, so this device's stay: each on the page with the same id, after the imported items.
 *
 * A reader accepts every version up to [VERSION]; a newer file fails as TooNew. Changing the shape
 * later means raising [VERSION] and keeping the old one readable.
 */
class BackupManagerImpl(
    private val appearance: AppearanceSettingsRepository,
    private val gestures: GestureBindingsRepository,
    private val pages: PageLayoutRepository,
    private val fonts: CustomFontStore,
    private val hostedWidgetIds: HostedWidgetIdReleaser,
    private val launcher: LauncherSettingsRepository,
    private val apps: AppOverridesRepository,
    private val appRestore: AppOverridesRestore,
    private val profiles: UserProfilesRepository,
    private val vocabFilter: VocabFilterRepository,
    private val dictionaries: DisabledDictionaries,
    private val reviews: VocabReviewBackup,
    private val widgetHost: WidgetHost,
    private val widgetSettings: WidgetSettingsStore,
    private val appLanguage: AppLanguageRepository,
) : BackupManager {

    override suspend fun export(): String {
        val settings = appearance.appearance.first()
        val bindings = gestures.bindings.first()
        // Font ids mean nothing on another device, so widgets name their fonts here.
        val stored = pages.layout.first()
        val layout = stored.withoutHostedWidgets().withWidgetFonts { id -> settings.fonts.nameOf(FontRef.Added(id)) }
        val userProfiles = profiles.profiles().first()
        fun profileOf(serial: Long) = userProfiles.firstOrNull { it.serial == serial }?.type ?: ProfileType.PERSONAL
        val file = BackupDto(
            app = APP,
            version = VERSION,
            language = appLanguage.language.first().tag,
            appearance = AppearanceDto(
                hasBackgroundPicture = settings.backgroundImage != null,
                // The pictures themselves are not in the file, only how they rotate.
                rotation = RotationDto(
                    settings.backgroundRotation.enabled,
                    settings.backgroundRotation.intervalHours,
                    settings.backgroundRotation.order.name,
                ),
                theme = settings.theme.name,
                homeBackgroundOpacity = settings.homeBackgroundOpacity,
                drawerBackgroundOpacity = settings.drawerBackgroundOpacity,
                // The name of the Default font, which earlier versions read.
                customFontName = settings.fonts.nameOf(settings.fonts.default),
                fonts = settings.fonts.toBackup(),
                drawerFont = settings.drawerText.font?.let { font ->
                    if (font is FontRef.Added) settings.fonts.nameOf(font) else ""
                },
                drawerTextSize = settings.drawerText.textSize,
                boldText = settings.boldText,
                textScale = settings.textScale,
                labelAlignment = settings.labelAlignment.name,
                reduceAnimations = settings.reduceAnimations,
                slideBetweenPages = settings.slideBetweenPages,
                readingTextSize = settings.readingTextSize.name,
                lightPaper = settings.lightPaper?.let(AccentResolver::formatHex),
                lightInk = settings.lightInk?.let(AccentResolver::formatHex),
                darkPaper = settings.darkPaper?.let(AccentResolver::formatHex),
                darkInk = settings.darkInk?.let(AccentResolver::formatHex),
                lightCardFill = settings.lightCardFill?.let(AccentResolver::formatHex),
                darkCardFill = settings.darkCardFill?.let(AccentResolver::formatHex),
                textSizes = TextRole.entries.associate { it.name to settings.textSizes[it] },
                cornerRadiusDp = settings.cornerRadiusDp,
                borderWidthDp = settings.borderWidthDp,
                shadowDp = settings.shadowDp,
                shadowOffsetXDp = settings.shadowStyle.offsetXDp,
                shadowOffsetYDp = settings.shadowStyle.offsetYDp,
                shadowBlurDp = settings.shadowStyle.blurDp,
                shadowColor = settings.shadowStyle.color?.let(AccentResolver::formatHex),
                savedPresets = settings.savedPresets.map { it.toDto() },
                accentMode = settings.accentMode.name,
                // The stored Custom colour is kept whatever the mode, so switching back to Custom restores it.
                accentColor = settings.accentColor?.let(AccentResolver::formatHex),
            ),
            gestures = GesturesDto(
                swipeLeft = bindings.swipeLeft?.toDto(),
                swipeRight = bindings.swipeRight?.toDto(),
                swipeDown = bindings.swipeDown.name,
                doubleTapToLock = bindings.doubleTapToLock,
                volumeKeys = bindings.volumeKeys,
                volumeKeysReversed = bindings.volumeKeysReversed,
            ),
            pages = layout.toDto(),
            launcher = launcherSettings().toDto(),
            apps = apps.overrides.first().let { overrides ->
                (overrides.hidden + overrides.labels.keys).map { app ->
                    AppDto(app.packageName, app.activityName, profileOf(app.userSerial).name, app in overrides.hidden, overrides.labels[app])
                }
            },
            vocabulary = VocabularyDto(
                filter = vocabFilter.getSelection()?.let { FilterDto(it.selectedBookIds.toList(), it.selectedLanguages.toList()) },
                disabledDictionaries = dictionaries.disabled().toList(),
                reviews = reviews.allStates().map { it.toDto() },
            ),
            widgets = hostedWidgets(stored, settings.fonts) { profileOf(it) },
        )
        return backupJson.encodeToString(BackupDto.serializer(), file)
    }

    private suspend fun hostedWidgets(
        layout: PageLayout,
        fonts: FontSettings,
        profileOf: (Long) -> ProfileType,
    ): List<BackupWidgetDto> {
        val installed = widgetHost.installedProviders().associateBy { it.provider }
        return layout.pages.flatMap { page ->
            page.items.mapNotNull { item ->
                val widget = item.widget as? HostedWidget ?: return@mapNotNull null
                val info = installed[widget.provider]
                val values = widgetSettings.read(widget).withFontValues { id -> fonts.nameOf(FontRef.Added(id)) }
                BackupWidgetDto(
                    label = info?.let { "${it.appLabel}: ${it.label}" } ?: widget.provider.className.substringAfterLast('.'),
                    pageId = page.id,
                    id = item.id,
                    col = item.col,
                    row = item.row,
                    spanX = item.spanX,
                    spanY = item.spanY,
                    zIndex = item.zIndex,
                    card = item.card,
                    externalSpacingDp = item.spacing.externalDp,
                    gapSpacingDp = item.spacing.gapDp,
                    packageName = widget.provider.packageName,
                    className = widget.provider.className,
                    profile = profileOf(widget.provider.userSerial).name,
                    settings = values.mapValues { (_, value) -> value.toJson() },
                )
            }
        }
    }

    private suspend fun launcherSettings() = LauncherSnapshot(
        launcher.autoOpenKeyboard.first(),
        launcher.drawerArrangement.first(),
        launcher.iconPack.first(),
        launcher.grayscaleIcons.first(),
        launcher.librarySort.first(),
        launcher.libraryGroupBy.first(),
        launcher.openSingleSearchMatch.first(),
        launcher.drawerVerticalAlignment.first(),
        launcher.gridCellSizeDp.first(),
        launcher.pageSpacing.first(),
        launcher.navBar.first(),
        launcher.showStatusBar.first(),
    )

    private suspend fun write(settings: LauncherSnapshot, attempting: suspend (suspend () -> Unit) -> Unit) {
        attempting { launcher.setAutoOpenKeyboard(settings.autoOpenKeyboard) }
        attempting { launcher.setDrawerArrangement(settings.drawerArrangement) }
        attempting { launcher.setIconPack(settings.iconPack) }
        attempting { launcher.setGrayscaleIcons(settings.grayscaleIcons) }
        attempting { launcher.setLibrarySort(settings.librarySort) }
        attempting { launcher.setLibraryGroupBy(settings.libraryGroupBy) }
        attempting { launcher.setOpenSingleSearchMatch(settings.openSingleSearchMatch) }
        attempting { launcher.setDrawerVerticalAlignment(settings.drawerVerticalAlignment) }
        attempting { launcher.setGridCellSizeDp(settings.gridCellSizeDp) }
        attempting { launcher.setPageSpacing(settings.pageSpacing) }
        attempting { launcher.setNavBar(settings.navBar) }
        attempting { launcher.setShowStatusBar(settings.showStatusBar) }
    }

    override suspend fun replacesWidgets(text: String): Boolean =
        (check(text) as? Checked.Valid)?.parsed?.widgets != null

    override suspend fun validate(text: String): BackupImportResult.Rejected? =
        (check(text) as? Checked.Rejected)?.reason

    override suspend fun import(text: String): BackupImportResult {
        val parsed = when (val checked = check(text)) {
            is Checked.Rejected -> return checked.reason
            is Checked.Valid -> checked.parsed
        }

        val userProfiles = profiles.profiles().first()
        val before = Snapshot(
            appearance.appearance.first(), gestures.bindings.first(), pages.layout.first(),
            launcherSettings(), apps.overrides.first(), vocabFilter.getSelection(), dictionaries.disabled(),
            appLanguage.language.first(),
        )
        try {
            apply(parsed) { kind -> userProfiles.firstOrNull { it.type.name == kind }?.serial }
        } catch (e: CancellationException) {
            restore(before)
            throw e
        } catch (e: Exception) {
            restore(before)
            return BackupImportResult.WriteFailed
        }

        val dropped = before.layout.hostedWidgetIds() - pages.layout.first().hostedWidgetIds().toSet()
        if (dropped.isNotEmpty()) hostedWidgetIds.release(dropped)
        val restored = appearance.appearance.first()
        return BackupImportResult.Restored(
            missingFonts = missingFonts(parsed.fonts),
            chooseBackground = parsed.hadBackgroundPicture && restored.backgroundImage == null,
            widgets = parsed.widgets.orEmpty().map { dto ->
                dto.toDomain(restored.fonts) { kind -> userProfiles.firstOrNull { it.type.name == kind }?.serial }
            },
        )
    }

    /** The names among [wanted]'s whose font has no file on this device. */
    private suspend fun missingFonts(wanted: BackupFontsDto?): List<String> {
        val stored = appearance.appearance.first().fonts
        return wanted?.names.orEmpty().filter { name -> stored.named(name)?.let { fonts.file(it.id) } == null }
    }

    private class Snapshot(
        val appearance: AppearanceSettings,
        val gestures: GestureBindings,
        val layout: PageLayout,
        val launcher: LauncherSnapshot,
        val apps: AppOverrides,
        val filter: VocabFilterSelection?,
        val dictionaries: Set<String>,
        val language: AppLanguage,
    )

    /** [serialOf] is this device's profile of a kind, or null when it has none. */
    private suspend fun apply(parsed: Parsed, serialOf: (String) -> Long?) {
        val settings = parsed.appearance
        appearance.setThemeMode(settings.theme)
        appearance.setHomeBackgroundOpacity(settings.homeBackgroundOpacity)
        appearance.setDrawerBackgroundOpacity(settings.drawerBackgroundOpacity)
        // Only the settings: when and what was shown belong to the pictures on this device.
        parsed.rotation?.let { wanted ->
            appearance.setBackgroundRotation(
                appearance.appearance.first().backgroundRotation.copy(
                    enabled = wanted.enabled, intervalHours = wanted.intervalHours, order = wanted.order,
                ),
            )
        }
        appearance.setBoldText(settings.boldText)
        appearance.setTextScale(settings.textScale)
        appearance.setLabelAlignment(settings.labelAlignment)
        appearance.setReduceAnimations(settings.reduceAnimations)
        appearance.setSlideBetweenPages(settings.slideBetweenPages)
        appearance.setReadingTextSize(settings.readingTextSize)
        appearance.setPaper(dark = false, settings.lightPaper)
        appearance.setInk(dark = false, settings.lightInk)
        appearance.setPaper(dark = true, settings.darkPaper)
        appearance.setInk(dark = true, settings.darkInk)
        appearance.setCardFill(dark = false, settings.lightCardFill)
        appearance.setCardFill(dark = true, settings.darkCardFill)
        TextRole.entries.forEach { appearance.setTextSize(it, settings.textSizes[it]) }
        appearance.setCornerRadius(settings.cornerRadiusDp)
        appearance.setBorderWidth(settings.borderWidthDp)
        appearance.setShadow(settings.shadowDp)
        appearance.setShadowStyle(settings.shadowStyle)
        appearance.setSavedPresets(settings.savedPresets)
        appearance.setAccentMode(settings.accentMode)
        appearance.setAccentColor(settings.accentColor)
        // Font files are not in a Backup: a font without one here is listed to be added again.
        parsed.fonts?.let { wanted -> appearance.updateFonts { it.restored(wanted) } }
        val stored = appearance.appearance.first().fonts
        val layout = parsed.layout.withWidgetFonts { name -> stored.named(name)?.id }
        pages.update { current -> if (parsed.widgets == null) layout.keepingHostedWidgetsOf(current) else layout }

        // After the fonts, so the drawer's font is found by its name.
        val drawerFont = parsed.drawerFont?.let { name ->
            if (name.isEmpty()) FontRef.System else stored.named(name)?.let { FontRef.Added(it.id) }
        }
        appearance.setDrawerText(DrawerText(drawerFont, settings.drawerText.textSize))

        val swipes = parsed.gestures
        gestures.setSwipeTarget(SwipeSide.LEFT, swipes.swipeLeft)
        gestures.setSwipeTarget(SwipeSide.RIGHT, swipes.swipeRight)
        gestures.setSwipeDown(swipes.swipeDown)
        gestures.setDoubleTapToLock(swipes.doubleTapToLock)
        gestures.setVolumeKeys(swipes.volumeKeys)
        gestures.setVolumeKeysReversed(swipes.volumeKeysReversed)

        parsed.launcher?.let { write(it) { step -> step() } }
        parsed.apps?.let { wanted -> appRestore.replaceAll(wanted.toOverrides(serialOf)) }
        parsed.vocabulary?.let { vocabulary ->
            vocabulary.filter?.let {
                vocabFilter.setSelection(VocabFilterSelection(it.bookIds.toSet(), it.languages.toSet()))
            }
            dictionaries.setDisabled(vocabulary.disabledDictionaries.toSet())
            // Last, since a merge can't be undone: the newer review of each card stays.
            val current = reviews.allStates().associate { (it.word to it.direction) to it.updatedAtEpochSeconds }
            val newer = vocabulary.reviews.map { it.toDomain() }.filter { review ->
                current[review.word to review.direction]?.let { review.updatedAtEpochSeconds > it } ?: true
            }
            if (newer.isNotEmpty()) reviews.save(newer)
        }
        // Last: changing the language redraws every screen.
        parsed.language?.let { appLanguage.set(it) }
    }

    /** Puts the settings back as they were before a failed [apply]; each write is tried on its own. */
    private suspend fun restore(before: Snapshot) {
        val settings = before.appearance
        val bindings = before.gestures
        withContext(NonCancellable) {
            attempt { pages.update { before.layout } }
            attempt { appearance.setThemeMode(settings.theme) }
            attempt { appearance.setHomeBackgroundOpacity(settings.homeBackgroundOpacity) }
            attempt { appearance.setDrawerBackgroundOpacity(settings.drawerBackgroundOpacity) }
            attempt { appearance.setBackgroundRotation(settings.backgroundRotation) }
            attempt { appearance.setBoldText(settings.boldText) }
            attempt { appearance.setTextScale(settings.textScale) }
            attempt { appearance.setLabelAlignment(settings.labelAlignment) }
            attempt { appearance.setReduceAnimations(settings.reduceAnimations) }
            attempt { appearance.setSlideBetweenPages(settings.slideBetweenPages) }
            attempt { appearance.setReadingTextSize(settings.readingTextSize) }
            attempt { appearance.setPaper(dark = false, settings.lightPaper) }
            attempt { appearance.setInk(dark = false, settings.lightInk) }
            attempt { appearance.setPaper(dark = true, settings.darkPaper) }
            attempt { appearance.setInk(dark = true, settings.darkInk) }
            attempt { appearance.setCardFill(dark = false, settings.lightCardFill) }
            attempt { appearance.setCardFill(dark = true, settings.darkCardFill) }
            TextRole.entries.forEach { role -> attempt { appearance.setTextSize(role, settings.textSizes[role]) } }
            attempt { appearance.setCornerRadius(settings.cornerRadiusDp) }
            attempt { appearance.setBorderWidth(settings.borderWidthDp) }
            attempt { appearance.setShadow(settings.shadowDp) }
            attempt { appearance.setShadowStyle(settings.shadowStyle) }
            attempt { appearance.setSavedPresets(settings.savedPresets) }
            attempt { appearance.setAccentMode(settings.accentMode) }
            attempt { appearance.setAccentColor(settings.accentColor) }
            attempt { appearance.updateFonts { settings.fonts } }
            attempt { appearance.setDrawerText(settings.drawerText) }
            attempt { gestures.setSwipeTarget(SwipeSide.LEFT, bindings.swipeLeft) }
            attempt { gestures.setSwipeTarget(SwipeSide.RIGHT, bindings.swipeRight) }
            attempt { gestures.setSwipeDown(bindings.swipeDown) }
            attempt { gestures.setDoubleTapToLock(bindings.doubleTapToLock) }
            attempt { gestures.setVolumeKeys(bindings.volumeKeys) }
            attempt { gestures.setVolumeKeysReversed(bindings.volumeKeysReversed) }
            write(before.launcher) { step -> attempt(step) }
            attempt { appRestore.replaceAll(before.apps) }
            before.filter?.let { attempt { vocabFilter.setSelection(it) } }
            attempt { dictionaries.setDisabled(before.dictionaries) }
            attempt { appLanguage.set(before.language) }
        }
    }

    private suspend fun attempt(write: suspend () -> Unit) {
        try { write() } catch (_: Exception) { }
    }

    private sealed interface Checked {
        class Valid(val parsed: Parsed) : Checked
        class Rejected(val reason: BackupImportResult.Rejected) : Checked
    }

    /** Reads and checks the whole file; nothing is written. */
    private fun check(text: String): Checked {
        val root = runCatching { backupJson.parseToJsonElement(text) as? JsonObject }.getOrNull()
        if ((root?.get("app") as? JsonPrimitive)?.takeIf { it.isString }?.content != APP) {
            return Checked.Rejected(BackupImportResult.NotABackup)
        }
        val version = runCatching { (root["version"] as JsonPrimitive).int }.getOrNull()
            ?: return Checked.Rejected(BackupImportResult.Damaged)
        if (version > VERSION) return Checked.Rejected(BackupImportResult.TooNew(version))
        if (version < 1) return Checked.Rejected(BackupImportResult.Damaged)
        val parsed = runCatching { parse(root) }.getOrNull() ?: return Checked.Rejected(BackupImportResult.Damaged)
        return Checked.Valid(parsed)
    }

    private class Parsed(
        val appearance: AppearanceSettings,
        /** Null for a file that names no font: this device's are then left alone. */
        val fonts: BackupFontsDto?,
        /** A font name, empty for the system font; null follows the global look. */
        val drawerFont: String?,
        val gestures: GestureBindings,
        val layout: PageLayout,
        val hadBackgroundPicture: Boolean,
        /** Null for a file from before the Rotation: this device's is then left alone. */
        val rotation: BackgroundRotation?,
        /** Each null when the file doesn't have it: this device's is then left alone. */
        val launcher: LauncherSnapshot?,
        val apps: List<AppDto>?,
        val vocabulary: VocabularyDto?,
        val widgets: List<BackupWidgetDto>?,
        /** Null for a file from before there was a choice: this device's is then left alone. */
        val language: AppLanguage?,
    )

    /** Throws on anything missing or unrecognised. */
    private fun parse(root: JsonObject): Parsed {
        val dto = backupJson.decodeFromJsonElement(BackupDto.serializer(), root)
        val defaults = AppearanceSettings()
        val stored = dto.appearance
        val appearance = AppearanceSettings(
            theme = enumOf<ThemeMode>(stored.theme) ?: defaults.theme,
            // A file from before the split has one opacity: it applies to both.
            homeBackgroundOpacity = AppearanceSettings.coerceOpacity(
                stored.homeBackgroundOpacity ?: stored.backgroundOpacity ?: defaults.homeBackgroundOpacity,
            ),
            drawerBackgroundOpacity = AppearanceSettings.coerceOpacity(
                stored.drawerBackgroundOpacity ?: stored.backgroundOpacity ?: defaults.drawerBackgroundOpacity,
            ),
            drawerText = DrawerText(
                textSize = stored.drawerTextSize?.coerceIn(WidgetTextOverrides.MIN_SP, WidgetTextOverrides.MAX_SP),
            ),
            boldText = stored.boldText ?: defaults.boldText,
            textScale = AppearanceSettings.coerceTextScale(stored.textScale ?: defaults.textScale),
            labelAlignment = enumOf<HorizontalAlignment>(stored.labelAlignment) ?: defaults.labelAlignment,
            reduceAnimations = stored.reduceAnimations ?: defaults.reduceAnimations,
            slideBetweenPages = stored.slideBetweenPages ?: defaults.slideBetweenPages,
            readingTextSize = enumOf<ReadingTextSize>(stored.readingTextSize) ?: defaults.readingTextSize,
            // A file from before Paper and Ink has none: the default white and black.
            lightPaper = stored.lightPaper?.let { requireNotNull(AccentResolver.parseHex(it)) },
            lightInk = stored.lightInk?.let { requireNotNull(AccentResolver.parseHex(it)) },
            darkPaper = stored.darkPaper?.let { requireNotNull(AccentResolver.parseHex(it)) },
            darkInk = stored.darkInk?.let { requireNotNull(AccentResolver.parseHex(it)) },
            lightCardFill = stored.lightCardFill?.let { requireNotNull(AccentResolver.parseHex(it)) },
            darkCardFill = stored.darkCardFill?.let { requireNotNull(AccentResolver.parseHex(it)) },
            // A file from before the Design tokens has none: the defaults.
            textSizes = TextRole.entries.fold(TextSizes()) { sizes, role ->
                sizes.with(role, stored.textSizes?.get(role.name) ?: role.defaultSp)
            },
            cornerRadiusDp = AppearanceSettings.coerceCornerRadius(stored.cornerRadiusDp ?: defaults.cornerRadiusDp),
            borderWidthDp = AppearanceSettings.coerceBorderWidth(stored.borderWidthDp ?: defaults.borderWidthDp),
            shadowDp = AppearanceSettings.coerceShadow(stored.shadowDp ?: defaults.shadowDp),
            shadowStyle = ShadowStyle(
                stored.shadowOffsetXDp ?: 0,
                stored.shadowOffsetYDp ?: 0,
                stored.shadowBlurDp,
                stored.shadowColor?.let { requireNotNull(AccentResolver.parseHex(it)) },
            ).coerced(),
            savedPresets = stored.savedPresets.orEmpty().map { it.toDomain() },
            // A file from before the Accent has neither field: Off.
            accentMode = enumOf<AccentMode>(stored.accentMode) ?: defaults.accentMode,
            accentColor = stored.accentColor?.let { requireNotNull(AccentResolver.parseHex(it)) },
        )
        require(appearance.accentMode != AccentMode.CUSTOM || appearance.accentColor != null)
        val bindings = GestureBindings(
            swipeLeft = dto.gestures.swipeLeft?.toDomain(),
            swipeRight = dto.gestures.swipeRight?.toDomain(),
            swipeDown = enumOf<SwipeDownAction>(dto.gestures.swipeDown) ?: SwipeDownAction.NOTIFICATIONS,
            doubleTapToLock = dto.gestures.doubleTapToLock ?: false,
            volumeKeys = dto.gestures.volumeKeys ?: false,
            volumeKeysReversed = dto.gestures.volumeKeysReversed ?: false,
        )
        require(dto.pages.pages.any { it.id.isNotBlank() })
        val wanted = stored.fonts
            ?: stored.customFontName?.let { fontNameOf(it) }?.let { BackupFontsDto(listOf(it), default = it) }
        // Read now, so that an unreadable value makes the file Damaged before anything is written.
        dto.vocabulary?.reviews?.forEach { it.toDomain() }
        return Parsed(
            appearance, wanted, stored.drawerFont, bindings,
            decodePageLayout(dto.pages).withoutHostedWidgets(),
            hadBackgroundPicture = stored.hasBackgroundPicture ?: false,
            rotation = stored.rotation?.let { r ->
                BackgroundRotation(
                    enabled = r.enabled,
                    intervalHours = r.intervalHours.takeIf(BackgroundRotation::isValidInterval) ?: BackgroundRotation.DEFAULT_HOURS,
                    order = enumOf<RotationOrder>(r.order) ?: RotationOrder.IN_ORDER,
                )
            },
            launcher = dto.launcher?.toSnapshot(),
            apps = dto.apps,
            vocabulary = dto.vocabulary,
            widgets = if (dto.version >= 2) dto.widgets.orEmpty() else null,
            language = dto.language?.let(AppLanguage::ofTag),
        )
    }

    private companion object {
        const val APP = "KoLauncher"
        const val VERSION = 3

        val backupJson = Json(from = pageLayoutJson) {
            prettyPrint = true
            encodeDefaults = true
        }
    }
}

/** An enum stored by name; null when absent, an error when the name is unknown. */
private inline fun <reified E : Enum<E>> enumOf(name: String?): E? =
    name?.let { stored -> enumValues<E>().first { it.name == stored } }

/** This layout with each added font a Launcher widget picks renamed by [change]; null drops the pick. */
private fun PageLayout.withWidgetFonts(change: (String) -> String?): PageLayout {
    fun FontRef?.changed(): FontRef? = if (this is FontRef.Added) change(id)?.let { FontRef.Added(it) } else this
    return copy(
        pages = pages.map { page ->
            page.copy(
                items = page.items.map { item ->
                    item.copy(
                        widget = when (val widget = item.widget) {
                            is LauncherWidget.Clock -> widget.copy(timeFont = widget.timeFont.changed(), dateFont = widget.dateFont.changed())
                            is LauncherWidget.AppList -> widget.copy(font = widget.font.changed())
                            is HostedWidget -> widget
                        },
                    )
                },
            )
        },
    )
}

private fun PageLayout.withoutHostedWidgets() =
    copy(pages = pages.map { page -> page.copy(items = page.items.filter { it.widget !is HostedWidget }) })

/** This layout with every Hosted widget of [current] put back on the page with the same id, if there is one. */
private fun PageLayout.keepingHostedWidgetsOf(current: PageLayout): PageLayout {
    val hostedByPage = current.pages.associate { page -> page.id to page.items.filter { it.widget is HostedWidget } }
    return copy(pages = pages.map { page -> page.copy(items = page.items + hostedByPage[page.id].orEmpty()) })
}

private fun PageLayout.hostedWidgetIds(): List<Int> =
    pages.flatMap { page -> page.items.mapNotNull { (it.widget as? HostedWidget)?.appWidgetId } }

@Serializable
private data class BackupDto(
    val app: String,
    val version: Int,
    val appearance: AppearanceDto,
    val gestures: GesturesDto,
    val pages: PageLayoutDto,
    /** This and the rest are absent from version 1 files. */
    val launcher: LauncherDto? = null,
    val apps: List<AppDto>? = null,
    val vocabulary: VocabularyDto? = null,
    val widgets: List<BackupWidgetDto>? = null,
    /** A language tag, empty to follow the system. */
    val language: String? = null,
)

@Serializable
private data class RotationDto(
    val enabled: Boolean = false,
    val intervalHours: Double = BackgroundRotation.DEFAULT_HOURS,
    val order: String? = null,
)

/** Settings missing from the file read as their defaults; fonts are only named, their files are not included. */
@Serializable
private data class AppearanceDto(
    val theme: String? = null,
    /** Set when there was a picture: it isn't in the file, so the user is told to choose it again. */
    val hasBackgroundPicture: Boolean? = null,
    /** Absent in files from before the Rotation. */
    val rotation: RotationDto? = null,
    /** Written by versions before Home and App drawer had their own; read as both when those are absent. */
    val backgroundOpacity: Int? = null,
    val homeBackgroundOpacity: Int? = null,
    val drawerBackgroundOpacity: Int? = null,
    val customFontName: String? = null,
    /** Absent in files from before there could be several fonts. */
    val fonts: BackupFontsDto? = null,
    /** The app drawer's Advanced Appearance; the font by name, empty for the system font. */
    val drawerFont: String? = null,
    val drawerTextSize: Int? = null,
    val boldText: Boolean? = null,
    val textScale: Float? = null,
    val labelAlignment: String? = null,
    val reduceAnimations: Boolean? = null,
    /** Absent in files from before the option: read as off. */
    val slideBetweenPages: Boolean? = null,
    /** A [ReadingTextSize] name; absent in files from before the option: read as Medium. */
    val readingTextSize: String? = null,
    /** `#RRGGBB` each, absent for the default white and black (and in files from before Paper and Ink). */
    val lightPaper: String? = null,
    val lightInk: String? = null,
    val darkPaper: String? = null,
    val darkInk: String? = null,
    /** `#RRGGBB` each, absent for Paper (and in files from before the Card fill). */
    val lightCardFill: String? = null,
    val darkCardFill: String? = null,
    /** Design tokens in dp; absent in files from before them. */
    /** Size in sp by type role name; absent in files from before them. */
    val textSizes: Map<String, Int>? = null,
    val cornerRadiusDp: Int? = null,
    val borderWidthDp: Int? = null,
    /** Absent in files from before the shadow: none. */
    val shadowDp: Int? = null,
    /** The shadow controls; absent in files from before them: the soft default. */
    val shadowOffsetXDp: Int? = null,
    val shadowOffsetYDp: Int? = null,
    val shadowBlurDp: Int? = null,
    /** `#RRGGBB`; absent for the default colour. */
    val shadowColor: String? = null,
    /** Absent in files from before saved presets. */
    val savedPresets: List<SavedPresetDto>? = null,
    /** Absent in files from before the Accent: read as Off. */
    val accentMode: String? = null,
    /** `#RRGGBB`, the stored Custom colour, kept in any mode. */
    val accentColor: String? = null,
)

/** Fonts by name. A role's empty name means the system font; so does no [default]. */
@Serializable
private data class BackupFontsDto(
    val names: List<String> = emptyList(),
    val default: String? = null,
    val roles: Map<String, String> = emptyMap(),
)

private fun FontSettings.nameOf(font: FontRef): String? =
    (font as? FontRef.Added)?.let { added -> fonts.firstOrNull { it.id == added.id }?.name }

private fun FontSettings.toBackup() = BackupFontsDto(
    names = fonts.map { it.name },
    default = nameOf(default),
    roles = roles.map { (role, font) -> role.name to nameOf(font).orEmpty() }.toMap(),
)

/** These fonts with the Backup's added where the name is new, and its Default and roles. */
private fun FontSettings.restored(wanted: BackupFontsDto): FontSettings {
    val listed = wanted.names.fold(this) { settings, name ->
        if (settings.named(name) != null) settings else settings.added(UUID.randomUUID().toString(), name)
    }
    fun ref(name: String?): FontRef = name?.let(listed::named)?.let { FontRef.Added(it.id) } ?: FontRef.System
    return listed.copy(
        default = ref(wanted.default),
        roles = wanted.roles.mapNotNull { (role, name) ->
            TextRole.entries.firstOrNull { it.name == role }?.let { it to ref(name) }
        }.toMap(),
    )
}

@Serializable
private data class GesturesDto(
    val swipeLeft: TargetDto? = null,
    val swipeRight: TargetDto? = null,
    val swipeDown: String? = null,
    val doubleTapToLock: Boolean? = null,
    val volumeKeys: Boolean? = null,
    val volumeKeysReversed: Boolean? = null,
)

@Serializable
private data class TargetDto(
    val packageName: String = "",
    val activityName: String? = null,
    val shortcutId: String? = null,
    val userSerial: Long = 0L,
    /** A NavTab name, for a swipe that opens one of the launcher's own screens. */
    val screen: String? = null,
)

private fun GestureTarget.toDto() = when (this) {
    is GestureTarget.App -> TargetDto(app.packageName, activityName = app.activityName, userSerial = app.userSerial)
    is GestureTarget.Shortcut -> TargetDto(shortcut.packageName, shortcutId = shortcut.shortcutId, userSerial = shortcut.userSerial)
    is GestureTarget.Screen -> TargetDto(screen = screen.name)
}

private fun TargetDto.toDomain(): GestureTarget = when {
    screen != null -> GestureTarget.Screen(NavTab.entries.first { it.name == screen && it != NavTab.HOME })
    activityName != null -> GestureTarget.App(AppId(packageName, activityName, userSerial))
    shortcutId != null -> GestureTarget.Shortcut(ShortcutId(packageName, shortcutId, userSerial))
    else -> error("A swipe target needs an activity or a shortcut")
}

private class LauncherSnapshot(
    val autoOpenKeyboard: Boolean,
    val drawerArrangement: Arrangement,
    val iconPack: String?,
    val grayscaleIcons: Boolean,
    val librarySort: LibrarySort,
    val libraryGroupBy: GroupBy,
    val openSingleSearchMatch: Boolean,
    val drawerVerticalAlignment: VerticalAlignment,
    val gridCellSizeDp: Int,
    val pageSpacing: PageSpacing,
    val navBar: NavBarSettings,
    val showStatusBar: Boolean,
) {
    fun toDto() = LauncherDto(
        autoOpenKeyboard, drawerArrangement.icons.name, openSingleSearchMatch, drawerVerticalAlignment.name, gridCellSizeDp, pageSpacing.externalHorizontalDp,
        navBar.showOnHome, navBar.order.map { it.name }, navBar.names.mapKeys { it.key.name }, navBar.hidden.map { it.name },
        showStatusBar,
        drawerArrangement = drawerArrangement.kind.name,
        drawerGridLabels = drawerArrangement.gridLabels,
        drawerColumns = drawerArrangement.columns,
        drawerIconSize = drawerArrangement.size?.name,
        pageMarginVerticalDp = pageSpacing.externalVerticalDp,
        pageGapDp = pageSpacing.gapDp,
        iconPack = iconPack,
        grayscaleIcons = grayscaleIcons,
        librarySort = librarySort.name,
        libraryGroupBy = libraryGroupBy.name,
    )
}

@Serializable
private data class LauncherDto(
    val autoOpenKeyboard: Boolean,
    val drawerIcons: String,
    val openSingleSearchMatch: Boolean,
    val drawerVerticalAlignment: String,
    val gridCellSizeDp: Int,
    val pageMarginDp: Int,
    val navShowOnHome: Boolean,
    val navOrder: List<String>,
    val navNames: Map<String, String>,
    val navHidden: List<String>,
    val showStatusBar: Boolean,
    // Added in version 3; a version 2 file has none and its drawer is a List.
    val drawerArrangement: String = ArrangementKind.LIST.name,
    val drawerGridLabels: Boolean = true,
    val drawerColumns: Int = Arrangement.DEFAULT_COLUMNS,
    val drawerIconSize: String? = null,
    /** Added with External and Gap spacing; a file without them keeps nothing above or below and no Gap. */
    val pageMarginVerticalDp: Int? = null,
    val pageGapDp: Int? = null,
    /** The Icon pack by package name; absent when none is chosen, and in files before it existed. */
    val iconPack: String? = null,
    val grayscaleIcons: Boolean = false,
    /** The Library tab's Sort and Group by; absent in files before they were kept. */
    val librarySort: String? = null,
    val libraryGroupBy: String? = null,
) {
    fun toSnapshot(): LauncherSnapshot {
        fun tab(name: String) = requireNotNull(enumOf<NavTab>(name))
        return LauncherSnapshot(
            autoOpenKeyboard,
            Arrangement(
                kind = ArrangementKind.entries.firstOrNull { it.name == drawerArrangement } ?: ArrangementKind.LIST,
                icons = requireNotNull(enumOf<IconPosition>(drawerIcons)),
                gridLabels = drawerGridLabels,
                columns = Arrangement.coerceColumns(drawerColumns),
                size = IconSize.entries.firstOrNull { it.name == drawerIconSize },
            ),
            iconPack,
            grayscaleIcons,
            LibrarySort.entries.firstOrNull { it.name == librarySort } ?: LibrarySort.LATEST_OPENED,
            GroupBy.entries.firstOrNull { it.name == libraryGroupBy } ?: GroupBy.NONE,
            openSingleSearchMatch,
            requireNotNull(enumOf<VerticalAlignment>(drawerVerticalAlignment)),
            gridCellSizeDp,
            PageSpacing(pageMarginDp, pageMarginVerticalDp ?: 0, pageGapDp ?: PageSpacing.DEFAULT_GAP_DP),
            NavBarSettings(
                showOnHome = navShowOnHome,
                order = NavBarSettings.normalisedOrder(navOrder.map(::tab)),
                names = navNames.mapKeys { tab(it.key) },
                hidden = navHidden.map(::tab).filter { it.hideable }.toSet(),
            ),
            showStatusBar,
        )
    }
}

/** An app by the kind of profile it is in, since serial numbers differ between devices. */
@Serializable
private data class AppDto(
    val packageName: String,
    val activityName: String,
    val profile: String,
    val hidden: Boolean = false,
    val label: String? = null,
)

/** The apps of a profile this device doesn't have are passed over. */
private fun List<AppDto>.toOverrides(serialOf: (String) -> Long?): AppOverrides {
    val found = mapNotNull { dto -> serialOf(dto.profile)?.let { AppId(dto.packageName, dto.activityName, it) to dto } }
    return AppOverrides(
        hidden = found.filter { it.second.hidden }.map { it.first }.toSet(),
        labels = found.mapNotNull { (app, dto) -> dto.label?.let { app to it } }.toMap(),
    )
}

@Serializable
private data class VocabularyDto(
    val filter: FilterDto? = null,
    val disabledDictionaries: List<String> = emptyList(),
    val reviews: List<ReviewDto> = emptyList(),
)

@Serializable
private data class FilterDto(val bookIds: List<Long>, val languages: List<String>)

@Serializable
private data class ReviewDto(
    val word: String,
    val direction: String,
    val easeFactor: Double,
    val intervalDays: Double,
    val dueAt: Long,
    val reviewCount: Int,
    val lapseCount: Int,
    val updatedAt: Long,
) {
    fun toDomain() = VocabCardState(
        word, requireNotNull(enumOf<VocabCardDirection>(direction)), easeFactor, intervalDays, dueAt, reviewCount,
        lapseCount, isNew = false, updatedAtEpochSeconds = updatedAt,
    )
}

private fun VocabCardState.toDto() = ReviewDto(
    word, direction.name, easeFactor, intervalDays, dueAtEpochSeconds, reviewCount, lapseCount, updatedAtEpochSeconds,
)

@Serializable
private data class BackupWidgetDto(
    val label: String,
    val pageId: String,
    val id: String,
    val col: Int,
    val row: Int,
    val spanX: Int,
    val spanY: Int,
    val zIndex: Int = 0,
    val card: Boolean = false,
    /** The widget's own spacing in dp; absent means it follows the global one. */
    val externalSpacingDp: Int? = null,
    val gapSpacingDp: Int? = null,
    val packageName: String,
    val className: String,
    val profile: String,
    /** A Reading widget's settings; fonts by name. */
    val settings: Map<String, JsonPrimitive> = emptyMap(),
) {
    /** With no such profile here the serial matches none, so the widget is reported missing. */
    fun toDomain(fonts: FontSettings, serialOf: (String) -> Long?) = BackupWidget(
        label = label,
        pageId = pageId,
        item = PageItem(
            id, col, row, spanX, spanY, zIndex,
            HostedWidget(NO_ID, WidgetProvider(packageName, className, serialOf(profile) ?: NO_PROFILE)),
            card,
            WidgetSpacing.of(externalSpacingDp, gapSpacingDp),
        ),
        settings = settings.mapNotNull { (key, value) -> value.toValue()?.let { key to it } }.toMap()
            .withFontValues { name -> fonts.named(name)?.id },
    )

    private companion object {
        const val NO_ID = 0
        const val NO_PROFILE = -1L
    }
}

private fun Any.toJson(): JsonPrimitive = when (this) {
    is Boolean -> JsonPrimitive(this)
    is Number -> JsonPrimitive(this)
    else -> JsonPrimitive(toString())
}

private fun JsonPrimitive.toValue(): Any? = if (isString) content else booleanOrNull ?: intOrNull

/** These widget settings with each picked font renamed by [change]; one it doesn't know is dropped. */
private fun Map<String, Any>.withFontValues(change: (String) -> String?): Map<String, Any> =
    mapNotNull { (key, value) ->
        // An empty value is the system font, which is the same everywhere.
        if (!key.startsWith(WIDGET_FONT_KEY_PREFIX) || value !is String || value.isEmpty()) key to value
        else change(value)?.let { key to it }
    }.toMap()
