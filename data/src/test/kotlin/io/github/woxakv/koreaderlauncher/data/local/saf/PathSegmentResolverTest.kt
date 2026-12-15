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

    private val usual = "/storage/emulated/0/koreader"

    @Test
    fun `KOReader files are found in a granted folder named otherwise`() {
        val path = "$usual/settings/vocabulary_builder.sqlite3"

        val moved = PathSegmentResolver.relocatedToGrantedKoreader(path, "/storage/emulated/0/KOReader")

        assertEquals("/storage/emulated/0/KOReader/settings/vocabulary_builder.sqlite3", moved)
        assertEquals(
            listOf("settings", "vocabulary_builder.sqlite3"),
            PathSegmentResolver.relativeSegments(moved, "primary:KOReader"),
        )
    }

    @Test
    fun `KOReader files are found in a folder granted on an SD card`() {
        val moved = PathSegmentResolver.relocatedToGrantedKoreader("$usual/history.lua", "/storage/1234-5678/koreader")

        assertEquals(listOf("history.lua"), PathSegmentResolver.relativeSegments(moved, "1234-5678:koreader"))
    }

    @Test
    fun `a grant that is KOReader's usual folder, or holds it, changes nothing`() {
        val path = "$usual/settings.reader.lua"

        assertEquals(path, PathSegmentResolver.relocatedToGrantedKoreader(path, usual))
        assertEquals(path, PathSegmentResolver.relocatedToGrantedKoreader(path, "/storage/emulated/0"))
    }

    @Test
    fun `a path outside KOReader's folder, or beside it, is left alone`() {
        val grant = "/storage/emulated/0/KOReader"

        assertEquals("/storage/emulated/0/Books/a.epub", PathSegmentResolver.relocatedToGrantedKoreader("/storage/emulated/0/Books/a.epub", grant))
        assertEquals("${usual}2/a", PathSegmentResolver.relocatedToGrantedKoreader("${usual}2/a", grant))
    }

    @Test
    fun `relocating twice gives the same path`() {
        val once = PathSegmentResolver.relocatedToGrantedKoreader("$usual/a", "/storage/emulated/0/koreader2")

        assertEquals(once, PathSegmentResolver.relocatedToGrantedKoreader(once, "/storage/emulated/0/koreader2"))
    }
}
