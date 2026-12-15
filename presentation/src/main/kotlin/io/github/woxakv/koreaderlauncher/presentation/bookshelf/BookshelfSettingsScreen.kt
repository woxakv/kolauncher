package io.github.woxakv.koreaderlauncher.presentation.bookshelf

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoNumberedCells
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRadioRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSwitchRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoTextField
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoColors
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfFilter
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfLayout
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfOrder
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfSettings
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.domain.library.LibraryNames
import io.github.woxakv.koreaderlauncher.domain.library.CoverSizeChoice
import io.github.woxakv.koreaderlauncher.domain.library.SetBarSize
import io.github.woxakv.koreaderlauncher.domain.library.StatusFilter
import io.github.woxakv.koreaderlauncher.presentation.library.LibraryNamePickerDialog
import io.github.woxakv.koreaderlauncher.presentation.library.LibraryWidgetSettingsScreen
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text

/**
 * One Bookshelf widget's settings. Nothing is kept until [onSave]; leaving any other way keeps the
 * widget as it was, or doesn't add it.
 */
@Composable
fun BookshelfSettingsScreen(
    settings: BookshelfSettings,
    names: LibraryNames,
    onChange: (BookshelfSettings) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onRescan: () -> Unit,
) {
    LibraryWidgetSettingsScreen("Bookshelf", onSave, onCancel, onRescan) {
        KoSection("Layout") {
            NumberRow(
                title = "Rows",
                range = BookshelfLayout.MIN_ROWS..BookshelfLayout.MAX_ROWS,
                selected = settings.layout.rows,
                onSelect = { onChange(settings.copy(layout = settings.layout.copy(rows = it))) },
            )
            KoDivider()
            NumberRow(
                title = "Columns",
                range = BookshelfLayout.MIN_COLUMNS..BookshelfLayout.MAX_COLUMNS,
                selected = settings.layout.columns,
                onSelect = { onChange(settings.copy(layout = settings.layout.copy(columns = it))) },
            )
        }
        SectionGap()
        KoSection("Cover Size") {
            CoverSizeChoice.entries.forEachIndexed { index, size ->
                if (index > 0) KoDivider()
                KoRadioRow(
                    title = if (size == CoverSizeChoice.AUTO) "Auto: as many as the rows and columns" else size.label,
                    selected = size == settings.coverSize,
                    onSelect = { onChange(settings.copy(coverSize = size)) },
                )
            }
        }
        Text(
            "A larger size draws bigger covers, so fewer fit: the rows and columns above are then the most it shows, and the rest are on the next pages.",
            style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
            color = LocalKoColors.current.ink,
            modifier = Modifier.padding(horizontal = KoSpacing.M, vertical = KoSpacing.S),
        )
        SectionGap()
        KoSection("Page Bar") {
            KoSwitchRow(
                title = "Show page bar",
                checked = settings.showSetBar,
                onCheckedChange = { onChange(settings.copy(showSetBar = it)) },
                supporting = "Without the bar the covers use the full height, and there is no way to change page.",
            )
        }
        if (settings.showSetBar) {
            SectionGap()
            KoSection("Page Bar Size") {
                SetBarSize.entries.forEachIndexed { index, size ->
                    if (index > 0) KoDivider()
                    KoRadioRow(
                        title = size.label,
                        selected = size == settings.setBarSize,
                        onSelect = { onChange(settings.copy(setBarSize = size)) },
                    )
                }
            }
        }
        SectionGap()
        KoSection("Order") {
            settings.orders.forEachIndexed { index, order ->
                if (index > 0) KoDivider()
                KoRadioRow(
                    title = order.label,
                    selected = order == settings.order,
                    onSelect = { onChange(settings.copy(order = order)) },
                )
            }
        }
        SectionGap()
        FilterSection(settings, names, onChange)
        SectionGap()
        KoSection("Group By") {
            GroupBy.entries.forEachIndexed { index, by ->
                if (index > 0) KoDivider()
                KoRadioRow(
                    title = if (by == GroupBy.NONE) "None: show books" else "Stacks by ${by.label.lowercase()}",
                    selected = by == settings.groupBy,
                    onSelect = { onChange(settings.copy(groupBy = by)) },
                )
            }
        }
        Text(
            "Stacks show a few overlapping covers with a name and a count; tapping one opens it in the Library tab. The filter and reading status still decide which books are stacked.",
            style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
            color = LocalKoColors.current.ink,
            modifier = Modifier.padding(horizontal = KoSpacing.M, vertical = KoSpacing.S),
        )
        SectionGap()
        KoSection("Reading Status") {
            StatusFilter.entries.forEachIndexed { index, status ->
                if (index > 0) KoDivider()
                KoRadioRow(
                    title = status.label,
                    selected = status == settings.status,
                    onSelect = { onChange(settings.copy(status = status)) },
                )
            }
        }
        SectionGap()
        KoSection("Minimum Rating") {
            (0..5).forEachIndexed { index, stars ->
                if (index > 0) KoDivider()
                KoRadioRow(
                    title = if (stars == 0) "Any (including unrated)" else "$stars stars or more",
                    selected = stars == settings.minRating,
                    onSelect = { onChange(settings.copy(minRating = stars)) },
                )
            }
        }
        SectionGap()
        KoSection("Finished Books") {
            KoSwitchRow(
                title = "Hide finished books",
                checked = settings.hideFinished,
                onCheckedChange = { onChange(settings.copy(hideFinished = it)) },
            )
        }
    }
}

