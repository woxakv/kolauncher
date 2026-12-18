package io.github.woxakv.koreaderlauncher.domain.apps

/**
 * Which drawable of an Icon pack draws which app: the pack's `appfilter` list, read as component
 * to drawable name. An app the pack doesn't list has none, and keeps its own icon.
 */
class IconPackMapping private constructor(private val drawables: Map<String, String>) {
    fun drawableFor(app: AppId): String? = drawables["${app.packageName}/${app.activityName}"]

    companion object {
        /** [entries] are the `component` and `drawable` attributes of each item, as the pack wrote them. */
        fun of(entries: List<Pair<String, String>>): IconPackMapping {
            val found = LinkedHashMap<String, String>()
            for ((component, drawable) in entries) {
                val key = componentKey(component) ?: continue
                if (drawable.isNotBlank()) found.putIfAbsent(key, drawable)
            }
            return IconPackMapping(found)
        }

        /** `ComponentInfo{pkg/cls}` as `pkg/cls`, with a leading-dot class made whole; null if it isn't one. */
        private fun componentKey(component: String): String? {
            val inner = component.trim().removePrefix("ComponentInfo{").removeSuffix("}")
            if (inner == component.trim()) return null
            val packageName = inner.substringBefore('/', "")
            var className = inner.substringAfter('/', "")
            if (packageName.isEmpty() || className.isEmpty()) return null
            if (className.startsWith('.')) className = packageName + className
            return "$packageName/$className"
        }
    }
}
