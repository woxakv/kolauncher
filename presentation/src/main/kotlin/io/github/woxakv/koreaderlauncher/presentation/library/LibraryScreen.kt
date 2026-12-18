package io.github.woxakv.koreaderlauncher.presentation.library

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDialog
import io.github.woxakv.koreaderlauncher.designsystem.components.KoMenu
import io.github.woxakv.koreaderlauncher.designsystem.components.KoMenuItem
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRadioRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoSection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import io.github.woxakv.koreaderlauncher.presentation.language.text
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.presentation.language.label
import io.github.woxakv.koreaderlauncher.domain.gestures.stepPage
import io.github.woxakv.koreaderlauncher.presentation.volumekeys.VolumeKeyHandler
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import io.github.woxakv.koreaderlauncher.designsystem.components.KoCard
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButton
import io.github.woxakv.koreaderlauncher.designsystem.components.KoButtonVariant
import io.github.woxakv.koreaderlauncher.designsystem.components.KoDivider
import io.github.woxakv.koreaderlauncher.designsystem.components.KoFilterChipRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoRow
import io.github.woxakv.koreaderlauncher.designsystem.components.KoTextField
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoTextRole
import io.github.woxakv.koreaderlauncher.designsystem.theme.styleFor
import io.github.woxakv.koreaderlauncher.domain.library.BookStack
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.domain.library.LibraryBook
import io.github.woxakv.koreaderlauncher.presentation.widget.CoverSize
import io.github.woxakv.koreaderlauncher.presentation.widget.coverBitmap
import io.github.woxakv.koreaderlauncher.presentation.widget.stackTileBitmap
import io.github.woxakv.koreaderlauncher.domain.library.CoverMarks
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import io.github.woxakv.koreaderlauncher.designsystem.theme.LocalKoDarkTheme
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import io.github.woxakv.koreaderlauncher.domain.library.LibrarySort
import io.github.woxakv.koreaderlauncher.domain.library.subtitle

/** Books on a page of the Library tab. The page scrolls; the paging bar below it stays put. */
const val LIBRARY_PAGE_SIZE = 25

/**
 * The whole Library as a searchable, sortable list, a page at a time. Tapping a book opens it in KOReader;
 * Share, in the row's menu, hands the file to another app. One bar fixed at the bottom holds the filter
 * button, the search and the paging; the filter button opens a dialog with Sort, Group by and Receive.
 */
@Composable
fun LibraryScreen(
    state: LibraryTabState,
    onQueryChange: (String) -> Unit,
    onSortChange: (LibrarySort) -> Unit,
    onOpenBook: (LibraryBook) -> Unit,
    onShareBook: (LibraryBook) -> Unit,
    modifier: Modifier = Modifier,
    onGroupByChange: (GroupBy) -> Unit = {},
    onOpenStack: (key: String) -> Unit = {},
    /** Goes up one level out of an open Stack; false when there is none to leave. */
    onBack: () -> Boolean = { false },
    /** Opens the receive-a-book screen; null leaves the button out. */
    onReceive: (() -> Unit)? = null,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    // The dialog closes on Back itself; with it closed, Back leaves an open Stack before it leaves the tab.
    BackHandler(enabled = state.stackTitle != null) { onBack() }
    val resources = LocalContext.current.resources
    val perPage = LIBRARY_PAGE_SIZE
    val pages = ((state.books.size + perPage - 1) / perPage).coerceAtLeast(1)
    val shownPage = page.coerceIn(0, pages - 1)

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = KoSpacing.M)) {
                state.stackTitle?.let { title ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        KoButton(onClick = { page = 0; onBack() }, label = stringResource(R.string.back), variant = KoButtonVariant.Text)
                        Text(title.text(resources), style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader), modifier = Modifier.weight(1f))
                    }
                }
                // The keys stop at the first and last page; the bar below wraps.
                VolumeKeyHandler { action -> page = stepPage(shownPage, pages, action) }
                val shown = state.books.drop(shownPage * perPage).take(perPage)
                if (shown.isEmpty() && state.stacks.isEmpty()) {
                    Text(
                        if (state.libraryEmpty) stringResource(R.string.no_books_found) else stringResource(R.string.no_book_matches),
                        style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
                        modifier = Modifier.padding(vertical = KoSpacing.M),
                    )
                } else {
                    // A long page scrolls inside the space above the bar, which always stays in view.
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        StackGrid(state.stacks, onOpen = { page = 0; onOpenStack(it) })
                        shown.forEachIndexed { index, book ->
                            if (index > 0) KoDivider()
                            BookRow(book, onOpen = { onOpenBook(book) }, onShare = { onShareBook(book) })
                        }
                    }
                }
            }
            LibraryBar(
                query = state.query,
                onQueryChange = {
                    page = 0
                    onQueryChange(it)
                },
                onFilter = { filtersOpen = true },
                page = shownPage,
                pages = pages,
                onPage = { page = it },
            )
        }
        if (filtersOpen) {
            LibraryDialog(
                state = state,
                onSortChange = { page = 0; onSortChange(it) },
                onGroupByChange = { page = 0; onGroupByChange(it) },
                onReceive = onReceive?.let { receive -> { filtersOpen = false; receive() } },
                onDismiss = { filtersOpen = false },
            )
        }
    }
}

