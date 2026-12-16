package io.github.woxakv.koreaderlauncher.domain.appearance

/** Which placed widgets have a font picked in their own Advanced Appearance. */
fun interface FontWidgetUsage {
    /** A name for each widget using the font [id], for telling the user before it is deleted. */
    suspend fun widgetsUsing(id: String): List<String>
}
