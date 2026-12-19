package net.Mirik9724.EVAdvancements.logic

/**
 * Перенос настроек со старого формата конфига (0.1) на актуальный (1.0):
 * вкладка EV вынесена в отдельный блок tab, а кастомное оформление удалено.
 */
object ConfigMigration {

    /** Старый родитель вкладки. Стандартный minecraft:story/root превращаем в отдельную вкладку. */
    fun tabParentFromLegacy(legacyParent: String?): String {
        if (legacyParent.isNullOrBlank()) return "none"
        if (legacyParent.equals("minecraft:story/root", ignoreCase = true)) return "none"
        return legacyParent
    }

    /** Ключи старого конфига, которые больше не используются. */
    val LEGACY_KEYS: List<String> = listOf(
        "settings.vanilla-parent",
        "settings.root-icon",
        "settings.root-frame",
        "settings.root-background",
        "settings.root-title",
        "settings.root-description",
        "settings.prefix",
        "settings.message-unlocked",
        "settings.message-progress",
        "settings.play-sound",
        "settings.sound"
    )
}
