package net.Mirik9724.EVAdvancements.achievement

import net.Mirik9724.EVAdvancements.logic.TriggerType

/**
 * Описание ачивки. Название и описание намеренно не хранятся здесь:
 * они лежат в языковых файлах ресурспака и переводятся на клиенте.
 */
data class Achievement(
    val id: String,
    val icon: String,
    val frame: String,
    val parent: String?,
    val group: String?,
    val trigger: TriggerType,
    val target: Int,
    val hidden: Boolean,
    val toast: Boolean,
    val announce: Boolean
)
