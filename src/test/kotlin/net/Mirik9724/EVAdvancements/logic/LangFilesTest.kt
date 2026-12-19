package net.Mirik9724.EVAdvancements.logic

import org.yaml.snakeyaml.Yaml
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LangFilesTest {

    private val langDir = File("resourcepack/assets/evadvancements/lang")

    @Test
    fun `во всех локалях одинаковый набор ключей`() {
        val reference = LangFiles(langDir).values(LangFiles.FALLBACK_LOCALE).keys
        assertTrue(reference.isNotEmpty(), "Пустой en_us.json")
        for (locale in LangFiles.LOCALES) {
            val values = LangFiles(langDir).values(locale)
            assertEquals(reference, values.keys, "Локаль " + locale + " отличается по ключам")
        }
    }

    @Test
    fun `у каждой ачивки есть название и описание в каждой локали`() {
        val lang = LangFiles(langDir)
        val ids = AchievementIds.ALL + AchievementIds.ROOT
        for (locale in LangFiles.LOCALES) {
            assertTrue(lang.hasLocale(locale), "Нет файла локали " + locale)
            for (id in ids) {
                val title = lang.value(locale, AdvancementJson.key(id, "title"))
                val description = lang.value(locale, AdvancementJson.key(id, "description"))
                assertTrue(!title.isNullOrBlank(), "Нет заголовка для " + id + " (" + locale + ")")
                assertTrue(!description.isNullOrBlank(), "Нет описания для " + id + " (" + locale + ")")
            }
        }
    }

    @Test
    fun `вкладка называется EV-Достижения во всех локалях`() {
        val expected = mapOf(
            "en_us" to "EV-Achievements",
            "ru_ru" to "EV-Достижения",
            "uk_ua" to "EV-Досягнення",
            "kk_kz" to "EV-Жетістіктер"
        )
        val lang = LangFiles(langDir)
        for (locale in LangFiles.LOCALES) {
            assertEquals(expected.getValue(locale), lang.title(AchievementIds.ROOT, locale), "Название вкладки в локали " + locale)
        }
    }

    @Test
    fun `у групп есть названия и описания в каждой локали`() {
        val lang = LangFiles(langDir)
        for (group in groupIds()) {
            for (locale in LangFiles.LOCALES) {
                val title = lang.value(locale, AdvancementJson.key("group_" + group, "title"))
                val description = lang.value(locale, AdvancementJson.key("group_" + group, "description"))
                assertTrue(!title.isNullOrBlank(), "Нет заголовка группы " + group + " (" + locale + ")")
                assertTrue(!description.isNullOrBlank(), "Нет описания группы " + group + " (" + locale + ")")
            }
        }
    }

    private fun groupIds(): List<String> {
        val loaded = Yaml().load<Any?>(File("src/main/resources/achievements.yml").inputStream())
        val root = loaded as? Map<*, *> ?: return emptyList()
        val achievements = root["achievements"] as? Map<*, *> ?: return emptyList()
        return achievements.values.mapNotNull { raw ->
            val section = raw as? Map<*, *> ?: return@mapNotNull null
            section["group"] as? String
        }.distinct()
    }

    @Test
    fun `Еблан это зачарованные золотые яблоки во всех локалях`() {
        val lang = LangFiles(langDir)
        val expected = mapOf(
            "en_us" to "Eat 100 enchanted golden apples",
            "ru_ru" to "Съешь 100 зачарованных золотых яблок",
            "uk_ua" to "З'їж 100 зачарованих золотих яблук",
            "kk_kz" to "100 сиқырланған алтын алма же"
        )
        for (locale in LangFiles.LOCALES) {
            assertEquals(
                expected.getValue(locale),
                lang.description("eblan", locale),
                "Описание Еблана в локали " + locale
            )
        }
    }

    @Test
    fun `город называется Владисованна`() {
        val lang = LangFiles(langDir)
        assertEquals("Очутись во Владисованне", lang.description("vladivostok", "ru_ru"))
        assertEquals("Reach Vladisovanna", lang.description("vladivostok", "en_us"))
    }

    @Test
    fun `локаль игрока нормализуется и падает на русский затем английский`() {
        assertEquals("ru_ru", LangFiles.normalize("ru_RU"))
        assertEquals("uk_ua", LangFiles.normalize("uk-UA"))
        assertEquals("kk_kz", LangFiles.normalize("kk_KZ"))
        assertEquals("en_us", LangFiles.normalize("en_us"))
        assertEquals("ru_ru", LangFiles.normalize(null))
        val lang = LangFiles(langDir)
        assertEquals(lang.title("kenny", "ru_ru"), lang.title("kenny", "de_de"))
    }
}
