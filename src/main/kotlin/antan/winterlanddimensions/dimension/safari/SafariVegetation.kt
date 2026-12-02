package antan.winterlanddimensions.dimension.safari

import antan.winterlanddimensions.WinterlandDimensions
import net.minecraft.registry.RegistryKeys
import net.minecraft.util.math.BlockPos
import net.minecraft.world.ChunkRegion
import net.minecraft.world.StructureWorldAccess
import net.minecraft.world.gen.feature.PlacedFeature

object SafariVegetation {
    private val thinnable = Regex("(^|/|_)(trees?|patch|flower|flowers|vegetation|bamboo|mushroom|bush|shrub|grass|fern|cactus)(_|$)")

    @JvmStatic
    fun keep(world: StructureWorldAccess, feature: PlacedFeature, pos: BlockPos): Boolean {
        if (world !is ChunkRegion) return true
        val server = world.toServerWorld()
        if (!SafariDimension.isSafari(server)) return true
        val id = world.registryManager.get(RegistryKeys.PLACED_FEATURE).getId(feature) ?: return true
        if (id.namespace == WinterlandDimensions.MOD_ID) return true
        if (!thinnable.containsMatchIn(id.path)) return true
        val key = world.getBiome(pos.add(8, 0, 8)).key.orElse(null) ?: return true
        if (key.value.namespace != WinterlandDimensions.MOD_ID) return true
        val density = SafariBiomeConfigManager.def(key.value.path.removePrefix("safari_")).vegetationDensity.coerceIn(0.0, 1.0)
        if (density >= 0.999) return true
        var h = (pos.x.toLong() * 341873128712L) xor (pos.z.toLong() * 132897987541L) xor (id.hashCode().toLong() * 0x9E3779B97F4A7C15uL.toLong())
        h = (h xor (h ushr 31)) * -0x40A7B892E31B1A47L
        h = h xor (h ushr 29)
        return ((h ushr 11).toDouble() / (1L shl 53).toDouble()) < density
    }
}
