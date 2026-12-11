package io.github.woxakv.koreaderlauncher.domain.eink

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EinkDetectorTest {

    // getprop on the device: ro.product.manufacturer=ONYX, ro.product.brand=Onyx, ro.product.model=Palma2.
    private val palma2 = DeviceInfo(
        brand = "Onyx",
        manufacturer = "ONYX",
        model = "Palma2",
        maxRefreshRate = 60f,
        hasOnyxClass = true,
    )

    private val pixel = DeviceInfo(
        brand = "google",
        manufacturer = "Google",
        model = "Pixel 8",
        maxRefreshRate = 120f,
        hasOnyxClass = false,
    )

    @Test
    fun `the Boox Palma 2 is an e-ink device`() {
        assertTrue(EinkDetector.isEink(palma2))
    }

    @Test
    fun `a Pixel is not an e-ink device`() {
        assertFalse(EinkDetector.isEink(pixel))
    }

    @Test
    fun `an unknown device is not e-ink when its refresh rate is unknown`() {
        assertFalse(EinkDetector.isEink(pixel.copy(maxRefreshRate = null)))
    }

    @Test
    fun `a display that tops out at 30 Hz or less is e-ink`() {
        assertTrue(EinkDetector.isEink(pixel.copy(brand = "acme", manufacturer = "Acme", maxRefreshRate = 30f)))
        assertTrue(EinkDetector.isEink(pixel.copy(brand = "acme", manufacturer = "Acme", maxRefreshRate = 5f)))
        assertFalse(EinkDetector.isEink(pixel.copy(brand = "acme", manufacturer = "Acme", maxRefreshRate = 60f)))
    }

    @Test
    fun `Onyx firmware is recognised by its SDK class even under another manufacturer name`() {
        assertTrue(EinkDetector.isEink(pixel.copy(brand = "acme", manufacturer = "Acme", hasOnyxClass = true)))
    }

    @Test
    fun `e-ink-only brands are recognised by brand or manufacturer`() {
        listOf("BOOX", "Dasung", "Bigme", "Boyue", "Meebook", "Mudita").forEach { name ->
            assertTrue(name, EinkDetector.isEink(pixel.copy(brand = name, manufacturer = "Acme")))
            assertTrue(name, EinkDetector.isEink(pixel.copy(brand = "acme", manufacturer = name)))
        }
    }

    @Test
    fun `only Hisense's e-ink line is recognised, not its LCD phones`() {
        val hisense = pixel.copy(brand = "Hisense", manufacturer = "Hisense")
        listOf("A5", "A7 Pro", "A9", "Hisense TOUCH", "HI READER Pro").forEach { model ->
            assertTrue(model, EinkDetector.isEink(hisense.copy(model = model)))
        }
        listOf("Infinity H50", "A50", "U40").forEach { model ->
            assertFalse(model, EinkDetector.isEink(hisense.copy(model = model)))
        }
    }
}
