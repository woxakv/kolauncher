package io.github.woxakv.koreaderlauncher.data.local.datastore

import io.github.woxakv.koreaderlauncher.data.repository.decodeFontRef
import io.github.woxakv.koreaderlauncher.data.repository.encodeFontRef
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetTextOverrides
import io.github.woxakv.koreaderlauncher.domain.apps.AppId
import io.github.woxakv.koreaderlauncher.domain.apps.Arrangement
import io.github.woxakv.koreaderlauncher.domain.apps.ArrangementKind
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import io.github.woxakv.koreaderlauncher.domain.apps.IconSize
import io.github.woxakv.koreaderlauncher.domain.page.AppSlot
import io.github.woxakv.koreaderlauncher.domain.page.GridSpec
import io.github.woxakv.koreaderlauncher.domain.page.ListDirection
import io.github.woxakv.koreaderlauncher.domain.page.resizeAppSlots
import io.github.woxakv.koreaderlauncher.domain.page.HorizontalAlignment
import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget
import io.github.woxakv.koreaderlauncher.domain.page.LauncherWidget
import io.github.woxakv.koreaderlauncher.domain.page.Page
import io.github.woxakv.koreaderlauncher.domain.page.PageItem
import io.github.woxakv.koreaderlauncher.domain.page.WidgetSpacing
import io.github.woxakv.koreaderlauncher.domain.page.PageLayout
import io.github.woxakv.koreaderlauncher.domain.page.PageWidget
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement

/*
 * The stored shape of a PageLayout, as JSON in one DataStore string.
 *
 * Items are decoded one at a time (PageDto.items is raw JSON) so that a widget type this version
 * doesn't know, written by a newer version, drops that item instead of the whole layout. Enums are
 * stored by name and read back with a fallback for the same reason.
 *
 * Adding a widget type: add a @Serializable WidgetDto subclass with its own @SerialName, and map it
 * in toDomain()/toDto(). Give every new field a default so older stored layouts still decode.
 */

internal val pageLayoutJson = Json {
    ignoreUnknownKeys = true
    classDiscriminator = "type"
}

@Serializable
internal data class PageLayoutDto(
    val pages: List<PageDto>,
    val grid: GridSpecDto? = null,
    val currentPageId: String? = null,
)

@Serializable
internal data class PageDto(
    val id: String,
    val name: String,
    val items: List<JsonElement> = emptyList(),
)

@Serializable
internal data class GridSpecDto(val columns: Int, val rows: Int, val cellSizeDp: Int)

@Serializable
internal data class PageItemDto(
    val id: String,
    val col: Int,
    val row: Int,
    val spanX: Int,
    val spanY: Int,
    val zIndex: Int = 0,
    val widget: WidgetDto,
    val card: Boolean = false,
    /** The widget's own spacing in dp; absent means it follows the global one. */
    val externalSpacingDp: Int? = null,
    val gapSpacingDp: Int? = null,
)

@Serializable
internal sealed interface WidgetDto

@Serializable
@SerialName("clock")
internal data class ClockDto(
    val alignment: String = HorizontalAlignment.START.name,
    val app: AppIdDto? = null,
    val showDate: Boolean = false,
    /** A font id, empty for the system font; absent follows the global look. */
    val timeFont: String? = null,
    val dateFont: String? = null,
    val timeScale: Int = LauncherWidget.Clock.MAX_SCALE,
    val dateScale: Int = LauncherWidget.Clock.MAX_SCALE,
) : WidgetDto

@Serializable
@SerialName("app_list")
internal data class AppListDto(
    val slots: List<AppSlotDto> = emptyList(),
    val direction: String = ListDirection.VERTICAL.name,
    val alignment: String = HorizontalAlignment.START.name,
    val icons: String = IconPosition.OFF.name,
    /** The Arrangement's other parts; absent from layouts saved before Grids, which read as a List. */
    val arrangement: String = ArrangementKind.LIST.name,
    val gridLabels: Boolean = true,
    val columns: Int = Arrangement.DEFAULT_COLUMNS,
    val iconSize: String? = null,
    val font: String? = null,
    val textSize: Int? = null,
) : WidgetDto

@Serializable
internal data class AppSlotDto(val app: AppIdDto? = null, val customLabel: String? = null)

/**
 * Read-only: the removed Date & Screen Time widget, still found in stored layouts and older Backups.
 * It is converted to a Clock with the date on when read, and is never written again.
 */
@Serializable
@SerialName("date_screen_time")
internal data class DateScreenTimeDto(
    val alignment: String = HorizontalAlignment.START.name,
    val showScreenTime: Boolean = true,
    val calendarApp: AppIdDto? = null,
    val screenTimeApp: AppIdDto? = null,
) : WidgetDto

@Serializable
internal data class AppIdDto(val packageName: String, val activityName: String, val userSerial: Long)

/**
 * Reads a stored layout (the DataStore value, or a Backup's layout) into a PageLayout. Every reader
 * goes through here, so legacy items (Date & Screen Time) are converted in one place.
 */
