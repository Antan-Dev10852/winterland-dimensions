package antan.winterlanddimensions.dimension.safari

import antan.winterlanddimensions.WinterlandDimensions
import antan.winterlanddimensions.config.ConfigManager
import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import net.minecraft.registry.Registries
import net.minecraft.util.Identifier
import java.nio.file.Files
import java.nio.file.Path

object SafariWorldgenGenerator {
    private val gson = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()

    private fun resource(path: String): JsonObject =
        SafariWorldgenGenerator::class.java.getResourceAsStream(path)!!.bufferedReader().use { JsonParser.parseReader(it).asJsonObject }

    private fun write(path: Path, json: JsonElement) {
        Files.createDirectories(path.parent)
        Files.newBufferedWriter(path).use { gson.toJson(json, it) }
    }

    private fun color(hex: String, fallback: Int): Int =
        hex.trim().removePrefix("#").toIntOrNull(16) ?: fallback

    private fun pick(candidates: List<String>?): String? = candidates?.firstOrNull { id ->
        Identifier.tryParse(id)?.let { Registries.BLOCK.containsId(it) } == true
    }

    @Synchronized
    fun generate(root: Path) {
        try {
            SafariBiomeConfigManager.load()
            SafariLayout.reset()
            val decoDir = root.resolve("data/${WinterlandDimensions.MOD_ID}/worldgen/placed_feature/deco")
            if (Files.isDirectory(decoDir)) Files.walk(decoDir).use { stream -> stream.sorted(Comparator.reverseOrder()).forEach { Files.deleteIfExists(it) } }
            val templates = resource("/defaults/safari_biome_templates.json")
            SafariDimension.TYPES.forEach { type ->
                val def = SafariBiomeConfigManager.def(type)
                val template = templates.getAsJsonObject(type) ?: return@forEach
                val decorations = decorations(root, type, def)
                write(root.resolve("data/${WinterlandDimensions.MOD_ID}/worldgen/biome/safari_$type.json"), biome(def, template, decorations))
            }
            write(root.resolve("data/${WinterlandDimensions.MOD_ID}/worldgen/noise_settings/safari.json"), noiseSettings())
            val height = (ConfigManager.config.safari.biomes.worldHeight.coerceIn(384, 1024) / 16) * 16
            write(root.resolve("data/${WinterlandDimensions.MOD_ID}/dimension_type/safari_zone.json"), resource("/data/${WinterlandDimensions.MOD_ID}/dimension_type/safari_zone.json").apply {
                addProperty("height", height)
                addProperty("logical_height", height)
            })
        } catch (e: Exception) {
            WinterlandDimensions.LOGGER.error("Failed to generate Safari worldgen data", e)
        }
    }

