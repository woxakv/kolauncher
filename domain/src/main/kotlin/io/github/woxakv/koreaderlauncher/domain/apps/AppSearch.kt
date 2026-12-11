package io.github.woxakv.koreaderlauncher.domain.apps

import java.text.Collator
import java.text.Normalizer

/**
 * The search behind the app drawer and any app picker: keeps the [items]
 * whose [label] contains [query], then sorts them alphabetically for the
 * current locale.
 *
 * Matching ignores case, accents and word separators (spaces, dots, dashes,
 * underscores, apostrophes), so "k9m" finds "K-9 Mail" and "ecran" finds
 * "Écran". A blank query keeps everything.
 */
fun <T> searchByLabel(items: List<T>, query: String, label: (T) -> String): List<T> {
    val needle = normalizeForSearch(query)
    val matching = if (needle.isEmpty()) items else items.filter { normalizeForSearch(label(it)).contains(needle) }
    val collator = Collator.getInstance().apply { strength = Collator.SECONDARY }
    return matching.sortedWith { a, b -> collator.compare(label(a), label(b)) }
}

private val combiningMarks = Regex("\\p{Mn}+")
private val separators = Regex("[\\s._\\-'’]+")

private fun normalizeForSearch(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(combiningMarks, "")
        .replace(separators, "")
        .lowercase()
