package io.github.woxakv.koreaderlauncher.data.local.srs

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import io.github.woxakv.koreaderlauncher.core.coroutines.DispatcherProvider
import javax.inject.Inject
import kotlinx.coroutines.withContext

/**
 * Reads and writes this app's cache of resolved StarDict word definitions,
 * so a cold start doesn't have to re-resolve every word against the
 * on-device dictionaries again.
 */
class VocabDefinitionCacheSqliteDataSource @Inject constructor(
    private val databaseHelper: VocabReviewDatabaseHelper,
    private val dispatcherProvider: DispatcherProvider,
) {

    suspend fun get(word: String): VocabDefinitionCacheDto? =
        withContext(dispatcherProvider.io) {
            databaseHelper.readableDatabase.rawQuery(
                "SELECT word, text, language, dictionary_name FROM " +
                    "${VocabReviewDatabaseHelper.TABLE_NAME_DEFINITIONS} WHERE word = ?",
                arrayOf(word),
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    VocabDefinitionCacheDto(
                        word = cursor.getString(cursor.getColumnIndexOrThrow("word")),
                        text = cursor.getString(cursor.getColumnIndexOrThrow("text")),
                        language = cursor.getString(cursor.getColumnIndexOrThrow("language")),
                        dictionaryName = cursor.getString(cursor.getColumnIndexOrThrow("dictionary_name")),
                    )
                } else {
                    null
                }
            }
        }

    suspend fun put(definition: VocabDefinitionCacheDto) =
        withContext(dispatcherProvider.io) {
            databaseHelper.writableDatabase.insertWithOnConflict(
                VocabReviewDatabaseHelper.TABLE_NAME_DEFINITIONS,
                null,
                ContentValues().apply {
                    put("word", definition.word)
                    put("text", definition.text)
                    put("language", definition.language)
                    put("dictionary_name", definition.dictionaryName)
                },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
            Unit
        }

    /** Forgets every kept definition, for when the dictionaries used to resolve them change. */
    suspend fun clear() =
        withContext(dispatcherProvider.io) {
            databaseHelper.writableDatabase.delete(VocabReviewDatabaseHelper.TABLE_NAME_DEFINITIONS, null, null)
            Unit
        }
}