    private fun decorations(root: Path, type: String, def: SafariBiomeConfig.BiomeDef): List<String> {
        val ids = mutableListOf<String>()
        def.decorations.forEachIndexed { index, deco ->
            val block = pick(deco.blocks) ?: return@forEachIndexed
            val predicate = JsonObject().apply {
                addProperty("type", "minecraft:all_of")
                add("predicates", JsonArray().apply {
                    add(JsonObject().apply {
                        addProperty("type", "minecraft:matching_blocks")
                        add("blocks", JsonArray().apply { add("minecraft:air") })
                    })
                    val below = deco.onBlocks?.filter { id -> Identifier.tryParse(id)?.let { Registries.BLOCK.containsId(it) } == true }
                    if (below.isNullOrEmpty()) {
                        add(JsonObject().apply {
                            addProperty("type", "minecraft:solid")
                            add("offset", JsonArray().apply { add(0); add(-1); add(0) })
                        })
                    }
                    if (!below.isNullOrEmpty()) {
                        add(JsonObject().apply {
                            addProperty("type", "minecraft:matching_blocks")
                            add("offset", JsonArray().apply { add(0); add(-1); add(0) })
                            add("blocks", JsonArray().apply { below.forEach { add(it) } })
                        })
                    }
                })
            }
            val rock = deco.type == "rock"
            val column = deco.type == "column"
            val placed = JsonObject().apply {
                if (rock) add("feature", JsonObject().apply {
                    addProperty("type", "minecraft:forest_rock")
                    add("config", JsonObject().apply { add("state", JsonObject().apply { addProperty("Name", block) }) })
                }) else add("feature", JsonObject().apply {
                    addProperty("type", "minecraft:random_patch")
                    add("config", JsonObject().apply {
                        addProperty("tries", deco.tries.coerceIn(1, 256))
                        addProperty("xz_spread", deco.spread.coerceIn(1, 16))
                        addProperty("y_spread", 3)
                        add("feature", JsonObject().apply {
                            add("feature", if (column) JsonObject().apply {
                                addProperty("type", "minecraft:block_column")
                                add("config", JsonObject().apply {
                                    addProperty("direction", "up")
                                    addProperty("prioritize_tip", false)
                                    add("allowed_placement", JsonObject().apply {
                                        addProperty("type", "minecraft:matching_blocks")
                                        add("blocks", JsonArray().apply { add("minecraft:air") })
                                    })
                                    add("layers", JsonArray().apply {
                                        add(JsonObject().apply {
                                            add("height", JsonObject().apply {
                                                addProperty("type", "minecraft:uniform")
                                                addProperty("min_inclusive", deco.minHeight.coerceIn(1, 16))
                                                addProperty("max_inclusive", deco.maxHeight.coerceIn(deco.minHeight.coerceIn(1, 16), 24))
                                            })
                                            add("provider", JsonObject().apply {
                                                addProperty("type", "minecraft:simple_state_provider")
                                                add("state", JsonObject().apply { addProperty("Name", block) })
                                            })
                                        })
                                    })
                                })
                            } else JsonObject().apply {
                                addProperty("type", "minecraft:simple_block")
                                add("config", JsonObject().apply {
                                    add("to_place", JsonObject().apply {
                                        addProperty("type", "minecraft:simple_state_provider")
                                        add("state", JsonObject().apply { addProperty("Name", block) })
                                    })
                                })
                            })
                            add("placement", JsonArray().apply {
                                add(JsonObject().apply {
                                    addProperty("type", "minecraft:block_predicate_filter")
                                    add("predicate", predicate)
                                })
                            })
                        })
                    })
                })
                add("placement", JsonArray().apply {
                    add(JsonObject().apply { addProperty("type", "minecraft:rarity_filter"); addProperty("chance", deco.rarity.coerceAtLeast(1)) })
                    if (rock && deco.tries > 1) add(JsonObject().apply { addProperty("type", "minecraft:count"); addProperty("count", deco.tries.coerceIn(1, 8)) })
                    add(JsonObject().apply { addProperty("type", "minecraft:in_square") })
                    add(JsonObject().apply { addProperty("type", "minecraft:heightmap"); addProperty("heightmap", "WORLD_SURFACE_WG") })
                    add(JsonObject().apply { addProperty("type", "minecraft:biome") })
                })
            }
            write(root.resolve("data/${WinterlandDimensions.MOD_ID}/worldgen/placed_feature/deco/${type}_$index.json"), placed)
            ids.add("${WinterlandDimensions.MOD_ID}:deco/${type}_$index")
        }
        return ids
    }

