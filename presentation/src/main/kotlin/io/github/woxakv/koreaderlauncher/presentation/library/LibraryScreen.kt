package io.github.woxakv.koreaderlauncher.presentation.library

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
import io.github.woxakv.koreaderlauncher.domain.library.LibraryBook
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
    /** Opens the receive-a-book screen; null leaves the button out. */
    onReceive: (() -> Unit)? = null,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize().padding(KoSpacing.M)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Library", style = MaterialTheme.typography.styleFor(KoTextRole.ScreenTitle), modifier = Modifier.weight(1f))
            onReceive?.let { KoButton(onClick = it, label = "Receive", variant = KoButtonVariant.Secondary) }
        }
        Spacer(Modifier.height(KoSpacing.M))
        KoTextField(
            value = state.query,
            onValueChange = {
                page = 0
                onQueryChange(it)
            },
            placeholder = "Search title, author or series",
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
        // A long page scrolls inside the space above the paging bar, which always stays in view.
        Column(Modifier.weight(1f).fillMaxWidth()) {
            val perPage = LIBRARY_PAGE_SIZE
            val pages = ((state.books.size + perPage - 1) / perPage).coerceAtLeast(1)
            val shownPage = page.coerceIn(0, pages - 1)
            val shown = state.books.drop(shownPage * perPage).take(perPage)
            Column(Modifier.fillMaxSize()) {
                if (shown.isEmpty()) {
                    Text(
                        if (state.libraryEmpty) "No books found in your Books folder yet" else "No book matches your search",
                        style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
                        modifier = Modifier.padding(vertical = KoSpacing.M),
                    )
                } else {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        shown.forEachIndexed { index, book ->
                            if (index > 0) KoDivider()
                            KoRow(
                                title = book.displayTitle,
                                supporting = listOfNotNull(book.subtitle(), book.progressLabel()).joinToString(" · ")
                                    .ifBlank { null },
                                onClick = { onOpenBook(book) },
                                trailing = {
                                    KoButton(onClick = { onShareBook(book) }, label = "Share", variant = KoButtonVariant.Text)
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
                                label = "Previous",
                                variant = KoButtonVariant.Text,
                            )
                            Text(
                                "Page ${shownPage + 1} of $pages",
                                style = MaterialTheme.typography.styleFor(KoTextRole.Supporting),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                            KoButton(
                                onClick = { page = if (shownPage == pages - 1) 0 else shownPage + 1 },
                                label = "Next",
                                variant = KoButtonVariant.Text,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun LibraryBook.progressLabel(): String? = when {
    finished -> "Finished"
    progress > 0f -> "${(progress * 100).toInt()}%"
    else -> null
}
