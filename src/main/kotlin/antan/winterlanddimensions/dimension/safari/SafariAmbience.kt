package antan.winterlanddimensions.dimension.safari

import antan.winterlanddimensions.config.ConfigManager
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.minecraft.entity.EntityType
import net.minecraft.registry.RegistryKey
import net.minecraft.registry.RegistryKeys
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Vec3d
import net.minecraft.world.Heightmap

object SafariAmbience {
    private val ELECTRIC = RegistryKey.of(RegistryKeys.BIOME, SafariDimension.biomeId("electric"))

    fun register() {
        ServerTickEvents.END_WORLD_TICK.register { world ->
            if (!SafariDimension.isSafari(world)) return@register
            val cfg = ConfigManager.config.safari.ambience
            if (!cfg.electricLightningEnabled) return@register
            world.players.forEach { player ->
                if (world.random.nextDouble() >= cfg.electricLightningChance) return@forEach
                if (!world.getBiome(player.blockPos).matchesKey(ELECTRIC)) return@forEach
                val r = cfg.lightningRadius.coerceAtLeast(1)
                val x = player.blockX + world.random.nextBetween(-r, r)
                val z = player.blockZ + world.random.nextBetween(-r, r)
                val pos = BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z), z)
                if (!world.getBiome(pos).matchesKey(ELECTRIC)) return@forEach
                val bolt = EntityType.LIGHTNING_BOLT.create(world) ?: return@forEach
                bolt.refreshPositionAfterTeleport(Vec3d.ofBottomCenter(pos))
                bolt.setCosmetic(cfg.cosmeticLightning)
                world.spawnEntity(bolt)
            }
        }
    }
}
