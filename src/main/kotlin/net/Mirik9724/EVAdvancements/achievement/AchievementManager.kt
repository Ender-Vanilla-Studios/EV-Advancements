package net.Mirik9724.EVAdvancements.achievement

import net.Mirik9724.EVAdvancements.EVAdvancements
import net.Mirik9724.EVAdvancements.logic.AchievementIds
import net.Mirik9724.EVAdvancements.logic.AdvancementJson
import net.Mirik9724.EVAdvancements.logic.Conditions
import net.Mirik9724.EVAdvancements.logic.CoordinateAxis
import net.Mirik9724.EVAdvancements.logic.LangFiles
import net.Mirik9724.EVAdvancements.logic.TriggerType
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.Statistic
import org.bukkit.World
import org.bukkit.advancement.Advancement
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.slf4j.Logger
import org.yaml.snakeyaml.Yaml
import java.io.File

/**
 * Загрузка ачивок, регистрация их как настоящих ванильных достижений
 * (чтобы они были видны в меню «Достижения») и выдача игрокам.
 * Названия и описания берутся из языковых файлов ресурспака.
 *
 * Важный нюанс Bukkit: loadAdvancement() не только регистрирует достижение,
 * но и сохраняет его в датапак bukkit (world/datapacks/bukkit/...).
 * Поэтому на следующем старте сервер уже знает про эти id и повторная
 * регистрация падает с "already exists". Правильный путь — писать JSON
 * в этот датапак и перезагружать данные сервера (Bukkit.reloadData()).
 */
