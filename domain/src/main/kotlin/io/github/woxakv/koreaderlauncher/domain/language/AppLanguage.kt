package io.github.woxakv.koreaderlauncher.domain.language

import kotlinx.coroutines.flow.Flow

/** The language of the launcher's own text, dates and numbers. [tag] is empty to follow the system. */
enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    ENGLISH("en"),
    FRENCH("fr"),
    SPANISH("es"),
    CHINESE_SIMPLIFIED("zh-Hans"),
    ;

    companion object {
        /** The choice a language tag such as "fr" or "fr-CA" stands for; anything unknown follows the system. */
        fun ofTag(tag: String?): AppLanguage {
            val parts = tag?.split('-') ?: return SYSTEM
            if (parts.first() == "zh" && isTraditional(parts.drop(1))) return SYSTEM
            return entries.firstOrNull { it.tag.substringBefore('-') == parts.first() && it != SYSTEM } ?: SYSTEM
        }

        /** Chinese is written Traditional where the tag says so, or names no script and such a region. */
        private fun isTraditional(subtags: List<String>): Boolean =
            "Hant" in subtags || ("Hans" !in subtags && subtags.any { it in setOf("TW", "HK", "MO") })
    }
}

interface AppLanguageRepository {
    val language: Flow<AppLanguage>

    suspend fun set(language: AppLanguage)
}
