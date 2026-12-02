package antan.winterlanddimensions.compat

import antan.winterlanddimensions.config.ConfigManager
import antan.winterlanddimensions.dimension.winter.WinterDimension
import net.minecraft.registry.RegistryKey
import net.minecraft.registry.RegistryKeys
import net.minecraft.util.Identifier
import net.minecraft.world.World

object PrimalWinterCompat {
    @JvmStatic
    fun adjustDimensions(original: Collection<RegistryKey<World>>): Collection<RegistryKey<World>> {
        val cfg = ConfigManager.config
        val result = LinkedHashSet<RegistryKey<World>>()
        if (!cfg.winter.generation.restrictPrimalWinterToThisDimension) result.addAll(original)
        if (cfg.general.winterDimensionEnabled && cfg.winter.generation.usePrimalWinterWhenAvailable) result.add(WinterDimension.WORLD)
        cfg.winter.generation.extraPrimalWinterDimensions.mapNotNull { Identifier.tryParse(it) }
            .forEach { result.add(RegistryKey.of(RegistryKeys.WORLD, it)) }
        return result
    }
}
