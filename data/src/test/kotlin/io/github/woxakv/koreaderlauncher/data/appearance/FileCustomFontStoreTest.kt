package io.github.woxakv.koreaderlauncher.data.appearance

import android.content.ContentResolver
import android.database.MatrixCursor
import android.net.Uri
import android.provider.OpenableColumns
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * Ported from an earlier launcher's font manager tests. Whether a file really parses as a font is a framework
 * call (Typeface), so it's passed in: the tests decide which files count as loadable.
 */
@RunWith(RobolectricTestRunner::class)
class FileCustomFontStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val uri = "content://fonts/picked"

    private fun store(
        displayName: String?,
        input: () -> InputStream?,
        isLoadableFont: (File) -> Boolean = { true },
    ): FileCustomFontStore {
        val resolver = mockk<ContentResolver>()
        every { resolver.query(any(), any(), any(), any(), any()) } answers {
            MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME)).apply {
                if (displayName != null) addRow(arrayOf(displayName))
            }
        }
        every { resolver.openInputStream(any<Uri>()) } answers { input() }
        return FileCustomFontStore(
            contentResolver = resolver,
            directory = tempFolder.root,
            isLoadableFont = isLoadableFont,
            ioDispatcher = UnconfinedTestDispatcher(),
        )
    }

    private fun storedFont(): File = File(tempFolder.root, "custom_font")

    @Test
    fun `a ttf is copied into app storage and its name returned`() = runTest {
        val bytes = byteArrayOf(1, 2, 3, 4, 5)

        val name = store("myfont.ttf", { ByteArrayInputStream(bytes) }).import(uri)

        assertEquals("myfont.ttf", name)
        assertTrue(bytes.contentEquals(storedFont().readBytes()))
        assertEquals(storedFont(), store(null, { null }).storedFontFile())
    }

    @Test
    fun `an otf is accepted whatever the extension's case`() = runTest {
        val name = store("MyFont.OTF", { ByteArrayInputStream(byteArrayOf(9, 9)) }).import(uri)

        assertEquals("MyFont.OTF", name)
        assertTrue(byteArrayOf(9, 9).contentEquals(storedFont().readBytes()))
    }

    @Test
    fun `a file that is not a ttf or otf is rejected and nothing is written`() = runTest {
        assertNull(store("document.pdf", { ByteArrayInputStream(byteArrayOf(1)) }).import(uri))
        assertFalse(storedFont().exists())
    }

    @Test
    fun `a file whose name can't be resolved is rejected`() = runTest {
        assertNull(store(null, { ByteArrayInputStream(byteArrayOf(1)) }).import(uri))
        assertFalse(storedFont().exists())
    }

    @Test
    fun `a file that can't be opened is rejected`() = runTest {
        assertNull(store("myfont.ttf", { null }).import(uri))
        assertFalse(storedFont().exists())
    }

    @Test
    fun `a file that does not parse as a font is rejected and the earlier font kept`() = runTest {
        store("first.ttf", { ByteArrayInputStream(byteArrayOf(1, 1)) }).import(uri)

        val name = store(
            "broken.ttf",
            { ByteArrayInputStream(byteArrayOf(0)) },
            isLoadableFont = { it.readBytes().contentEquals(byteArrayOf(1, 1)) },
        ).import(uri)

        assertNull(name)
        assertTrue(byteArrayOf(1, 1).contentEquals(storedFont().readBytes()))
        assertEquals(listOf("custom_font"), tempFolder.root.list()?.toList())
    }

    @Test
    fun `a read failure halfway keeps the earlier font`() = runTest {
        store("first.ttf", { ByteArrayInputStream(byteArrayOf(1, 1)) }).import(uri)

        val failing = object : InputStream() {
            override fun read(): Int = throw IOException("gone")
        }
        assertNull(store("second.ttf", { failing }).import(uri))

        assertTrue(byteArrayOf(1, 1).contentEquals(storedFont().readBytes()))
    }

    @Test
    fun `a new font replaces the earlier one in the single slot`() = runTest {
        store("first.ttf", { ByteArrayInputStream(byteArrayOf(1, 1)) }).import(uri)
        store("second.ttf", { ByteArrayInputStream(byteArrayOf(2, 2, 2)) }).import(uri)

        assertEquals(1, tempFolder.root.listFiles()?.size)
        assertTrue(byteArrayOf(2, 2, 2).contentEquals(storedFont().readBytes()))
    }

    @Test
    fun `no font is stored until one is picked`() = runTest {
        assertNull(store(null, { null }).storedFontFile())
    }

    @Test
    fun `clearing deletes the stored font`() = runTest {
        val store = store("myfont.ttf", { ByteArrayInputStream(byteArrayOf(1)) })
        store.import(uri)

        store.clear()

        assertFalse(storedFont().exists())
        assertNull(store.storedFontFile())
    }

    @Test
    fun `clearing with no font stored does nothing`() = runTest {
        store(null, { null }).clear()
        assertFalse(storedFont().exists())
    }
}
