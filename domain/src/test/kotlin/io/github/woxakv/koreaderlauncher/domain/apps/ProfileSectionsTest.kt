package io.github.woxakv.koreaderlauncher.domain.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileSectionsTest {

    private data class Item(val name: String, val profile: ProfileType)

    private val personal = UserProfile(serial = 0, type = ProfileType.PERSONAL, isPaused = false)
    private val work = UserProfile(serial = 10, type = ProfileType.WORK, isPaused = false)
    private val privateSpace = UserProfile(serial = 11, type = ProfileType.PRIVATE, isPaused = false)

    private val mail = Item("Mail", ProfileType.PERSONAL)
    private val maps = Item("Maps", ProfileType.PERSONAL)
    private val workMail = Item("Work mail", ProfileType.WORK)
    private val bank = Item("Bank", ProfileType.PRIVATE)

    private fun sections(
        items: List<Item>,
        profiles: List<UserProfile>,
        keepEmpty: Boolean = true,
    ) = sectionByProfile(items, profiles, keepEmpty) { it.profile }
        .map { section -> section.type to section.items.map { it.name } }

    @Test
    fun `a device with one profile has a single personal section, in the given order`() {
        assertEquals(
            listOf(ProfileType.PERSONAL to listOf("Maps", "Mail")),
            sections(listOf(maps, mail), listOf(personal)),
        )
    }

    @Test
    fun `personal, work and Private Space apps get their own sections, in that order`() {
        assertEquals(
            listOf(
                ProfileType.PERSONAL to listOf("Mail"),
                ProfileType.WORK to listOf("Work mail"),
                ProfileType.PRIVATE to listOf("Bank"),
            ),
            sections(listOf(bank, workMail, mail), listOf(privateSpace, work, personal)),
        )
    }

    @Test
    fun `a locked Private Space shows its section without its apps`() {
        val locked = privateSpace.copy(isPaused = true)

        val result = sectionByProfile(listOf(mail, bank), listOf(personal, locked)) { it.profile }

        assertEquals(listOf(ProfileType.PERSONAL, ProfileType.PRIVATE), result.map { it.type })
        assertEquals(emptyList<Item>(), result.last().items)
        assertEquals(locked, result.last().profile)
    }

    @Test
    fun `a paused work profile still lists its apps, marked paused`() {
        val paused = work.copy(isPaused = true)

        val result = sectionByProfile(listOf(workMail), listOf(personal, paused)) { it.profile }

        assertEquals(listOf("Work mail"), result.single { it.type == ProfileType.WORK }.items.map { it.name })
        assertEquals(true, result.single { it.type == ProfileType.WORK }.profile?.isPaused)
    }

    @Test
    fun `an existing profile keeps its section even with no apps`() {
        assertEquals(
            listOf(
                ProfileType.PERSONAL to emptyList(),
                ProfileType.WORK to emptyList(),
                ProfileType.PRIVATE to emptyList<String>(),
            ),
            sections(emptyList(), listOf(personal, work, privateSpace)),
        )
    }

    @Test
    fun `empty sections can be dropped, for search results`() {
        assertEquals(
            listOf(ProfileType.WORK to listOf("Work mail")),
            sections(listOf(workMail), listOf(personal, work, privateSpace), keepEmpty = false),
        )
    }

    @Test
    fun `apps from a profile that is not reported still get a section`() {
        assertEquals(
            listOf(ProfileType.PERSONAL to listOf("Mail"), ProfileType.WORK to listOf("Work mail")),
            sections(listOf(mail, workMail), emptyList()),
        )
    }
}
