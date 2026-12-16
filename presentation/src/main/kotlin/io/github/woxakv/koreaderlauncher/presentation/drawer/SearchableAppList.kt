package io.github.woxakv.koreaderlauncher.presentation.drawer

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.ui.text.TextStyle
import io.github.woxakv.koreaderlauncher.presentation.volumekeys.VolumeKeyScroll
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.woxakv.koreaderlauncher.designsystem.components.KoTextField
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import io.github.woxakv.koreaderlauncher.domain.page.VerticalAlignment
import io.github.woxakv.koreaderlauncher.presentation.appearance.LocalLabelAlignment

/** A titled run of rows in [SearchableAppList]. [key] must be unique among sections. */
data class AppListSection<T>(
    val key: Any,
    val items: List<T>,
)

/** [SearchableAppList] over one untitled section. */
@Composable
fun <T> SearchableAppList(
    query: String,
    items: List<T>,
    label: (T) -> String,
    key: (T) -> Any,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onItemClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    autoFocusSearch: Boolean = false,
    onItemLongClick: ((T) -> Unit)? = null,
    rowMenu: @Composable (T) -> Unit = {},
    searchPlaceholder: String = stringResource(R.string.search_apps),
) = SearchableAppList(
    query = query,
    sections = listOf(AppListSection(key = Unit, items = items)),
    label = label,
    key = key,
    onQueryChange = onQueryChange,
    onSubmit = onSubmit,
    onItemClick = onItemClick,
    modifier = modifier,
    autoFocusSearch = autoFocusSearch,
    onItemLongClick = onItemLongClick,
    rowMenu = rowMenu,
    searchPlaceholder = searchPlaceholder,
)

/**
 * A search field over a list of labelled rows: the app drawer's layout, kept
 * generic so app pickers (App List widget, hidden apps) can reuse it with
 * their own items. Filtering is the caller's job (see searchByLabel).
 *
 * [rowMenu] is drawn inside each row's Box, so a DropdownMenu placed there is
 * anchored to that row (the drawer's long-press menu). [sectionHeader] is
 * drawn above each section's rows (the drawer's work and Private Space
 * headings); by default sections have none.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T> SearchableAppList(
    query: String,
    sections: List<AppListSection<T>>,
    label: (T) -> String,
    key: (T) -> Any,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onItemClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    autoFocusSearch: Boolean = false,
    verticalAlignment: VerticalAlignment = VerticalAlignment.TOP,
    onItemLongClick: ((T) -> Unit)? = null,
    rowMenu: @Composable (T) -> Unit = {},
    sectionHeader: @Composable (AppListSection<T>) -> Unit = {},
    icons: IconPosition = IconPosition.OFF,
    icon: @Composable (T) -> Unit = {},
    badge: @Composable (T) -> Unit = {},
    searchPlaceholder: String = stringResource(R.string.search_apps),
    /** The style of the row labels; null is the Section header one. */
    labelStyle: TextStyle? = null,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    VolumeKeyScroll(listState)

    LaunchedEffect(autoFocusSearch) {
        if (autoFocusSearch) focusRequester.requestFocus()
    }
    // Scrolling means the user is browsing, not typing: give the list the room.
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) keyboard?.hide()
    }

    Column(modifier = modifier.fillMaxSize().imePadding()) {
        KoTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = searchPlaceholder,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(onGo = { onSubmit() }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(KoSpacing.M)
                .focusRequester(focusRequester),
        )
        // One section is one tab (Work, Private Space): its heading belongs under the search field, not
        // inside a list that Middle or Bottom alignment moves.
        val pinnedHeader = sections.singleOrNull()
        if (pinnedHeader != null) sectionHeader(pinnedHeader)
        LazyColumn(
            state = listState,
            verticalArrangement = when (verticalAlignment) {
                VerticalAlignment.TOP -> Arrangement.Top
                VerticalAlignment.MIDDLE -> Arrangement.Center
                VerticalAlignment.BOTTOM -> Arrangement.Bottom
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            sections.forEach { section ->
                if (pinnedHeader == null) item(key = sectionHeaderKey(section.key)) { sectionHeader(section) }
                items(section.items, key = { rowKey(key(it)) }) { item ->
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onItemClick(item) },
                                    onLongClick = onItemLongClick?.let { { it(item) } },
                                )
                                // Icons are taller than the text, so they eat into the padding.
                                .padding(horizontal = KoSpacing.L, vertical = if (icons == IconPosition.OFF) 14.dp else 10.dp),
                        ) {
                            val textAlign = LocalLabelAlignment.current
                            // Pushes name and icon together to the side the alignment setting asks for.
                            if (textAlign != TextAlign.Start) Spacer(Modifier.weight(1f))
                            if (icons == IconPosition.LEFT) {
                                icon(item)
                                Spacer(Modifier.width(KoSpacing.M))
                            }
                            Text(text = label(item), style = labelStyle ?: MaterialTheme.typography.titleMedium)
                            badge(item)
                            if (icons == IconPosition.RIGHT) {
                                Spacer(Modifier.width(KoSpacing.M))
                                icon(item)
                            }
                            if (textAlign != TextAlign.End) Spacer(Modifier.weight(1f))
                        }
                        rowMenu(item)
                    }
                }
            }
        }
    }
}

// LazyColumn saves item state in a Bundle, so its keys must be Bundle-storable.
// Callers pass domain values (AppId, enums), so flatten them to strings here.
internal fun sectionHeaderKey(sectionKey: Any): String = "section:$sectionKey"
internal fun rowKey(itemKey: Any): String = "row:$itemKey"
