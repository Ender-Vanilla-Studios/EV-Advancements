package net.Mirik9724.EVAdvancements.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ConfigMigrationTest {

    @Test
    fun `старый родитель minecraft превращается в отдельную вкладку`() {
        assertEquals("none", ConfigMigration.tabParentFromLegacy("minecraft:story/root"))
        assertEquals("none", ConfigMigration.tabParentFromLegacy(null))
        assertEquals("none", ConfigMigration.tabParentFromLegacy(""))
        assertEquals("none", ConfigMigration.tabParentFromLegacy("  "))
        assertEquals("minecraft:adventure/root", ConfigMigration.tabParentFromLegacy("minecraft:adventure/root"))
    }

    @Test
    fun `старые ключи оформления и вкладки перечислены для удаления`() {
        for (key in listOf(
            "settings.vanilla-parent",
            "settings.root-icon",
            "settings.root-frame",
            "settings.root-background",
            "settings.prefix",
            "settings.message-unlocked",
            "settings.message-progress",
            "settings.play-sound",
            "settings.sound"
        )) {
            assertTrue(ConfigMigration.LEGACY_KEYS.contains(key), "Ключ " + key + " должен чиститься при миграции")
        }
    }
}
