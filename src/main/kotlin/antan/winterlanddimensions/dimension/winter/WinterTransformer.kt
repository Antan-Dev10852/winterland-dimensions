package antan.winterlanddimensions.dimension.winter

import antan.winterlanddimensions.WinterlandDimensions
import antan.winterlanddimensions.config.ConfigManager
import net.minecraft.block.Block
import net.minecraft.block.BlockState
import net.minecraft.block.Blocks
import net.minecraft.block.SnowBlock
import net.minecraft.fluid.Fluids
import net.minecraft.registry.RegistryKey
import net.minecraft.registry.RegistryKeys
import net.minecraft.registry.tag.BiomeTags
import net.minecraft.registry.tag.BlockTags
import net.minecraft.state.property.Properties
import net.minecraft.util.Identifier
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction
import net.minecraft.util.math.noise.SimplexNoiseSampler
import net.minecraft.util.math.random.CheckedRandom
import net.minecraft.util.math.random.Random
import net.minecraft.world.Heightmap
import net.minecraft.world.StructureWorldAccess
import net.minecraft.world.chunk.Chunk
import net.minecraft.world.gen.chunk.ChunkGenerator

object WinterTransformer {
    private val noise = SimplexNoiseSampler(CheckedRandom(0x5E7A11L))
    private val ICE_SPIKE = Identifier.ofVanilla("ice_spike")
    private val ICEBERG_PACKED = Identifier.ofVanilla("iceberg_packed")
    private val ICEBERG_BLUE = Identifier.ofVanilla("iceberg_blue")

    fun apply(world: StructureWorldAccess, chunk: Chunk, generator: ChunkGenerator) {
        val cfg = ConfigManager.config.winter.generation
        if (cfg.usePrimalWinterWhenAvailable && WinterlandDimensions.primalWinterLoaded) return
        val pos = chunk.pos
        val random = Random.create(world.seed xor pos.toLong() xor 0x77A1L)
        try {
            placeLargeFeatures(world, generator, random, pos.startX, pos.startZ)
        } catch (e: Exception) {
            WinterlandDimensions.LOGGER.debug("Winter feature placement failed at {}", pos, e)
        }
        val mutable = BlockPos.Mutable()
        val bottom = world.bottomY
        for (dx in 0 until 16) {
            for (dz in 0 until 16) {
                val x = pos.startX + dx
                val z = pos.startZ + dz
                val top = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z)
                mutable.set(x, top - 1, z)
                if (cfg.freezeWater) freeze(world, mutable)
                mutable.set(x, top, z)
                placeSnow(world, mutable, surfaceLayers(x, z))
                if (cfg.snowInCaves || cfg.freezeCaveWater) {
                    val minY = maxOf(bottom + 1, top - cfg.caveSnowDepth)
                    var y = top - 2
                    while (y >= minY) {
                        mutable.set(x, y, z)
                        val state = world.getBlockState(mutable)
                        if (state.isAir && cfg.snowInCaves && random.nextDouble() < cfg.caveSnowChance) {
                            placeSnow(world, mutable, 1 + random.nextInt(2))
                        } else if (cfg.freezeCaveWater && state.fluidState.isOf(Fluids.WATER) && state.isOf(Blocks.WATER)) {
                            if (world.getBlockState(mutable.up()).isAir) world.setBlockState(mutable, Blocks.ICE.defaultState, Block.NOTIFY_LISTENERS)
                        }
                        y--
                    }
                }
            }
        }
    }

    private fun surfaceLayers(x: Int, z: Int): Int {
        val cfg = ConfigManager.config.winter.generation
        val min = cfg.snowLayerMin.coerceIn(1, 8)
        val max = cfg.snowLayerMax.coerceIn(min, 8)
        val n = (noise.sample(x * cfg.snowNoiseScale, z * cfg.snowNoiseScale) + 1.0) * 0.5
        return (min + (n * (max - min + 1)).toInt()).coerceIn(min, max)
    }

    private fun freeze(world: StructureWorldAccess, pos: BlockPos) {
        val state = world.getBlockState(pos)
        if (state.isOf(Blocks.WATER) && state.fluidState.isStill) {
            world.setBlockState(pos, Blocks.ICE.defaultState, Block.NOTIFY_LISTENERS)
        }
    }

    private fun placeSnow(world: StructureWorldAccess, pos: BlockPos, layers: Int) {
        val current = world.getBlockState(pos)
        if (!current.isAir && !current.isOf(Blocks.SNOW)) return
        val belowPos = pos.down()
        val below = world.getBlockState(belowPos)
        if (below.isOf(Blocks.ICE) || below.isOf(Blocks.PACKED_ICE) || below.isOf(Blocks.BLUE_ICE)) return
        val snow = Blocks.SNOW.defaultState
        if (!snow.canPlaceAt(world, pos)) return
        val cap = if (below.isIn(BlockTags.LEAVES)) ConfigManager.config.winter.generation.leafSnowLayers.coerceIn(1, 8) else 8
        val existing = if (current.isOf(Blocks.SNOW)) current.get(SnowBlock.LAYERS) else 0
        val target = maxOf(existing, layers.coerceAtMost(cap)).coerceIn(1, 8)
        world.setBlockState(pos, snow.with(SnowBlock.LAYERS, target), Block.NOTIFY_LISTENERS)
        if (below.contains(Properties.SNOWY)) {
            world.setBlockState(belowPos, below.with(Properties.SNOWY, true), Block.NOTIFY_LISTENERS)
        }
    }

    private fun placeLargeFeatures(world: StructureWorldAccess, generator: ChunkGenerator, random: Random, startX: Int, startZ: Int) {
        val cfg = ConfigManager.config.winter.generation
        val x = startX + 4 + random.nextInt(8)
        val z = startZ + 4 + random.nextInt(8)
        val surface = world.getTopY(Heightmap.Type.OCEAN_FLOOR_WG, x, z)
        val probe = BlockPos(x, surface, z)
        val ocean = world.getBiome(probe).isIn(BiomeTags.IS_OCEAN)
        if (ocean && random.nextDouble() < cfg.icebergFrequency) {
            val id = if (random.nextDouble() < cfg.blueIcebergChance) ICEBERG_BLUE else ICEBERG_PACKED
            generate(world, generator, random, id, BlockPos(x, generator.seaLevel, z))
        } else if (!ocean && random.nextDouble() < cfg.iceSpikeFrequency) {
            val ground = BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z)
            val groundState: BlockState = world.getBlockState(ground)
            if (groundState.isSideSolidFullSquare(world, ground, Direction.UP)) {
                world.setBlockState(ground, Blocks.SNOW_BLOCK.defaultState, Block.NOTIFY_LISTENERS)
                generate(world, generator, random, ICE_SPIKE, ground.up())
            }
        }
    }

    private fun generate(world: StructureWorldAccess, generator: ChunkGenerator, random: Random, id: Identifier, pos: BlockPos) {
        val registry = world.registryManager.get(RegistryKeys.CONFIGURED_FEATURE)
        val feature = registry.getEntry(RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, id)).orElse(null) ?: return
        feature.value().generate(world, generator, random, pos)
    }
}