    private fun biome(def: SafariBiomeConfig.BiomeDef, template: JsonObject, decorations: List<String>): JsonObject = JsonObject().apply {
        addProperty("has_precipitation", def.hasPrecipitation)
        addProperty("temperature", def.temperature.toFloat())
        addProperty("downfall", def.downfall.toFloat())
        add("effects", JsonObject().apply {
            addProperty("fog_color", color(def.fogColor, 0xC0D8FF))
            addProperty("sky_color", color(def.skyColor, 0x78A7FF))
            addProperty("water_color", color(def.waterColor, 0x3F76E4))
            addProperty("water_fog_color", color(def.waterFogColor, 0x050533))
            addProperty("grass_color", color(def.grassColor, 0x91BD59))
            addProperty("foliage_color", color(def.foliageColor, 0x77AB2F))
            def.moodSound?.let { sound ->
                add("mood_sound", JsonObject().apply {
                    addProperty("sound", sound)
                    addProperty("tick_delay", 12000)
                    addProperty("block_search_extent", 8)
                    addProperty("offset", 2.0)
                })
            }
            def.ambientLoop?.let { addProperty("ambient_sound", it) }
            def.additionsSound?.let { sound ->
                add("additions_sound", JsonObject().apply {
                    addProperty("sound", sound)
                    addProperty("tick_chance", ConfigManager.config.safari.biomes.ambientSoundChance)
                })
            }
            val particle = def.particle
            if (particle != null && def.particleProbability > 0.0) {
                add("particle", JsonObject().apply {
                    add("options", particle.deepCopy())
                    addProperty("probability", def.particleProbability.toFloat())
                })
            }
        })
        add("carvers", template.get("carvers").deepCopy())
        add("features", template.getAsJsonArray("features").deepCopy().also { steps ->
            val vegetal = steps[9].asJsonArray
            decorations.forEach { vegetal.add(it) }
        })
        add("spawners", template.getAsJsonObject("spawners").deepCopy().also { spawners ->
            if (ConfigManager.config.safari.biomes.vanillaAmbientMobs) {
                def.extraSpawners.forEach { entry ->
                    if (Identifier.tryParse(entry.type)?.let { Registries.ENTITY_TYPE.containsId(it) } != true) return@forEach
                    val list = spawners.getAsJsonArray(entry.category) ?: JsonArray().also { spawners.add(entry.category, it) }
                    list.add(JsonObject().apply {
                        addProperty("type", entry.type)
                        addProperty("weight", entry.weight.coerceAtLeast(1))
                        addProperty("minCount", entry.minCount.coerceAtLeast(1))
                        addProperty("maxCount", entry.maxCount.coerceAtLeast(entry.minCount.coerceAtLeast(1)))
                    })
                }
            }
        })
        add("spawn_costs", template.get("spawn_costs")?.deepCopy() ?: JsonObject())
    }

    private fun block(id: String) = JsonObject().apply {
        addProperty("type", "minecraft:block")
        add("result_state", JsonObject().apply { addProperty("Name", id) })
    }

    private fun condition(condition: JsonObject, then: JsonElement) = JsonObject().apply {
        addProperty("type", "minecraft:condition")
        add("if_true", condition)
        add("then_run", then)
    }

    private fun sequence(items: List<JsonElement>) = JsonObject().apply {
        addProperty("type", "minecraft:sequence")
        add("sequence", JsonArray().apply { items.forEach { add(it) } })
    }

    private fun stoneDepth(addSurfaceDepth: Boolean) = JsonObject().apply {
        addProperty("type", "minecraft:stone_depth")
        addProperty("offset", 0)
        addProperty("add_surface_depth", addSurfaceDepth)
        addProperty("secondary_depth_range", 0)
        addProperty("surface_type", "floor")
    }

    private fun water(offset: Int, multiplier: Int, addStoneDepth: Boolean) = JsonObject().apply {
        addProperty("type", "minecraft:water")
        addProperty("offset", offset)
        addProperty("surface_depth_multiplier", multiplier)
        addProperty("add_stone_depth", addStoneDepth)
    }

    private fun yAbove(y: Int) = JsonObject().apply {
        addProperty("type", "minecraft:y_above")
        add("anchor", JsonObject().apply { addProperty("absolute", y) })
        addProperty("surface_depth_multiplier", 0)
        addProperty("add_stone_depth", false)
    }

    private fun not(condition: JsonObject) = JsonObject().apply {
        addProperty("type", "minecraft:not")
        add("invert", condition)
    }

    private fun noise(min: Double, max: Double) = JsonObject().apply {
        addProperty("type", "minecraft:noise_threshold")
        addProperty("noise", "minecraft:surface")
        addProperty("min_threshold", min)
        addProperty("max_threshold", max)
    }

