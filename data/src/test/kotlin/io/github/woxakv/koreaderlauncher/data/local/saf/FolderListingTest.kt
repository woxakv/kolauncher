package io.github.woxakv.koreaderlauncher.data.local.saf

import io.github.woxakv.koreaderlauncher.data.library.FakeFolderTree
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FolderListingTest {

    private val usual = "/storage/emulated/0/koreader"

    @Test
    fun `finds KOReader's files in a granted folder named otherwise`() {
        val tree = FakeFolderTree("/storage/emulated/0/KOReader")
        tree.put("history.lua")
        tree.put("settings/collection.lua")
        val listing = FolderListing(tree)

        assertEquals("history.lua", listing.find("$usual/history.lua")?.name)
        assertEquals("collection.lua", listing.find("$usual/settings/collection.lua")?.name)
        assertEquals(listOf("collection.lua"), listing.children("$usual/settings").map { it.name })
    }

    @Test
    fun `finds KOReader's files in a folder granted on an SD card`() {
        val tree = FakeFolderTree("/storage/1234-5678/koreader")
        tree.put("history.lua")

        assertEquals("history.lua", FolderListing(tree).find("$usual/history.lua")?.name)
    }

    @Test
    fun `still finds them when the whole volume or the usual folder was granted`() {
        val volume = FakeFolderTree("/storage/emulated/0")
        volume.put("koreader/history.lua")
        val folder = FakeFolderTree(usual)
        folder.put("history.lua")

        assertEquals("history.lua", FolderListing(volume).find("$usual/history.lua")?.name)
        assertEquals("history.lua", FolderListing(folder).find("$usual/history.lua")?.name)
    }

    @Test
    fun `a book path is not moved into the granted KOReader folder`() {
        val tree = FakeFolderTree("/storage/emulated/0/KOReader")
        tree.put("Foo.epub")

        assertNull(FolderListing(tree).find("/storage/emulated/0/Books/Foo.epub"))
    }
}
