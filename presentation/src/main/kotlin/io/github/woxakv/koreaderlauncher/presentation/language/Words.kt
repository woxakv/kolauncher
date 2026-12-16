package io.github.woxakv.koreaderlauncher.presentation.language

import android.content.res.Resources
import io.github.woxakv.koreaderlauncher.core.error.AppError
import io.github.woxakv.koreaderlauncher.domain.error.KoreaderError
import io.github.woxakv.koreaderlauncher.domain.library.GroupBy
import io.github.woxakv.koreaderlauncher.domain.library.Notice
import io.github.woxakv.koreaderlauncher.domain.library.ShelfHeading
import io.github.woxakv.koreaderlauncher.domain.library.StackName
import io.github.woxakv.koreaderlauncher.presentation.R

/** A [Notice] in the App language. */
fun Notice.text(resources: Resources): String = when (this) {
    Notice.AllowBooksAccess -> resources.getString(R.string.notice_allow_books)
    Notice.AllowKoreaderAccess -> resources.getString(R.string.notice_allow_koreader)
    Notice.ScanningLibrary -> resources.getString(R.string.notice_scanning_library)
    Notice.StillScanningLibrary -> resources.getString(R.string.notice_still_scanning_library)
    Notice.StillScanning -> resources.getString(R.string.notice_still_scanning)
    Notice.EmptyLibrary -> resources.getString(R.string.notice_empty_library)
    Notice.LibraryUnreadable -> resources.getString(R.string.notice_library_unreadable)
    is Notice.NoBooksInSeries -> resources.getString(R.string.notice_no_books_in_series, series)
    is Notice.NoBooksByAuthor -> resources.getString(R.string.notice_no_books_by, author)
    is Notice.NoBooksInCollection -> resources.getString(R.string.notice_no_books_in_collection, collection)
    is Notice.NoBooksInFolder -> resources.getString(R.string.notice_no_books_in_folder, folder)
    Notice.NoBooksMatch -> resources.getString(R.string.notice_no_books_match)
    Notice.NoUnfinishedBooks -> resources.getString(R.string.notice_no_unfinished_books)
    Notice.NoBooksOpened -> resources.getString(R.string.notice_no_books_opened)
    Notice.AllSeriesFinished -> resources.getString(R.string.notice_all_series_finished)
    Notice.NoSeriesOpened -> resources.getString(R.string.notice_no_series_opened)
    Notice.NoUnfinishedSeries -> resources.getString(R.string.notice_no_unfinished_series)
    Notice.NoAuthors -> resources.getString(R.string.notice_no_authors)
    Notice.NoSeries -> resources.getString(R.string.notice_no_series)
    Notice.NoFolders -> resources.getString(R.string.notice_no_folders)
    Notice.NoCollections -> resources.getString(R.string.notice_no_collections)
    Notice.CollectionsNeedKoreader -> resources.getString(R.string.notice_collections_need_koreader)
    Notice.NoHighlights -> resources.getString(R.string.notice_no_highlights)
    Notice.NoWords -> resources.getString(R.string.notice_no_words)
    Notice.NoWordsMatch -> resources.getString(R.string.notice_no_words_match)
    Notice.NoDefinitions -> resources.getString(R.string.notice_no_definitions)
}

fun ShelfHeading.text(resources: Resources): String = when (this) {
    is ShelfHeading.Words -> text
    is ShelfHeading.ForOrder -> resources.getString(order.labelRes)
}

/** What went wrong reading KOReader's data; anything else keeps its own message. */
fun AppError.text(resources: Resources): String = when (this) {
    KoreaderError.PermissionNotGranted -> resources.getString(R.string.error_no_permission)
    is KoreaderError.DataFolderNotFound -> resources.getString(R.string.error_no_data_folder, path)
    KoreaderError.StatisticsUnavailable -> resources.getString(R.string.error_statistics)
    KoreaderError.VocabularyUnavailable -> resources.getString(R.string.error_vocabulary)
    KoreaderError.NoBookFound -> resources.getString(R.string.error_no_book)
    KoreaderError.ParseTimeout -> resources.getString(R.string.error_parse_timeout)
    is KoreaderError.Unknown -> resources.getString(R.string.error_unexpected, cause)
    else -> message
}

fun StackName.text(resources: Resources): String = when (this) {
    is StackName.Named -> text
    is StackName.Ungrouped -> resources.getString(
        when (by) {
            GroupBy.FOLDER -> R.string.stack_books_folder
            GroupBy.AUTHOR -> R.string.stack_no_author
            GroupBy.SERIES -> R.string.stack_no_series
            GroupBy.COLLECTION, GroupBy.NONE -> R.string.stack_no_collection
        },
    )
}

