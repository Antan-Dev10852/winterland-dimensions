package antan.winterlanddimensions.dimension.safari

import antan.winterlanddimensions.config.ConfigManager
import com.mojang.serialization.Codec
import com.mojang.serialization.MapCodec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.registry.entry.RegistryEntry
import net.minecraft.util.dynamic.CodecHolder
import net.minecraft.world.gen.chunk.Blender
import net.minecraft.world.gen.chunk.ChunkGeneratorSettings
import net.minecraft.world.gen.densityfunction.DensityFunction

class SafariTerrainFunction(
    val settings: RegistryEntry<ChunkGeneratorSettings>,
    val target: String,
    private val bound: DensityFunction?,
    private val continents: DensityFunction? = null
) : DensityFunction {

    private class Shifted(private val x: Int, private val y: Int, private val z: Int, private val blender: Blender) : DensityFunction.NoisePos {
        override fun blockX() = x
        override fun blockY() = y
        override fun blockZ() = z
        override fun getBlender(): Blender = blender
    }

    private class CachedColumn(val x: Int, val z: Int, val params: SafariLayout.TerrainParams, val lift: Double, val target: Double, val lake: Double)

    @Volatile
    private var cached: CachedColumn? = null

    private fun router() = settings.value().noiseRouter()

    private fun raw(): DensityFunction =
        if (target == "initial_density_without_jaggedness") router().initialDensityWithoutJaggedness() else router().finalDensity()

    private fun child(): DensityFunction = bound ?: raw()

    private fun continentsFn(): DensityFunction = continents ?: router().continents()

    private fun column(x: Int, z: Int, blender: Blender): CachedColumn {
        val c = cached
        if (c != null && c.x == x && c.z == z) return c
        val p = SafariLayout.terrain(x, z)
        val cont = continentsFn().sample(Shifted(x, 0, z, blender))
        val cfgB = ConfigManager.config.safari.biomes
        val ocean = ((cfgB.landConversionThreshold - cont) / 0.2).coerceIn(0.0, 1.0)
        val lift = ocean * ocean * (3.0 - 2.0 * ocean)
        val lake = SafariLayout.lakeMask(x, z, p.lakeChance)
        val sea = ConfigManager.config.safari.biomes.seaLevel.toDouble()
        val target = sea + 3.0 - (p.waterDepth + 3.0) * lake * lake * (3.0 - 2.0 * lake)
        val made = CachedColumn(x, z, p, lift, target, lake)
        cached = made
        return made
    }

    private fun smooth(t: Double): Double {
        val c = t.coerceIn(0.0, 1.0)
        return c * c * (3.0 - 2.0 * c)
    }

    private fun sourceY(y: Double, p: SafariLayout.TerrainParams): Double {
        val cfg = ConfigManager.config.safari.biomes
        val sea = cfg.seaLevel.toDouble()
        if (y < sea) return y
        val r = y - sea
        val boost = p.offset.coerceAtLeast(0.0)
        val effective = r - boost * smooth(r / (2.0 * boost + 24.0))
        var s = sea + upward(effective.coerceAtLeast(0.0), p.up, cfg.terrainCeilingY - sea - boost, cfg.sourcePeakY - sea)
        if (p.terraceStep > 0 && p.terrace > 0.001 && s > sea + 2.0) {
            val step = p.terraceStep.toDouble()
            val t = (s - sea) / step
            val base = kotlin.math.floor(t)
            val f = ((t - base - 0.5) * 2.0 + 0.5).coerceIn(0.0, 1.0)
            val terraced = sea + (base + f * f * (3.0 - 2.0 * f)) * step
            s += (terraced - s) * p.terrace
        }
        return s
    }

    override fun sample(pos: DensityFunction.NoisePos): Double {
        val col = column(pos.blockX(), pos.blockZ(), pos.blender)
        val p = col.params
        val sea = ConfigManager.config.safari.biomes.seaLevel.toDouble()
        val s = sourceY(pos.blockY().toDouble(), p)
        val lower = kotlin.math.floor(s)
        val frac = s - lower
        val d0 = child().sample(Shifted(pos.blockX(), lower.toInt(), pos.blockZ(), pos.blender))
        var d = if (frac < 0.001) d0 else d0 + (child().sample(Shifted(pos.blockX(), lower.toInt() + 1, pos.blockZ(), pos.blender)) - d0) * frac
        val pull = maxOf(col.lift, col.lake)
        if (pull > 0.0) d += (col.target - s) * ConfigManager.config.safari.biomes.landConversionStrength * pull
        val river = minOf(p.waterDepth, ConfigManager.config.safari.biomes.maxRiverDepth)
        val maxDepth = river + (maxOf(p.waterDepth, river) - river) * col.lake
        val floor = sea - maxDepth
        if (s < floor + 1.0) d = maxOf(d, (floor + 1.0 - s) * 0.08)
        return d
    }

    private fun upward(r: Double, up: Double, room: Double, peak: Double): Double {
        val a = 1.0 / up
        if (room <= 8.0 || peak <= 0.0 || peak * up <= room) return r * a
        val b = (peak - a * room) / (room * room)
        if (r <= room) return a * r + b * r * r
        return peak + (a + 2.0 * b * room) * (r - room)
    }

    override fun fill(densities: DoubleArray, applier: DensityFunction.EachApplier) {
        applier.fill(densities, this)
    }

    override fun apply(visitor: DensityFunction.DensityFunctionVisitor): DensityFunction =
        visitor.apply(SafariTerrainFunction(settings, target, child().apply(visitor), continentsFn().apply(visitor)))

    override fun minValue(): Double = bound?.minValue() ?: -1000000.0

    override fun maxValue(): Double = bound?.maxValue() ?: 1000000.0

    override fun getCodecHolder(): CodecHolder<out DensityFunction> = CODEC_HOLDER

    companion object {
        val CODEC: MapCodec<SafariTerrainFunction> = RecordCodecBuilder.mapCodec { instance ->
            instance.group(
                ChunkGeneratorSettings.REGISTRY_CODEC.fieldOf("settings").forGetter { it.settings },
                Codec.STRING.fieldOf("target").forGetter { it.target }
            ).apply(instance) { s, t -> SafariTerrainFunction(s, t, null) }
        }
        val CODEC_HOLDER: CodecHolder<SafariTerrainFunction> = CodecHolder.of(CODEC)
    }
}
