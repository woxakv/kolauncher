package io.github.woxakv.koreaderlauncher.domain.library

/** A short message about why there is nothing to show. The UI layer puts it into words, in the App language. */
sealed interface Notice {
    data object AllowBooksAccess : Notice
    data object AllowKoreaderAccess : Notice
    data object ScanningLibrary : Notice
    data object StillScanningLibrary : Notice
    data object StillScanning : Notice
    data object EmptyLibrary : Notice
    data object LibraryUnreadable : Notice
    data class NoBooksInSeries(val series: String) : Notice
    data class NoBooksByAuthor(val author: String) : Notice
    data class NoBooksInCollection(val collection: String) : Notice
    data class NoBooksInFolder(val folder: String) : Notice
    data object NoBooksMatch : Notice
    data object NoUnfinishedBooks : Notice
    data object NoBooksOpened : Notice
    data object AllSeriesFinished : Notice
    data object NoSeriesOpened : Notice
    data object NoUnfinishedSeries : Notice
    data object NoAuthors : Notice
    data object NoSeries : Notice
    data object NoFolders : Notice
    data object NoCollections : Notice
    data object CollectionsNeedKoreader : Notice
    data object NoHighlights : Notice
    data object NoWords : Notice
    data object NoWordsMatch : Notice
    data object NoDefinitions : Notice
}
