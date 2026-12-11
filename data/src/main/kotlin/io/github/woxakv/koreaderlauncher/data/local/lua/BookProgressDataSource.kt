package io.github.woxakv.koreaderlauncher.data.local.lua

import android.content.Context
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import org.luaj.vm2.LuaValue
import java.io.InputStream
import javax.inject.Inject

/** What the app uses from a book's sidecar. A null field is one KOReader didn't write. */
data class BookSidecar(
    /** `summary.status`, such as "reading" or "complete". */
    val status: String? = null,
    /** `summary.rating`: the user's stars, 1 to 5. */
    val rating: Int? = null,
    /** `annotations`: highlighted text with the note beside it, if any; at most [MAX_HIGHLIGHTS], cut to [MAX_HIGHLIGHT_CHARS]. */
    val highlights: List<SidecarHighlight> = emptyList(),
    /** `percent_finished`: the current reading position, from 0 to 1. */
    val percentFinished: Double? = null,
    /** `doc_props.title`: the document's own title, as KOReader read it. */
    val title: String? = null,
    /** `doc_pages`: the page count KOReader last laid the book out with. */
    val pages: Int? = null,
    /** `doc_props.authors`: one string, a line per author. */
    val authors: String? = null,
    /** `doc_props.series`. */
    val series: String? = null,
    /** `doc_props.series_index`. */
    val seriesIndex: String? = null,
)

/** One highlight of a book, as its sidecar holds it. */
data class SidecarHighlight(val text: String, val note: String?)

private const val MAX_HIGHLIGHTS = 30
private const val MAX_HIGHLIGHT_CHARS = 300

class BookProgressDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val luaChunkLoader: LuaChunkLoader,
) {
    /** Null when the file can't be opened; throws when it can't be parsed. */
    suspend fun read(documentFile: DocumentFile): BookSidecar? {
        val stream = context.contentResolver.openInputStream(documentFile.uri) ?: return null
        return stream.use { parse(it) }
    }

    /** Throws when [stream] isn't a sidecar. The caller closes it. */
    suspend fun parse(stream: InputStream): BookSidecar {
        val table = luaChunkLoader.loadTable(stream, "metadata.lua")
        val props = table.get("doc_props")
        return BookSidecar(
            status = table.get("summary").field("status")?.tojstring(),
            highlights = highlights(table.get("annotations")),
            rating = table.get("summary").field("rating")?.toint()?.takeIf { it in 1..5 },
            percentFinished = table.field("percent_finished")?.todouble(),
            title = props.field("title")?.tojstring(),
            pages = table.field("doc_pages")?.toint()?.takeIf { it > 0 },
            authors = props.field("authors")?.tojstring(),
            series = props.field("series")?.tojstring(),
            seriesIndex = props.field("series_index")?.tojstring(),
        )
    }

    /** The highlights of a sidecar's `annotations` array; entries without text are skipped. */
    private fun highlights(annotations: LuaValue): List<SidecarHighlight> {
        if (!annotations.istable()) return emptyList()
        val found = mutableListOf<SidecarHighlight>()
        var index = 1
        while (found.size < MAX_HIGHLIGHTS) {
            val entry = annotations.get(index++)
            if (entry.isnil()) break
            val text = entry.field("text")?.tojstring()?.trim().orEmpty()
            if (text.isEmpty()) continue
            val note = entry.field("note")?.tojstring()?.trim()?.takeIf { it.isNotEmpty() }
            found += SidecarHighlight(text.take(MAX_HIGHLIGHT_CHARS), note?.take(MAX_HIGHLIGHT_CHARS))
        }
        return found
    }

    private fun LuaValue.field(key: String): LuaValue? =
        if (istable()) get(key).takeUnless { it.isnil() } else null
}