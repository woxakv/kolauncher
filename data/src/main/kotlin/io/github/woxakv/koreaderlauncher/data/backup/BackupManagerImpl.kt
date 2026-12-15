package io.github.woxakv.koreaderlauncher.data.backup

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
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingTextSize
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearanceSettingsRepository
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFontStore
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

/**
 * Reads and writes the Backup file: one JSON object, `{"app":"KoLauncher","version":1,...}` with
 * `appearance`, `gestures` and `pages` sections. Pages use the same shape as the stored layout, so
 * they are read by the same decoder and old Date & Screen Time items convert here as well.
 *
 * Hosted widgets are not in it, and importing never touches the ones on this device: each stays on the
 * page with the same id, after the imported items. Only one whose page the file does not have is dropped,
 * and its widget id released.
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
) : BackupManager {

    override suspend fun export(): String {
        val settings = appearance.appearance.first()
        val bindings = gestures.bindings.first()
        val layout = pages.layout.first().withoutHostedWidgets()
        val file = BackupDto(
            app = APP,
            version = VERSION,
            appearance = AppearanceDto(
                theme = settings.theme.name,
                homeBackgroundOpacity = settings.homeBackgroundOpacity,
                drawerBackgroundOpacity = settings.drawerBackgroundOpacity,
                customFontName = settings.customFontName,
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
        )
        return backupJson.encodeToString(BackupDto.serializer(), file)
    }

    override suspend fun validate(text: String): BackupImportResult.Rejected? =
        (check(text) as? Checked.Rejected)?.reason

    override suspend fun import(text: String): BackupImportResult {
        val parsed = when (val checked = check(text)) {
            is Checked.Rejected -> return checked.reason
            is Checked.Valid -> checked.parsed
        }

        val before = Snapshot(appearance.appearance.first(), gestures.bindings.first(), pages.layout.first())
        try {
            apply(parsed)
        } catch (e: CancellationException) {
            restore(before)
            throw e
        } catch (e: Exception) {
            restore(before)
            return BackupImportResult.WriteFailed
        }

        val dropped = before.layout.hostedWidgetIds() - parsed.layout.keepingHostedWidgetsOf(before.layout).hostedWidgetIds().toSet()
        if (dropped.isNotEmpty()) hostedWidgetIds.release(dropped)
        val fontKept = fonts.storedFontFile() != null
        return BackupImportResult.Restored(
            fontToChooseAgain = if (fontKept) null else parsed.fontName,
            fontKept = fontKept,
        )
    }

    private class Snapshot(val appearance: AppearanceSettings, val gestures: GestureBindings, val layout: PageLayout)

    private suspend fun apply(parsed: Parsed) {
        val settings = parsed.appearance
        pages.update { current -> parsed.layout.keepingHostedWidgetsOf(current) }
        appearance.setThemeMode(settings.theme)
        appearance.setHomeBackgroundOpacity(settings.homeBackgroundOpacity)
        appearance.setDrawerBackgroundOpacity(settings.drawerBackgroundOpacity)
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
        // The font file is not in a Backup: until the user chooses it again, the system font is used.
        if (fonts.storedFontFile() == null) appearance.setCustomFontName(null)

        val swipes = parsed.gestures
        gestures.setSwipeTarget(SwipeSide.LEFT, swipes.swipeLeft)
        gestures.setSwipeTarget(SwipeSide.RIGHT, swipes.swipeRight)
        gestures.setSwipeDown(swipes.swipeDown)
        gestures.setDoubleTapToLock(swipes.doubleTapToLock)
        gestures.setVolumeKeys(swipes.volumeKeys)
        gestures.setVolumeKeysReversed(swipes.volumeKeysReversed)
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
            attempt { appearance.setCustomFontName(settings.customFontName) }
            attempt { gestures.setSwipeTarget(SwipeSide.LEFT, bindings.swipeLeft) }
            attempt { gestures.setSwipeTarget(SwipeSide.RIGHT, bindings.swipeRight) }
            attempt { gestures.setSwipeDown(bindings.swipeDown) }
            attempt { gestures.setDoubleTapToLock(bindings.doubleTapToLock) }
            attempt { gestures.setVolumeKeys(bindings.volumeKeys) }
            attempt { gestures.setVolumeKeysReversed(bindings.volumeKeysReversed) }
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
        val fontName: String?,
        val gestures: GestureBindings,
        val layout: PageLayout,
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
        return Parsed(appearance, stored.customFontName, bindings, decodePageLayout(dto.pages).withoutHostedWidgets())
    }

    private companion object {
        const val APP = "KoLauncher"
        const val VERSION = 1

        val backupJson = Json(from = pageLayoutJson) {
            prettyPrint = true
            encodeDefaults = true
        }
    }
}

/** An enum stored by name; null when absent, an error when the name is unknown. */
private inline fun <reified E : Enum<E>> enumOf(name: String?): E? =
    name?.let { stored -> enumValues<E>().first { it.name == stored } }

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
)

/** Settings missing from the file read as their defaults; [customFontName] only names the font to choose again. */
@Serializable
private data class AppearanceDto(
    val theme: String? = null,
    /** Written by versions before Home and App drawer had their own; read as both when those are absent. */
    val backgroundOpacity: Int? = null,
    val homeBackgroundOpacity: Int? = null,
    val drawerBackgroundOpacity: Int? = null,
    val customFontName: String? = null,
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
