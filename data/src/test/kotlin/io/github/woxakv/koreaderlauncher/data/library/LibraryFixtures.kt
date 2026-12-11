package io.github.woxakv.koreaderlauncher.data.library

import android.content.Context
import io.github.woxakv.koreaderlauncher.core.result.Try
import io.github.woxakv.koreaderlauncher.domain.repository.StorageAccessRepository
import io.github.woxakv.koreaderlauncher.domain.repository.StorageTarget
import io.github.woxakv.koreaderlauncher.core.coroutines.StandardDispatcherProvider
import io.github.woxakv.koreaderlauncher.data.local.lua.BookProgressDataSource
import io.github.woxakv.koreaderlauncher.data.local.lua.HistoryDataSource
import io.github.woxakv.koreaderlauncher.data.local.lua.LuaChunkLoader
import io.github.woxakv.koreaderlauncher.data.local.saf.GrantedFolders
import io.github.woxakv.koreaderlauncher.data.local.saf.KoreaderFileResolver
import io.github.woxakv.koreaderlauncher.data.local.saf.PartialMd5DataSource
import io.github.woxakv.koreaderlauncher.data.local.saf.SidecarLocator
import org.robolectric.RuntimeEnvironment
import java.io.File

/** Stands in for Android's PdfRenderer, which unit tests don't have. */
class FakePdfCoverRenderer : PdfCoverRenderer {
    var cover: ByteArray? = null
    override fun render(pdf: File): ByteArray? = cover
}

/** The real repository, over fake folders. */
fun libraryRepository(
    folders: GrantedFolders,
    indexDirectory: File,
    pdfCovers: PdfCoverRenderer = FakePdfCoverRenderer(),
    access: StorageAccessRepository = accessTo(folders),
): LibraryRepositoryImpl {
    val context: Context = RuntimeEnvironment.getApplication()
    val dispatchers = StandardDispatcherProvider()
    val luaChunkLoader = LuaChunkLoader(dispatchers)
    val partialMd5 = PartialMd5DataSource(context)
    val store = LibraryIndexStore(indexDirectory)
    return LibraryRepositoryImpl(
        folders,
        HistoryDataSource(context, luaChunkLoader),
        store,
        BookDetailsReader(pdfCovers),
        KoreaderBookData(
            store,
            luaChunkLoader,
            SidecarLocator(KoreaderFileResolver(), partialMd5),
            partialMd5,
            BookProgressDataSource(context, luaChunkLoader),
        ),
        access,
        dispatchers,
    )
}

/** Granted exactly the folders [folders] has a tree for. */
fun accessTo(folders: GrantedFolders) = object : StorageAccessRepository {
    override suspend fun hasAccess(target: StorageTarget) = folders.tree(target) != null
    override suspend fun grantAccess(target: StorageTarget, treeUriString: String): Try<Unit> = Try.Success(Unit)
    override suspend fun grantedTreeUriString(target: StorageTarget): String? = null
    override suspend fun revokeAccess(target: StorageTarget) = Unit
}
