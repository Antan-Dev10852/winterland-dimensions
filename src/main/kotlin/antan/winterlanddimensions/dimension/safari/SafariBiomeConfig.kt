package antan.winterlanddimensions.dimension.safari

import antan.winterlanddimensions.WinterlandDimensions
import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import net.fabricmc.loader.api.FabricLoader
import java.nio.file.Files
import java.nio.file.Path

class SafariBiomeConfig {
    var biomes: MutableMap<String, BiomeDef> = linkedMapOf()

    class BiomeDef {
        var terrain = Terrain()
        var temperature = 0.8
        var downfall = 0.5
        var hasPrecipitation = true
        var grassColor = "#91BD59"
        var foliageColor = "#77AB2F"
        var waterColor = "#3F76E4"
        var waterFogColor = "#050533"
        var skyColor = "#78A7FF"
        var fogColor = "#C0D8FF"
        var particle: JsonObject? = null
        var particleProbability = 0.0
        var ambientLoop: String? = null
        var additionsSound: String? = null
        var moodSound: String? = "minecraft:ambient.cave"
        var surface = Surface()
        var modFeatures = mutableListOf<String>()
        var vegetationDensity = 0.75
        var decorations = mutableListOf<Decoration>()
        var visuals = Visuals()
        var extraSpawners = mutableListOf<SpawnEntry>()
    }

    class Decoration {
        var type = "patch"
        var blocks = mutableListOf<String>()
        var tries = 24
        var spread = 6
        var rarity = 2
        var onBlocks: MutableList<String>? = null
        var minHeight = 2
        var maxHeight = 4
    }

    class SpawnEntry {
        var category = "creature"
        var type = "minecraft:rabbit"
        var weight = 4
        var minCount = 1
        var maxCount = 3
    }

    class Visuals {
        var fogDensity = 0.0
        var nightFogDensity = 0.0
        var nightParticle: JsonObject? = null
        var nightParticleCount = 0
        var cloudHeight = 192.0
        var grassVariation: String? = null
        var foliageVariation: String? = null
        var variationStrength = 0.0
        var variationScale = 0.012
    }

    class Terrain {
        var heightOffset = 0.0
        var upScale = 1.0
        var downScale = 1.0
        var elevationVariation = 18.0
        var ruggedness = 0.2
        var variationScale = 260.0
        var maxWaterDepth = 6.0
        var lakeChance = 0.2
        var terraceStep = 0
        var terraceStrength = 0.0
    }

    class Surface {
        var top = mutableListOf("minecraft:grass_block")
        var under = mutableListOf("minecraft:dirt")
        var underwater = mutableListOf("minecraft:sand")
        var underwaterPatch: MutableList<String>? = null
        var steep: MutableList<String>? = null
        var peak: MutableList<String>? = null
        var peakY = 256
        var lowTop: MutableList<String>? = null
        var lowY = -64
        var patches = mutableListOf<Patch>()
        var shore: MutableList<String>? = null
        var shoreHeight = 2
        var strata = mutableListOf<Stratum>()
    }

    class Stratum {
        var minY = 0
        var maxY = 8
        var noiseMin = 0.0
        var noiseMax = 9.0
        var blocks = mutableListOf<String>()
    }

    class Patch {
        var min = 0.0
        var max = 1.0
        var blocks = mutableListOf<String>()
    }
}

object SafariBiomeConfigManager {
    private val gson = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()
    private val path: Path = FabricLoader.getInstance().configDir.resolve(WinterlandDimensions.MOD_ID).resolve("safari_biomes.json")

    @Volatile
    var config: SafariBiomeConfig = SafariBiomeConfig()
        private set

    private fun defaults(): SafariBiomeConfig =
        SafariBiomeConfigManager::class.java.getResourceAsStream("/defaults/safari_biomes.json")?.bufferedReader()?.use {
            gson.fromJson(it, SafariBiomeConfig::class.java)
        } ?: SafariBiomeConfig()

    fun load() {
        try {
            val base = defaults()
            val user = if (Files.exists(path)) Files.newBufferedReader(path).use { gson.fromJson(it, SafariBiomeConfig::class.java) } else null
            val merged = SafariBiomeConfig()
            SafariDimension.TYPES.forEach { type ->
                merged.biomes[type] = user?.biomes?.get(type) ?: base.biomes[type] ?: SafariBiomeConfig.BiomeDef()
            }
            config = merged
            Files.createDirectories(path.parent)
            Files.newBufferedWriter(path).use { gson.toJson(merged, it) }
        } catch (e: Exception) {
            WinterlandDimensions.LOGGER.error("Failed to load Safari biome config, using defaults", e)
            config = defaults()
        }
    }

    fun def(type: String): SafariBiomeConfig.BiomeDef = config.biomes[type] ?: SafariBiomeConfig.BiomeDef()
}
