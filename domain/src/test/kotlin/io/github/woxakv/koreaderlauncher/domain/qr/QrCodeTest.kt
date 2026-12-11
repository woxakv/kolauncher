package io.github.woxakv.koreaderlauncher.domain.qr

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrCodeTest {

    @Test
    fun `a short address fits a small code with finder patterns in three corners`() {
        val qr = QrCode.encode("http://192.168.1.23:45123/0123456789abcdef/")!!
        assertEquals(29, qr.size) // version 3
        listOf(0 to 0, qr.size - 7 to 0, 0 to qr.size - 7).forEach { (x, y) ->
            assertTrue(qr.isDark(x, y) && qr.isDark(x + 6, y + 6) && !qr.isDark(x + 1, y + 1) && qr.isDark(x + 3, y + 3))
        }
    }

    @Test
    fun `text longer than the largest supported version has no code`() {
        assertNotNull(QrCode.encode("x".repeat(QrCode.MAX_BYTES - 2)))
        assertNull(QrCode.encode("x".repeat(QrCode.MAX_BYTES + 1)))
    }

    /** Writes codes to the folder in QR_DUMP so an outside decoder can check them; does nothing without it. */
    @Test
    fun dumpForDecoding() {
        val dir = System.getenv("QR_DUMP") ?: return
        val samples = listOf("a", "http://192.168.1.23:45123/0123456789abcdef/", "http://10.0.0.5:8080/ab", "x".repeat(60), "y".repeat(100), "z".repeat(30))
        samples.forEachIndexed { i, text ->
            val qr = QrCode.encode(text) ?: return@forEachIndexed
            File(dir, "$i.txt").writeText(text + "\n" + (0 until qr.size).joinToString("\n") { y -> (0 until qr.size).joinToString("") { x -> if (qr.isDark(x, y)) "1" else "0" } })
        }
    }
}
