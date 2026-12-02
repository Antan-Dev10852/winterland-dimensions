package antan.winterlanddimensions.client.safari

import antan.winterlanddimensions.WinterlandDimensions
import antan.winterlanddimensions.dimension.safari.SafariBiomeConfig
import antan.winterlanddimensions.dimension.safari.SafariBiomeConfigManager
import antan.winterlanddimensions.dimension.safari.SafariDimension
import com.mojang.serialization.JsonOps
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.minecraft.client.MinecraftClient
import net.minecraft.particle.ParticleEffect
import net.minecraft.particle.ParticleTypes
import net.minecraft.registry.RegistryOps
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.noise.SimplexNoiseSampler
import net.minecraft.util.math.random.CheckedRandom

@Environment(EnvType.CLIENT)
object ClientSafariEffects {
    private val noise = SimplexNoiseSampler(CheckedRandom(80213L))
    private val particles = HashMap<String, ParticleEffect?>()
    private var loaded = false
    private var fogStrength = 0.0
    private var clouds = 192.0
    @Volatile
    private var inSafari = false
    private var lastType: String? = null
    private var titleCooldown = 0

    private fun ensureLoaded() {
        if (!loaded) {
            SafariBiomeConfigManager.load()
            loaded = true
        }
    }

    private fun typeAt(pos: BlockPos): String? {
        val world = MinecraftClient.getInstance().world ?: return null
        if (!SafariDimension.isSafari(world)) return null
        val key = world.getBiome(pos).key.orElse(null) ?: return null
        if (key.value.namespace != WinterlandDimensions.MOD_ID) return null
        return key.value.path.removePrefix("safari_")
    }

    private fun hex(value: String?): Int? = value?.trim()?.removePrefix("#")?.toIntOrNull(16)

    private fun mix(a: Int, b: Int, t: Double): Int {
        fun ch(shift: Int) = (((a shr shift) and 255) + (((b shr shift) and 255) - ((a shr shift) and 255)) * t).toInt().coerceIn(0, 255)
        return (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    @JvmStatic
    fun tint(pos: BlockPos, color: Int, foliage: Boolean): Int {
        if (!inSafari) return color
        val type = typeAt(pos) ?: return color
        ensureLoaded()
        val v = SafariBiomeConfigManager.def(type).visuals
        val target = hex(if (foliage) v.foliageVariation else v.grassVariation) ?: return color
        if (v.variationStrength <= 0.0) return color
        val n = noise.sample(pos.x * v.variationScale, pos.z * v.variationScale)
        val t = ((n + 0.15) / 1.15).coerceIn(0.0, 1.0)
        return mix(color, target, t * t * (3 - 2 * t) * v.variationStrength.coerceIn(0.0, 1.0))
    }

    private fun currentDef(client: MinecraftClient): SafariBiomeConfig.BiomeDef? {
        val player = client.player ?: return null
        val type = typeAt(player.blockPos) ?: return null
        ensureLoaded()
        return SafariBiomeConfigManager.def(type)
    }

    private fun night(client: MinecraftClient): Boolean {
        val t = (client.world?.timeOfDay ?: 0L) % 24000L
        return t in 12800L..23200L
    }

    private fun particle(client: MinecraftClient, type: String, json: com.google.gson.JsonObject): ParticleEffect? =
        particles.getOrPut(type) {
            val world = client.world ?: return null
            ParticleTypes.TYPE_CODEC.parse(RegistryOps.of(JsonOps.INSTANCE, world.registryManager), json).result().orElse(null)
        }

    fun tick(client: MinecraftClient) {
        val world = client.world
        inSafari = world != null && SafariDimension.isSafari(world)
        if (!inSafari) {
            lastType = null
            fogStrength = 0.0
            particles.clear()
            return
        }
        val def = currentDef(client)
        if (titleCooldown > 0) titleCooldown--
        client.player?.let { player ->
            val type = typeAt(player.blockPos)
            if (type != null && type != lastType) {
                val cfg = antan.winterlanddimensions.config.ConfigManager.config.safari.biomes
                if (lastType != null && titleCooldown == 0 && cfg.biomeTitles) {
                    client.inGameHud.setOverlayMessage(net.minecraft.text.Text.translatable("biome.${WinterlandDimensions.MOD_ID}.safari_$type").formatted(net.minecraft.util.Formatting.GOLD, net.minecraft.util.Formatting.ITALIC), false)
                    if (cfg.biomeTitleSound) player.playSound(net.minecraft.sound.SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.6f, 1.2f)
                    titleCooldown = 100
                }
                lastType = type
            }
        }
        val v = def?.visuals
        val isNight = night(client)
        val targetFog = if (v == null) 0.0 else if (isNight) maxOf(v.fogDensity, v.nightFogDensity) else v.fogDensity
        fogStrength += (targetFog - fogStrength) * 0.02
        val targetClouds = v?.cloudHeight ?: 192.0
        clouds += (targetClouds - clouds) * 0.01
        if (v == null || !isNight || v.nightParticleCount <= 0) return
        val json = v.nightParticle ?: return
        val player = client.player ?: return
        val type = typeAt(player.blockPos) ?: return
        val effect = particle(client, type, json) ?: return
        val random = world!!.random
        repeat(v.nightParticleCount.coerceAtMost(8)) {
            val x = player.x + random.nextGaussian() * 10
            val y = player.y + random.nextDouble() * 5 - 1
            val z = player.z + random.nextGaussian() * 10
            world.addParticle(effect, x, y, z, 0.0, 0.01, 0.0)
        }
    }

    @JvmStatic
    fun fog(viewDistance: Float): FloatArray? {
        if (!inSafari || fogStrength < 0.01) return null
        val s = fogStrength.coerceIn(0.0, 0.95).toFloat()
        val end = viewDistance * (1f - s * 0.85f)
        return floatArrayOf(end * (0.15f - s * 0.1f).coerceAtLeast(0f), end)
    }

    fun cloudHeight(): Float = clouds.toFloat()
}
