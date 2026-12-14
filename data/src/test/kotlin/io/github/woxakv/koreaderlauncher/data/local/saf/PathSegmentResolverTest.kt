package io.github.woxakv.koreaderlauncher.data.local.saf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PathSegmentResolverTest {

    @Test
    fun `resolves segments when the whole volume was granted`() {
        val segments = PathSegmentResolver.relativeSegments(
            absolutePath = "/storage/emulated/0/Books/Foo.epub",
            treeRootDocumentId = "primary:",
        )

        assertEquals(listOf("Books", "Foo.epub"), segments)
    }

    @Test
    fun `resolves koreader settings path when the whole volume was granted`() {
        val segments = PathSegmentResolver.relativeSegments(
            absolutePath = "/storage/emulated/0/koreader/settings.reader.lua",
            treeRootDocumentId = "primary:",
        )

        assertEquals(listOf("koreader", "settings.reader.lua"), segments)
    }

    @Test
    fun `resolves nested path when only the koreader subfolder was granted`() {
        val segments = PathSegmentResolver.relativeSegments(
            absolutePath = "/storage/emulated/0/koreader/settings/statistics.sqlite3",
            treeRootDocumentId = "primary:koreader",
        )

        assertEquals(listOf("settings", "statistics.sqlite3"), segments)
    }

    @Test
    fun `returns null when the path is outside the granted subfolder`() {
        val segments = PathSegmentResolver.relativeSegments(
            absolutePath = "/storage/emulated/0/Books/Foo.epub",
            treeRootDocumentId = "primary:koreader",
        )

        assertNull(segments)
    }

    @Test
    fun `returns null for a path on another volume than the granted one`() {
        val segments = PathSegmentResolver.relativeSegments(
            absolutePath = "/storage/emulated/0/Books/Foo.epub",
            treeRootDocumentId = "1234-5678:",
        )

        assertNull(segments)
    }

    @Test
    fun `resolves a book on an SD card from a folder granted on it`() {
        assertEquals(
            listOf("Foo.epub"),
            PathSegmentResolver.relativeSegments("/storage/1234-5678/Books/Foo.epub", "1234-5678:Books"),
        )
        assertEquals(
            listOf("Books", "Foo.epub"),
            PathSegmentResolver.relativeSegments("/storage/1234-5678/Books/Foo.epub", "1234-5678:"),
        )
    }

    @Test
    fun `an SD card path may be spelled with media_rw`() {
        assertEquals(
            listOf("Foo.epub"),
            PathSegmentResolver.relativeSegments("/mnt/media_rw/1234-5678/Books/Foo.epub", "1234-5678:Books"),
        )
    }

    @Test
    fun `an SD card folder is not matched by internal storage paths or another card`() {
        assertNull(PathSegmentResolver.relativeSegments("/storage/emulated/0/Books/Foo.epub", "1234-5678:Books"))
        assertNull(PathSegmentResolver.relativeSegments("/storage/9999-0000/Books/Foo.epub", "1234-5678:Books"))
    }

    @Test
    fun `the folder of a granted tree is its device path`() {
        assertEquals("/storage/emulated/0/Books", PathSegmentResolver.rootPath("primary:Books"))
        assertEquals("/storage/emulated/0", PathSegmentResolver.rootPath("primary:"))
        assertEquals("/storage/1234-5678/Books", PathSegmentResolver.rootPath("1234-5678:Books"))
        assertEquals("/storage/1234-5678", PathSegmentResolver.rootPath("1234-5678:"))
        assertNull(PathSegmentResolver.rootPath("no-volume"))
    }

    @Test
    fun `returns null when the absolute path is outside primary storage entirely`() {
        val segments = PathSegmentResolver.relativeSegments(
            absolutePath = "/sdcard1/Books/Foo.epub",
            treeRootDocumentId = "primary:",
        )

        assertNull(segments)
    }
}
