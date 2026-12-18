package io.github.woxakv.koreaderlauncher.domain.backup

import io.github.woxakv.koreaderlauncher.domain.page.HostedWidget

/** Starts the key of a font a widget picks in its Advanced Appearance; the value is a font id. */
const val WIDGET_FONT_KEY_PREFIX = "look_font_"

/**
 * Where a widget keeps its own External and Gap spacing in dp, in its settings; [WIDGET_SPACING_FOLLOWS_GLOBAL]
 * (or no value) means it follows the global one.
 */
const val WIDGET_EXTERNAL_KEY = "look_external_dp"
const val WIDGET_GAP_KEY = "look_gap_dp"
const val WIDGET_SPACING_FOLLOWS_GLOBAL = -1

/**
 * The settings of placed widgets. Only this app's own Reading widgets have any that can be read;
 * another app keeps its own to itself. Values are String, Int or Boolean.
 */
interface WidgetSettingsStore {
    suspend fun read(widget: HostedWidget): Map<String, Any>

    /** Gives a newly bound widget the [settings] and redraws it. */
    suspend fun write(widget: HostedWidget, settings: Map<String, Any>)
}
