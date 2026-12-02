package antan.winterlanddimensions.spawn

import antan.winterlanddimensions.WinterlandDimensions
import antan.winterlanddimensions.config.ConfigManager
import antan.winterlanddimensions.dimension.safari.SafariDimension
import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import net.fabricmc.loader.api.FabricLoader
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.deleteIfExists
import kotlin.io.path.isDirectory

object SafariSpawnGenerator {
    private val gson = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()
    private val configDir: Path = FabricLoader.getInstance().configDir.resolve(WinterlandDimensions.MOD_ID)
    val tablePath: Path = configDir.resolve("safari_spawns.json")
    val packRoot: Path = configDir.resolve("generated_datapack")

    fun loadTable(): SafariSpawnTable {
        try {
            Files.createDirectories(configDir)
            if (!Files.exists(tablePath)) {
                SafariSpawnGenerator::class.java.getResourceAsStream("/defaults/safari_spawns.json")?.use { Files.copy(it, tablePath) }
            }
            if (Files.exists(tablePath)) {
                return Files.newBufferedReader(tablePath).use { gson.fromJson(it, SafariSpawnTable::class.java) } ?: SafariSpawnTable()
            }
        } catch (e: Exception) {
            WinterlandDimensions.LOGGER.error("Failed to read Safari spawn table", e)
        }
        return SafariSpawnTable()
    }

    fun generate() {
        try {
            val table = loadTable()
            clear()
            ensurePackMeta()
            val cfg = ConfigManager.config
            if (!cfg.general.safariDimensionEnabled || !cfg.safari.spawning.enabled) return
            writeSpawnPools(table)
            if (cfg.safari.spawning.useCobblemonHabitatTags) writeHabitatTags()
        } catch (e: Exception) {
            WinterlandDimensions.LOGGER.error("Failed to generate Safari spawn data", e)
        }
    }

    fun ensurePackMeta() {
        write(packRoot.resolve("pack.mcmeta"), JsonObject().apply {
            add("pack", JsonObject().apply {
                addProperty("pack_format", 48)
                addProperty("description", "Winterland Dimensions generated data")
            })
        })
    }

    private fun clear() {
        listOf(
            packRoot.resolve("data/${WinterlandDimensions.MOD_ID}/spawn_pool_world"),
            packRoot.resolve("data/cobblemon")
        ).filter { it.isDirectory() }.forEach { dir ->
            Files.walk(dir).use { stream -> stream.sorted(Comparator.reverseOrder()).forEach { it.deleteIfExists() } }
        }
    }

    private fun write(path: Path, json: JsonObject) {
        Files.createDirectories(path.parent)
        Files.newBufferedWriter(path).use { gson.toJson(json, it) }
    }

    private fun writeHabitatTags() {
        val tags = mutableMapOf<String, MutableSet<String>>()
        ConfigManager.config.safari.spawning.habitatTags.forEach { (type, list) ->
            if (type in ConfigManager.config.safari.biomes.disabledBiomes) return@forEach
            list.forEach { tag -> tags.getOrPut(tag) { linkedSetOf() }.add(SafariDimension.biomeId(type).toString()) }
        }
        tags.forEach { (tag, biomes) ->
            val values = JsonArray().apply { biomes.forEach { add(it) } }
            write(packRoot.resolve("data/cobblemon/tags/worldgen/biome/$tag.json"), JsonObject().apply {
                addProperty("replace", false)
                add("values", values)
            })
        }
    }

