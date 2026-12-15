package io.github.woxakv.koreaderlauncher.domain.gestures

/** The two volume buttons. */
enum class VolumeKey { UP, DOWN }

/** What a volume key press asks the launcher to do: the next or previous Page, or page of a list. */
enum class KeyAction { NEXT, PREVIOUS }

/**
 * What a press of [key] does under [bindings] (read each time, so a change counts at once), or null when
 * Volume keys is off and the key is left to the system. Volume down is next, volume up is previous, and
 * Reverse swaps them.
 */
fun volumeKeyAction(bindings: GestureBindings, key: VolumeKey): KeyAction? {
    if (!bindings.volumeKeys) return null
    val next = key == if (bindings.volumeKeysReversed) VolumeKey.UP else VolumeKey.DOWN
    return if (next) KeyAction.NEXT else KeyAction.PREVIOUS
}

/** The Page after or before [current] of [count], held within the first and last: the Pages never wrap. */
fun stepPage(current: Int, count: Int, action: KeyAction): Int = when (action) {
    KeyAction.NEXT -> (current + 1).coerceAtMost(count - 1)
    KeyAction.PREVIOUS -> (current - 1).coerceAtLeast(0)
}.coerceAtLeast(0)

/** How far one press scrolls a list: a screenful less one row, and at least one row (or a pixel). */
fun listScrollAmount(viewportPx: Int, rowPx: Int): Int = (viewportPx - rowPx).coerceAtLeast(rowPx).coerceAtLeast(1)
