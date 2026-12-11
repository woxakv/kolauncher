package io.github.woxakv.koreaderlauncher.presentation.settings

import android.content.Context
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.toArgb
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads Material You's `primary` from the platform. */
@Singleton
class AndroidSystemAccentSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : SystemAccentSource {

    override val available: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    override fun systemColor(dark: Boolean): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val scheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        return scheme.primary.toArgb() and 0xFFFFFF
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AccentModule {
    @Binds
    abstract fun bindSystemAccentSource(impl: AndroidSystemAccentSource): SystemAccentSource
}
