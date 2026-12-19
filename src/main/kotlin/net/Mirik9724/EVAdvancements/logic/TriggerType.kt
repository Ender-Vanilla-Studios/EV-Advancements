package net.Mirik9724.EVAdvancements.logic

/**
 * Условия получения ачивок. Чистая логика — без Bukkit, чтобы её можно было тестировать без сервера.
 */
enum class TriggerType {
    /** Падение в пустоту — смерть ниже нижней границы мира. */
    VOID_FALL,

    /** Координаты 10 000+ (только оверворлд). */
    FAR_COORDINATES,

    /** Смерть от лавы, находясь в котле. */
    KETTLE_DEATH,

    /** Brewery: максимальное опьянение (100). */
    BREWERY_MAX_DRUNKENESS,

    /** Brewery: полное трезвение. */
    BREWERY_SOBER,

    /** Стрижка розовой овцы. */
    SHEAR_PINK_SHEEP,

    /** Попадание в город (Владисованна). */
    REACH_CITY,

    /** Счётчик смертей. */
    DEATH_COUNT,

    /** Зачарованные золотые яблоки, съеденные игроком. */
    EAT_ENCHANTED_GOLDEN_APPLES,

    /** Наигранное время (в часах). */
    PLAYTIME,

    /** Поставленные блоки в состоянии опьянения. */
    BUILD_WHILE_DRUNK;

    companion object {
        /** Старое имя триггера из версии 0.1 — чтобы старый конфиг продолжал работать. */
        private val LEGACY_ALIASES: Map<String, TriggerType> = mapOf(
            "EAT_APPLES_AT_NIGHT" to EAT_ENCHANTED_GOLDEN_APPLES
        )

        fun byName(name: String): TriggerType? {
            val upper = name.trim().uppercase()
            return entries.firstOrNull { it.name == upper } ?: LEGACY_ALIASES[upper]
        }
    }
}
