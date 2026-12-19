package net.Mirik9724.EVAdvancements.brewery

import org.bukkit.entity.Player

/**
 * Источник данных об опьянении. Реализация без Brewery всегда возвращает 0,
 * чтобы плагин работал и на серверах без Brewery.
 */
interface DrunknessProvider {
    val available: Boolean

    fun drunkenness(player: Player): Int
}

class NoopDrunknessProvider : DrunknessProvider {
    override val available: Boolean = false
    override fun drunkenness(player: Player): Int = 0
}
