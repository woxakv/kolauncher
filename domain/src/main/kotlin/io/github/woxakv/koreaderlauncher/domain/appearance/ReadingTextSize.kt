package io.github.woxakv.koreaderlauncher.domain.appearance

/**
 * How large the text of the Reading widgets is drawn, for larger screens. [factor] multiplies each
 * widget's own sizes; [MEDIUM] is the widgets' design sizes. Independent of the launcher's Text size.
 */
enum class ReadingTextSize(val label: String, val factor: Float) {
    SMALL("Small", 0.85f),
    MEDIUM("Medium", 1f),
    LARGE("Large", 1.35f),
    EXTRA_LARGE("Extra large", 1.7f),
}
