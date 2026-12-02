package antan.winterlanddimensions.dimension.winter

import antan.winterlanddimensions.WinterlandDimensions
import antan.winterlanddimensions.config.ConfigManager
import net.minecraft.registry.Registries
import net.minecraft.registry.Registry
import net.minecraft.registry.RegistryKey
import net.minecraft.registry.RegistryKeys
import net.minecraft.world.World

object WinterDimension {
    @JvmField
    val WORLD: RegistryKey<World> = RegistryKey.of(RegistryKeys.WORLD, WinterlandDimensions.id("primordial_winter"))

    fun register() {
        Registry.register(Registries.BIOME_SOURCE, WinterlandDimensions.id("winter"), WinterBiomeSource.CODEC)
    }

    @JvmStatic
    fun isWinter(world: World): Boolean = world.registryKey == WORLD

    @JvmStatic
    fun forcesSnow(world: World): Boolean {
        val cfg = ConfigManager.config
        return isWinter(world) && cfg.general.winterDimensionEnabled && cfg.winter.weather.permanentSnowfall
    }
}
