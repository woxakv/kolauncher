package io.github.woxakv.koreaderlauncher.domain.model

data class VocabCard(
    val word: VocabWord,
    val direction: VocabCardDirection,
    val definition: VocabDefinition?,
    val state: VocabCardState,
)
