package io.github.woxakv.koreaderlauncher.data.language

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.woxakv.koreaderlauncher.domain.language.AppLanguage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** Android 12 and earlier, where the launcher keeps and applies the choice itself. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32])
class AndroidAppLanguageRepositoryTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `the system language is followed until one is chosen`() = runTest {
        assertEquals(AppLanguage.SYSTEM, AndroidAppLanguageRepository(context).language.first())
    }

    @Test
    fun `the chosen language is kept and applies to text, dates and numbers at once`() = runTest {
        AndroidAppLanguageRepository(context).set(AppLanguage.FRENCH)

        assertEquals(AppLanguage.FRENCH, AndroidAppLanguageRepository(context).language.first())
        assertEquals("fr", context.resources.configuration.locales[0].language)
        assertEquals("fr", AppLocale.wrap(context).resources.configuration.locales[0].language)
        assertEquals("fr", Locale.getDefault().language)
    }

    @Test
    fun `going back to the system language restores it`() = runTest {
        val repository = AndroidAppLanguageRepository(context)
        repository.set(AppLanguage.FRENCH)

        repository.set(AppLanguage.SYSTEM)

        assertEquals("en", context.resources.configuration.locales[0].language)
        assertEquals("en", Locale.getDefault().language)
    }
}
