package net.Mirik9724.EVAdvancements.listener

import net.Mirik9724.EVAdvancements.EVAdvancements
import net.Mirik9724.EVAdvancements.logic.AchievementIds
import net.Mirik9724.EVAdvancements.logic.Conditions
import net.Mirik9724.EVAdvancements.logic.CoordinateAxis
import org.bukkit.DyeColor
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.entity.Sheep
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.player.PlayerInteractEntityEvent
import org.bukkit.event.player.PlayerItemConsumeEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerMoveEvent
import org.bukkit.event.player.PlayerQuitEvent

class PlayerListener(private val plugin: EVAdvancements) : Listener {

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        plugin.markJoin(event.player)
        plugin.achievements.syncPlayer(event.player)
        // Условия, которые уже выполнены (наигранное время, смерти, позиция) — выдаём сразу
        plugin.achievements.checkOnJoin(event.player)
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        plugin.markQuit(event.player)
    }

    @EventHandler
    fun onDeath(event: PlayerDeathEvent) {
        val player = event.entity
        val manager = plugin.achievements
        val cause = player.lastDamageCause?.cause

        // Зря ты туда полез — падение в пустоту
        if (Conditions.isVoidFall(player.location.y, player.world.minHeight, cause == EntityDamageEvent.DamageCause.VOID)) {
            manager.award(player, AchievementIds.VOID_FALL)
        }

        // El idiota — смерть от лавы в котле
        val kettleMaterials = plugin.config.getStringList("triggers.kettle.materials").ifEmpty { listOf("CAULDRON") }.toSet()
        val blocks = listOf(
            player.location.block.type.name,
            player.location.block.getRelative(org.bukkit.block.BlockFace.DOWN).type.name,
            player.location.clone().add(0.0, 1.0, 0.0).block.type.name
        )
        if (Conditions.isKettleDeath(cause?.name, blocks, kettleMaterials)) {
            manager.award(player, AchievementIds.EL_IDIOTA)
        }

        // Кенни — смерти (ванильная статистика + счётчик плагина)
        plugin.storage.incrementCounter(player.uniqueId, "deaths")
        val deaths = manager.deathCount(player)
        val target = manager.byId(AchievementIds.KENNY)?.target ?: plugin.config.getInt("triggers.death-count.target", 10)
        if (deaths >= target) {
            manager.award(player, AchievementIds.KENNY)
        }
    }

    @EventHandler
    fun onMove(event: PlayerMoveEvent) {
        val from = event.from
        val to = event.to ?: return
        if (from.blockX == to.blockX && from.blockY == to.blockY && from.blockZ == to.blockZ) return
        // Позиционные ачивки: 10К+ и город
        plugin.achievements.checkPosition(event.player)
    }

    @EventHandler
    fun onInteractEntity(event: PlayerInteractEntityEvent) {
        val entity = event.rightClicked
        val color = if (entity is Sheep) entity.color?.name else null
        val item = event.player.inventory.itemInMainHand.type.name
        if (Conditions.isPinkSheep(color, item)) {
            plugin.achievements.award(event.player, AchievementIds.PINK_LIFE)
        }
    }

    @EventHandler
    fun onConsume(event: PlayerItemConsumeEvent) {
        if (event.item.type != Material.APPLE) return
        val player = event.player
        val nightStart = plugin.config.getInt("triggers.eat-apples-at-night.night-start", 13000)
        val nightEnd = plugin.config.getInt("triggers.eat-apples-at-night.night-end", 23000)
        if (!Conditions.isNight(player.world.time, nightStart, nightEnd)) return

        val manager = plugin.achievements
        val count = plugin.storage.incrementCounter(player.uniqueId, "apples_night")
        val target = manager.byId(AchievementIds.EBLAN)?.target ?: plugin.config.getInt("triggers.eat-apples-at-night.target", 100)
        if (count >= target) {
            manager.award(player, AchievementIds.EBLAN)
        }
    }

    @EventHandler
    fun onBlockPlace(event: BlockPlaceEvent) {
        val player = event.player
        if (plugin.drunkness.drunkenness(player) <= 0) return

        val manager = plugin.achievements
        val count = plugin.storage.incrementCounter(player.uniqueId, "drunk_blocks")
        val target = manager.byId(AchievementIds.DRUNK_BUILDER)?.target ?: plugin.config.getInt("triggers.build-while-drunk.target", 100)
        if (count >= target) {
            manager.award(player, AchievementIds.DRUNK_BUILDER)
        }
    }

}