/** The bar at the bottom: the filter button, the search box and `‹ 2/4 ›`, which wraps at the ends. */
@Composable
private fun LibraryBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onFilter: () -> Unit,
    page: Int,
    pages: Int,
    onPage: (Int) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        KoDivider()
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = KoSpacing.S, vertical = KoSpacing.XS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KoSpacing.XS),
        ) {
            KoButton(
                onClick = onFilter,
                label = stringResource(R.string.library_filters),
                variant = KoButtonVariant.Secondary,
                contentPadding = PaddingValues(horizontal = KoSpacing.S),
                maxLines = 1,
            )
            KoTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = stringResource(R.string.search_short),
                modifier = Modifier.weight(1f),
            )
            val hasPages = pages > 1
            val previousLabel = stringResource(R.string.previous)
            val nextLabel = stringResource(R.string.next)
            KoButton(
                onClick = { onPage(if (page == 0) pages - 1 else page - 1) },
                label = "\u2039",
                variant = KoButtonVariant.Text,
                enabled = hasPages,
                contentPadding = PaddingValues(horizontal = KoSpacing.XS),
                modifier = Modifier.semantics { contentDescription = previousLabel },
            )
            Text(
                stringResource(R.string.library_page_short, page + 1, pages),
                style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
                maxLines = 1,
            )
            KoButton(
                onClick = { onPage(if (page == pages - 1) 0 else page + 1) },
                label = "\u203a",
                variant = KoButtonVariant.Text,
                enabled = hasPages,
                contentPadding = PaddingValues(horizontal = KoSpacing.XS),
                modifier = Modifier.semantics { contentDescription = nextLabel },
            )
        }
    }
}

/**
 * The filter dialog: Sort, Group by and Receive. It opens at once, with no slide, and a tap on the rest of
 * the screen or Back closes it.
 */
@Composable
private fun LibraryDialog(
    state: LibraryTabState,
    onSortChange: (LibrarySort) -> Unit,
    onGroupByChange: (GroupBy) -> Unit,
    onReceive: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    KoDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.library_filters)) },
        confirmButton = { KoButton(onClick = onDismiss, label = stringResource(R.string.done)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                KoSection(stringResource(R.string.sort_by_title)) {
                    LibrarySort.entries.forEachIndexed { index, sort ->
                        if (index > 0) KoDivider()
                        KoRadioRow(title = sort.label, selected = sort == state.sort, onSelect = { onSortChange(sort) })
                    }
                }
                Spacer(Modifier.height(KoSpacing.M))
                KoSection(stringResource(R.string.group_by_title)) {
                    GroupBy.entries.forEachIndexed { index, by ->
                        if (index > 0) KoDivider()
                        KoRadioRow(title = by.label, selected = by == state.groupBy, onSelect = { onGroupByChange(by) })
                    }
                }
                onReceive?.let { receive ->
                    Spacer(Modifier.height(KoSpacing.M))
                    KoSection(stringResource(R.string.receive)) {
                        KoRow(title = stringResource(R.string.receive_a_book), onClick = receive)
                    }
                }
            }
        },
    )
}

