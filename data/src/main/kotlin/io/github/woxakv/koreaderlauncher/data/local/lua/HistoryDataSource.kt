package io.github.woxakv.koreaderlauncher.data.local.lua

import android.content.Context
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import org.luaj.vm2.LuaValue
import java.io.InputStream
import javax.inject.Inject

data class HistoryEntryDto(val time: Long, val file: String)

class HistoryDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val luaChunkLoader: LuaChunkLoader,
) {
    // history.lua's entries are already ordered most-recent-first by their
    // Lua array index, so no re-sorting is needed here.
    suspend fun readHistory(documentFile: DocumentFile): List<HistoryEntryDto> {
        val stream = context.contentResolver.openInputStream(documentFile.uri) ?: return emptyList()
        return stream.use { readHistory(it) }
    }

    /** Newest first. The caller closes [stream]. */
    suspend fun readHistory(stream: InputStream): List<HistoryEntryDto> {
        val table = luaChunkLoader.loadTable(stream, "history.lua")

        val entries = mutableListOf<HistoryEntryDto>()
        var index = 1
        while (true) {
            val entry = table.get(index)
            if (entry.isnil()) break
            val time = entry.get("time")
            val file = entry.get("file")
            if (!time.isnil() && !file.isnil()) {
                entries.add(HistoryEntryDto(time = time.tolong(), file = file.tojstring()))
            }
            index++
        }
        return entries
    }

    /**
     * KOReader's `settings/collection.lua`: each collection's name with the files in it, in the
     * order KOReader keeps them. A collection is a table holding a `settings` table and one
     * `{ file, order }` entry per book. The caller closes [stream].
     */
    suspend fun readCollections(stream: InputStream): Map<String, List<String>> {
        val table = luaChunkLoader.loadTable(stream, "collection.lua")
        val collections = linkedMapOf<String, List<String>>()
        var key = LuaValue.NIL
        while (true) {
            val next = table.next(key)
            key = next.arg1()
            if (key.isnil()) break
            val name = key.tojstring()
            val members = next.arg(2)
            if (!members.istable()) continue
            val files = mutableListOf<Pair<Int, String>>()
            var entryKey = LuaValue.NIL
            while (true) {
                val entryNext = members.next(entryKey)
                entryKey = entryNext.arg1()
                if (entryKey.isnil()) break
                val entry = entryNext.arg(2)
                if (!entry.istable()) continue
                val file = entry.get("file")
                if (file.isstring()) {
                    val order = entry.get("order").let { if (it.isnumber()) it.toint() else Int.MAX_VALUE }
                    files += order to file.tojstring()
                }
            }
            collections[name] = files.sortedBy { it.first }.map { it.second }
        }
        return collections
    }
}
