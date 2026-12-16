package io.github.woxakv.koreaderlauncher.domain.appearance

/** The app drawer's Advanced Appearance: its own font and size in sp for the app names; null follows the global look. */
data class DrawerText(val font: FontRef? = null, val textSize: Int? = null)