internal fun decodePageLayout(stored: String): PageLayout =
    pageLayoutJson.decodeFromString(PageLayoutDto.serializer(), stored).toDomain()

internal fun decodePageLayout(dto: PageLayoutDto): PageLayout = dto.toDomain()

internal fun PageLayoutDto.toDomain(): PageLayout {
    val pages = pages.filter { it.id.isNotBlank() }.map { it.toDomain() }
    if (pages.isEmpty()) return PageLayout.initial()
    return PageLayout(
        pages = pages,
        grid = grid?.let { GridSpec(it.columns, it.rows, it.cellSizeDp) },
        currentPageId = currentPageId,
    )
}

internal fun PageLayout.toDto() = PageLayoutDto(
    pages = pages.map { page ->
        PageDto(
            id = page.id,
            name = page.name,
            items = page.items.map { pageLayoutJson.encodeToJsonElement(it.toDto()) },
        )
    },
    grid = grid?.let { GridSpecDto(it.columns, it.rows, it.cellSizeDp) },
    currentPageId = currentPageId,
)

private fun PageDto.toDomain() = Page(
    id = id,
    name = name,
    items = items.mapNotNull { element ->
        runCatching { pageLayoutJson.decodeFromJsonElement<PageItemDto>(element) }.getOrNull()?.toDomain()
    },
)

private fun PageItemDto.toDomain() = PageItem(
    id = id,
    col = col,
    row = row,
    spanX = spanX,
    spanY = spanY,
    zIndex = zIndex,
    widget = widget.toDomain(),
    card = card,
    spacing = WidgetSpacing.of(externalSpacingDp, gapSpacingDp),
)

private fun PageItem.toDto() = PageItemDto(
    id = id,
    col = col,
    row = row,
    spanX = spanX,
    spanY = spanY,
    zIndex = zIndex,
    widget = widget.toDto(),
    card = card,
    externalSpacingDp = spacing.externalDp,
    gapSpacingDp = spacing.gapDp,
)

private fun WidgetDto.toDomain(): PageWidget = when (this) {
    is ClockDto -> LauncherWidget.Clock(
        alignment = enumOrDefault(alignment, HorizontalAlignment.START),
        app = app?.let { AppId(it.packageName, it.activityName, it.userSerial) },
        showDate = showDate,
        timeFont = timeFont?.let(::decodeFontRef),
        dateFont = dateFont?.let(::decodeFontRef),
        timeScale = LauncherWidget.Clock.coerceScale(timeScale),
        dateScale = LauncherWidget.Clock.coerceScale(dateScale),
    )
    is HostedWidgetDto -> toDomain()
    is AppListDto -> LauncherWidget.AppList(
        slots = slots.map { AppSlot(it.app?.let { app -> AppId(app.packageName, app.activityName, app.userSerial) }, it.customLabel) },
        direction = enumOrDefault(direction, ListDirection.VERTICAL),
        alignment = enumOrDefault(alignment, HorizontalAlignment.START),
        arrangement = Arrangement(
            kind = enumOrDefault(arrangement, ArrangementKind.LIST),
            icons = enumOrDefault(icons, IconPosition.OFF),
            gridLabels = gridLabels,
            columns = Arrangement.coerceColumns(columns),
            size = iconSize?.let { name -> IconSize.entries.firstOrNull { it.name == name } },
        ),
        font = font?.let(::decodeFontRef),
        textSize = textSize?.coerceIn(WidgetTextOverrides.MIN_SP, WidgetTextOverrides.MAX_SP),
    ).resizeAppSlots(slots.size)
    is DateScreenTimeDto -> LauncherWidget.Clock(
        alignment = enumOrDefault(alignment, HorizontalAlignment.START),
        app = calendarApp?.toDomain(),
        showDate = true,
    )
}

private fun PageWidget.toDto(): WidgetDto = when (this) {
    is LauncherWidget.Clock -> ClockDto(
        alignment = alignment.name,
        app = app?.let { AppIdDto(it.packageName, it.activityName, it.userSerial) },
        showDate = showDate,
        timeFont = timeFont?.let(::encodeFontRef),
        dateFont = dateFont?.let(::encodeFontRef),
        timeScale = timeScale,
        dateScale = dateScale,
    )
    is HostedWidget -> toDto()
    is LauncherWidget.AppList -> AppListDto(
        slots = slots.map { AppSlotDto(it.app?.let { app -> AppIdDto(app.packageName, app.activityName, app.userSerial) }, it.customLabel) },
        direction = direction.name,
        alignment = alignment.name,
        icons = arrangement.icons.name,
        arrangement = arrangement.kind.name,
        gridLabels = arrangement.gridLabels,
        columns = arrangement.columns,
        iconSize = arrangement.size?.name,
        font = font?.let(::encodeFontRef),
        textSize = textSize,
    )
}

private fun AppIdDto.toDomain() = AppId(packageName, activityName, userSerial)

private fun AppId.toDto() = AppIdDto(packageName, activityName, userSerial)

private inline fun <reified E : Enum<E>> enumOrDefault(name: String, default: E): E =
    enumValues<E>().firstOrNull { it.name == name } ?: default
