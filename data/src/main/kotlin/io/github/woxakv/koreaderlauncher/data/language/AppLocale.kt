package io.github.woxakv.koreaderlauncher.data.language

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import io.github.woxakv.koreaderlauncher.domain.language.AppLanguage
import java.util.Locale

/**
 * Makes the chosen App language take effect. Android 13 and later keep the choice and apply it to the
 * whole app themselves (it is the system's per-app language setting). Earlier versions don't, so it is
 * kept in preferences and applied here: [wrap] for each Activity and Service, [apply] for the
 * application, which widgets draw with.
 */
object AppLocale {
    private const val PREFERENCES = "app_language"
    private const val KEY_TAG = "tag"

    private val systemKeepsIt get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun read(context: Context): AppLanguage {
        if (systemKeepsIt) {
            val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
            return AppLanguage.ofTag(if (locales.isEmpty) null else locales[0].toLanguageTag())
        }
        return AppLanguage.ofTag(preferences(context).getString(KEY_TAG, null))
    }

    fun write(context: Context, language: AppLanguage) {
        if (systemKeepsIt) {
            context.getSystemService(LocaleManager::class.java).applicationLocales =
                LocaleList.forLanguageTags(language.tag)
            return
        }
        preferences(context).edit().putString(KEY_TAG, language.tag).apply()
        apply(context.applicationContext)
    }

    /** [base] in the chosen language, for an Activity or Service's attachBaseContext. */
    fun wrap(base: Context): Context {
        if (systemKeepsIt) return base
        val language = read(base)
        if (language == AppLanguage.SYSTEM) return base
        Locale.setDefault(Locale.forLanguageTag(language.tag))
        return base.createConfigurationContext(configuration(base, language))
    }

    /** Puts [context]'s resources, and the default locale dates and numbers use, in the chosen language. */
    @Suppress("DEPRECATION")
    fun apply(context: Context) {
        if (systemKeepsIt) return
        val configuration = configuration(context, read(context))
        Locale.setDefault(configuration.locales[0])
        context.resources.updateConfiguration(configuration, context.resources.displayMetrics)
    }

    private fun configuration(context: Context, language: AppLanguage) =
        Configuration(context.resources.configuration).apply {
            setLocales(
                if (language == AppLanguage.SYSTEM) Resources.getSystem().configuration.locales
                else LocaleList.forLanguageTags(language.tag),
            )
        }

    // Read before anything is injected, so plain preferences and not DataStore.
    private fun preferences(context: Context) = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
}
