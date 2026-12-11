package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.lang.reflect.Proxy

class StepPageMarginUseCaseTest {

    private val margin = MutableStateFlow(GridSettings.DEFAULT_PAGE_MARGIN_DP)

    /** Only the two margin members are used; anything else is a mistake and fails the test. */
    private val settings = Proxy.newProxyInstance(
        javaClass.classLoader,
        arrayOf(LauncherSettingsRepository::class.java),
    ) { _, method, args ->
        when (method.name) {
            "getPageMarginDp" -> margin as Flow<Int>
            "setPageMarginDp" -> Unit.also { margin.value = args[0] as Int }
            else -> error("unexpected ${method.name}")
        }
    } as LauncherSettingsRepository

    @Test
    fun `each step changes the margin by one step`() = runTest {
        StepPageMarginUseCase(settings)(+2)
        assertEquals(32, margin.value)

        StepPageMarginUseCase(settings)(-1)
        assertEquals(24, margin.value)
    }
}