    private fun writeSpawnPools(table: SafariSpawnTable) {
        val cfg = ConfigManager.config.safari.spawning
        val perBiome = SafariDimension.TYPES.associateWith { JsonArray() }
        var counter = 0
        table.entries.filter { it.enabled && (!it.legendary || cfg.legendaryEnabled) }.forEach { entry ->
            val targets = entry.biomes?.takeIf { it.isNotEmpty() }?.map { it to 1.0 }
                ?: entry.types.mapIndexed { index, type -> type.lowercase() to if (index == 0) 1.0 else cfg.dualTypeSecondaryWeight }
            targets.forEach { (type, factor) ->
                val array = perBiome[type] ?: return@forEach
                if (factor <= 0.0) return@forEach
                counter++
                array.add(buildSpawn(entry, type, factor, counter))
            }
        }
        perBiome.forEach { (type, spawns) ->
            if (spawns.isEmpty) return@forEach
            write(packRoot.resolve("data/${WinterlandDimensions.MOD_ID}/spawn_pool_world/safari_$type.json"), JsonObject().apply {
                addProperty("enabled", true)
                add("neededInstalledMods", JsonArray().apply { add("cobblemon") })
                add("neededUninstalledMods", JsonArray())
                add("spawns", spawns)
            })
        }
    }

    private fun bucketMultiplier(bucket: String): Double {
        val cfg = ConfigManager.config.safari.spawning
        return when (bucket) {
            "rare" -> cfg.rareMultiplier
            "ultra-rare" -> cfg.ultraRareMultiplier
            else -> 1.0
        }
    }

    private fun buildSpawn(entry: SafariSpawnTable.SpeciesEntry, type: String, factor: Double, index: Int): JsonObject {
        val cfg = ConfigManager.config.safari.spawning
        val habitat = entry.habitat.lowercase()
        val context = entry.context ?: when (habitat) {
            "ocean", "freshwater" -> "submerged"
            "surface" -> "surface"
            else -> "grounded"
        }
        val condition = entry.condition?.deepCopy() ?: JsonObject()
        if (!condition.has("biomes")) condition.add("biomes", JsonArray().apply { add(SafariDimension.biomeId(type).toString()) })
        if (cfg.restrictToSafariDimension && !condition.has("dimensions")) {
            condition.add("dimensions", JsonArray().apply { add(SafariDimension.WORLD.value.toString()) })
        }
        when (habitat) {
            "ocean" -> if (!condition.has("minDepth")) condition.addProperty("minDepth", 4)
            "freshwater" -> if (!condition.has("maxDepth")) condition.addProperty("maxDepth", 6)
            "coastal" -> if (!condition.has("neededNearbyBlocks")) condition.add("neededNearbyBlocks", JsonArray().apply { add("minecraft:water") })
            "cave" -> if (!condition.has("canSeeSky")) condition.addProperty("canSeeSky", false)
        }
        if (cfg.timeSpawningEnabled && entry.time != "any" && !condition.has("timeRange")) condition.addProperty("timeRange", entry.time)
        if (cfg.weatherSpawningEnabled) {
            when (entry.weather) {
                "rain" -> condition.addProperty("isRaining", true)
                "thunder" -> condition.addProperty("isThundering", true)
                "clear" -> condition.addProperty("isRaining", false)
            }
        }
        val weight = entry.weight * factor * cfg.spawnRateMultiplier * bucketMultiplier(entry.bucket)
        return JsonObject().apply {
            addProperty("id", "winterland-safari-$type-${entry.species}-$index")
            addProperty("pokemon", entry.species)
            add("presets", JsonArray().apply { (entry.presets ?: cfg.defaultPresets).forEach { add(it) } })
            addProperty("type", "pokemon")
            addProperty("context", context)
            addProperty("bucket", entry.bucket)
            addProperty("level", entry.level)
            addProperty("weight", weight)
            add("condition", condition)
            entry.anticondition?.let { add("anticondition", it.deepCopy()) }
            val boost = when (type) {
                in cfg.nightBoostTypes -> if (cfg.timeSpawningEnabled) cfg.nightBoostMultiplier to JsonObject().apply { addProperty("timeRange", "night") } else null
                in cfg.thunderBoostTypes -> if (cfg.weatherSpawningEnabled) cfg.thunderBoostMultiplier to JsonObject().apply { addProperty("isThundering", true) } else null
                else -> null
            }
            if (boost != null && boost.first != 1.0) {
                add("weightMultiplier", JsonObject().apply {
                    addProperty("multiplier", boost.first)
                    add("condition", boost.second)
                })
            }
        }
    }
}
