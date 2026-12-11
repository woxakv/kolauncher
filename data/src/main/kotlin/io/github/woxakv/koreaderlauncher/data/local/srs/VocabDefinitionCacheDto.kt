package io.github.woxakv.koreaderlauncher.data.local.srs

/**
 * One row of `cached_vocab_definition`. `text`/`language`/`dictionaryName`
 * are all `null` together to represent "confirmed not found in any
 * installed dictionary" - mirrors `VocabDefinition(text = null, language =
 * null, dictionaryName = null)`'s existing meaning in the domain model.
 */
data class VocabDefinitionCacheDto(
    val word: String,
    val text: String?,
    val language: String?,
    val dictionaryName: String?,
)
