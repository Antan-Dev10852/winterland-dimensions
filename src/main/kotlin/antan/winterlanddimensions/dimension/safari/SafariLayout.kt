package antan.winterlanddimensions.dimension.safari

import antan.winterlanddimensions.config.ConfigManager
import net.minecraft.util.math.noise.SimplexNoiseSampler
import net.minecraft.util.math.random.CheckedRandom
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor
import kotlin.math.sqrt

object SafariLayout {
    private const val SUPER_W = 6
    private const val SUPER_H = 3

    class TerrainParams(val offset: Double, val up: Double, val down: Double, val terraceStep: Int = 0, val terrace: Double = 0.0, val variation: Double = 0.0, val rugged: Double = 0.0, val scale: Double = 260.0, val waterDepth: Double = 6.0, val lakeChance: Double = 0.2)

    class Column(val primary: Int, val secondary: Int, val blend: Double, val arrival: Double, val terrainBlend: Double)

    private class Settings {
        val cfg = ConfigManager.config.safari.biomes
        val types: List<String> = SafariDimension.TYPES.filter { it !in cfg.disabledBiomes }.ifEmpty { SafariDimension.TYPES }
        val cellSize = cfg.cellSize.coerceAtLeast(64).toDouble()
        val warp = cfg.warpStrength.coerceIn(0.0, 0.6) * cellSize
        val warpScale = cfg.warpScale.coerceAtLeast(16.0)
        val blend = cfg.blendWidth.coerceAtLeast(1.0)
        val terrainBlend = cfg.terrainBlendWidth.coerceAtLeast(cfg.blendWidth.coerceAtLeast(1.0))
        val jitter = cfg.cellJitter.coerceIn(0.0, 0.9)
        val seed = cfg.layoutSeed
        val arrivalIndex = types.indexOf(cfg.arrivalBiome).let { if (it < 0) 0 else it }
        val arrivalRadius = cfg.arrivalRadius.coerceAtLeast(0).toDouble()
        val noiseX = SimplexNoiseSampler(CheckedRandom(seed))
        val noiseZ = SimplexNoiseSampler(CheckedRandom(seed xor 0x6A09E667L))
        val elevation = SimplexNoiseSampler(CheckedRandom(seed xor 0x3C6EF372L))
        val rugged = SimplexNoiseSampler(CheckedRandom(seed xor 0x510E527FL))
        val lakes = SimplexNoiseSampler(CheckedRandom(seed xor 0x1F83D9ABL))
        val terrain: Array<TerrainParams> = types.map { type ->
            val t = SafariBiomeConfigManager.def(type).terrain
            TerrainParams(t.heightOffset, t.upScale.coerceIn(0.05, 6.0), t.downScale.coerceIn(0.05, 6.0), t.terraceStep.coerceIn(0, 64), t.terraceStrength.coerceIn(0.0, 1.0), t.elevationVariation.coerceIn(0.0, 96.0), t.ruggedness.coerceIn(0.0, 0.9), t.variationScale.coerceIn(48.0, 2048.0), t.maxWaterDepth.coerceIn(0.0, 64.0), t.lakeChance.coerceIn(0.0, 1.0))
        }.toTypedArray()
        val permutations = ConcurrentHashMap<Long, IntArray>()
        val groups: List<IntArray>? = cfg.groups.map { g -> g.map { types.indexOf(it) }.toIntArray() }.takeIf { gs ->
            gs.size == SUPER_W && gs.all { it.size == SUPER_H && it.all { i -> i >= 0 } } && gs.flatMap { it.toList() }.toSet().size == types.size && types.size == SUPER_W * SUPER_H
        }
    }

    @Volatile
    private var settings: Settings? = null

    private fun settings(): Settings = settings ?: synchronized(this) { settings ?: Settings().also { settings = it } }

    fun reset() {
        settings = null
    }

    fun types(): List<String> = settings().types

    private fun hash(seed: Long, a: Int, b: Int, salt: Int): Long {
        var h = seed xor (a.toLong() * 0x9E3779B97F4A7C15uL.toLong()) xor (b.toLong() * -0x3D4D51C2D82B14B1L) xor (salt.toLong() * 0x165667B19E3779F9L)
        h = (h xor (h ushr 33)) * -0xAE502812AA7333L
        h = (h xor (h ushr 33)) * -0x3B314601E57A13ADL
        return h xor (h ushr 33)
    }

    private fun unit(seed: Long, a: Int, b: Int, salt: Int): Double = (hash(seed, a, b, salt) ushr 11).toDouble() / (1L shl 53).toDouble()

    private fun assign(s: Settings, cx: Int, cz: Int): Int {
        val row = Math.floorDiv(cz, SUPER_H)
        val sx = cx + row * 3
        val sbx = Math.floorDiv(sx, SUPER_W)
        val key = (sbx.toLong() shl 32) xor (row.toLong() and 0xFFFFFFFFL)
        val perm = s.permutations[key] ?: run {
            if (s.permutations.size > 8192) s.permutations.clear()
            val random = java.util.Random(hash(s.seed, sbx, row, 7))
            val bag = s.groups?.let { gs ->
                val order = shuffled(IntArray(SUPER_W) { it }, random)
                val out = IntArray(SUPER_W * SUPER_H)
                for (col in 0 until SUPER_W) {
                    val members = shuffled(gs[order[col]].copyOf(), random)
                    for (r in 0 until SUPER_H) out[col + SUPER_W * r] = members[r]
                }
                out
            } ?: shuffled(IntArray(SUPER_W * SUPER_H) { it % s.types.size }, random)
            s.permutations[key] = bag
            bag
        }
        val index = Math.floorMod(sx, SUPER_W) + SUPER_W * Math.floorMod(cz, SUPER_H)
        return perm[index]
    }