    private fun biomeRule(type: String, s: SafariBiomeConfig.Surface): JsonObject? {
        val top = pick(s.top) ?: "minecraft:grass_block"
        val under = pick(s.under) ?: "minecraft:dirt"
        val underwater = pick(s.underwater) ?: "minecraft:sand"
        val items = mutableListOf<JsonElement>()
        pick(s.peak)?.let { items.add(condition(stoneDepth(false), condition(yAbove(s.peakY), block(it)))) }
        pick(s.steep)?.let { items.add(condition(stoneDepth(false), condition(JsonObject().apply { addProperty("type", "minecraft:steep") }, block(it)))) }
        val dry = mutableListOf<JsonElement>()
        pick(s.lowTop)?.let { dry.add(condition(not(yAbove(s.lowY)), block(it))) }
        pick(s.shore)?.let { dry.add(condition(not(yAbove(ConfigManager.config.safari.biomes.seaLevel + s.shoreHeight.coerceIn(0, 8))), block(it))) }
        s.patches.forEach { patch -> pick(patch.blocks)?.let { dry.add(condition(noise(patch.min, patch.max), block(it))) } }
        dry.add(block(top))
        val wet = mutableListOf<JsonElement>()
        pick(s.underwaterPatch)?.let { wet.add(condition(noise(0.3, 9.0), block(it))) }
        wet.add(block(underwater))
        items.add(condition(stoneDepth(false), sequence(listOf(condition(water(-1, 0, false), sequence(dry)), sequence(wet)))))
        items.add(condition(stoneDepth(true), sequence(listOf(condition(water(-6, -1, true), block(under)), block(underwater)))))
        val biomeCondition = JsonObject().apply {
            addProperty("type", "minecraft:biome")
            add("biome_is", JsonArray().apply { add(SafariDimension.biomeId(type).toString()) })
        }
        val outer = mutableListOf<JsonElement>(condition(JsonObject().apply { addProperty("type", "minecraft:above_preliminary_surface") }, sequence(items)))
        s.strata.forEach { layer ->
            val id = pick(layer.blocks) ?: return@forEach
            outer.add(condition(yAbove(layer.minY), condition(not(yAbove(layer.maxY)), condition(noise(layer.noiseMin, layer.noiseMax), block(id)))))
        }
        return condition(biomeCondition, sequence(outer))
    }

    private fun noiseSettings(): JsonObject {
        val settings = resource("/defaults/overworld_noise_settings.json")
        val source = ConfigManager.config.safari.biomes.terrainSourceSettings
        val router = settings.getAsJsonObject("noise_router")
        router.add("final_density", JsonObject().apply {
            addProperty("type", "minecraft:interpolated")
            add("argument", JsonObject().apply {
                addProperty("type", "${WinterlandDimensions.MOD_ID}:safari_terrain")
                addProperty("settings", source)
                addProperty("target", "final_density")
            })
        })
        router.add("initial_density_without_jaggedness", JsonObject().apply {
            addProperty("type", "${WinterlandDimensions.MOD_ID}:safari_terrain")
            addProperty("settings", source)
            addProperty("target", "initial_density_without_jaggedness")
        })
        settings.addProperty("sea_level", ConfigManager.config.safari.biomes.seaLevel)
        if (!ConfigManager.config.safari.biomes.elevatedWater) router.addProperty("fluid_level_floodedness", -1.0)
        settings.getAsJsonObject("noise").apply {
            addProperty("min_y", -64)
            addProperty("height", (ConfigManager.config.safari.biomes.worldHeight.coerceIn(384, 1024) / 16) * 16)
        }
        val original = settings.getAsJsonObject("surface_rule").getAsJsonArray("sequence")
        val rules = mutableListOf<JsonElement>(original[0])
        SafariDimension.TYPES.forEach { type -> biomeRule(type, SafariBiomeConfigManager.def(type).surface)?.let { rules.add(it) } }
        for (i in 1 until original.size()) rules.add(original[i])
        settings.add("surface_rule", sequence(rules))
        return settings
    }
}
