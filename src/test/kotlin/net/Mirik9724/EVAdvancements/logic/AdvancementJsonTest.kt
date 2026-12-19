package net.Mirik9724.EVAdvancements.logic

import org.yaml.snakeyaml.Yaml
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AdvancementJsonTest {

    @Suppress("UNCHECKED_CAST")
    private fun parse(json: String): Map<String, Any?> {
        val loaded = Yaml().load<Any?>(json)
        assertTrue(loaded is Map<*, *>, "JSON не разобрался")
        return loaded as Map<String, Any?>
    }

    @Test
    fun `достижение содержит translate компоненты и разбирается как JSON`() {
        val json = AdvancementJson.build(
            id = "void_fall",
            parent = "ev-advancements:achievements/root",
            icon = "minecraft:lava_bucket",
            frame = "task",
            hidden = false,
            toast = true,
            announce = true
        )
        val parsed = parse(json)
        assertEquals("ev-advancements:achievements/root", parsed["parent"])

        val criteria = parsed["criteria"] as Map<*, *>
        val trigger = criteria["trigger"] as Map<*, *>
        assertEquals("minecraft:impossible", trigger["trigger"])

        val display = parsed["display"] as Map<*, *>
        val icon = display["icon"] as Map<*, *>
        assertEquals("minecraft:lava_bucket", icon["item"])

        val title = display["title"] as Map<*, *>
        assertEquals(AdvancementJson.key("void_fall", "title"), title["translate"])
        val description = display["description"] as Map<*, *>
        assertEquals(AdvancementJson.key("void_fall", "description"), description["translate"])

        assertEquals("task", display["frame"])
        assertEquals(true, display["show_toast"])
        assertEquals(true, display["announce_to_chat"])
        assertEquals(false, display["hidden"])
    }

    @Test
    fun `кавычки в тексте экранируются`() {
        assertEquals("\"a\\\"b\"", AdvancementJson.quote("a\"b"))
        assertEquals("\"line1\\nline2\"", AdvancementJson.quote("line1\nline2"))
        val json = AdvancementJson.build("x", null, "minecraft:paper", "task", false, true, false)
        parse(json)
    }

    @Test
    fun `ключ перевода совпадает с форматом ресурспака`() {
        assertEquals("advancements.ev-advancements.achievements.kenny.title", AdvancementJson.key("kenny", "title"))
        assertEquals("advancements.ev-advancements.achievements.root.description", AdvancementJson.key("root", "description"))
    }
    @Test
    fun `корень вкладки закрывается сам и не шлёт уведомлений`() {
        val json = AdvancementJson.buildRoot(
            id = "root",
            parent = null,
            icon = "minecraft:nether_star",
            frame = "goal",
            background = "minecraft:textures/gui/advancements/backgrounds/stone.png"
        )
        val parsed = parse(json)
        assertEquals(null, parsed["parent"])

        val trigger = (parsed["criteria"] as Map<*, *>)["trigger"] as Map<*, *>
        assertEquals("minecraft:tick", trigger["trigger"])

        val display = parsed["display"] as Map<*, *>
        assertEquals("minecraft:nether_star", (display["icon"] as Map<*, *>)["item"])
        assertEquals("minecraft:textures/gui/advancements/backgrounds/stone.png", display["background"])
        assertEquals(false, display["show_toast"])
        assertEquals(false, display["announce_to_chat"])
        assertEquals(false, display["hidden"])
    }

    @Test
    fun `корень может лежать внутри ванильной ветки`() {
        val json = AdvancementJson.buildRoot("root", "minecraft:story/root", "minecraft:nether_star", "goal", null)
        val parsed = parse(json)
        assertEquals("minecraft:story/root", parsed["parent"])
    }

    @Test
    fun `группа это видимый узел между корнем и ачивками`() {
        val json = AdvancementJson.buildGroup(
            id = "group_death",
            parent = "ev-advancements:achievements/root",
            icon = "minecraft:bone",
            frame = "goal"
        )
        val parsed = parse(json)
        assertEquals("ev-advancements:achievements/root", parsed["parent"])

        val trigger = (parsed["criteria"] as Map<*, *>)["trigger"] as Map<*, *>
        assertEquals("minecraft:impossible", trigger["trigger"])

        val display = parsed["display"] as Map<*, *>
        assertEquals("minecraft:bone", (display["icon"] as Map<*, *>)["item"])
        assertEquals(AdvancementJson.key("group_death", "title"), (display["title"] as Map<*, *>)["translate"])
        assertEquals(false, display["show_toast"])
        assertEquals(false, display["announce_to_chat"])
    }
}