/** One book: its small cover, the title, the author and progress under it, and a menu holding Share. */
@Composable
private fun BookRow(book: LibraryBook, onOpen: () -> Unit, onShare: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = KoSpacing.XS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KoSpacing.S),
    ) {
        BookCover(book)
        Column(Modifier.weight(1f)) {
            Text(book.displayTitle, style = MaterialTheme.typography.styleFor(KoTextRole.Body), maxLines = 2, overflow = TextOverflow.Ellipsis)
            listOfNotNull(book.subtitle(), book.progressLabel()).joinToString(" \u00b7 ").ifBlank { null }?.let {
                Text(it, style = MaterialTheme.typography.styleFor(KoTextRole.Supporting), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box {
            val more = stringResource(R.string.library_row_menu)
            KoButton(
                onClick = { menuOpen = true },
                label = "\u22ee",
                variant = KoButtonVariant.Text,
                contentPadding = PaddingValues(horizontal = KoSpacing.S),
                modifier = Modifier.semantics { contentDescription = more },
            )
            KoMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                KoMenuItem(text = { Text(stringResource(R.string.share)) }, onClick = { menuOpen = false; onShare() })
            }
        }
    }
}

/** Stacks, a few to a row: each its covers piled, with its name and the number of books under it. */
@Composable
private fun StackGrid(stacks: List<BookStack>, onOpen: (key: String) -> Unit) {
    if (stacks.isEmpty()) return
    val dark = LocalKoDarkTheme.current
    stacks.chunked(STACKS_PER_ROW).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(vertical = KoSpacing.S), horizontalArrangement = Arrangement.spacedBy(KoSpacing.S)) {
            row.forEach { stack ->
                val density = LocalDensity.current.density
                val first = stack.covers.firstOrNull()?.coverPath
                val resources = LocalContext.current.resources
                val name = stack.name.text(resources)
                val bitmap by produceState<ImageBitmap?>(null, first, name, stack.count, dark) {
                    value = withContext(Dispatchers.Default) {
                        stackTileBitmap(first, name, stack.count, CoverSize(STACK_PX, STACK_PX * 3 / 2, density = density), dark)
                            .asImageBitmap()
                    }
                }
                Column(
                    Modifier.weight(1f).clickable { onOpen(stack.key) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // The name and the count are in the picture, as in KOReader.
                    bitmap?.let {
                        Image(
                            bitmap = it,
                            contentDescription = "$name, ${resources.getQuantityString(R.plurals.book_count, stack.count, stack.count)}",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } ?: Spacer(Modifier.fillMaxWidth().aspectRatio(2f / 3f))
                }
            }
            // An unfinished last row keeps the Stacks the width of the others.
            repeat(STACKS_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** A book's cover as the widgets draw it (border and shadow), small, beside its row. */
@Composable
private fun BookCover(book: LibraryBook) {
    val dark = LocalKoDarkTheme.current
    val density = LocalDensity.current.density
    val widthPx = (COVER_ROW_DP * density).toInt()
    val bitmap by produceState<ImageBitmap?>(null, book.coverPath, dark, widthPx) {
        value = withContext(Dispatchers.Default) {
            coverBitmap(book.coverPath, CoverSize(widthPx, widthPx * 3 / 2, density = density), CoverMarks(), dark, bare = true)
                .asImageBitmap()
        }
    }
    val shown = bitmap
    if (shown != null) {
        Image(bitmap = shown, contentDescription = null, modifier = Modifier.width(COVER_ROW_DP.dp))
    } else {
        Spacer(Modifier.width(COVER_ROW_DP.dp).height((COVER_ROW_DP * 3 / 2).dp))
    }
}

private const val COVER_ROW_DP = 44
private const val STACKS_PER_ROW = 3
private const val STACK_PX = 240

@Composable
private fun LibraryBook.progressLabel(): String? = when {
    finished -> stringResource(R.string.book_finished)
    progress > 0f -> stringResource(R.string.percent, (progress * 100).toInt())
    else -> null
}
