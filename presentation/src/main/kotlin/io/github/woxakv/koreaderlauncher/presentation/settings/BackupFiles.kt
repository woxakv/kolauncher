package io.github.woxakv.koreaderlauncher.presentation.settings

import android.content.Context
import android.net.Uri
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** The files the user picks for Export and Import. */
interface BackupFiles {
    /** The text of the file at [uri], or null if it can't be read. */
    suspend fun read(uri: String): String?

    /** False if [text] could not be written to [uri]. */
    suspend fun write(uri: String, text: String): Boolean
}

class ContentBackupFiles @Inject constructor(
    @ApplicationContext private val context: Context,
) : BackupFiles {

    override suspend fun read(uri: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(Uri.parse(uri))!!.use { it.readBytes().toString(Charsets.UTF_8) }
        }.getOrNull()
    }

    override suspend fun write(uri: String, text: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(Uri.parse(uri), "wt")!!.use { it.write(text.toByteArray()) }
        }.isSuccess
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BackupFilesModule {
    @Binds
    abstract fun bindBackupFiles(files: ContentBackupFiles): BackupFiles
}