class AchievementManager(
    private val plugin: EVAdvancements,
    private val logger: Logger,
    private val lang: LangFiles
) {

    private val achievements = LinkedHashMap<String, Achievement>()
    private val advancements = HashMap<String, Advancement>()
    private var rootKey: NamespacedKey? = null
    private var rootAdvancement: Advancement? = null

    fun load() {
        achievements.clear()
        advancements.clear()
        rootKey = null
        rootAdvancement = null

        val yaml = YamlConfiguration.loadConfiguration(File(plugin.dataFolder, "achievements.yml"))
        val section = yaml.getConfigurationSection("achievements")
        if (section == null) {
            logger.warn("В achievements.yml нет секции 'achievements'")
            return
        }

        for (id in section.getKeys(false)) {
            val achievementSection = section.getConfigurationSection(id) ?: continue
            val triggerName = achievementSection.getString("trigger")
            val trigger = triggerName?.let { name -> TriggerType.entries.firstOrNull { it.name.equals(name, true) } }
            if (trigger == null) {
                logger.warn("Неизвестный trigger '" + triggerName + "' у ачивки '" + id + "' — пропускаю")
                continue
            }
            achievements[id] = Achievement(
                id = id,
                icon = achievementSection.getString("icon") ?: "minecraft:paper",
                frame = achievementSection.getString("frame") ?: "task",
                parent = achievementSection.getString("parent"),
                group = achievementSection.getString("group"),
                trigger = trigger,
                target = achievementSection.getInt("target", defaultTarget(trigger)),
                hidden = achievementSection.getBoolean("hidden", false),
                toast = achievementSection.getBoolean("toast", true),
                announce = achievementSection.getBoolean("announce", true)
            )
        }

        val rootKeyObj = NamespacedKey(plugin, "achievements/" + AchievementIds.ROOT)
        val rootJson = buildRootJson(rootKeyObj)

        // Группы нужны, чтобы у корня было мало детей: ванильная раскладка меню
        // наезжает иконками друг на друга, если детей больше пяти.
        val groupIds = achievements.values.mapNotNull { it.group }.distinct()
        val groupKeys = groupIds.associateWith { NamespacedKey(plugin, "achievements/group_" + it) }
        val groupEntries = groupIds.map { groupId ->
            val key = groupKeys.getValue(groupId)
            Triple(groupId, key, buildGroupJson(groupId, rootKeyObj))
        }

        val entries = achievements.values.map { achievement ->
            val key = NamespacedKey(plugin, "achievements/" + achievement.id)
            val parent = achievement.parent ?: groupKeys[achievement.group]?.toString() ?: rootKeyObj.toString()
            val json = AdvancementJson.build(
                id = achievement.id,
                parent = parent,
                icon = achievement.icon,
                frame = achievement.frame,
                hidden = achievement.hidden,
                toast = achievement.toast,
                announce = achievement.announce
            )
            Triple(achievement.id, key, json)
        }

        // Пишем JSON в датапак bukkit — оттуда сервер берёт достижения при старте
        var changed = persist(rootKeyObj, rootJson)
        for ((_, key, json) in groupEntries) {
            if (persist(key, json)) changed = true
        }
        for ((_, key, json) in entries) {
            if (persist(key, json)) changed = true
        }
        if (changed) {
            try {
                Bukkit.reloadData()
                logger.info("Дерево достижений обновлено (датапак bukkit перезагружен)")
            } catch (t: Throwable) {
                logger.warn("Не удалось перезагрузить датапак достижений: " + t.message)
            }
        }

        val rootAdv = resolve(rootKeyObj, rootJson)
        if (rootAdv != null) {
            rootKey = rootKeyObj
            rootAdvancement = rootAdv
            logger.info("Корневая ветка ачивок: " + rootKeyObj.toString())
        } else {
            logger.warn("Не удалось получить корневую ветку ачивок")
            rootAdvancement = null
        }

        for ((groupId, key, json) in groupEntries) {
            val advancement = resolve(key, json)
            if (advancement != null) {
                advancements["group_" + groupId] = advancement
            } else {
                logger.warn("Сервер не принял группу '" + groupId + "'")
            }
        }

        for ((id, key, json) in entries) {
            val advancement = resolve(key, json)
            if (advancement == null) {
                logger.warn("Сервер не принял ачивку '" + id + "'")
            } else {
                advancements[id] = advancement
            }
        }
        logger.info("Ачивок в конфиге: " + achievements.size + ", доступно в меню Minecraft: " + advancements.size)
    }

    fun all(): Collection<Achievement> = achievements.values

    /** Идентификаторы групп-разделителей (нужны для полного сброса). */
    fun groupIds(): List<String> = advancements.keys.filter { it.startsWith("group_") }

    fun byId(id: String): Achievement? = achievements[id]

    fun title(player: Player, id: String): String = lang.title(id, player.locale)

    fun description(player: Player, id: String): String = lang.description(id, player.locale)

    fun isAwarded(player: Player, id: String): Boolean {
        val advancement = advancements[id] ?: return false
        return player.getAdvancementProgress(advancement).isDone
    }

    /**
     * Выдаёт достижение полностью ванильным способом: сервер отмечает критерий,
     * а клиент сам показывает тост, пишет объявление в чат и проигрывает звук
     * (ui.advancements.completion). Никаких своих сообщений и звуков плагин не шлёт.
     */
    fun award(player: Player, id: String) {
        val advancement = advancements[id] ?: return
        val progress = player.getAdvancementProgress(advancement)
        if (progress.isDone) return
        try {
            progress.awardCriteria("trigger")
        } catch (t: Throwable) {
            logger.warn("Не удалось выдать ачивку '" + id + "': " + t.message)
            return
        }
        if (progress.isDone && !plugin.storage.hasAward(player.uniqueId, id)) {
            plugin.storage.addAward(player.uniqueId, id)
        }
        if (progress.isDone) {
            completeGroup(player, id)
        }
    }

    /** Группа закрывается автоматически, когда закрыты все её ачивки. */
    private fun completeGroup(player: Player, achievementId: String) {
        val achievement = achievements[achievementId] ?: return
        val groupId = achievement.group ?: return
        val groupAdvancement = advancements["group_" + groupId] ?: return
        val groupProgress = player.getAdvancementProgress(groupAdvancement)
        if (groupProgress.isDone) return
        val groupAchievements = achievements.values.filter { it.group == groupId }
        if (groupAchievements.isNotEmpty() && groupAchievements.all { isAwarded(player, it.id) }) {
            try {
                groupProgress.awardCriteria("trigger")
            } catch (t: Throwable) {
                logger.warn("Не удалось закрыть группу '" + groupId + "': " + t.message)
            }
        }
    }

    fun revoke(player: Player, id: String) {
        val advancement = advancements[id] ?: return
        try {
            player.getAdvancementProgress(advancement).revokeCriteria("trigger")
        } catch (t: Throwable) {
            logger.warn("Не удалось забрать ачивку '" + id + "': " + t.message)
        }
        plugin.storage.removeAward(player.uniqueId, id)
    }

    /**
     * Корень вкладки закрывает сам сервер (критерий minecraft:tick).
     * Дублируем выдачу на всякий случай: без закрытого корня ванильное меню
     * прячет ветки, и дерево выглядит пустым.
     */
    fun unlockRoot(player: Player) {
        val advancement = rootAdvancement ?: return
        val progress = player.getAdvancementProgress(advancement)
        if (progress.isDone) return
        try {
            progress.awardCriteria(AdvancementJson.CRITERION)
        } catch (t: Throwable) {
            logger.warn("Не удалось закрыть корень вкладки: " + t.message)
        }
    }

    /** Возвращает уже полученные ачивки в меню (например, после /reload). */
    fun syncPlayer(player: Player) {
        unlockRoot(player)
        for (id in plugin.storage.awards(player.uniqueId)) {
            val advancement = advancements[id] ?: continue
            val progress = player.getAdvancementProgress(advancement)
            if (!progress.isDone) {
                try {
                    progress.awardCriteria("trigger")
                } catch (t: Throwable) {
                    logger.warn("Не удалось восстановить ачивку '" + id + "': " + t.message)
                }
            }
        }
    }

    /**
     * Проверка уже выполненных условий при входе игрока.
     * Наигранное время и смерти берём из ванильной статистики, поэтому
     * ачивки выдаются даже тем, кто играл до установки плагина.
     */
    fun checkOnJoin(player: Player) {
        val hours = playtimeHours(player)
        val deaths = deathCount(player)
        for (achievement in achievements.values) {
            val satisfied = when (achievement.trigger) {
                TriggerType.PLAYTIME -> hours >= achievement.target.toLong()
                TriggerType.DEATH_COUNT -> deaths >= achievement.target
                TriggerType.EAT_APPLES_AT_NIGHT -> plugin.storage.counter(player.uniqueId, "apples_night") >= achievement.target
                TriggerType.BUILD_WHILE_DRUNK -> plugin.storage.counter(player.uniqueId, "drunk_blocks") >= achievement.target
                else -> false
            }
            if (satisfied) award(player, achievement.id)
        }
        checkPosition(player)
    }

    /** Позиционные ачивки: 10К+ и город. Проверяются и при движении, и сразу при входе. */
    fun checkPosition(player: Player) {
        val location = player.location
        if (location.world?.environment == World.Environment.NORMAL) {
            val threshold = plugin.config.getInt("triggers.far-coordinates.threshold", 10000).toDouble()
            val axis = runCatching { CoordinateAxis.valueOf((plugin.config.getString("triggers.far-coordinates.axis", "ANY") ?: "ANY").uppercase()) }
                .getOrDefault(CoordinateAxis.ANY)
            if (Conditions.isFarCoordinate(location.x, location.z, threshold, axis)) {
                award(player, AchievementIds.FAR_COORDINATES)
            }
        }

        val worldName = plugin.config.getString("triggers.city.world", "") ?: ""
        val worldMatches = worldName.isBlank() || location.world?.name.equals(worldName, true)
        if (worldMatches) {
            val centerX = plugin.config.getDouble("triggers.city.x", 1450.0)
            val centerZ = plugin.config.getDouble("triggers.city.z", 1450.0)
            val radius = plugin.config.getDouble("triggers.city.radius", 100.0)
            if (Conditions.isInCity(location.x, location.z, centerX, centerZ, radius)) {
                award(player, AchievementIds.VLADIVOSTOK)
            }
        }
    }

    /** Часы игры из ванильной статистики PLAY_ONE_MINUTE. */
    fun playtimeHours(player: Player): Long =
        Conditions.playtimeHours(player.getStatistic(Statistic.PLAY_ONE_MINUTE).toLong())

    /** Смерти: максимум из ванильной статистики и счётчика плагина. */
    fun deathCount(player: Player): Int =
        maxOf(player.getStatistic(Statistic.DEATHS), plugin.storage.counter(player.uniqueId, "deaths"))

    /** Проверка достижений по наигранному времени (раз в минуту для онлайн-игроков). */
    fun checkPlaytime(player: Player) {
        val hours = playtimeHours(player)
        for (achievement in achievements.values) {
            if (achievement.trigger == TriggerType.PLAYTIME && hours >= achievement.target.toLong()) {
                award(player, achievement.id)
            }
        }
    }

    /** Текущий прогресс для команды /evadvancements list. */
    fun progress(player: Player, achievement: Achievement): String? {
        val uuid = player.uniqueId
        return when (achievement.trigger) {
            TriggerType.DEATH_COUNT -> deathCount(player).toString() + "/" + achievement.target
            TriggerType.EAT_APPLES_AT_NIGHT -> plugin.storage.counter(uuid, "apples_night").toString() + "/" + achievement.target
            TriggerType.BUILD_WHILE_DRUNK -> plugin.storage.counter(uuid, "drunk_blocks").toString() + "/" + achievement.target
            TriggerType.PLAYTIME -> playtimeHours(player).toString() + "ч/" + achievement.target + "ч"
            else -> null
        }
    }

    private fun defaultTarget(trigger: TriggerType): Int = when (trigger) {
        TriggerType.DEATH_COUNT -> plugin.config.getInt("triggers.death-count.target", 10)
        TriggerType.EAT_APPLES_AT_NIGHT -> plugin.config.getInt("triggers.eat-apples-at-night.target", 100)
        TriggerType.BUILD_WHILE_DRUNK -> plugin.config.getInt("triggers.build-while-drunk.target", 100)
        TriggerType.PLAYTIME -> plugin.config.getInt("triggers.playtime.fan-hours", 168)
        else -> 1
    }

    private fun buildRootJson(rootKey: NamespacedKey): String {
        val parent = tabParent()
        val icon = plugin.config.getString("tab.icon", "minecraft:nether_star") ?: "minecraft:nether_star"
        val frame = plugin.config.getString("tab.frame", "goal") ?: "goal"
        val background = plugin.config.getString("tab.background", "minecraft:textures/gui/advancements/backgrounds/stone.png") ?: ""
        return AdvancementJson.buildRoot(
            id = AchievementIds.ROOT,
            parent = parent,
            icon = icon,
            frame = frame,
            background = background.ifEmpty { null }
        )
    }

    /** JSON узла группы: рамка-разделитель между корнем и ачивками. */
    private fun buildGroupJson(groupId: String, rootKey: NamespacedKey): String {
        val icon = plugin.config.getString("groups." + groupId + ".icon", "minecraft:paper") ?: "minecraft:paper"
        val frame = plugin.config.getString("groups." + groupId + ".frame", "goal") ?: "goal"
        return AdvancementJson.buildGroup(
            id = "group_" + groupId,
            parent = rootKey.toString(),
            icon = icon,
            frame = frame
        )
    }

    /**
     * Родитель вкладки из секции tab.
     * none — ачивки лежат в собственной вкладке EV, а не внутри ванильной «Minecraft».
     * Любое другое значение — id существующего ванильного достижения.
     */
    private fun tabParent(): String? {
        val configured = plugin.config.getString("tab.parent", "none") ?: return null
        if (configured.isBlank() || configured.equals("none", true)) return null
        return try {
            val key = NamespacedKey.fromString(configured)
            if (key != null && Bukkit.getAdvancement(key) != null) configured else null
        } catch (t: Throwable) {
            null
        }
    }

    /**
     * Сохраняет JSON достижения в датапак bukkit — сервер читает его при старте
     * и при reloadData(). Возвращает true, если содержимое изменилось.
     */
    private fun persist(key: NamespacedKey, json: String): Boolean {
        val file = File(
            plugin.server.worldContainer,
            "datapacks/bukkit/data/" + key.namespace + "/advancements/" + key.key + ".json"
        )
        try {
            if (file.isFile) {
                val current = file.readText()
                if (jsonEquals(current, json)) return false
            }
            file.parentFile?.mkdirs()
            file.writeText(json, Charsets.UTF_8)
            return true
        } catch (t: Throwable) {
            logger.warn("Не удалось сохранить достижение " + key.toString() + ": " + t.message)
            return false
        }
    }

    /** Берёт уже загруженное достижение, а если его нет — регистрирует через Bukkit. */
    private fun resolve(key: NamespacedKey, json: String): Advancement? {
        Bukkit.getAdvancement(key)?.let { return it }
        return try {
            Bukkit.getUnsafe().loadAdvancement(key, json)
        } catch (t: Throwable) {
            logger.warn("Ошибка регистрации достижения " + key.toString() + ": " + t.message)
            null
        }
    }

    private fun jsonEquals(first: String, second: String): Boolean {
        return try {
            val yaml = Yaml()
            yaml.load<Any?>(first) == yaml.load<Any?>(second)
        } catch (t: Throwable) {
            first == second
        }
    }
}
