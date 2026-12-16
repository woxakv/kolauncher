package io.github.woxakv.koreaderlauncher.presentation.language

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab
import io.github.woxakv.koreaderlauncher.domain.page.PageNames
import io.github.woxakv.koreaderlauncher.domain.page.PagePreset
import io.github.woxakv.koreaderlauncher.presentation.R
import io.github.woxakv.koreaderlauncher.presentation.drawer.DrawerScreen
import io.github.woxakv.koreaderlauncher.presentation.drawer.nameRes
import io.github.woxakv.koreaderlauncher.presentation.navigation.nameRes
import javax.inject.Inject

/** Names of the launcher's own screens, for code that needs them outside a composition. */
interface ScreenNames {
    fun openScreen(tab: NavTab): String

    fun drawerScreen(screen: DrawerScreen): String

    /** The places that pick a font, as the question before deleting it lists them. */
    fun defaultFont(): String

    fun appDrawer(): String

    fun textRole(role: TextRole): String
}

/** Read from resources each time, so they follow the App language. */
class ResourceNames @Inject constructor(
    @ApplicationContext private val context: Context,
) : PageNames, ScreenNames {
    override fun home(): String = context.getString(R.string.nav_home)

    override fun page(number: Int): String = context.getString(R.string.page_numbered, number)

    override fun preset(preset: PagePreset): String = context.getString(
        when (preset) {
            PagePreset.MINIMAL -> R.string.preset_minimal
            PagePreset.READING_DASHBOARD -> R.string.preset_reading_page
        },
    )

    override fun openScreen(tab: NavTab): String = context.getString(R.string.open_screen, context.getString(tab.nameRes))

    override fun drawerScreen(screen: DrawerScreen): String = context.getString(screen.nameRes)

    override fun defaultFont(): String = context.getString(R.string.default_font)

    override fun appDrawer(): String = context.getString(R.string.app_drawer)

    override fun textRole(role: TextRole): String = context.getString(role.labelRes)
}

@Module
@InstallIn(SingletonComponent::class)
interface NamesModule {
    @Binds
    fun pageNames(names: ResourceNames): PageNames

    @Binds
    fun screenNames(names: ResourceNames): ScreenNames
}
