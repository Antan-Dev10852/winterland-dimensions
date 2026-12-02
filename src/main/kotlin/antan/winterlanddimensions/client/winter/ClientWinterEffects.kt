package antan.winterlanddimensions.client.winter

import antan.winterlanddimensions.config.ConfigManager
import antan.winterlanddimensions.dimension.winter.WinterDimension
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.minecraft.client.MinecraftClient
import net.minecraft.particle.ParticleTypes
import net.minecraft.util.math.BlockPos
import kotlin.math.cos
import kotlin.math.sin

@Environment(EnvType.CLIENT)
object ClientWinterEffects {
    var stormActive = false
    var stormBlend = 0.0f
        private set
    private var wind: WindSoundInstance? = null
    private var windAngle = 0.0

    @JvmStatic
    fun fog(viewDistance: Float): FloatArray? {
        val world = MinecraftClient.getInstance().world ?: return null
        val cfg = ConfigManager.config.winter.weather
        if (!WinterDimension.isWinter(world) || !cfg.fogEnabled) return null
        val end = minOf(viewDistance, cfg.fogEnd + (cfg.stormFogEnd - cfg.fogEnd) * stormBlend)
        val start = minOf(cfg.fogStart, end * 0.5f)
        return floatArrayOf(start, end)
    }

    fun tick(client: MinecraftClient) {
        val world = client.world
        val player = client.player
        if (world == null || player == null || !WinterDimension.isWinter(world)) {
            stormBlend = 0.0f
            stormActive = if (world == null) false else stormActive
            return
        }
        val cfg = ConfigManager.config.winter.weather
        val target = if (stormActive) 1.0f else 0.0f
        val speed = cfg.stormTransitionSpeed.coerceIn(0.001f, 1.0f)
        stormBlend = if (stormBlend < target) minOf(target, stormBlend + speed) else maxOf(target, stormBlend - speed)

        if (cfg.windAmbience) {
            val current = wind
            if (current == null || current.isDone || !client.soundManager.isPlaying(current)) {
                val created = WindSoundInstance(player)
                wind = created
                client.soundManager.play(created)
            }
        }

        if (client.isPaused) return
        windAngle += world.random.nextGaussian() * 0.02
        val strength = cfg.windStrength + (cfg.stormWindStrength - cfg.windStrength) * stormBlend
        val vx = cos(windAngle) * strength
        val vz = sin(windAngle) * strength
        val multiplier = cfg.particleMultiplier * (1.0f + (cfg.stormParticleMultiplier - 1.0f) * stormBlend)
        val count = (2.0f * multiplier).toInt().coerceIn(0, 200)
        val radius = cfg.particleRadius.coerceIn(4, 64)
        val mutable = BlockPos.Mutable()
        repeat(count) {
            val x = player.x + (world.random.nextDouble() * 2.0 - 1.0) * radius
            val y = player.y + world.random.nextDouble() * 12.0 - 2.0
            val z = player.z + (world.random.nextDouble() * 2.0 - 1.0) * radius
            mutable.set(x, y, z)
            if (world.isSkyVisible(mutable)) {
                world.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, vx, -0.06, vz)
            }
        }
    }
}