    private fun shuffled(bag: IntArray, random: java.util.Random): IntArray {
        for (i in bag.size - 1 downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = bag[i]; bag[i] = bag[j]; bag[j] = tmp
        }
        return bag
    }

    fun column(x: Int, z: Int): Column {
        val s = settings()
        val wx = x + s.noiseX.sample(x / s.warpScale, z / s.warpScale) * s.warp
        val wz = z + s.noiseZ.sample(x / s.warpScale, z / s.warpScale) * s.warp
        val baseX = floor(wx / s.cellSize).toInt()
        val baseZ = floor(wz / s.cellSize).toInt()
        var d1 = Double.MAX_VALUE
        var d2 = Double.MAX_VALUE
        var c1x = 0; var c1z = 0; var c2x = 0; var c2z = 0
        for (dx in -1..1) {
            for (dz in -1..1) {
                val cx = baseX + dx
                val cz = baseZ + dz
                val px = (cx + 0.5 - s.jitter / 2 + s.jitter * unit(s.seed, cx, cz, 1)) * s.cellSize
                val pz = (cz + 0.5 - s.jitter / 2 + s.jitter * unit(s.seed, cx, cz, 2)) * s.cellSize
                val ex = px - wx
                val ez = pz - wz
                val d = sqrt(ex * ex + ez * ez)
                if (d < d1) {
                    d2 = d1; c2x = c1x; c2z = c1z
                    d1 = d; c1x = cx; c1z = cz
                } else if (d < d2) {
                    d2 = d; c2x = cx; c2z = cz
                }
            }
        }
        val primary = assign(s, c1x, c1z)
        val secondary = assign(s, c2x, c2z)
        val blend = if (primary == secondary) 1.0 else ((d2 - d1) / s.blend).coerceIn(0.0, 1.0)
        val dist = sqrt(x.toDouble() * x + z.toDouble() * z)
        val arrival = if (s.arrivalRadius <= 0.0) 0.0 else ((s.arrivalRadius + s.blend - dist) / s.blend).coerceIn(0.0, 1.0)
        val terrainBlend = if (primary == secondary) 1.0 else ((d2 - d1) / s.terrainBlend).coerceIn(0.0, 1.0)
        return Column(primary, secondary, blend, arrival, terrainBlend)
    }

    fun typeIndexAt(x: Int, z: Int): Int {
        val s = settings()
        if (s.arrivalRadius > 0 && x.toDouble() * x + z.toDouble() * z <= s.arrivalRadius * s.arrivalRadius) return s.arrivalIndex
        return column(x, z).primary
    }

    private fun smooth(t: Double) = t * t * (3.0 - 2.0 * t)

    private fun lerp(a: Double, b: Double, t: Double) = a + (b - a) * t

    fun lakeMask(x: Int, z: Int, chance: Double): Double {
        if (chance <= 0.0) return 0.0
        val n = settings().lakes.sample(x / 140.0, z / 140.0)
        val threshold = 1.0 - 2.0 * chance
        return ((n - threshold) / 0.45).coerceIn(0.0, 1.0)
    }

    fun terrain(x: Int, z: Int): TerrainParams {
        val s = settings()
        val c = column(x, z)
        val p1 = s.terrain[c.primary]
        val p2 = s.terrain[c.secondary]
        val k = 0.5 + 0.5 * smooth(c.terrainBlend)
        var offset = lerp(p2.offset, p1.offset, k)
        var up = lerp(p2.up, p1.up, k)
        var down = lerp(p2.down, p1.down, k)
        val variation = lerp(p2.variation, p1.variation, k)
        val ruggedness = lerp(p2.rugged, p1.rugged, k)
        val scale = lerp(p2.scale, p1.scale, k)
        var depth = lerp(p2.waterDepth, p1.waterDepth, k)
        var lake = lerp(p2.lakeChance, p1.lakeChance, k)
        val step = if (p1.terraceStep > 0) p1.terraceStep else p2.terraceStep
        var terrace = (if (p1.terraceStep > 0) p1.terrace else 0.0) * smooth(c.terrainBlend)
        val e = s.elevation.sample(x / scale, z / scale) * 0.75 + s.elevation.sample(x / (scale * 0.45), z / (scale * 0.45)) * 0.25
        offset += e * variation * 0.5
        up *= 1.0 + e * variation / 120.0
        up *= 1.0 + s.rugged.sample(x / (scale * 0.8), z / (scale * 0.8)) * ruggedness
        up = up.coerceAtLeast(0.08)
        if (c.arrival > 0.0) {
            val a = s.terrain[s.arrivalIndex]
            val w = smooth(c.arrival)
            offset = lerp(offset, a.offset, w)
            up = lerp(up, a.up, w)
            down = lerp(down, a.down, w)
            depth = lerp(depth, a.waterDepth, w)
            lake = lerp(lake, a.lakeChance, w)
            terrace = lerp(terrace, 0.0, w)
        }
        return TerrainParams(offset, up, down, step, terrace, variation, ruggedness, scale, depth, lake)
    }
}
