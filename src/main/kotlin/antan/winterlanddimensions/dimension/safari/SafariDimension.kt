package antan.winterlanddimensions.dimension.safari

import antan.winterlanddimensions.WinterlandDimensions
import net.minecraft.registry.Registries
import net.minecraft.registry.Registry
import net.minecraft.registry.RegistryKey
import net.minecraft.registry.RegistryKeys
import net.minecraft.world.World

object SafariDimension {
    @JvmField
    val WORLD: RegistryKey<World> = RegistryKey.of(RegistryKeys.WORLD, WinterlandDimensions.id("safari_zone"))

    val TYPES = listOf(
        "normal", "fire", "water", "electric", "grass", "ice", "fighting", "poison", "ground",
        "flying", "psychic", "bug", "rock", "ghost", "dragon", "dark", "steel", "fairy"
    )

    fun biomeId(type: String) = WinterlandDimensions.id("safari_$type")

    fun register() {
        SafariBiomeConfigManager.load()
        Registry.register(Registries.BIOME_SOURCE, WinterlandDimensions.id("safari"), SafariBiomeSource.CODEC)
        Registry.register(Registries.DENSITY_FUNCTION_TYPE, WinterlandDimensions.id("safari_terrain"), SafariTerrainFunction.CODEC)
        SafariModFeatures.register()
        SafariAmbience.register()
    }

    @JvmStatic
    fun isSafari(world: World): Boolean = world.registryKey == WORLD
}
