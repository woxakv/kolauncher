package io.github.woxakv.koreaderlauncher.data.local.lua

import io.github.woxakv.koreaderlauncher.core.coroutines.StandardDispatcherProvider
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class CollectionsDataSourceTest {

    private val source = HistoryDataSource(mockk(relaxed = true), LuaChunkLoader(StandardDispatcherProvider()))

    // Modeled on (not copied from) KOReader's settings/collection.lua.
    private val chunk = """
        return {
            ["favorites"] = {
                ["settings"] = { ["order"] = 1 },
                ["/storage/emulated/0/Books/B.epub"] = { ["file"] = "/storage/emulated/0/Books/B.epub", ["order"] = 2 },
                ["/storage/emulated/0/Books/A.epub"] = { ["file"] = "/storage/emulated/0/Books/A.epub", ["order"] = 1 },
            },
            ["Later"] = {
                ["settings"] = { ["order"] = 2 },
            },
        }
    """.trimIndent()

    @Test
    fun `reads each collection with its files in KOReader's order`() = runBlocking {
        val collections = source.readCollections(chunk.byteInputStream())

        assertEquals(
            listOf("/storage/emulated/0/Books/A.epub", "/storage/emulated/0/Books/B.epub"),
            collections["favorites"],
        )
        assertEquals(emptyList<String>(), collections["Later"])
    }
}
