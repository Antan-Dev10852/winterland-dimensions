package antan.winterlanddimensions.structure

import antan.winterlanddimensions.WinterlandDimensions
import antan.winterlanddimensions.config.ConfigManager
import antan.winterlanddimensions.dimension.safari.SafariBiomeSource
import antan.winterlanddimensions.dimension.safari.SafariDimension
import antan.winterlanddimensions.dimension.winter.WinterBiomeSource
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.minecraft.registry.DynamicRegistryManager
import net.minecraft.registry.RegistryKey
import net.minecraft.registry.RegistryKeys
import net.minecraft.registry.entry.RegistryEntry
import net.minecraft.registry.entry.RegistryEntryList
import net.minecraft.util.Identifier
import net.minecraft.world.biome.Biome
import net.minecraft.world.biome.source.BiomeSource
import net.minecraft.world.gen.structure.Structure
import java.util.Collections
import java.util.IdentityHashMap

object ExternalStructures {
    @Volatile
    private var registries: DynamicRegistryManager? = null
    private val cache: MutableMap<Structure, RegistryEntryList<Biome>> = Collections.synchronizedMap(IdentityHashMap())
    private val additions: MutableMap<Identifier, Pair<List<String>, List<String>>> = Collections.synchronizedMap(LinkedHashMap())
    private val computing = ThreadLocal.withInitial { false }

    fun register() {
        ServerLifecycleEvents.SERVER_STARTING.register { server ->
            reset()
            registries = server.registryManager
        }
        ServerLifecycleEvents.SERVER_STOPPED.register {
            reset()
            registries = null
        }
    }

    private fun reset() {
        cache.clear()
        additions.clear()
    }

    fun additions(): Map<Identifier, Pair<List<String>, List<String>>> = synchronized(additions) { LinkedHashMap(additions) }

    @JvmStatic
    fun frequencyFor(source: BiomeSource): Double {
        val cfg = ConfigManager.config.structures
        return when (source) {
            is WinterBiomeSource -> cfg.winterStructureFrequency
            is SafariBiomeSource -> cfg.safariStructureFrequency
            else -> 1.0
        }
    }

    @JvmStatic
    fun extend(structure: Structure, original: RegistryEntryList<Biome>): RegistryEntryList<Biome> {
        val cfg = ConfigManager.config.structures
        if (!cfg.externalStructuresEnabled || registries == null || computing.get()) return original
        cache[structure]?.let { return it }
        computing.set(true)
        val result = try {
            compute(structure, original)
        } catch (e: Exception) {
            WinterlandDimensions.LOGGER.debug("Structure compatibility failed", e)
            original
        } finally {
            computing.set(false)
        }
        cache[structure] = result
        return result
    }

    private fun biome(manager: DynamicRegistryManager, id: Identifier): RegistryEntry<Biome>? =
        manager.get(RegistryKeys.BIOME).getEntry(RegistryKey.of(RegistryKeys.BIOME, id)).orElse(null)

    private fun compute(structure: Structure, original: RegistryEntryList<Biome>): RegistryEntryList<Biome> {
        val manager = registries ?: return original
        val id = manager.get(RegistryKeys.STRUCTURE).getId(structure) ?: return original
        val cfg = ConfigManager.config.structures
        val general = ConfigManager.config.general
        val idString = id.toString()
        val path = id.path.lowercase()
        if (idString in cfg.structureBlacklist || id.namespace in cfg.namespaceBlacklist) return original
        val whitelisted = idString in cfg.structureWhitelist
        val vanilla = id.namespace == "minecraft"
        val sourceKeys = original.mapNotNull { it.key.orElse(null)?.value }
        val added = LinkedHashSet<RegistryEntry<Biome>>()
        val winterAdded = mutableListOf<String>()
        val safariAdded = mutableListOf<String>()

        if (general.winterDimensionEnabled && cfg.winterEnabled && (whitelisted || ((!vanilla || cfg.winterIncludeVanilla) && cfg.winterBlacklistKeywords.none { path.contains(it) }))) {
            val targets = cfg.winterOverrides[idString]?.mapNotNull { Identifier.tryParse(it) } ?: sourceKeys.mapNotNull { key ->
                when {
                    key.namespace == WinterlandDimensions.MOD_ID -> null
                    key.namespace == "minecraft" -> WinterlandDimensions.id("winter_${key.path}")
                    cfg.winterUseFallbackForModdedBiomes -> Identifier.tryParse(ConfigManager.config.winter.generation.fallbackBiome)
                    else -> null
                }
            }
            targets.distinct().forEach { target -> biome(manager, target)?.let { added.add(it); winterAdded.add(target.toString()) } }
        }

        if (general.safariDimensionEnabled && cfg.safariEnabled && (whitelisted || safariAllowed(path, vanilla))) {
            val types = cfg.safariOverrides[idString] ?: sourceKeys.mapNotNull { key ->
                val biomePath = key.path.lowercase()
                cfg.safariBiomeMapping.entries.firstOrNull { biomePath.contains(it.key) }?.value
            }.distinct().ifEmpty { cfg.safariFallbackTypes }
            types.filter { it in SafariDimension.TYPES && it !in ConfigManager.config.safari.biomes.disabledBiomes }.forEach { type ->
                biome(manager, SafariDimension.biomeId(type))?.let { added.add(it); safariAdded.add(type) }
            }
        }

        if (added.isEmpty()) return original
        additions[id] = winterAdded.toList() to safariAdded.toList()
        if (cfg.logDecisions) WinterlandDimensions.LOGGER.info("Structure {} added to winter={} safari={}", id, winterAdded, safariAdded)
        val combined = LinkedHashSet<RegistryEntry<Biome>>()
        original.forEach { combined.add(it) }
        combined.addAll(added)
        return RegistryEntryList.of(combined.toList())
    }

    private fun safariAllowed(path: String, vanilla: Boolean): Boolean {
        val cfg = ConfigManager.config.structures
        if (vanilla && !cfg.safariIncludeVanilla) return false
        if (cfg.safariBlacklistKeywords.any { path.contains(it) }) return false
        if (cfg.safariRequireKeywordMatch && cfg.safariAllowedKeywords.none { path.contains(it) }) return false
        return true
    }

    fun isCustomSource(source: net.minecraft.world.biome.source.BiomeSource): Boolean =
        source is antan.winterlanddimensions.dimension.safari.SafariBiomeSource || source is antan.winterlanddimensions.dimension.winter.WinterBiomeSource

    fun maxFloatHeight(): Int = antan.winterlanddimensions.config.ConfigManager.config.structures.maxFloatHeight
}
