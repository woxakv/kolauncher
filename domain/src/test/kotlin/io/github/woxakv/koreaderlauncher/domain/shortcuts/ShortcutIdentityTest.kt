package io.github.woxakv.koreaderlauncher.domain.shortcuts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Ported from an earlier launcher. Users are the profile serial here, not a UserHandle string. */
class ShortcutIdentityTest {
    @Test
    fun `identity is stable`() {
        assertEquals(
            shortcutIdentity("org.browser", "https://example.com", "0"),
            shortcutIdentity("org.browser", "https://example.com", "0"),
        )
    }

    @Test
    fun `same shortcut id from different browsers has different identity`() {
        assertNotEquals(
            shortcutIdentity("org.browser.one", "https://example.com", "0"),
            shortcutIdentity("org.browser.two", "https://example.com", "0"),
        )
    }

    @Test
    fun `field boundaries cannot collide`() {
        assertNotEquals(
            shortcutIdentity("ab", "c", "d"),
            shortcutIdentity("a", "bc", "d"),
        )
    }

    @Test
    fun `a pinned shortcut's identity embeds its profile serial`() {
        assertNotEquals(
            ShortcutId("org.browser", "home", userSerial = 0).identity,
            ShortcutId("org.browser", "home", userSerial = 10).identity,
        )
    }
}
