package io.github.woxakv.koreaderlauncher.domain.page

/**
 * The names the launcher gives Pages it creates, in the App language of that moment. Once saved a
 * name is the user's: a change of language never renames it.
 */
interface PageNames {
    fun home(): String

    /** The name of an added Page, [number] being its position. */
    fun page(number: Int): String

    fun preset(preset: PagePreset): String

    /** For code that has no language to follow, such as tests. */
    object English : PageNames {
        override fun home() = "Home"
        override fun page(number: Int) = "Page $number"
        override fun preset(preset: PagePreset) = when (preset) {
            PagePreset.MINIMAL -> "Minimal"
            PagePreset.READING_DASHBOARD -> "Reading"
        }
    }
}
