package net.Mirik9724.EVAdvancements.brewery

import com.dre.brewery.api.BreweryApi
import org.bukkit.entity.Player

/**
 * Чтение опьянения из официального плагина Brewery.
 * Класс загружается только когда Brewery установлена на сервере.
 */
class BreweryDrunknessProvider : DrunknessProvider {

    override val available: Boolean = true

    override fun drunkenness(player: Player): Int {
        return try {
            val bPlayer = BreweryApi.getBPlayer(player) ?: return 0
            bPlayer.drunkeness
        } catch (t: Throwable) {
            0
        }
    }
}
