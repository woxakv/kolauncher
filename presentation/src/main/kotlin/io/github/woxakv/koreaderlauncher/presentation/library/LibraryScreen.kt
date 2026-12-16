package io.github.woxakv.koreaderlauncher.presentation.library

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import io.github.woxakv.koreaderlauncher.domain.library.LibrarySort
import io.github.woxakv.koreaderlauncher.domain.library.subtitle

/** Books on a page of the Library tab. The page scrolls; the paging bar below it stays put. */
const val LIBRARY_PAGE_SIZE = 25

/**
 * The whole Library as a searchable, sortable list, a page at a time. Tapping a book opens it in KOReader;
 * Share hands the file to another app.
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
    // Back leaves an open Stack before it leaves the tab.
    BackHandler(enabled = state.stackTitle != null) { onBack() }
    val resources = LocalContext.current.resources

    Column(modifier = modifier.fillMaxSize().padding(KoSpacing.M)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.library_title), style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle), modifier = Modifier.weight(1f))
            onReceive?.let { KoButton(onClick = it, label = stringResource(R.string.receive), variant = KoButtonVariant.Secondary) }
        }
        Spacer(Modifier.height(KoSpacing.M))
        KoTextField(
            value = state.query,
            onValueChange = {
                page = 0
                onQueryChange(it)
            },
            placeholder = stringResource(R.string.search_library),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(KoSpacing.S))
        KoFilterChipRow(
            options = LibrarySort.entries.map { it to it.label },
            selected = state.sort,
            onSelected = {
                page = 0
                onSortChange(it)
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(KoSpacing.S))
        Text(stringResource(R.string.group_by_title), style = MaterialTheme.typography.styleFor(KoTextRole.Supporting))
        KoFilterChipRow(
            options = GroupBy.entries.map { it to it.label },
            selected = state.groupBy,
            onSelected = {
                page = 0
                onGroupByChange(it)
            },
            modifier = Modifier.fillMaxWidth(),
        )
        state.stackTitle?.let { title ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                KoButton(onClick = { page = 0; onBack() }, label = stringResource(R.string.back), variant = KoButtonVariant.Text)
                Text(title.text(resources), style = MaterialTheme.typography.styleFor(KoTextRole.SectionHeader), modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(KoSpacing.S))
        // A long page scrolls inside the space above the paging bar, which always stays in view.
        Column(Modifier.weight(1f).fillMaxWidth()) {
            val perPage = LIBRARY_PAGE_SIZE
            val pages = ((state.books.size + perPage - 1) / perPage).coerceAtLeast(1)
            val shownPage = page.coerceIn(0, pages - 1)
            // The keys stop at the first and last page; the bar below wraps.
            VolumeKeyHandler { action -> page = stepPage(shownPage, pages, action) }
            val shown = state.books.drop(shownPage * perPage).take(perPage)
            Column(Modifier.fillMaxSize()) {
                if (shown.isEmpty() && state.stacks.isEmpty()) {
                    Text(
                        if (state.libraryEmpty) stringResource(R.string.no_books_found) else stringResource(R.string.no_book_matches),
                        style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
                        modifier = Modifier.padding(vertical = KoSpacing.M),
                    )
                } else {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        StackGrid(state.stacks, onOpen = { page = 0; onOpenStack(it) })
                        shown.forEachIndexed { index, book ->
                            if (index > 0) KoDivider()
                            KoRow(
                                title = book.displayTitle,
                                supporting = listOfNotNull(book.subtitle(), book.progressLabel()).joinToString(" · ")
                                    .ifBlank { null },
                                onClick = { onOpenBook(book) },
                                leading = { BookCover(book) },
                                trailing = {
                                    KoButton(onClick = { onShareBook(book) }, label = stringResource(R.string.share), variant = KoButtonVariant.Text)
                                },
                            )
                        }
                    }
                }
                if (pages > 1) {
                    KoCard(Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(KoSpacing.XS),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KoButton(
                                onClick = { page = if (shownPage == 0) pages - 1 else shownPage - 1 },
                                label = stringResource(R.string.previous),
                                variant = KoButtonVariant.Text,
                            )
                            Text(
                                stringResource(R.string.page_of, shownPage + 1, pages),
                                style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                            KoButton(
                                onClick = { page = if (shownPage == pages - 1) 0 else shownPage + 1 },
                                label = stringResource(R.string.next),
                                variant = KoButtonVariant.Text,
                            )
                        }
                    }
                }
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