@Composable
private fun ColumnScope.SectionGap() = Spacer(Modifier.height(KoSpacing.L))

/** A line of the layout table: [title], then a numbered cell for each number; the chosen one is inverted. */
@Composable
private fun NumberRow(title: String, range: IntRange, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.padding(KoSpacing.M)) {
        Text(
            title,
            style = MaterialTheme.typography.styleFor(KoTextRole.Body),
            color = LocalKoColors.current.ink,
        )
        Spacer(Modifier.height(KoSpacing.S))
        KoNumberedCells(range = range, selected = selected, onSelect = onSelect)
    }
}

private enum class FilterKind(val label: String) {
    NONE("None"), AUTHOR("Author"), SERIES("Series"), COLLECTION("Collection"), FOLDER("Folder")
}

private val BookshelfFilter?.kind: FilterKind
    get() = when (this) {
        null -> FilterKind.NONE
        is BookshelfFilter.Author -> FilterKind.AUTHOR
        is BookshelfFilter.Series -> FilterKind.SERIES
        is BookshelfFilter.Collection -> FilterKind.COLLECTION
        is BookshelfFilter.Folder -> FilterKind.FOLDER
    }

/** The one filter, picked by name, and the heading only a filtered shelf can have. */
@Composable
private fun FilterSection(
    settings: BookshelfSettings,
    names: LibraryNames,
    onChange: (BookshelfSettings) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf<FilterKind?>(null) }
    KoSection("Filter") {
        FilterKind.entries.forEachIndexed { index, kind ->
            if (index > 0) KoDivider()
            val enabled = when (kind) {
                FilterKind.NONE -> true
                FilterKind.AUTHOR -> names.authors.isNotEmpty()
                FilterKind.SERIES -> names.series.isNotEmpty()
                FilterKind.COLLECTION -> names.collections.isNotEmpty()
                FilterKind.FOLDER -> names.folders.isNotEmpty()
            }
            val reason = when (kind) {
                FilterKind.NONE -> null
                FilterKind.AUTHOR -> names.noAuthorsReason
                FilterKind.SERIES -> names.noSeriesReason
                FilterKind.COLLECTION -> names.noCollectionsReason
                FilterKind.FOLDER -> names.noFoldersReason
            }
            val chosen = settings.filter?.takeIf { it.kind == kind }
            KoRadioRow(
                title = if (chosen == null) kind.label else "${kind.label}: ${chosen.label}",
                selected = kind == settings.filter.kind,
                onSelect = {
                    if (kind == FilterKind.NONE) onChange(settings.withFilter(null)) else picking = kind
                },
                supporting = reason?.takeUnless { enabled },
                enabled = enabled,
            )
        }
        KoDivider()
        KoSwitchRow(
            title = "Show heading",
            checked = settings.showHeading,
            onCheckedChange = { onChange(settings.copy(showHeading = it)) },
            supporting = "A title above the books, such as the order or the filter's name",
        )
        if (settings.showHeading) {
            KoTextField(
                value = settings.headingText,
                onValueChange = { onChange(settings.copy(headingText = it.take(BookshelfSettings.MAX_HEADING_LENGTH))) },
                placeholder = settings.defaultHeading,
                supportingText = "Leave empty to show \"${settings.defaultHeading}\"",
                modifier = Modifier.fillMaxWidth().padding(horizontal = KoSpacing.M, vertical = KoSpacing.S),
            )
        }
    }

    fun pick(filter: BookshelfFilter) {
        // Picking what is already chosen leaves the order as the user set it.
        if (filter != settings.filter) onChange(settings.withFilter(filter))
        picking = null
    }
    when (picking) {
        FilterKind.AUTHOR -> LibraryNamePickerDialog(
            title = "Author",
            searchPlaceholder = "Search authors",
            emptyText = "No authors found",
            names = names.authors,
            onPick = { pick(BookshelfFilter.Author(it)) },
            onDismiss = { picking = null },
        )

        FilterKind.SERIES -> LibraryNamePickerDialog(
            title = "Series",
            searchPlaceholder = "Search series",
            emptyText = "No series found",
            names = names.series,
            onPick = { pick(BookshelfFilter.Series(it)) },
            onDismiss = { picking = null },
        )

        FilterKind.COLLECTION -> LibraryNamePickerDialog(
            title = "Collection",
            searchPlaceholder = "Search collections",
            emptyText = "No collections found",
            names = names.collections,
            onPick = { pick(BookshelfFilter.Collection(it)) },
            onDismiss = { picking = null },
        )

        FilterKind.FOLDER -> LibraryNamePickerDialog(
            title = "Folder",
            searchPlaceholder = "Search folders",
            emptyText = "No folders found",
            names = names.folders,
            onPick = { pick(BookshelfFilter.Folder(it)) },
            onDismiss = { picking = null },
        )

        FilterKind.NONE, null -> Unit
    }
}

private val StatusFilter.label: String
    get() = when (this) {
        StatusFilter.ALL -> "All books"
        StatusFilter.UNREAD -> "Not started"
        StatusFilter.IN_PROGRESS -> "In progress"
        StatusFilter.FINISHED -> "Finished"
    }

private val SetBarSize.label: String
    get() = when (this) {
        SetBarSize.SMALL -> "Small"
        SetBarSize.MEDIUM -> "Medium"
        SetBarSize.BIG -> "Big"
    }
