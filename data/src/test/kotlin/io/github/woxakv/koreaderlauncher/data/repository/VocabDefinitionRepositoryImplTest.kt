package io.github.woxakv.koreaderlauncher.data.repository

import androidx.documentfile.provider.DocumentFile
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.core.result.getOrNull
import io.github.woxakv.koreaderlauncher.data.local.datastore.VocabDictionarySelectionLocalDataSource
import io.github.woxakv.koreaderlauncher.data.local.dict.InstalledDictionary
import io.github.woxakv.koreaderlauncher.data.local.dict.StarDictDefinitionDataSource
import io.github.woxakv.koreaderlauncher.data.local.dict.StarDictDictionaryDataSource
import io.github.woxakv.koreaderlauncher.data.local.saf.KoreaderFileResolver
import io.github.woxakv.koreaderlauncher.data.local.saf.StorageAccessLocalDataSource
import io.github.woxakv.koreaderlauncher.data.local.srs.VocabDefinitionCacheDto
import io.github.woxakv.koreaderlauncher.data.local.srs.VocabDefinitionCacheSqliteDataSource
import io.github.woxakv.koreaderlauncher.domain.error.KoreaderError
import io.github.woxakv.koreaderlauncher.domain.model.VocabDefinition
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class VocabDefinitionRepositoryImplTest {

    // Mirrors the private DICT_ROOT_PATH constant in VocabDefinitionRepositoryImpl.
    private val dictRootPath = "/storage/emulated/0/koreader/data/dict"

    private val storageAccessLocalDataSource = mockk<StorageAccessLocalDataSource>()
    private val koreaderFileResolver = mockk<KoreaderFileResolver>()
    private val dictionaryDataSource = mockk<StarDictDictionaryDataSource>()
    private val definitionDataSource = mockk<StarDictDefinitionDataSource>()

    /**
     * Stands in for the persisted cache's table. It outlives any one
     * repository instance, so a second [newRepository] simulates a cold
     * process: empty in-memory caches, same on-disk rows.
     */
    private val persistedRows = mutableMapOf<String, VocabDefinitionCacheDto>()
    private val definitionCacheDataSource = mockk<VocabDefinitionCacheSqliteDataSource>()
    private val selectionDataSource = mockk<VocabDictionarySelectionLocalDataSource>()

    private fun newRepository() = VocabDefinitionRepositoryImpl(
        storageAccessLocalDataSource,
        koreaderFileResolver,
        dictionaryDataSource,
        definitionDataSource,
        definitionCacheDataSource,
        selectionDataSource,
    )

    private val repository = newRepository()

    private val koreaderRoot = mockk<DocumentFile>(relaxed = true)
    private val dictRoot = mockk<DocumentFile>(relaxed = true)

    private val monolingualEn = InstalledDictionary(
        folderName = "dict-en-en",
        language = "en",
        bookName = "English Dictionary",
        documentFile = mockk(relaxed = true),
    )
    private val bilingualEnFr = InstalledDictionary(
        folderName = "wikdict-en-fr",
        language = "en",
        bookName = "English-French",
        documentFile = mockk(relaxed = true),
    )
    private val bilingualFrEn = InstalledDictionary(
        folderName = "wikdict-fr-en",
        language = "fr",
        bookName = "French-English",
        documentFile = mockk(relaxed = true),
    )
    private val monolingualEs = InstalledDictionary(
        folderName = "dict-es-es",
        language = "es",
        bookName = "Spanish Dictionary",
        documentFile = mockk(relaxed = true),
    )

    @Before
    fun setUp() {
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.KOREADER) } returns
            "content://tree/primary:koreader"
        coEvery { storageAccessLocalDataSource.resolveGrantedRoot("content://tree/primary:koreader") } returns
            koreaderRoot
        coEvery { koreaderFileResolver.resolve(koreaderRoot, dictRootPath) } returns dictRoot

        var disabled = emptySet<String>()
        coEvery { selectionDataSource.disabled() } answers { disabled }
        val disabledSlot = slot<Set<String>>()
        coEvery { selectionDataSource.setDisabled(capture(disabledSlot)) } answers { disabled = disabledSlot.captured }
        coEvery { definitionCacheDataSource.clear() } answers { persistedRows.clear() }

        val wordSlot = slot<String>()
        coEvery { definitionCacheDataSource.get(capture(wordSlot)) } answers { persistedRows[wordSlot.captured] }
        val dtoSlot = slot<VocabDefinitionCacheDto>()
        coEvery { definitionCacheDataSource.put(capture(dtoSlot)) } answers {
            persistedRows[dtoSlot.captured.word] = dtoSlot.captured
        }
    }

    @Test
    fun `an unselected dictionary is left out of lookups and kept answers are dropped`() = runBlocking {
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns
            listOf(monolingualEn, bilingualEnFr)
        coEvery { definitionDataSource.lookup(monolingualEn, "cat") } returns "a pet"
        coEvery { definitionDataSource.lookup(bilingualEnFr, "cat") } returns "chat"

        assertEquals("a pet", repository.lookupDefinition("cat").getOrNull()?.text)

        assertEquals(true, repository.setDictionaryEnabled("dict-en-en", false))

        assertEquals("chat", repository.lookupDefinition("cat").getOrNull()?.text)
        assertEquals(
            listOf(false, true),
            repository.listDictionaries().map { it.enabled },
        )
    }

    @Test
    fun `the last selected dictionary cannot be unselected`() = runBlocking {
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns
            listOf(monolingualEn, bilingualEnFr)

        assertEquals(true, repository.setDictionaryEnabled("dict-en-en", false))
        assertEquals(false, repository.setDictionaryEnabled("wikdict-en-fr", false))
        assertEquals(listOf(false, true), repository.listDictionaries().map { it.enabled })

        assertEquals(true, repository.setDictionaryEnabled("dict-en-en", true))
        assertEquals(listOf(true, true), repository.listDictionaries().map { it.enabled })
    }

    @Test
    fun `a batch of lookups scans the dictionary folders once`() = runBlocking {
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns listOf(monolingualEn)
        coEvery { definitionDataSource.lookup(monolingualEn, any()) } returns "a definition"

        repository.lookupDefinition("one")
        repository.lookupDefinition("two")
        repository.lookupDefinition("three", forceRefresh = true)
        repository.lookupAllDefinitions("four")

        coVerify(exactly = 1) { dictionaryDataSource.listInstalledDictionaries(dictRoot) }
    }

    @Test
    fun `word found only in a bilingual dictionary still returns its source language`() = runBlocking {
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns
            listOf(monolingualEn, bilingualFrEn)
        coEvery { definitionDataSource.lookup(monolingualEn, "chat") } returns null
        coEvery { definitionDataSource.lookup(bilingualFrEn, "chat") } returns "cat"

        val result = repository.lookupDefinition("chat")

        assertEquals(
            Try.Success(VocabDefinition(text = "cat", language = "fr", dictionaryName = "French-English")),
            result,
        )
    }

    @Test
    fun `word found in both a monolingual and a bilingual dictionary returns the monolingual result`() =
        runBlocking {
            // Deliberately listed bilingual-first to prove sorting, not
            // discovery order, decides priority.
            coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns
                listOf(bilingualEnFr, monolingualEn)
            coEvery { definitionDataSource.lookup(monolingualEn, "cat") } returns "a small domesticated feline"
            coEvery { definitionDataSource.lookup(bilingualEnFr, "cat") } returns "chat"

            val result = repository.lookupDefinition("cat")

            assertEquals(
                Try.Success(
                    VocabDefinition(
                        text = "a small domesticated feline",
                        language = "en",
                        dictionaryName = "English Dictionary",
                    ),
                ),
                result,
            )
        }

    @Test
    fun `word in no installed dictionary succeeds with an empty definition, not a failure`() = runBlocking {
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns
            listOf(monolingualEn, bilingualEnFr, bilingualFrEn)
        coEvery { definitionDataSource.lookup(any(), "zzznotaword") } returns null

        val result = repository.lookupDefinition("zzznotaword")

        assertEquals(Try.Success(VocabDefinition(text = null, language = null, dictionaryName = null)), result)
    }

    @Test
    fun `missing koreader grant fails with VocabularyUnavailable rather than an empty definition`() = runBlocking {
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.KOREADER) } returns null

        val result = repository.lookupDefinition("cat")

        assertEquals(Try.Failure(KoreaderError.VocabularyUnavailable), result)
    }

    @Test
    fun `all definitions returns every same-language dictionary with the monolingual one first`() = runBlocking {
        // Deliberately listed bilingual-first to prove sorting, not
        // discovery order, decides the order of the returned list.
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns
            listOf(bilingualEnFr, monolingualEn)
        coEvery { definitionDataSource.lookup(monolingualEn, "cat") } returns "a small domesticated feline"
        coEvery { definitionDataSource.lookup(bilingualEnFr, "cat") } returns "chat"

        val result = repository.lookupAllDefinitions("cat")

        assertEquals(
            Try.Success(
                listOf(
                    VocabDefinition(
                        text = "a small domesticated feline",
                        language = "en",
                        dictionaryName = "English Dictionary",
                    ),
                    VocabDefinition(text = "chat", language = "en", dictionaryName = "English-French"),
                ),
            ),
            result,
        )
    }

    @Test
    fun `all definitions returns a single-element list when only one dictionary has the word`() = runBlocking {
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns
            listOf(monolingualEn, bilingualEnFr)
        coEvery { definitionDataSource.lookup(monolingualEn, "cat") } returns "a small domesticated feline"
        coEvery { definitionDataSource.lookup(bilingualEnFr, "cat") } returns null

        val result = repository.lookupAllDefinitions("cat")

        assertEquals(
            Try.Success(
                listOf(
                    VocabDefinition(
                        text = "a small domesticated feline",
                        language = "en",
                        dictionaryName = "English Dictionary",
                    ),
                ),
            ),
            result,
        )
    }

    @Test
    fun `all definitions for a word in no dictionary succeeds with an empty list, not a failure`() = runBlocking {
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns
            listOf(monolingualEn, bilingualEnFr, bilingualFrEn)
        coEvery { definitionDataSource.lookup(any(), "zzznotaword") } returns null

        val result = repository.lookupAllDefinitions("zzznotaword")

        assertEquals(Try.Success(emptyList<VocabDefinition>()), result)
    }

    @Test
    fun `all definitions excludes a hit from a dictionary of a different language`() = runBlocking {
        // "dict-en-en" sorts before "dict-es-es", so English wins the
        // priority race and the Spanish homograph hit must be excluded:
        // the scope is every same-language dictionary, not every dictionary
        // with any hit.
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns
            listOf(monolingualEs, monolingualEn, bilingualEnFr)
        coEvery { definitionDataSource.lookup(monolingualEn, "pan") } returns "a shallow cooking vessel"
        coEvery { definitionDataSource.lookup(bilingualEnFr, "pan") } returns "poêle"
        coEvery { definitionDataSource.lookup(monolingualEs, "pan") } returns "alimento hecho de harina"

        val result = repository.lookupAllDefinitions("pan")

        assertEquals(
            Try.Success(
                listOf(
                    VocabDefinition(
                        text = "a shallow cooking vessel",
                        language = "en",
                        dictionaryName = "English Dictionary",
                    ),
                    VocabDefinition(text = "poêle", language = "en", dictionaryName = "English-French"),
                ),
            ),
            result,
        )
    }

    @Test
    fun `all definitions with a missing koreader grant fails with VocabularyUnavailable`() = runBlocking {
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.KOREADER) } returns null

        val result = repository.lookupAllDefinitions("cat")

        assertEquals(Try.Failure(KoreaderError.VocabularyUnavailable), result)
    }

    @Test
    fun `a second lookup of the same word is served from cache without touching the dictionaries`() = runBlocking {
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns listOf(monolingualEn)
        coEvery { definitionDataSource.lookup(monolingualEn, "cat") } returns "a small domesticated feline"

        val first = repository.lookupDefinition("cat")
        val second = repository.lookupDefinition("cat")

        assertEquals(first, second)
        // Without the cache this would be two lookups - the exact duplicated
        // work that made a Vocabulary refresh take minutes on a real device.
        coVerify(exactly = 1) { definitionDataSource.lookup(monolingualEn, "cat") }
    }

    @Test
    fun `a VocabularyUnavailable failure is never cached, so a retry after the grant returns works`() = runBlocking {
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.KOREADER) } returns null

        assertEquals(Try.Failure(KoreaderError.VocabularyUnavailable), repository.lookupDefinition("cat"))

        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.KOREADER) } returns
            "content://tree/primary:koreader"
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns listOf(monolingualEn)
        coEvery { definitionDataSource.lookup(monolingualEn, "cat") } returns "a small domesticated feline"

        assertEquals(
            Try.Success(
                VocabDefinition(
                    text = "a small domesticated feline",
                    language = "en",
                    dictionaryName = "English Dictionary",
                ),
            ),
            repository.lookupDefinition("cat"),
        )
    }

    @Test
    fun `a second all-definitions lookup of the same word is served from cache`() = runBlocking {
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns listOf(monolingualEn)
        coEvery { definitionDataSource.lookup(monolingualEn, "cat") } returns "a small domesticated feline"

        val first = repository.lookupAllDefinitions("cat")
        val second = repository.lookupAllDefinitions("cat")

        assertEquals(first, second)
        // Two per uncached call (the language-deciding pass, then the
        // result-building pass), so four without the cache.
        coVerify(exactly = 2) { definitionDataSource.lookup(monolingualEn, "cat") }
    }

    @Test
    fun `all definitions never caches a VocabularyUnavailable failure`() = runBlocking {
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.KOREADER) } returns null

        assertEquals(Try.Failure(KoreaderError.VocabularyUnavailable), repository.lookupAllDefinitions("cat"))

        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.KOREADER) } returns
            "content://tree/primary:koreader"
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns listOf(monolingualEn)
        coEvery { definitionDataSource.lookup(monolingualEn, "cat") } returns "a small domesticated feline"

        assertEquals(
            Try.Success(
                listOf(
                    VocabDefinition(
                        text = "a small domesticated feline",
                        language = "en",
                        dictionaryName = "English Dictionary",
                    ),
                ),
            ),
            repository.lookupAllDefinitions("cat"),
        )
    }

    @Test
    fun `available languages includes a bilingual-only source language with no monolingual counterpart`() =
        runBlocking {
            coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns
                listOf(monolingualEn, bilingualFrEn)

            val result = repository.getAvailableLanguages()

            assertEquals(Try.Success(listOf("en", "fr")), result)
        }

    @Test
    fun `a cold instance serves a persisted definition without any StarDict lookup`() = runBlocking {
        persistedRows["cat"] = VocabDefinitionCacheDto(
            word = "cat",
            text = "a small domesticated feline",
            language = "en",
            dictionaryName = "English Dictionary",
        )

        val result = newRepository().lookupDefinition("cat")

        assertEquals(
            Try.Success(
                VocabDefinition(
                    text = "a small domesticated feline",
                    language = "en",
                    dictionaryName = "English Dictionary",
                ),
            ),
            result,
        )
        coVerify(exactly = 0) { definitionDataSource.lookup(any(), any()) }
    }

    @Test
    fun `a persisted hit is promoted to memory so a repeat lookup skips the disk too`() = runBlocking {
        persistedRows["cat"] = VocabDefinitionCacheDto("cat", "a small domesticated feline", "en", "English Dictionary")
        val coldRepository = newRepository()

        coldRepository.lookupDefinition("cat")
        coldRepository.lookupDefinition("cat")

        coVerify(exactly = 1) { definitionCacheDataSource.get("cat") }
    }

    @Test
    fun `a genuine miss resolves from StarDict and writes through to the persisted cache`() = runBlocking {
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns listOf(monolingualEn)
        coEvery { definitionDataSource.lookup(monolingualEn, "cat") } returns "a small domesticated feline"

        repository.lookupDefinition("cat")

        assertEquals(
            VocabDefinitionCacheDto(
                word = "cat",
                text = "a small domesticated feline",
                language = "en",
                dictionaryName = "English Dictionary",
            ),
            definitionCacheDataSource.get("cat"),
        )
    }

    @Test
    fun `the persisted not-found shape round-trips through a cold instance`() = runBlocking {
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns listOf(monolingualEn)
        coEvery { definitionDataSource.lookup(monolingualEn, "zzznotaword") } returns null

        repository.lookupDefinition("zzznotaword")
        val coldResult = newRepository().lookupDefinition("zzznotaword")

        assertEquals(Try.Success(VocabDefinition(text = null, language = null, dictionaryName = null)), coldResult)
        // Once by the first (warm) instance; the cold one must not repeat it.
        coVerify(exactly = 1) { definitionDataSource.lookup(monolingualEn, "zzznotaword") }
    }

    @Test
    fun `forceRefresh bypasses both caches and overwrites both with the fresh result`() = runBlocking {
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns listOf(monolingualEn)
        coEvery { definitionDataSource.lookup(monolingualEn, "cat") } returns "old definition"
        repository.lookupDefinition("cat")
        // Now present in both the in-memory and the persisted cache.

        coEvery { definitionDataSource.lookup(monolingualEn, "cat") } returns "new definition"
        val refreshed = repository.lookupDefinition("cat", forceRefresh = true)

        val expected = VocabDefinition(text = "new definition", language = "en", dictionaryName = "English Dictionary")
        assertEquals(Try.Success(expected), refreshed)
        coVerify(exactly = 2) { definitionDataSource.lookup(monolingualEn, "cat") }
        // Persisted cache overwritten...
        assertEquals(
            VocabDefinitionCacheDto("cat", "new definition", "en", "English Dictionary"),
            definitionCacheDataSource.get("cat"),
        )
        // ...and so is the in-memory one: a plain lookup now returns the
        // fresh value without another StarDict call.
        assertEquals(Try.Success(expected), repository.lookupDefinition("cat"))
        coVerify(exactly = 2) { definitionDataSource.lookup(monolingualEn, "cat") }
    }

    @Test
    fun `forceRefresh still calls StarDict even when the fresh result is identical`() = runBlocking {
        coEvery { dictionaryDataSource.listInstalledDictionaries(dictRoot) } returns listOf(monolingualEn)
        coEvery { definitionDataSource.lookup(monolingualEn, "cat") } returns "a small domesticated feline"
        repository.lookupDefinition("cat")

        repository.lookupDefinition("cat", forceRefresh = true)

        coVerify(exactly = 2) { definitionDataSource.lookup(monolingualEn, "cat") }
        coVerify(exactly = 2) { definitionCacheDataSource.put(match { it.word == "cat" }) }
    }

    @Test
    fun `a VocabularyUnavailable failure is never written to the persisted cache`() = runBlocking {
        coEvery { storageAccessLocalDataSource.grantedTreeUriString(StorageTarget.KOREADER) } returns null

        assertEquals(Try.Failure(KoreaderError.VocabularyUnavailable), repository.lookupDefinition("cat"))
        assertEquals(
            Try.Failure(KoreaderError.VocabularyUnavailable),
            repository.lookupDefinition("cat", forceRefresh = true),
        )

        coVerify(exactly = 0) { definitionCacheDataSource.put(any()) }
        assertNull(persistedRows["cat"])
    }
}
