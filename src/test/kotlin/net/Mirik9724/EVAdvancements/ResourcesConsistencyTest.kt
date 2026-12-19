package net.Mirik9724.EVAdvancements

import net.Mirik9724.EVAdvancements.logic.AchievementIds
import net.Mirik9724.EVAdvancements.logic.TriggerType
import org.yaml.snakeyaml.Yaml
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Сверяет конфиги с кодом — чтобы рассинхрон не доехал до сервера.
 */
class ResourcesConsistencyTest {

    @Suppress("UNCHECKED_CAST")
    private fun load(path: String): Map<String, Any?> {
        val loaded = Yaml().load<Any?>(File(path).inputStream())
        return loaded as? Map<String, Any?> ?: emptyMap()
    }

    private fun achievements(): Map<*, *> {
        val root = load("src/main/resources/achievements.yml")
        return root["achievements"] as? Map<*, *> ?: error("В achievements.yml нет секции achievements")
    }

    @Test
    fun `все ачивки из конфига известны коду и наоборот`() {
        val ids = achievements().keys.map { it.toString() }
        assertEquals(AchievementIds.ALL.sorted(), ids.sorted())
    }

    @Test
    fun `у каждой ачивки валидный триггер, иконка и рамка`() {
        val usedTriggers = mutableSetOf<String>()
        for ((id, raw) in achievements()) {
            val section = raw as Map<*, *>
            val trigger = section["trigger"] as String
            assertTrue(TriggerType.entries.any { it.name == trigger }, "Неизвестный триггер " + trigger + " у " + id)
            usedTriggers.add(trigger)

            val icon = section["icon"] as String
            assertTrue(icon.matches(Regex("^minecraft:[a-z0-9_]+$")), "Некорректная иконка " + icon + " у " + id)

            val frame = section["frame"] as String
            assertTrue(listOf("task", "goal", "challenge").any { it == frame }, "Некорректный frame " + frame + " у " + id)
        }
        assertEquals(
            TriggerType.entries.map { it.name }.toSet(),
            usedTriggers,
            "Не все типы триггеров используются — мёртвый код в логике"
        )
    }

    @Test
    fun `у счётчиков заданы цели`() {
        for ((id, raw) in achievements()) {
            val section = raw as Map<*, *>
            val trigger = section["trigger"] as String
            if (listOf("DEATH_COUNT", "EAT_ENCHANTED_GOLDEN_APPLES", "BUILD_WHILE_DRUNK", "PLAYTIME").any { it == trigger }) {
                val target = section["target"] as? Int ?: error("Нет target у " + id)
                assertTrue(target > 0, "target должен быть больше нуля у " + id)
            }
        }
    }

    @Test
    fun `в конфиге есть все нужные параметры`() {
        val config = load("src/main/resources/config.yml")
        fun section(path: String): Map<*, *> {
            var current: Any? = config
            for (part in path.split(".")) {
                current = (current as? Map<*, *>)?.get(part) ?: error("Нет параметра " + path)
            }
            return current as? Map<*, *> ?: error("Параметр " + path + " не секция")
        }
        section("tab")
        section("triggers.far-coordinates")
        section("triggers.death-count")
        section("triggers.kettle")
        section("triggers.city")
        section("triggers.eat-golden-apples")
        section("triggers.build-while-drunk")
        section("triggers.brewery")
        section("triggers.playtime")
    }

    @Test
    fun `настройки вкладки вынесены в отдельный блок tab`() {
        val config = load("src/main/resources/config.yml")
        val tab = config["tab"] as? Map<*, *> ?: error("Нет блока tab в config.yml")
        assertEquals("none", tab["parent"], "По умолчанию вкладка EV должна быть отдельной, а не внутри Minecraft")
        assertTrue(tab.containsKey("icon"), "Иконка вкладки должна быть в блоке tab")
        assertTrue(tab.containsKey("frame"), "Рамка вкладки должна быть в блоке tab")
        assertTrue(tab.containsKey("background"), "Фон вкладки должен быть в блоке tab")

        val achievements = load("src/main/resources/achievements.yml")["achievements"] as Map<*, *>
        assertTrue(!achievements.containsKey("root"), "Корневая вкладка не должна быть записана как ачивка")
    }

    @Test
    fun `в конфиге нет кастомного оформления выдачи`() {
        val forbidden = listOf("prefix", "message-unlocked", "message-progress", "play-sound", "sound")

        fun scan(node: Any?, path: String) {
            when (node) {
                is Map<*, *> -> for ((key, value) in node) {
                    val name = key.toString()
                    assertTrue(!forbidden.contains(name), "Кастомный параметр " + path + name + " должен быть убран")
                    scan(value, path + name + ".")
                }
                is List<*> -> node.forEach { scan(it, path) }
            }
        }
        scan(load("src/main/resources/config.yml"), "")
    }

    @Test
    fun `у всех ачивок включены ванильные тост и объявление в чате`() {
        for ((id, raw) in achievements()) {
            val section = raw as Map<*, *>
            assertTrue(section["announce"] == true, "announce должен быть включён у " + id)
            assertTrue(section["toast"] == true, "toast должен быть включён у " + id)
        }
    }

    @Test
    fun `в группе не больше пяти ачивок иначе иконки наезжают друг на друга`() {
        val counts = mutableMapOf<String, Int>()
        for ((id, raw) in achievements()) {
            val section = raw as Map<*, *>
            val group = section["group"] as? String ?: error("У ачивки " + id + " не задана группа")
            counts[group] = (counts[group] ?: 0) + 1
        }
        assertTrue(counts.isNotEmpty(), "Нужны группы для раскладки меню")
        assertTrue(counts.size <= 5, "Слишком много групп (" + counts.size + ") — иконки наедут")
        for ((group, count) in counts) {
            assertTrue(count <= 5, "В группе " + group + " " + count + " ачивок — иконки наедут")
        }
    }

    @Test
    fun `город это Владисованна на 1300 на 1400`() {
        val config = load("src/main/resources/config.yml")
        val triggers = config["triggers"] as Map<*, *>
        val city = triggers["city"] as Map<*, *>
        assertEquals(1300, city["x"])
        assertEquals(1400, city["z"])
        assertEquals(100, city["radius"])
    }

    @Test
    fun `plugin yml корректен`() {
        val plugin = load("src/main/resources/plugin.yml")
        assertEquals("net.Mirik9724.EVAdvancements.EVAdvancements", plugin["main"])
        assertEquals("1.20", plugin["api-version"])
        assertTrue((plugin["softdepend"] as List<*>).contains("Brewery"))
        assertTrue(plugin.containsKey("commands"))
        assertTrue(plugin.containsKey("permissions"))
    }
    @Test
    fun `каждая ачивка лежит в группе иначе колонка наезжает друг на друга`() {
        val achievements = load("src/main/resources/achievements.yml")["achievements"] as Map<*, *>
        for ((id, raw) in achievements) {
            val group = (raw as Map<*, *>)["group"] as? String
                ?: error("У ачивки " + id + " нет группы — она попадёт прямо в корень одной колонкой")
            assertTrue(group.isNotBlank(), "Пустая группа у ачивки " + id)
        }
    }
}
