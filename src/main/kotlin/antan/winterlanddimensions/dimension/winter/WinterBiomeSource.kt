package antan.winterlanddimensions.dimension.winter

import antan.winterlanddimensions.WinterlandDimensions
import antan.winterlanddimensions.config.ConfigManager
import com.mojang.serialization.MapCodec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.registry.RegistryKey
import net.minecraft.registry.RegistryKeys
import net.minecraft.registry.RegistryOps
import net.minecraft.registry.RegistryEntryLookup
import net.minecraft.registry.entry.RegistryEntry
import net.minecraft.util.Identifier
import net.minecraft.world.biome.Biome
import net.minecraft.world.biome.source.BiomeSource
import net.minecraft.world.biome.source.util.MultiNoiseUtil
import java.util.concurrent.ConcurrentHashMap
import java.util.stream.Stream

class WinterBiomeSource(
    val delegate: BiomeSource,
    private val biomeLookup: RegistryEntryLookup<Biome>
) : BiomeSource() {
    private val cache = ConcurrentHashMap<RegistryEntry<Biome>, RegistryEntry<Biome>>()

    override fun getCodec(): MapCodec<out BiomeSource> = CODEC

    override fun biomeStream(): Stream<RegistryEntry<Biome>> =
        delegate.biomes.stream().map { transform(it) }.distinct()

    override fun getBiome(x: Int, y: Int, z: Int, noise: MultiNoiseUtil.MultiNoiseSampler): RegistryEntry<Biome> =
        transform(delegate.getBiome(x, y, z, noise))

    fun transform(entry: RegistryEntry<Biome>): RegistryEntry<Biome> = cache.computeIfAbsent(entry) { resolve(it) }

    private fun find(id: String): RegistryEntry<Biome>? {
        val identifier = Identifier.tryParse(id) ?: return null
        return biomeLookup.getOptional(RegistryKey.of(RegistryKeys.BIOME, identifier)).orElse(null)
    }

    private fun resolve(entry: RegistryEntry<Biome>): RegistryEntry<Biome> {
        val key = entry.key.orElse(null) ?: return entry
        val id = key.value
        val cfg = ConfigManager.config.winter.generation
        if (id.namespace == WinterlandDimensions.MOD_ID) return entry
        if (cfg.biomeBlacklist.contains(id.toString())) return entry
        cfg.biomeOverrides[id.toString()]?.let { override -> find(override)?.let { return it } }
        if (id.namespace == "minecraft") {
            find("${WinterlandDimensions.MOD_ID}:winter_${id.path}")?.let { return it }
        }
        if (cfg.transformModdedBiomes) {
            find(cfg.fallbackBiome)?.let { return it }
        }
        return entry
    }

    companion object {
        val CODEC: MapCodec<WinterBiomeSource> = RecordCodecBuilder.mapCodec { instance ->
            instance.group(
                BiomeSource.CODEC.fieldOf("delegate").forGetter { it.delegate },
                RegistryOps.getEntryLookupCodec(RegistryKeys.BIOME)
            ).apply(instance) { delegate, lookup -> WinterBiomeSource(delegate, lookup) }
        }
    }
}
