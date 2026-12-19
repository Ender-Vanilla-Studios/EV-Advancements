package net.Mirik9724.EVAdvancements.logic

import org.yaml.snakeyaml.Yaml
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Языковые файлы ресурспака: assets/<ns>/lang/<locale>.json.
 * Один и тот же набор ключей используется клиентом (перевод достижений)
 * и плагином (тексты в чате по локали игрока).
 */
class LangFiles(private val directory: File) {

    private val cache = ConcurrentHashMap<String, Map<String, String>>()

    fun hasLocale(locale: String): Boolean = File(directory, "$locale.json").isFile

    fun values(locale: String): Map<String, String> = cache.computeIfAbsent(locale) { load(locale) }

    fun value(locale: String, key: String): String? = values(locale)[key]

    /** Текст с fallback: локаль игрока -> русский -> английский -> id ачивки. */
    fun text(id: String, locale: String?, part: String): String {
        val key = AdvancementJson.key(id, part)
        val chain = listOf(normalize(locale), DEFAULT_LOCALE, FALLBACK_LOCALE).distinct()
        for (loc in chain) {
            val value = values(loc)[key]
            if (!value.isNullOrBlank()) return value
        }
        return id
    }

    fun title(id: String, locale: String?): String = text(id, locale, "title")

    fun description(id: String, locale: String?): String = text(id, locale, "description")

    private fun load(locale: String): Map<String, String> {
        val file = File(directory, "$locale.json")
        if (!file.isFile) return emptyMap()
        return try {
            val loaded: Any? = Yaml().load<Any?>(file.inputStream())
            val map = loaded as? Map<*, *> ?: return emptyMap()
            map.entries.mapNotNull { entry ->
                val key = entry.key as? String ?: return@mapNotNull null
                val value = entry.value as? String ?: return@mapNotNull null
                key to value
            }.toMap()
        } catch (t: Throwable) {
            emptyMap()
        }
    }

    companion object {
        val LOCALES: List<String> = listOf("en_us", "ru_ru", "uk_ua", "kk_kz")
        const val DEFAULT_LOCALE = "ru_ru"
        const val FALLBACK_LOCALE = "en_us"

        fun normalize(locale: String?): String {
            if (locale.isNullOrBlank()) return DEFAULT_LOCALE
            val lower = locale.lowercase().replace('-', '_')
            return when {
                lower.startsWith("uk") -> "uk_ua"
                lower.startsWith("kk") -> "kk_kz"
                lower.startsWith("ru") -> "ru_ru"
                lower.startsWith("en") -> "en_us"
                else -> DEFAULT_LOCALE
            }
        }
    }
}
