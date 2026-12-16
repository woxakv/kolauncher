package io.github.woxakv.koreaderlauncher.presentation.language

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.domain.appearance.AppearancePreset
import io.github.woxakv.koreaderlauncher.domain.appearance.ReadingTextSize
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.library.BookshelfOrder
import io.github.woxakv.koreaderlauncher.domain.library.CoverSizeChoice
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.domain.library.LibrarySort
import io.github.woxakv.koreaderlauncher.domain.model.ActivityMetric
import io.github.woxakv.koreaderlauncher.domain.model.ActivityRange

@get:StringRes
val BookshelfOrder.labelRes: Int
    get() = when (this) {
        BookshelfOrder.LATEST_OPENED -> R.string.order_latest_opened
        BookshelfOrder.LATEST_ADDED -> R.string.order_latest_added
        BookshelfOrder.SERIES_NUMBER -> R.string.order_series_number
        BookshelfOrder.TITLE -> R.string.order_title
        BookshelfOrder.AUTHOR -> R.string.order_author
        BookshelfOrder.RATING -> R.string.order_rating
    }

val BookshelfOrder.label: String
    @Composable get() = stringResource(labelRes)

@get:StringRes
val GroupBy.labelRes: Int
    get() = when (this) {
        GroupBy.NONE -> R.string.group_none
        GroupBy.FOLDER -> R.string.group_folder
        GroupBy.AUTHOR -> R.string.group_author
        GroupBy.SERIES -> R.string.group_series
        GroupBy.COLLECTION -> R.string.group_collection
    }

val GroupBy.label: String
    @Composable get() = stringResource(labelRes)

@get:StringRes
val LibrarySort.labelRes: Int
    get() = when (this) {
        LibrarySort.TITLE -> R.string.order_title
        LibrarySort.AUTHOR -> R.string.order_author
        LibrarySort.LATEST_OPENED -> R.string.sort_opened
        LibrarySort.LATEST_ADDED -> R.string.sort_added
        LibrarySort.RATING -> R.string.order_rating
    }

val LibrarySort.label: String
    @Composable get() = stringResource(labelRes)

@get:StringRes
val CoverSizeChoice.labelRes: Int
    get() = when (this) {
        CoverSizeChoice.AUTO -> R.string.size_auto
        CoverSizeChoice.LARGE -> R.string.size_large
        CoverSizeChoice.EXTRA_LARGE -> R.string.size_extra_large
    }

val CoverSizeChoice.label: String
    @Composable get() = stringResource(labelRes)

@get:StringRes
val ReadingTextSize.labelRes: Int
    get() = when (this) {
        ReadingTextSize.SMALL -> R.string.text_size_small
        ReadingTextSize.MEDIUM -> R.string.text_size_medium
        ReadingTextSize.LARGE -> R.string.text_size_large
        ReadingTextSize.EXTRA_LARGE -> R.string.text_size_extra_large
    }

val ReadingTextSize.label: String
    @Composable get() = stringResource(labelRes)

@get:StringRes
val TextRole.labelRes: Int
    get() = when (this) {
        TextRole.SCREEN_TITLE -> R.string.role_screen_title
        TextRole.SECTION_HEADER -> R.string.role_section_header
        TextRole.BODY -> R.string.role_body
        TextRole.SUPPORTING -> R.string.role_supporting
        TextRole.CAPTION -> R.string.role_caption
        TextRole.QUOTE -> R.string.role_quote
    }

val TextRole.label: String
    @Composable get() = stringResource(labelRes)

@get:StringRes
val ActivityRange.labelRes: Int
    get() = when (this) {
        ActivityRange.ONE_MONTH -> R.string.range_1_month
        ActivityRange.THREE_MONTHS -> R.string.range_3_months
        ActivityRange.SIX_MONTHS -> R.string.range_6_months
        ActivityRange.TWELVE_MONTHS -> R.string.range_12_months
    }

val ActivityRange.label: String
    @Composable get() = stringResource(labelRes)

@get:StringRes
val ActivityMetric.labelRes: Int
    get() = when (this) {
        ActivityMetric.PAGES_READ -> R.string.metric_pages_read
        ActivityMetric.TIME_READ -> R.string.metric_time_read
    }

val ActivityMetric.label: String
    @Composable get() = stringResource(labelRes)

@get:StringRes
val AppearancePreset.labelRes: Int
    get() = when (this) {
        AppearancePreset.EINK -> R.string.preset_eink
        AppearancePreset.EINK_COLOUR -> R.string.preset_eink_colour
        AppearancePreset.SOFT -> R.string.preset_soft
    }

val AppearancePreset.label: String
    @Composable get() = stringResource(labelRes)

@get:StringRes
val AppearancePreset.summaryRes: Int
    get() = when (this) {
        AppearancePreset.EINK -> R.string.preset_eink_summary
        AppearancePreset.EINK_COLOUR -> R.string.preset_eink_colour_summary
        AppearancePreset.SOFT -> R.string.preset_soft_summary
    }

val AppearancePreset.summary: String
    @Composable get() = stringResource(summaryRes)
