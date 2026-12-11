package io.github.woxakv.koreaderlauncher.data.repository

import io.github.woxakv.koreaderlauncher.data.local.datastore.VocabFilterLocalDataSource
import io.github.woxakv.koreaderlauncher.domain.model.VocabFilterSelection
import io.github.woxakv.koreaderlauncher.domain.repository.VocabFilterRepository
import javax.inject.Inject

class VocabFilterRepositoryImpl @Inject constructor(
    private val localDataSource: VocabFilterLocalDataSource,
) : VocabFilterRepository {

    override suspend fun getSelection(): VocabFilterSelection? = localDataSource.getSelection()

    override suspend fun setSelection(selection: VocabFilterSelection) = localDataSource.setSelection(selection)
}
