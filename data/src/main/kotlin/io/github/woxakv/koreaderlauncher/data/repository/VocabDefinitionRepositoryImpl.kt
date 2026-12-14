package io.github.woxakv.koreaderlauncher.data.repository

import androidx.documentfile.provider.DocumentFile
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.data.local.dict.InstalledDictionary
import io.github.woxakv.koreaderlauncher.data.local.dict.StarDictDefinitionDataSource
import io.github.woxakv.koreaderlauncher.data.local.dict.StarDictDictionaryDataSource
import io.github.woxakv.koreaderlauncher.data.local.datastore.VocabDictionarySelectionLocalDataSource
import io.github.woxakv.koreaderlauncher.data.local.saf.KOREADER_ROOT_PATH
import io.github.woxakv.koreaderlauncher.data.local.saf.KoreaderFileResolver
import io.github.woxakv.koreaderlauncher.data.local.saf.StorageAccessLocalDataSource
import io.github.woxakv.koreaderlauncher.data.local.srs.VocabDefinitionCacheDto
import io.github.woxakv.koreaderlauncher.data.local.srs.VocabDefinitionCacheSqliteDataSource
import io.github.woxakv.koreaderlauncher.domain.error.KoreaderError
import io.github.woxakv.koreaderlauncher.domain.model.SkippedDictionary
import io.github.woxakv.koreaderlauncher.domain.model.VocabDefinition
import io.github.woxakv.koreaderlauncher.domain.model.VocabDictionary
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.domain.repository.VocabDefinitionRepository
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * A dictionary folder is named "<prefix>-<source>-<target>" (see
 * [StarDictDictionaryDataSource]); it's monolingual when the two language
 * segments are equal, e.g. "dict-en-en". [InstalledDictionary] only exposes
 * the source segment as [InstalledDictionary.language], so this re-derives
 * both segments from the (already-validated) folder name to tell monolingual
 * apart from bilingual - it never rejects a folder step 3 already accepted.
 */
private val LANGUAGE_PAIR_PATTERN = Regex("^(?:wikdict|dict)-([a-z]{2,3})-([a-z]{2,3})$")

private fun InstalledDictionary.isMonolingual(): Boolean {
    val match = LANGUAGE_PAIR_PATTERN.matchEntire(folderName.lowercase()) ?: return false
    return match.groupValues[1] == match.groupValues[2]
}

/**
 * `@Singleton` is load-bearing: the two caches below are only caches if every
 * caller shares one instance. A single Vocabulary page refresh resolves the
 * same few hundred words through two independent use cases, so without them
 * every word's StarDict lookup is done twice per refresh - minutes of work on
 * a real low-end e-ink device.
 *
 * Neither in-memory cache has eviction: installed StarDict dictionaries are
 * static files a user drops in and leaves alone (the same invariant
 * [io.github.woxakv.koreaderlauncher.data.local.dict.StarDictIndexCacheDataSource]
 * already asserts for its on-disk caches), so there is nothing to invalidate
 * automatically.
 *
 * [lookupDefinition]'s in-memory cache is additionally backed by a persisted
 * one ([VocabDefinitionCacheSqliteDataSource]), because the in-memory cache
 * dies with the process and re-resolving a whole vocabulary on every cold
 * start took minutes on a real device. Its `forceRefresh` flag bypasses both
 * caches and writes the fresh result back to both - the only way a
 * dictionary the user changed gets picked up.
 */
