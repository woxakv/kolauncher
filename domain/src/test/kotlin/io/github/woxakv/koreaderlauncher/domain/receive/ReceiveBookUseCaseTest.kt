package io.github.woxakv.koreaderlauncher.domain.receive

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream

class ReceiveBookUseCaseTest {

    private class FakeFolder(
        var access: BooksFolderAccess = BooksFolderAccess.WRITABLE,
        val names: MutableSet<String> = mutableSetOf(),
        var succeeds: Boolean = true,
    ) : BooksFolderWriter {
        val written = mutableListOf<Pair<String, String>>()
        override suspend fun access() = access
        override suspend fun existingNames(): Set<String> = names
        override suspend fun write(name: String, mimeType: String, input: InputStream): Boolean {
            if (succeeds) written += name to mimeType
            return succeeds
        }
    }

    private fun bytes() = ByteArrayInputStream(byteArrayOf(1, 2, 3))

    @Test
    fun `saves a book of the Library under its own name`() = runTest {
        val folder = FakeFolder()

        val result = ReceiveBookUseCase(folder)("Dune.epub") { bytes() }

        assertEquals(ReceiveResult.Saved("Dune.epub"), result)
        assertEquals(listOf("Dune.epub" to "application/epub+zip"), folder.written)
    }

    @Test
    fun `never replaces a file of the same name, whatever its case`() = runTest {
        val folder = FakeFolder(names = mutableSetOf("dune.EPUB", "Dune (2).epub"))

        val result = ReceiveBookUseCase(folder)("Dune.epub") { bytes() }

        assertEquals(ReceiveResult.Saved("Dune (3).epub"), result)
    }

    @Test
    fun `refuses anything that is not a book of the Library`() = runTest {
        val folder = FakeFolder()

        assertEquals(ReceiveResult.NotABook, ReceiveBookUseCase(folder)("notes.txt") { bytes() })
        assertEquals(emptyList<Pair<String, String>>(), folder.written)
    }

    @Test
    fun `keeps only the file name, never a folder`() = runTest {
        val folder = FakeFolder()

        val result = ReceiveBookUseCase(folder)("../../koreader/evil.epub") { bytes() }

        assertEquals(ReceiveResult.Saved("evil.epub"), result)
    }

    @Test
    fun `says why when the Books folder is missing or only readable`() = runTest {
        assertEquals(
            ReceiveResult.NoBooksFolder,
            ReceiveBookUseCase(FakeFolder(access = BooksFolderAccess.NONE))("a.epub") { bytes() },
        )
        assertEquals(
            ReceiveResult.NeedsWriteAccess,
            ReceiveBookUseCase(FakeFolder(access = BooksFolderAccess.READ_ONLY))("a.epub") { bytes() },
        )
    }

    @Test
    fun `a failed write or an unreadable source is a failure`() = runTest {
        assertEquals(ReceiveResult.Failed, ReceiveBookUseCase(FakeFolder(succeeds = false))("a.epub") { bytes() })
        assertEquals(ReceiveResult.Failed, ReceiveBookUseCase(FakeFolder())("a.epub") { null })
    }
}
