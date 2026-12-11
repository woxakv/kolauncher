package io.github.woxakv.koreaderlauncher.domain.library

/** What can be said about the Library besides its books. */
data class LibraryStatus(
    val booksAccess: Boolean,
    val koreaderAccess: Boolean,
    /** A whole look at the Books folder has finished; until then more books may turn up. */
    val scanned: Boolean,
)
