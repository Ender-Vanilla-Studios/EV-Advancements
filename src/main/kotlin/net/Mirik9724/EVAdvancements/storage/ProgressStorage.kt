package net.Mirik9724.EVAdvancements.storage

import org.bukkit.configuration.file.YamlConfiguration
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Хранилище прогресса игроков: выданные ачивки, счётчики и наигранное время.
 * Данные лежат в data.yml рядом с конфигами и не теряются при рестарте.
 */
class ProgressStorage(private val file: File) {

    private val awards = ConcurrentHashMap<UUID, MutableSet<String>>()
    private val counters = ConcurrentHashMap<UUID, MutableMap<String, Int>>()
    private val playtimes = ConcurrentHashMap<UUID, Long>()

    fun load() {
        if (!file.exists()) return
        val yaml = YamlConfiguration.loadConfiguration(file)
        val players = yaml.getConfigurationSection("players") ?: return
        for (key in players.getKeys(false)) {
            val uuid = try {
                UUID.fromString(key)
            } catch (e: IllegalArgumentException) {
                continue
            }
            val section = players.getConfigurationSection(key) ?: continue
            awards[uuid] = ConcurrentHashMap.newKeySet<String>().also { it.addAll(section.getStringList("awards")) }
            val counterSection = section.getConfigurationSection("counters")
            val map = ConcurrentHashMap<String, Int>()
            counterSection?.getKeys(false)?.forEach { map[it] = counterSection.getInt(it) }
            counters[uuid] = map
            playtimes[uuid] = section.getLong("playtime-seconds", 0L)
        }
    }

    fun save() {
        val yaml = YamlConfiguration()
        val uuids = HashSet<UUID>()
        uuids.addAll(awards.keys)
        uuids.addAll(counters.keys)
        uuids.addAll(playtimes.keys)
        for (uuid in uuids) {
            val base = "players." + uuid
            yaml.set(base + ".awards", awards[uuid]?.toList() ?: emptyList<String>())
            counters[uuid]?.forEach { (name, value) -> yaml.set(base + ".counters." + name, value) }
            yaml.set(base + ".playtime-seconds", playtimes[uuid] ?: 0L)
        }
        file.parentFile?.mkdirs()
        yaml.save(file)
    }

    fun hasAward(uuid: UUID, id: String): Boolean = awards[uuid]?.contains(id) == true

    fun addAward(uuid: UUID, id: String) {
        awards.computeIfAbsent(uuid) { ConcurrentHashMap.newKeySet() }.add(id)
    }

    fun removeAward(uuid: UUID, id: String) {
        awards[uuid]?.remove(id)
    }

    fun awards(uuid: UUID): Set<String> = awards[uuid]?.toSet() ?: emptySet()

    fun clearPlayer(uuid: UUID) {
        awards.remove(uuid)
        counters.remove(uuid)
    }

    fun counter(uuid: UUID, key: String): Int = counters[uuid]?.get(key) ?: 0

    fun incrementCounter(uuid: UUID, key: String): Int {
        val map = counters.computeIfAbsent(uuid) { ConcurrentHashMap() }
        return map.merge(key, 1) { old, add -> old + add } ?: 1
    }

    fun playtime(uuid: UUID): Long = playtimes[uuid] ?: 0L

    fun addPlaytime(uuid: UUID, seconds: Long) {
        if (seconds <= 0) return
        playtimes.merge(uuid, seconds, Long::plus)
    }
}
