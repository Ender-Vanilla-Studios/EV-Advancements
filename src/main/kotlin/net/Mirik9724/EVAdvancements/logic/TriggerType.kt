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

    /** Попадание в город (Владисовнна). */
    REACH_CITY,

    /** Счётчик смертей. */
    DEATH_COUNT,

    /** Яблоки, съеденные ночью. */
    EAT_APPLES_AT_NIGHT,

    /** Наигранное время (в часах). */
    PLAYTIME,

    /** Поставленные блоки в состоянии опьянения. */
    BUILD_WHILE_DRUNK
}