@Singleton
class VocabDefinitionRepositoryImpl @Inject constructor(
    private val storageAccessLocalDataSource: StorageAccessLocalDataSource,
    private val koreaderFileResolver: KoreaderFileResolver,
    private val dictionaryDataSource: StarDictDictionaryDataSource,
    private val definitionDataSource: StarDictDefinitionDataSource,
    private val definitionCacheDataSource: VocabDefinitionCacheSqliteDataSource,
    private val selectionDataSource: VocabDictionarySelectionLocalDataSource,
) : VocabDefinitionRepository {

    private val definitionCache = ConcurrentHashMap<String, VocabDefinition>()
    private val allDefinitionsCache = ConcurrentHashMap<String, List<VocabDefinition>>()

    private class Scan(val dictionaries: List<InstalledDictionary>, val atNanos: Long)

    @Volatile
    private var lastScan: Scan? = null

    /**
     * The installed dictionaries, best first, or null if the folder can't be reached. Listing them
     * through SAF takes long enough that doing it per word made a vocabulary take minutes, so a scan
     * is reused for a short while. No scan is kept from a failure.
     */
    private suspend fun dictionariesByPriority(): List<InstalledDictionary>? {
        val disabled = selectionDataSource.disabled()
        // Never all of them: a selection left over from dictionaries since removed must not leave nothing.
        val all = allDictionariesByPriority() ?: return null
        val selected = all.filterNot { it.folderName in disabled }
        return selected.ifEmpty { all }
    }

    private suspend fun allDictionariesByPriority(): List<InstalledDictionary>? {
        lastScan?.takeIf { System.nanoTime() - it.atNanos < SCAN_REUSE_NANOS }?.let { return it.dictionaries }
        val dictRoot = resolveDictRoot() ?: return null
        val dictionaries = orderedByPriority(dictionaryDataSource.listInstalledDictionaries(dictRoot))
        // An empty folder is looked at again, so that a first dictionary shows up at once.
        if (dictionaries.isNotEmpty()) lastScan = Scan(dictionaries, System.nanoTime())
        return dictionaries
    }

    override suspend fun lookupDefinition(word: String, forceRefresh: Boolean): Try<VocabDefinition> {
        if (!forceRefresh) {
            definitionCache[word]?.let { return Try.Success(it) }

            // Promoted into the in-memory cache so the rest of this process
            // never queries disk for the same word again.
            definitionCacheDataSource.get(word)?.let { cached ->
                val definition = VocabDefinition(
                    text = cached.text,
                    language = cached.language,
                    dictionaryName = cached.dictionaryName,
                )
                definitionCache[word] = definition
                return Try.Success(definition)
            }
        }

        // The failure below is deliberately never cached: a missing dict root
        // means a missing or revoked SAF grant, which is a transient fact
        // about the environment, not a fact about this word. Caching it would
        // permanently block the retry that must succeed once the user
        // re-grants access.
        val dictionaries = dictionariesByPriority()
            ?: return Try.Failure(KoreaderError.VocabularyUnavailable)

        // Known, accepted risk: a word is tagged with the language of
        // whichever installed dictionary happens to contain a matching
        // entry first in priority order. A cross-language homograph (a word
        // spelled the same in two installed languages) can therefore be
        // silently misclassified. There's no signal in
        // vocabulary_builder.sqlite3 to disambiguate with, so this is
        // documented rather than fixed - a future bug report about a
        // misfiled word should point back to this comment.
        for (dictionary in dictionaries) {
            val hit = definitionDataSource.lookup(dictionary, word) ?: continue
            val definition = VocabDefinition(
                text = hit,
                language = dictionary.language,
                dictionaryName = dictionary.bookName,
            )
            cacheDefinition(word, definition)
            return Try.Success(definition)
        }

        // "Not in any installed dictionary" is a real, stable answer about the
        // word, so it is cached exactly like a hit.
        val notFound = VocabDefinition(text = null, language = null, dictionaryName = null)
        cacheDefinition(word, notFound)
        return Try.Success(notFound)
    }

    private suspend fun cacheDefinition(word: String, definition: VocabDefinition) {
        definitionCache[word] = definition
        definitionCacheDataSource.put(
            VocabDefinitionCacheDto(
                word = word,
                text = definition.text,
                language = definition.language,
                dictionaryName = definition.dictionaryName,
            ),
        )
    }

    override suspend fun lookupAllDefinitions(word: String): Try<List<VocabDefinition>> {
        allDefinitionsCache[word]?.let { return Try.Success(it) }

        // As in lookupDefinition, this failure is never cached - it is a
        // missing/revoked SAF grant, not a fact about the word, and caching it
        // would permanently block the retry after the user re-grants access.
        val dictionaries = dictionariesByPriority()
            ?: return Try.Failure(KoreaderError.VocabularyUnavailable)

        // The word's language is decided exactly as lookupDefinition decides
        // it - whichever dictionary has an entry first in priority order -
        // so both methods agree on what language a word is, and so the
        // cross-language homograph caveat documented in lookupDefinition
        // applies here identically.
        val primaryLanguage = dictionaries.firstNotNullOfOrNull { dictionary ->
            definitionDataSource.lookup(dictionary, word)?.let { dictionary.language }
        } ?: run {
            // A confirmed "not found anywhere" is a stable answer about the
            // word, so it is cached exactly like a real result list.
            allDefinitionsCache[word] = emptyList()
            return Try.Success(emptyList())
        }

        // Filtering a list that's already in priority order preserves that
        // order. The dictionary that won the race above is looked up a second
        // time here rather than caching its hit: StarDict lookups are cheap
        // once a dictionary's index/decompressed-.dict caches are warm (they
        // are, by the time a word is being browsed interactively), so the
        // duplicate read is simpler than threading one cached result through
        // two code paths.
        val results = dictionaries
            .filter { it.language == primaryLanguage }
            .mapNotNull { dictionary ->
                val hit = definitionDataSource.lookup(dictionary, word) ?: return@mapNotNull null
                VocabDefinition(
                    text = hit,
                    language = dictionary.language,
                    dictionaryName = dictionary.bookName,
                )
            }

        allDefinitionsCache[word] = results
        return Try.Success(results)
    }

    override suspend fun listDictionaries(): List<VocabDictionary> {
        val all = allDictionariesByPriority() ?: return emptyList()
        val disabled = selectionDataSource.disabled()
        val anySelected = all.any { it.folderName !in disabled }
        return all.map {
            VocabDictionary(it.folderName, it.bookName, it.language, enabled = !anySelected || it.folderName !in disabled)
        }
    }

    override suspend fun setDictionaryEnabled(folderName: String, enabled: Boolean): Boolean {
        val all = allDictionariesByPriority() ?: return false
        val disabled = selectionDataSource.disabled()
        val selected = all.map { it.folderName }.filterNot { it in disabled }.ifEmpty { all.map { it.folderName } }
        val next = if (enabled) selected + folderName else selected - folderName
        if (next.isEmpty()) return false
        selectionDataSource.setDisabled(all.map { it.folderName }.filterNot { it in next }.toSet())
        // Every kept answer was resolved with the old selection.
        definitionCache.clear()
        allDefinitionsCache.clear()
        definitionCacheDataSource.clear()
        return true
    }

    override suspend fun skippedDictionaries(): List<SkippedDictionary> {
        val dictRoot = resolveDictRoot() ?: return emptyList()
        return dictionaryDataSource.scan(dictRoot).skipped
    }

    override suspend fun getAvailableLanguages(): Try<List<String>> {
        val dictionaries = dictionariesByPriority()
            ?: return Try.Failure(KoreaderError.VocabularyUnavailable)
        val monolingualLanguages = dictionaries.filter { it.isMonolingual() }.map { it.language }.toSet()

        // A bilingual dictionary's source language is normally already
        // covered by its paired monolingual dictionary, but if it isn't
        // (no monolingual counterpart installed), it's the only signal for
        // that language and must not be silently dropped.
        val bilingualOnlyLanguages = dictionaries
            .filterNot { it.isMonolingual() }
            .map { it.language }
            .filterNot { it in monolingualLanguages }

        return Try.Success((monolingualLanguages + bilingualOnlyLanguages).distinct().sorted())
    }

    /**
     * Monolingual dictionaries first (they give a same-language definition,
     * the most useful kind), then bilingual ones - both groups alphabetical
     * by folder name for a deterministic result independent of SAF listing
     * order.
     */
    private fun orderedByPriority(dictionaries: List<InstalledDictionary>): List<InstalledDictionary> {
        val (monolingual, bilingual) = dictionaries.partition { it.isMonolingual() }
        return monolingual.sortedBy { it.folderName } + bilingual.sortedBy { it.folderName }
    }

    private suspend fun resolveDictRoot(): DocumentFile? {
        val koreaderTreeUriString = storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.KOREADER)
            ?: return null

        val koreaderRoot = storageAccessLocalDataSource.resolveGrantedRoot(koreaderTreeUriString)
            ?: return null

        return koreaderFileResolver.resolve(koreaderRoot, DICT_ROOT_PATH)
    }

    private companion object {
        const val DICT_ROOT_PATH = "$KOREADER_ROOT_PATH/data/dict"
        const val SCAN_REUSE_NANOS = 60_000_000_000L
    }
}
