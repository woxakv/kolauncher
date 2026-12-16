package io.github.woxakv.koreaderlauncher.domain.appearance

/**
 * How large the text of the Reading widgets is drawn, for larger screens. [factor] multiplies each
 * widget's own sizes; [MEDIUM] is the widgets' design sizes. Independent of the launcher's Text size.
 */
enum class ReadingTextSize(val factor: Float) {
    SMALL(0.85f),
    MEDIUM(1f),
    LARGE(1.35f),
    EXTRA_LARGE(1.7f),
}
