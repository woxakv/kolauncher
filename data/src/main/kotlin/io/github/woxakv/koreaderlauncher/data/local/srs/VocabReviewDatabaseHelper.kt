package io.github.woxakv.koreaderlauncher.data.local.srs

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The only SQLite database this app *writes*. Everything else under
 * `data/local/db` reads a throwaway copy of a KOReader file; this one is
 * ours, holds our own spaced-repetition review state, and is never written
 * back into KOReader's `vocabulary_builder.sqlite3`.
 *
 * Passing a bare file name to [SQLiteOpenHelper] puts the file at
 * `context.getDatabasePath(DATABASE_NAME)` - a real private app database
 * under `/data/data/<pkg>/databases`, deliberately *not* `cacheDir`: review
 * progress has to survive a cache clear, unlike the KOReader-file copies.
 */
@Singleton
class VocabReviewDatabaseHelper @Inject constructor(
    @ApplicationContext context: Context,
) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE vocab_review_state (
                word TEXT NOT NULL,
                direction TEXT NOT NULL,
                ease_factor REAL NOT NULL DEFAULT 2.5,
                interval_days REAL NOT NULL DEFAULT 0,
                due_at INTEGER NOT NULL,
                review_count INTEGER NOT NULL DEFAULT 0,
                lapse_count INTEGER NOT NULL DEFAULT 0,
                updated_at INTEGER NOT NULL,
                PRIMARY KEY (word, direction)
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_vocab_review_due ON vocab_review_state(due_at)")
        db.execSQL(CREATE_TABLE_DEFINITIONS)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 1 is the only schema that has ever shipped, so there is
        // nothing to migrate from yet. A future schema change adds its
        // migration here rather than dropping the table - this data is the
        // user's review history and cannot be rebuilt from KOReader.
        //
        // Version 2 adds `cached_vocab_definition` as a pure addition - a
        // new table alongside `vocab_review_state`, not a migration of it.
        // There is nothing to migrate from for this table either: it never
        // existed before version 2, so every pre-2 install just gets it
        // created empty.
        if (oldVersion < 2) {
            db.execSQL(CREATE_TABLE_DEFINITIONS)
        }
    }

    companion object {
        const val DATABASE_NAME = "vocab_review.sqlite3"
        const val TABLE_NAME = "vocab_review_state"
        const val TABLE_NAME_DEFINITIONS = "cached_vocab_definition"
        private const val DATABASE_VERSION = 2

        private val CREATE_TABLE_DEFINITIONS = """
            CREATE TABLE $TABLE_NAME_DEFINITIONS (
                word TEXT NOT NULL PRIMARY KEY,
                text TEXT,
                language TEXT,
                dictionary_name TEXT
            )
            """.trimIndent()
    }
}
