package net.Mirik9724.EVAdvancements.command

import net.Mirik9724.EVAdvancements.EVAdvancements
import org.bukkit.ChatColor
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import org.bukkit.entity.Player

class AchievementsCommand(private val plugin: EVAdvancements) : CommandExecutor, TabCompleter {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        when (args.firstOrNull()?.lowercase()) {
            null -> help(sender)
            "list" -> list(sender)
            "reset" -> reset(sender)
            "reload" -> reload(sender)
            "resourcepack", "rp" -> resourcePack(sender)
            else -> help(sender)
        }
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String> {
        if (args.size != 1) return emptyList()
        val prefix = args[0].lowercase()
        return listOf("list", "reset", "reload", "resourcepack").filter { it.startsWith(prefix) }
    }

    private fun help(sender: CommandSender) {
        sender.sendMessage(color("&8[&6Ачивки&8] &f/evadvancements list &8— список ачивок"))
        sender.sendMessage(color("&8[&6Ачивки&8] &f/evadvancements reset &8— сбросить свои ачивки"))
        sender.sendMessage(color("&8[&6Ачивки&8] &f/evadvancements reload &8— перезагрузить конфиги"))
        sender.sendMessage(color("&8[&6Ачивки&8] &f/evadvancements resourcepack &8— собрать ресурспак с переводами"))
    }

    private fun list(sender: CommandSender) {
        if (sender !is Player) {
            sender.sendMessage(color("&cКоманда доступна только игрокам"))
            return
        }
        val manager = plugin.achievements
        sender.sendMessage(color("&8[&6Ачивки&8] &fДостижения:"))
        for (achievement in manager.all()) {
            val done = manager.isAwarded(sender, achievement.id)
            val mark = if (done) "&a✔" else "&8✘"
            val progress = manager.progress(sender, achievement)
            val suffix = if (progress != null) " &8(&7" + progress + "&8)" else ""
            sender.sendMessage(
                color(
                    mark + " &f" + manager.title(sender, achievement.id) + suffix +
                        " &8— &7" + manager.description(sender, achievement.id)
                )
            )
        }
    }

    private fun reset(sender: CommandSender) {
        if (!sender.hasPermission("evadvancements.reset")) {
            sender.sendMessage(color("&cНедостаточно прав"))
            return
        }
        if (sender !is Player) {
            sender.sendMessage(color("&cКоманда доступна только игрокам"))
            return
        }
        for (achievement in plugin.achievements.all()) {
            plugin.achievements.revoke(sender, achievement.id)
        }
        for (groupId in plugin.achievements.groupIds()) {
            plugin.achievements.revoke(sender, groupId)
        }
        plugin.storage.clearPlayer(sender.uniqueId)
        plugin.storage.save()
        sender.sendMessage(color("&aАчивки сброшены"))
    }

    private fun reload(sender: CommandSender) {
        if (!sender.hasPermission("evadvancements.reload")) {
            sender.sendMessage(color("&cНедостаточно прав"))
            return
        }
        plugin.reloadConfig()
        plugin.achievements.load()
        sender.sendMessage(color("&aКонфигурация перезагружена"))
    }

    private fun resourcePack(sender: CommandSender) {
        if (!sender.hasPermission("evadvancements.reload")) {
            sender.sendMessage(color("&cНедостаточно прав"))
            return
        }
        val file = plugin.buildResourcePack()
        if (file == null) {
            sender.sendMessage(color("&cПапка ресурспака не найдена"))
            return
        }
        sender.sendMessage(color("&aРесурспак собран: &f" + file.name))
    }

    private fun color(text: String): String = ChatColor.translateAlternateColorCodes('&', text)
}
