package io.github.woxakv.koreaderlauncher.presentation.drawer

import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import androidx.compose.ui.text.TextStyle
import io.github.woxakv.koreaderlauncher.presentation.volumekeys.VolumeKeyScroll
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement as LayoutArrangement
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.woxakv.koreaderlauncher.designsystem.components.KoTextField
import io.github.woxakv.koreaderlauncher.designsystem.theme.KoSpacing
import io.github.woxakv.koreaderlauncher.domain.apps.Arrangement
import io.github.woxakv.koreaderlauncher.domain.apps.IconPosition
import io.github.woxakv.koreaderlauncher.presentation.apps.dp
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
    arrangement: Arrangement = Arrangement(),
    icon: @Composable (T, Dp) -> Unit = { _, _ -> },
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
                VerticalAlignment.TOP -> LayoutArrangement.Top
                VerticalAlignment.MIDDLE -> LayoutArrangement.Center
                VerticalAlignment.BOTTOM -> LayoutArrangement.Bottom
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            sections.forEach { section ->
                if (pinnedHeader == null) item(key = sectionHeaderKey(section.key)) { sectionHeader(section) }
                val iconSize = arrangement.iconSize.dp
                if (arrangement.isGrid) {
                    items(section.items.chunked(arrangement.columns), key = { row -> rowKey(key(row.first())) }) { row ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = KoSpacing.S, vertical = KoSpacing.XS)) {
                            row.forEach { item ->
                                Box(Modifier.weight(1f)) {
                                    ArrangedItem(item, onItemClick, onItemLongClick, label, labelStyle, arrangement, iconSize, icon, badge)
                                    rowMenu(item)
                                }
                            }
                            // The last row keeps its cells the width of the others.
                            repeat(arrangement.columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                } else {
                    items(section.items, key = { rowKey(key(it)) }) { item ->
                        Box {
                            ArrangedItem(item, onItemClick, onItemLongClick, label, labelStyle, arrangement, iconSize, icon, badge)
                            rowMenu(item)
                        }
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

/**
 * One app of a [SearchableAppList]: a row (icon beside the name, or the icon alone) or a Grid cell
 * (icon with the name under it, or the icon alone). A name that isn't drawn is still read aloud.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun <T> ArrangedItem(
    item: T,
    onItemClick: (T) -> Unit,
    onItemLongClick: ((T) -> Unit)?,
    label: (T) -> String,
    labelStyle: TextStyle?,
    arrangement: Arrangement,
    iconSize: Dp,
    icon: @Composable (T, Dp) -> Unit,
    badge: @Composable (T) -> Unit,
) {
    val name = label(item)
    val clickable = Modifier
        .fillMaxWidth()
        .combinedClickable(
            onClick = { onItemClick(item) },
            onLongClick = onItemLongClick?.let { { it(item) } },
        )
        .then(if (arrangement.showsLabel) Modifier else Modifier.semantics { contentDescription = name })
    if (arrangement.isGrid) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = clickable.padding(horizontal = KoSpacing.XS, vertical = KoSpacing.S),
        ) {
            icon(item, iconSize)
            if (arrangement.showsLabel) {
                Text(
                    text = name,
                    // Under an icon the name is smaller than a row's, so a cell fits it on one or two lines.
                    style = (labelStyle ?: MaterialTheme.typography.bodyMedium).copy(fontSize = 15.sp, lineHeight = 20.sp),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = KoSpacing.XS),
                )
            }
        }
        return
    }
    val icons = arrangement.icons
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = clickable
            // Icons are taller than the text, so they eat into the padding.
            .padding(horizontal = KoSpacing.L, vertical = if (icons == IconPosition.OFF) 14.dp else 10.dp),
    ) {
        val textAlign = LocalLabelAlignment.current
        // Pushes name and icon together to the side the alignment setting asks for.
        if (textAlign != TextAlign.Start) Spacer(Modifier.weight(1f))
        if (icons == IconPosition.LEFT) {
            icon(item, iconSize)
            Spacer(Modifier.width(KoSpacing.M))
        }
        if (icons == IconPosition.ONLY) icon(item, iconSize)
        if (arrangement.showsLabel) {
            Text(text = name, style = labelStyle ?: MaterialTheme.typography.titleMedium)
            badge(item)
        }
        if (icons == IconPosition.RIGHT) {
            Spacer(Modifier.width(KoSpacing.M))
            icon(item, iconSize)
        }
        if (textAlign != TextAlign.End) Spacer(Modifier.weight(1f))
    }
}
