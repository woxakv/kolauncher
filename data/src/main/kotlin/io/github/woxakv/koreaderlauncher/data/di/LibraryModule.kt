package io.github.woxakv.koreaderlauncher.data.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.data.library.AndroidPdfCoverRenderer
import io.github.woxakv.koreaderlauncher.data.library.LibraryIndexStore
import io.github.woxakv.koreaderlauncher.data.library.LibraryRepositoryImpl
import io.github.woxakv.koreaderlauncher.data.library.PdfCoverRenderer
import io.github.woxakv.koreaderlauncher.data.local.saf.GrantedFolders
import io.github.woxakv.koreaderlauncher.data.local.saf.SafGrantedFolders
import io.github.woxakv.koreaderlauncher.data.local.saf.SafBooksFolderWriter
import io.github.woxakv.koreaderlauncher.domain.receive.BooksFolderWriter
import io.github.woxakv.koreaderlauncher.domain.receive.ReceiveBookUseCase
import io.github.woxakv.koreaderlauncher.domain.library.GetBookshelfUseCase
import io.github.woxakv.koreaderlauncher.domain.library.GetLibraryNamesUseCase
import io.github.woxakv.koreaderlauncher.domain.library.GetNextInSeriesUseCase
import io.github.woxakv.koreaderlauncher.domain.library.LibraryRepository
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LibraryModule {

    @Provides
    fun provideGrantedFolders(folders: SafGrantedFolders): GrantedFolders = folders

    @Provides
    @Singleton
    fun provideLibraryIndexStore(@ApplicationContext context: Context): LibraryIndexStore =
        LibraryIndexStore(File(context.filesDir, "library"))

    @Provides
    fun providePdfCoverRenderer(): PdfCoverRenderer = AndroidPdfCoverRenderer()

    @Provides
    fun provideLibraryRepository(impl: LibraryRepositoryImpl): LibraryRepository = impl

    @Provides
    fun provideBooksFolderWriter(impl: SafBooksFolderWriter): BooksFolderWriter = impl

    @Provides
    fun provideBookReceiveServer(server: io.github.woxakv.koreaderlauncher.data.network.LocalBookServer): io.github.woxakv.koreaderlauncher.domain.receive.BookReceiveServer = server

    @Provides
    fun provideReceiveBookUseCase(writer: BooksFolderWriter) = ReceiveBookUseCase(writer)

    @Provides
    fun provideGetBookshelfUseCase(repository: LibraryRepository): GetBookshelfUseCase =
        GetBookshelfUseCase(repository)

    @Provides
    fun provideGetNextInSeriesUseCase(repository: LibraryRepository): GetNextInSeriesUseCase =
        GetNextInSeriesUseCase(repository)

    @Provides
    fun provideGetLibraryNamesUseCase(repository: LibraryRepository): GetLibraryNamesUseCase =
        GetLibraryNamesUseCase(repository)
}
