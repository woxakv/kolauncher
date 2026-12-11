package io.github.woxakv.koreaderlauncher.domain.eink

/**
 * What the device says about itself: Build's brand, manufacturer and model, the highest refresh
 * rate its default display supports, and whether Onyx's e-ink SDK is on the boot classpath.
 */
data class DeviceInfo(
    val brand: String,
    val manufacturer: String,
    val model: String,
    val maxRefreshRate: Float?,
    val hasOnyxClass: Boolean,
)

/** Reads [DeviceInfo] from the running device. */
fun interface DeviceInfoProvider {
    fun deviceInfo(): DeviceInfo
}

/**
 * Guesses whether the device has an e-ink screen, from simple device heuristics. The guess only
 * seeds onboarding's E-ink preset default; nothing else in the launcher depends on it.
 */
object EinkDetector {

    /** Adaptive LCDs can drop this low, so it is compared with the highest supported rate. */
    const val MAX_EINK_REFRESH_RATE = 30f

    private val EINK_ONLY_BRANDS = listOf("onyx", "boox", "dasung", "bigme", "boyue", "meebook", "mudita")

    /** Hisense also sells LCD phones; only these models are its e-ink line. */
    private val HISENSE_EINK_MODELS = Regex("\\bA[579]\\b|TOUCH|HI READER")

    fun isEink(device: DeviceInfo): Boolean =
        hasEinkRefreshRate(device) || device.hasOnyxClass || isKnownEinkMaker(device)

    private fun hasEinkRefreshRate(device: DeviceInfo): Boolean =
        device.maxRefreshRate != null && device.maxRefreshRate <= MAX_EINK_REFRESH_RATE

    // Boox devices report 60 Hz or more, so the refresh rate alone misses them.
    private fun isKnownEinkMaker(device: DeviceInfo): Boolean {
        val makers = listOf(device.brand.lowercase(), device.manufacturer.lowercase())
        if (makers.any { maker -> EINK_ONLY_BRANDS.any { maker.contains(it) } }) return true
        if (makers.any { it.contains("hisense") }) {
            return HISENSE_EINK_MODELS.containsMatchIn(device.model.uppercase())
        }
        return false
    }
}
