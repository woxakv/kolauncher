package io.github.woxakv.koreaderlauncher.data.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.data.language.AndroidAppLanguageRepository
import io.github.woxakv.koreaderlauncher.domain.language.AppLanguageRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppLanguageModule {

    @Provides
    @Singleton
    fun provideAppLanguageRepository(@ApplicationContext context: Context): AppLanguageRepository =
        AndroidAppLanguageRepository(context)
}
