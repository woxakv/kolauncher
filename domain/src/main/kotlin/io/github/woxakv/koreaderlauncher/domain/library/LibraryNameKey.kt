package io.github.woxakv.koreaderlauncher.domain.library

import java.text.Normalizer
import java.util.Locale

private val PUNCTUATION_AND_SPACING = Regex("[\\p{P}\\p{Z}\\s]+")

/**
 * What identifies an author or a series: two names with the same key are the same one. Case,
 * punctuation and spacing don't count; word order and accents do.
 */
fun libraryNameKey(name: String): String {
    val composed = Normalizer.normalize(name, Normalizer.Form.NFC).lowercase(Locale.ROOT)
    return composed.replace(PUNCTUATION_AND_SPACING, "").ifEmpty { composed }
}
