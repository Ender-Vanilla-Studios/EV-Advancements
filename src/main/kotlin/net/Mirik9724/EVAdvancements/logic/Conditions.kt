package net.Mirik9724.EVAdvancements.logic

import kotlin.math.abs

enum class CoordinateAxis { X, Z, ANY }

/**
 * Проверки условий ачивок. Чистые функции без Bukkit — их покрывают юнит-тесты.
 */
object Conditions {

    /** Падение в пустоту: урон VOID или Y ниже нижней границы мира. */
    fun isVoidFall(y: Double, minHeight: Int, causeIsVoid: Boolean): Boolean =
        causeIsVoid || y < minHeight

    /** Координаты 10К+ по выбранной оси. */
    fun isFarCoordinate(x: Double, z: Double, threshold: Double, axis: CoordinateAxis): Boolean = when (axis) {
        CoordinateAxis.X -> abs(x) >= threshold
        CoordinateAxis.Z -> abs(z) >= threshold
        CoordinateAxis.ANY -> abs(x) >= threshold || abs(z) >= threshold
    }

    /** Попадание в координатную зону города. */
    fun isInCity(x: Double, z: Double, centerX: Double, centerZ: Double, radius: Double): Boolean =
        abs(x - centerX) <= radius && abs(z - centerZ) <= radius

    /** Часы наигранного времени из ванильной статистики PLAY_ONE_MINUTE (в тиках). */
    fun playtimeHours(ticks: Long): Long = ticks / 72_000L

    /** Зачарованное золотое яблоко — «Еблан» считает именно их. */
    fun isEnchantedGoldenApple(material: String): Boolean =
        material.equals("ENCHANTED_GOLDEN_APPLE", ignoreCase = true)

    /**
     * Блоки, в которых игрок стоял в момент смерти от лавы:
     * блок, в котором стоит, и блок под ногами (котёл, в который налита лава).
     * Блок над головой не считается — котёл сверху это не «умереть в котле».
     */
    fun kettleBlocksAtDeath(blockAtFeet: String, blockBelow: String): List<String> =
        listOf(blockAtFeet, blockBelow)

    /** Смерть от лавы/огня, когда игрок находился в котле. */
    fun isKettleDeath(
        damageCause: String?,
        blocksAtDeath: List<String>,
        kettleMaterials: Set<String>
    ): Boolean {
        if (damageCause != "LAVA" && damageCause != "FIRE") return false
        return blocksAtDeath.any { block -> kettleMaterials.any { it.equals(block, ignoreCase = true) } }
    }

    /** Стрижка розовой овцы ножницами. */
    fun isPinkSheep(sheepColor: String?, itemInHand: String): Boolean =
        sheepColor != null && sheepColor.equals("PINK", ignoreCase = true) &&
            itemInHand.equals("SHEARS", ignoreCase = true)
}
