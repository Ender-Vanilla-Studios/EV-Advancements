package net.Mirik9724.EVAdvancements.listener

import net.Mirik9724.EVAdvancements.EVAdvancements
import net.Mirik9724.EVAdvancements.brewery.DrunknessProvider
import net.Mirik9724.EVAdvancements.logic.AchievementIds
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.player.PlayerQuitEvent
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Ачивки, связанные с Brewery: максимальное опьянение и полное трезвение.
 */
class BreweryListener(private val plugin: EVAdvancements, private val provider: DrunknessProvider) : Listener {

    private val wasDrunk = ConcurrentHashMap.newKeySet<UUID>()

    fun start() {
        val interval = plugin.config.getLong("triggers.brewery.check-interval-ticks", 20L).coerceAtLeast(1L)
        plugin.server.scheduler.runTaskTimer(plugin, Runnable { check() }, interval, interval)
    }

    private fun check() {
        val max = plugin.config.getInt("triggers.brewery.max-drunkeness", 100)
        for (player in plugin.server.onlinePlayers) {
            val drunkenness = provider.drunkenness(player)
            if (drunkenness >= max) {
                plugin.achievements.award(player, AchievementIds.TRUE_SOTUTELNIK)
            }
            if (drunkenness > 0) {
                wasDrunk.add(player.uniqueId)
            } else if (wasDrunk.remove(player.uniqueId)) {
                plugin.achievements.award(player, AchievementIds.ANTI_ALCOHOLIC)
            }
        }
    }

    @EventHandler
    fun onDeath(event: PlayerDeathEvent) {
        // После смерти пьянство сбрасывается — это не «трезвение», не засчитываем
        wasDrunk.remove(event.entity.uniqueId)
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        wasDrunk.remove(event.player.uniqueId)
    }
}
