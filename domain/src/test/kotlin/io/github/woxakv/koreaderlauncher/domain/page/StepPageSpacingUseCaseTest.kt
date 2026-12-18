package io.github.woxakv.koreaderlauncher.domain.page

import io.github.woxakv.koreaderlauncher.domain.repository.LauncherSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.lang.reflect.Proxy

class StepPageSpacingUseCaseTest {
    private val spacing = MutableStateFlow(PageSpacing(externalHorizontalDp = 16, externalVerticalDp = 0, gapDp = 0))

    /** Only the two spacing members are used; anything else is a mistake and fails the test. */
    private val settings = Proxy.newProxyInstance(
        javaClass.classLoader,
        arrayOf(LauncherSettingsRepository::class.java),
    ) { _, method, args ->
        when (method.name) {
            "getPageSpacing" -> spacing as Flow<PageSpacing>
            "setPageSpacing" -> Unit.also { spacing.value = args[0] as PageSpacing }
            else -> error("unexpected ${method.name}")
        }
    } as LauncherSettingsRepository

    @Test
    fun `stepping External spacing moves all four sides together by 4 dp a step`() = runTest {
        StepPageSpacingUseCase(settings).external(+2)

        assertEquals(PageSpacing(24, 24, 0), spacing.value)
    }

    @Test
    fun `stepping Gap spacing leaves External alone`() = runTest {
        StepPageSpacingUseCase(settings).gap(+3)

        assertEquals(PageSpacing(16, 0, 12), spacing.value)
    }

    @Test
    fun `neither goes below 0 or above 48 dp`() = runTest {
        StepPageSpacingUseCase(settings).gap(-5)
        StepPageSpacingUseCase(settings).external(+50)

        assertEquals(PageSpacing(48, 48, 0), spacing.value)
    }
}
