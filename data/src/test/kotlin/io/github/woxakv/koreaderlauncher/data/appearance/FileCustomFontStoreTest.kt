package io.github.woxakv.koreaderlauncher.data.appearance

import android.content.ContentResolver
import android.database.MatrixCursor
import android.net.Uri
import android.provider.OpenableColumns
import io.github.woxakv.koreaderlauncher.domain.appearance.CustomFontStore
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

    private fun storedFont(id: String = "a"): File = File(tempFolder.root, "fonts/$id")

    private fun bytesOf(vararg bytes: Byte): () -> InputStream = { ByteArrayInputStream(bytes) }

    @Test
    fun `a ttf is copied into app storage under its id and its name returned`() = runTest {
        val name = store("myfont.ttf", bytesOf(1, 2, 3)).import(uri, "a")

        assertEquals("myfont.ttf", name)
        assertTrue(byteArrayOf(1, 2, 3).contentEquals(storedFont().readBytes()))
        assertEquals(storedFont(), store(null, { null }).file("a"))
    }

    @Test
    fun `each font has its own file`() = runTest {
        store("first.ttf", bytesOf(1)).import(uri, "a")
        store("Second.OTF", bytesOf(2)).import(uri, "b")

        assertTrue(byteArrayOf(1).contentEquals(storedFont("a").readBytes()))
        assertTrue(byteArrayOf(2).contentEquals(storedFont("b").readBytes()))
    }

    @Test
    fun `a file that is not a ttf or otf, has no name or can't be opened is rejected`() = runTest {
        assertNull(store("document.pdf", bytesOf(1)).import(uri, "a"))
        assertNull(store(null, bytesOf(1)).import(uri, "a"))
        assertNull(store("myfont.ttf", { null }).import(uri, "a"))
        assertFalse(storedFont().exists())
    }

    @Test
    fun `a file that does not parse as a font is rejected and the earlier one kept`() = runTest {
        store("first.ttf", bytesOf(1, 1)).import(uri, "a")

        val name = store("broken.ttf", bytesOf(0), isLoadableFont = { false }).import(uri, "a")

        assertNull(name)
        assertTrue(byteArrayOf(1, 1).contentEquals(storedFont().readBytes()))
        assertEquals(listOf("a"), File(tempFolder.root, "fonts").list()?.toList())
    }

    @Test
    fun `a read failure halfway keeps the earlier file`() = runTest {
        store("first.ttf", bytesOf(1, 1)).import(uri, "a")

        val failing = object : InputStream() {
            override fun read(): Int = throw IOException("gone")
        }
        assertNull(store("second.ttf", { failing }).import(uri, "a"))

        assertTrue(byteArrayOf(1, 1).contentEquals(storedFont().readBytes()))
    }

    @Test
    fun `deleting removes only that font's file`() = runTest {
        val store = store("myfont.ttf", bytesOf(1))
        store.import(uri, "a")
        store.import(uri, "b")

        store.delete("a")
        store.delete("never-there")

        assertNull(store.file("a"))
        assertEquals(storedFont("b"), store.file("b"))
    }

    @Test
    fun `the single font of an earlier version is found, replaced and deleted as the legacy font`() = runTest {
        val old = File(tempFolder.root, "custom_font").apply { writeBytes(byteArrayOf(7)) }
        val store = store("new.ttf", bytesOf(8))

        assertEquals(old, store.file(CustomFontStore.LEGACY_ID))

        store.import(uri, CustomFontStore.LEGACY_ID)
        assertEquals(storedFont(CustomFontStore.LEGACY_ID), store.file(CustomFontStore.LEGACY_ID))
        assertFalse(old.exists())

        old.writeBytes(byteArrayOf(7))
        store.delete(CustomFontStore.LEGACY_ID)
        assertNull(store.file(CustomFontStore.LEGACY_ID))
    }
}
