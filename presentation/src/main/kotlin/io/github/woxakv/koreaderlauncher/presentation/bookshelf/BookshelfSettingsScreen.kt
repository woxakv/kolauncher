package io.github.woxakv.koreaderlauncher.presentation.bookshelf

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalContext
import io.github.woxakv.koreaderlauncher.presentation.language.label
import io.github.woxakv.koreaderlauncher.presentation.language.text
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
    LibraryWidgetSettingsScreen(stringResource(R.string.widget_bookshelf), onSave, onCancel, onRescan) {
        KoSection(stringResource(R.string.layout)) {
            NumberRow(
                title = stringResource(R.string.rows),
                range = BookshelfLayout.MIN_ROWS..BookshelfLayout.MAX_ROWS,
                selected = settings.layout.rows,
                onSelect = { onChange(settings.copy(layout = settings.layout.copy(rows = it))) },
            )
            KoDivider()
            NumberRow(
                title = stringResource(R.string.columns),
                range = BookshelfLayout.MIN_COLUMNS..BookshelfLayout.MAX_COLUMNS,
                selected = settings.layout.columns,
                onSelect = { onChange(settings.copy(layout = settings.layout.copy(columns = it))) },
            )
        }
        SectionGap()
        KoSection(stringResource(R.string.cover_size)) {
            CoverSizeChoice.entries.forEachIndexed { index, size ->
                if (index > 0) KoDivider()
                KoRadioRow(
                    title = if (size == CoverSizeChoice.AUTO) stringResource(R.string.cover_size_auto_shelf) else size.label,
                    selected = size == settings.coverSize,
                    onSelect = { onChange(settings.copy(coverSize = size)) },
                )
            }
        }
        Text(
            stringResource(R.string.cover_size_shelf_note),
            style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
            color = LocalKoColors.current.ink,
            modifier = Modifier.padding(horizontal = KoSpacing.M, vertical = KoSpacing.S),
        )
        SectionGap()
        KoSection(stringResource(R.string.page_bar)) {
            KoSwitchRow(
                title = stringResource(R.string.show_page_bar),
                checked = settings.showSetBar,
                onCheckedChange = { onChange(settings.copy(showSetBar = it)) },
                supporting = stringResource(R.string.page_bar_note),
            )
        }
        if (settings.showSetBar) {
            SectionGap()
            KoSection(stringResource(R.string.page_bar_size)) {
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
        KoSection(stringResource(R.string.order)) {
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
        KoSection(stringResource(R.string.group_by)) {
            GroupBy.entries.forEachIndexed { index, by ->
                if (index > 0) KoDivider()
                KoRadioRow(
                    title = if (by == GroupBy.NONE) stringResource(R.string.group_none_books) else stringResource(R.string.stacks_by, by.label.lowercase()),
                    selected = by == settings.groupBy,
                    onSelect = { onChange(settings.copy(groupBy = by)) },
                )
            }
        }
        Text(
            stringResource(R.string.stacks_note),
            style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
            color = LocalKoColors.current.ink,
            modifier = Modifier.padding(horizontal = KoSpacing.M, vertical = KoSpacing.S),
        )
        SectionGap()
        KoSection(stringResource(R.string.reading_status)) {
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
        KoSection(stringResource(R.string.minimum_rating)) {
            (0..5).forEachIndexed { index, stars ->
                if (index > 0) KoDivider()
                KoRadioRow(
                    title = if (stars == 0) stringResource(R.string.rating_any) else pluralStringResource(R.plurals.stars_or_more, stars, stars),
                    selected = stars == settings.minRating,
                    onSelect = { onChange(settings.copy(minRating = stars)) },
                )
            }
        }
        SectionGap()
        KoSection(stringResource(R.string.finished_books)) {
            KoSwitchRow(
                title = stringResource(R.string.hide_finished_books),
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

private enum class FilterKind(@StringRes val label: Int) {
    NONE(R.string.group_none), AUTHOR(R.string.group_author), SERIES(R.string.group_series),
    COLLECTION(R.string.group_collection), FOLDER(R.string.group_folder),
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
    val resources = LocalContext.current.resources
    KoSection(stringResource(R.string.filter)) {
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
                title = if (chosen == null) {
                    stringResource(kind.label)
                } else {
                    stringResource(R.string.label_and_value, stringResource(kind.label), chosen.label)
                },
                selected = kind == settings.filter.kind,
                onSelect = {
                    if (kind == FilterKind.NONE) onChange(settings.withFilter(null)) else picking = kind
                },
                supporting = reason?.takeUnless { enabled }?.text(resources),
                enabled = enabled,
            )
        }
        KoDivider()
        KoSwitchRow(
            title = stringResource(R.string.show_heading),
            checked = settings.showHeading,
            onCheckedChange = { onChange(settings.copy(showHeading = it)) },
            supporting = stringResource(R.string.show_heading_note),
        )
        if (settings.showHeading) {
            KoTextField(
                value = settings.headingText,
                onValueChange = { onChange(settings.copy(headingText = it.take(BookshelfSettings.MAX_HEADING_LENGTH))) },
                placeholder = settings.defaultHeading.text(resources),
                supportingText = stringResource(R.string.heading_default_note, settings.defaultHeading.text(resources)),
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
            title = stringResource(R.string.group_author),
            searchPlaceholder = stringResource(R.string.search_authors),
            emptyText = stringResource(R.string.notice_no_authors),
            names = names.authors,
            onPick = { pick(BookshelfFilter.Author(it)) },
            onDismiss = { picking = null },
        )

        FilterKind.SERIES -> LibraryNamePickerDialog(
            title = stringResource(R.string.group_series),
            searchPlaceholder = stringResource(R.string.search_series),
            emptyText = stringResource(R.string.notice_no_series),
            names = names.series,
            onPick = { pick(BookshelfFilter.Series(it)) },
            onDismiss = { picking = null },
        )

        FilterKind.COLLECTION -> LibraryNamePickerDialog(
            title = stringResource(R.string.group_collection),
            searchPlaceholder = stringResource(R.string.search_collections),
            emptyText = stringResource(R.string.no_collections_found),
            names = names.collections,
            onPick = { pick(BookshelfFilter.Collection(it)) },
            onDismiss = { picking = null },
        )

        FilterKind.FOLDER -> LibraryNamePickerDialog(
            title = stringResource(R.string.group_folder),
            searchPlaceholder = stringResource(R.string.search_folders),
            emptyText = stringResource(R.string.notice_no_folders),
            names = names.folders,
            onPick = { pick(BookshelfFilter.Folder(it)) },
            onDismiss = { picking = null },
        )

        FilterKind.NONE, null -> Unit
    }
}

private val StatusFilter.label: String
    @Composable get() = when (this) {
        StatusFilter.ALL -> stringResource(R.string.status_all)
        StatusFilter.UNREAD -> stringResource(R.string.status_unread)
        StatusFilter.IN_PROGRESS -> stringResource(R.string.status_in_progress)
        StatusFilter.FINISHED -> stringResource(R.string.status_finished)
    }

private val SetBarSize.label: String
    @Composable get() = when (this) {
        SetBarSize.SMALL -> stringResource(R.string.bar_small)
        SetBarSize.MEDIUM -> stringResource(R.string.bar_medium)
        SetBarSize.BIG -> stringResource(R.string.bar_big)
    }
