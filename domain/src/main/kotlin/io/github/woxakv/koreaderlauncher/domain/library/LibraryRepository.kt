package io.github.woxakv.koreaderlauncher.domain.library

import io.github.woxakv.koreaderlauncher.core.result.Try
import kotlinx.coroutines.flow.Flow

/** The Library, as last indexed. */
interface LibraryRepository {
    /** The indexed books, in no particular order, and again after each change. */
    val books: Flow<List<LibraryBook>>

    /**
     * Access and scanning, and again after each change. Re-read when collection starts and by each
     * refresh, so a change of access shows after the next one.
     */
    val status: Flow<LibraryStatus>

    /**
     * Brings the index up to date with the Books folder and KOReader's history, reading only new and
     * changed files. Slow: call it in the background. What is found reaches [books] and is saved as
     * it goes, recently opened books first, so a cancelled call loses little. A failure to look at
     * the folder leaves the index as it was; a subfolder that can't be looked at only keeps the books
     * already indexed under it.
     */
    suspend fun refresh(): Try<Unit>

    /**
     * Re-reads only what reading in KOReader changes, for the books already indexed, without looking
     * for new, changed or removed files. Quick, and doesn't wait for a [refresh] under way.
     */
    suspend fun refreshReading(): Try<Unit>
}
