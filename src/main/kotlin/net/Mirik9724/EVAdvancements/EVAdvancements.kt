package net.Mirik9724.EVAdvancements

import net.Mirik9724.EVAdvancements.achievement.AchievementManager
import net.Mirik9724.EVAdvancements.brewery.DrunknessProvider
import net.Mirik9724.EVAdvancements.brewery.NoopDrunknessProvider
import net.Mirik9724.EVAdvancements.command.AchievementsCommand
import net.Mirik9724.EVAdvancements.listener.BreweryListener
import net.Mirik9724.EVAdvancements.listener.PlayerListener
import net.Mirik9724.EVAdvancements.logic.ConfigMigration
import net.Mirik9724.EVAdvancements.logic.LangFiles
import net.Mirik9724.EVAdvancements.storage.ProgressStorage
import net.Mirik9724.api.copyFileFromJar
import net.Mirik9724.api.logInit
import net.Mirik9724.api.tryCreatePath
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin
import org.slf4j.Logger
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class EVAdvancements : JavaPlugin() {

    lateinit var achievements: AchievementManager
        private set
    lateinit var storage: ProgressStorage
        private set
    lateinit var drunkness: DrunknessProvider
        private set
    lateinit var lang: LangFiles
        private set
    lateinit var pluginLogger: Logger
        private set

    override fun onEnable() {
        pluginLogger = logInit("EV-Advancements")

        tryCreatePath(dataFolder)
        val loader = javaClass.classLoader
        copyFileFromJar("config.yml", dataFolder.absolutePath, loader)
        copyFileFromJar("achievements.yml", dataFolder.absolutePath, loader)
        reloadConfig()
        migrateConfig()

        extractResourcePack()
        lang = LangFiles(File(dataFolder, "resourcepack/assets/evadvancements/lang"))

        storage = ProgressStorage(File(dataFolder, "data.yml"))
        storage.load()

        achievements = AchievementManager(this, pluginLogger, lang)
        achievements.load()

        drunkness = createDrunknessProvider()

        server.pluginManager.registerEvents(PlayerListener(this), this)
        if (drunkness.available) {
            val breweryListener = BreweryListener(this, drunkness)
            server.pluginManager.registerEvents(breweryListener, this)
            breweryListener.start()
        } else {
            pluginLogger.warn("Brewery не найден — «Истинный собутыльник», «Анти-алкаш» и «Пьяный строитель» ждут плагина")
        }

        startPlaytimeTask()
        startAutosaveTask()

        val command = getCommand("evadvancements")
        if (command != null) {
            val executor = AchievementsCommand(this)
            command.setExecutor(executor)
            command.tabCompleter = executor
        } else {
            pluginLogger.error("Команда evadvancements не описана в plugin.yml")
        }

        server.onlinePlayers.forEach { achievements.syncPlayer(it) }
        pluginLogger.info("EV-Advancements включён, языков: " + LangFiles.LOCALES.joinToString(", "))
    }

    override fun onDisable() {
        if (::storage.isInitialized) storage.save()
    }

    fun markJoin(player: Player) {
        // наигранное время считает сама игра (ванильная статистика)
    }

    fun markQuit(player: Player) {
        if (::storage.isInitialized) storage.save()
    }

    /** Кладёт шаблон ресурспака в папку плагина, если его там ещё нет. */
    private fun extractResourcePack() {
        val target = File(dataFolder, "resourcepack")
        for (resource in RESOURCE_PACK_FILES) {
            val output = File(target, resource)
            if (output.exists()) continue
            output.parentFile?.mkdirs()
            val stream = getResource(resource) ?: continue
            stream.use { input -> output.outputStream().use { input.copyTo(it) } }
        }
    }

    /** Собирает ресурспак из папки плагина — его и раздаём игрокам. */
    fun buildResourcePack(): File? {
        val source = File(dataFolder, "resourcepack")
        if (!source.isDirectory) return null
        val output = File(dataFolder, "EV-Advancements-ResourcePack.zip")
        ZipOutputStream(output.outputStream()).use { zip ->
            source.walkTopDown().filter { it.isFile }.forEach { file ->
                val entryName = file.relativeTo(source).path.replace('\\', '/')
                zip.putNextEntry(ZipEntry(entryName))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        return output
    }

    private fun createDrunknessProvider(): DrunknessProvider {
        if (server.pluginManager.getPlugin("Brewery") == null) return NoopDrunknessProvider()
        return try {
            val clazz = Class.forName("net.Mirik9724.EVAdvancements.brewery.BreweryDrunknessProvider")
            clazz.getDeclaredConstructor().newInstance() as DrunknessProvider
        } catch (t: Throwable) {
            pluginLogger.warn("Не удалось подключиться к Brewery: " + t.message)
            NoopDrunknessProvider()
        }
    }

    /** Автосохранение прогресса, чтобы не потерять его при падении сервера. */
    private fun startAutosaveTask() {
        server.scheduler.runTaskTimer(this, Runnable { storage.save() }, 1200L, 1200L)
    }

    /**
     * Переносит старый конфиг (0.1) на формат 1.0:
     * вкладка EV выносится в отдельный блок tab, кастомное оформление удаляется.
     */
    private fun migrateConfig() {
        val cfg = config
        var changed = false

        val legacyParent = cfg.getString("settings.vanilla-parent")
        if (legacyParent != null) {
            if (!cfg.contains("tab.parent")) {
                cfg.set("tab.parent", ConfigMigration.tabParentFromLegacy(legacyParent))
            }
            changed = true
        }

        for ((legacy, current) in listOf(
            "settings.root-icon" to "tab.icon",
            "settings.root-frame" to "tab.frame",
            "settings.root-background" to "tab.background"
        )) {
            val value = cfg.getString(legacy)
            if (value != null && !cfg.contains(current)) {
                cfg.set(current, value)
            }
        }

        for (key in ConfigMigration.LEGACY_KEYS) {
            if (cfg.contains(key)) {
                cfg.set(key, null)
                changed = true
            }
        }

        if (cfg.getConfigurationSection("settings")?.getKeys(false)?.isEmpty() == true) {
            cfg.set("settings", null)
            changed = true
        }

        // Город переехал: старые координаты 1450/1450 → Владисованна 1300/1400
        if (cfg.getInt("triggers.city.x") == 1450) {
            cfg.set("triggers.city.x", 1300)
            changed = true
        }
        if (cfg.getInt("triggers.city.z") == 1450) {
            cfg.set("triggers.city.z", 1400)
            changed = true
        }

        // «Еблан» теперь считает зачарованные золотые яблоки, а не яблоки ночью
        if (cfg.contains("triggers.eat-apples-at-night")) {
            if (!cfg.contains("triggers.eat-golden-apples")) {
                cfg.set("triggers.eat-golden-apples.target", cfg.getInt("triggers.eat-apples-at-night.target", 100))
            }
            cfg.set("triggers.eat-apples-at-night", null)
            changed = true
        }

        if (changed) {
            saveConfig()
            pluginLogger.info("Конфиг обновлён до формата 1.0: вкладка EV в отдельном блоке tab")
        }
    }

    /** Раз в минуту проверяем наигранное время по ванильной статистике. */
    private fun startPlaytimeTask() {
        server.scheduler.runTaskTimer(this, Runnable {
            for (player in server.onlinePlayers) {
                achievements.checkPlaytime(player)
            }
        }, 1200L, 1200L)
    }

    companion object {
        /** Файлы ресурспака, которые кладутся в jar и распаковываются при старте. */
        val RESOURCE_PACK_FILES: List<String> = listOf(
            "pack.mcmeta",
            "assets/evadvancements/lang/en_us.json",
            "assets/evadvancements/lang/ru_ru.json",
            "assets/evadvancements/lang/uk_ua.json",
            "assets/evadvancements/lang/kk_kz.json"
        )
    }
}
