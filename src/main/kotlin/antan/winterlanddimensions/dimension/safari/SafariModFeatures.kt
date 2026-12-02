package antan.winterlanddimensions.dimension.safari

import antan.winterlanddimensions.WinterlandDimensions
import net.fabricmc.fabric.api.biome.v1.BiomeModifications
import net.fabricmc.fabric.api.biome.v1.ModificationPhase
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.registry.RegistryKey
import net.minecraft.registry.RegistryKeys
import net.minecraft.util.Identifier
import net.minecraft.world.gen.GenerationStep

object SafariModFeatures {
    fun register() {
        BiomeModifications.create(WinterlandDimensions.id("safari_side_mod_features")).add(
            ModificationPhase.ADDITIONS,
            { ctx -> ctx.biomeKey.value.namespace == WinterlandDimensions.MOD_ID && ctx.biomeKey.value.path.startsWith("safari_") },
            { selection, modification ->
                val type = selection.biomeKey.value.path.removePrefix("safari_")
                val canonical = canonicalOrder()
                val wanted = SafariBiomeConfigManager.def(type).modFeatures
                    .mapNotNull { Identifier.tryParse(it) }
                    .filter { FabricLoader.getInstance().isModLoaded(it.namespace) }
                    .distinct()
                    .sortedBy { canonical.indexOf(it) }
                wanted.forEach { id ->
                    try {
                        modification.generationSettings.addFeature(GenerationStep.Feature.VEGETAL_DECORATION, RegistryKey.of(RegistryKeys.PLACED_FEATURE, id))
                    } catch (e: Exception) {
                        WinterlandDimensions.LOGGER.warn("Skipping missing side-mod feature {} for Safari biome {}", id, type)
                    }
                }
            }
        )
    }

    private fun canonicalOrder(): List<Identifier> {
        val order = LinkedHashSet<Identifier>()
        SafariDimension.TYPES.forEach { type ->
            SafariBiomeConfigManager.def(type).modFeatures.mapNotNull { Identifier.tryParse(it) }.forEach { order.add(it) }
        }
        return order.toList()
    }
}
