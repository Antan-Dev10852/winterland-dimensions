package antan.winterlanddimensions.dimension.safari

import antan.winterlanddimensions.WinterlandDimensions
import com.mojang.serialization.MapCodec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.registry.RegistryEntryLookup
import net.minecraft.registry.RegistryKey
import net.minecraft.registry.RegistryKeys
import net.minecraft.registry.RegistryOps
import net.minecraft.registry.entry.RegistryEntry
import net.minecraft.world.biome.Biome
import net.minecraft.world.biome.source.BiomeSource
import net.minecraft.world.biome.source.util.MultiNoiseUtil
import java.util.stream.Stream

class SafariBiomeSource(private val biomeLookup: RegistryEntryLookup<Biome>) : BiomeSource() {
    private val entries: List<RegistryEntry<Biome>> by lazy {
        SafariLayout.types().map { type ->
            biomeLookup.getOptional(RegistryKey.of(RegistryKeys.BIOME, SafariDimension.biomeId(type))).orElseThrow {
                IllegalStateException("Missing Safari biome ${SafariDimension.biomeId(type)}")
            }
        }.also { WinterlandDimensions.LOGGER.info("Safari Zone layout uses {} biomes", it.size) }
    }

    override fun getCodec(): MapCodec<out BiomeSource> = CODEC

    override fun biomeStream(): Stream<RegistryEntry<Biome>> = entries.stream()

    override fun getBiome(x: Int, y: Int, z: Int, noise: MultiNoiseUtil.MultiNoiseSampler): RegistryEntry<Biome> =
        entries[SafariLayout.typeIndexAt((x shl 2) + 2, (z shl 2) + 2)]

    companion object {
        val CODEC: MapCodec<SafariBiomeSource> = RecordCodecBuilder.mapCodec { instance ->
            instance.group(RegistryOps.getEntryLookupCodec(RegistryKeys.BIOME)).apply(instance) { SafariBiomeSource(it) }
        }
    }
}
