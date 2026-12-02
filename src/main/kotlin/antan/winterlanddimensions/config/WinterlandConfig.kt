package antan.winterlanddimensions.config

class WinterlandConfig {
    var general = General()
    var permissions = Permissions()
    var winter = Winter()
    var safari = Safari()
    var structures = Structures()

    class General {
        var winterDimensionEnabled = true
        var safariDimensionEnabled = true
        var debugLogging = false
    }

    class Permissions {
        var adminPermissionLevel = 2
    }

    class Winter {
        var generation = WinterGeneration()
        var weather = WinterWeather()
    }

    class WinterGeneration {
        var usePrimalWinterWhenAvailable = true
        var snowLayerMin = 1
        var snowLayerMax = 4
        var freezeWater = true
        var snowInCaves = true
        var icebergFrequency = 0.02
        var iceSpikeFrequency = 0.01
        var transformModdedBiomes = true
        var biomeBlacklist = mutableListOf<String>()
        var biomeOverrides = mutableMapOf<String, String>()
        var restrictPrimalWinterToThisDimension = true
        var extraPrimalWinterDimensions = mutableListOf<String>()
        var fallbackBiome = "winterlanddimensions:winter_generic"
        var snowNoiseScale = 0.04
        var leafSnowLayers = 1
        var caveSnowDepth = 48
        var caveSnowChance = 0.35
        var freezeCaveWater = true
        var blueIcebergChance = 0.2
    }

    class WinterWeather {
        var permanentSnowfall = true
        var snowstormsEnabled = true
        var snowstormChancePerDay = 0.25
        var snowstormMinTicks = 2400
        var snowstormMaxTicks = 12000
        var fogEnabled = true
        var fogStart = 8.0f
        var fogEnd = 64.0f
        var stormFogEnd = 24.0f
        var windAmbience = true
        var windVolume = 0.6f
        var particleMultiplier = 1.5f
        var stormParticleMultiplier = 4.0f
        var particleRadius = 16
        var windStrength = 0.08f
        var stormWindStrength = 0.3f
        var stormTransitionSpeed = 0.01f
    }

    class Safari {
        var schedule = SafariSchedule()
        var entry = SafariEntry()
        var ticket = SafariTicket()
        var biomeTicket = SafariBiomeTicket()
        var expedition = SafariExpedition()
        var death = SafariDeath()
        var biomes = SafariBiomes()
        var spawning = SafariSpawning()
        var ambience = SafariAmbience()
        var items = SafariItems()
    }

    class SafariSchedule {
        var scheduledOpeningsEnabled = true
        var ticksBetweenOpenings = 72000L
        var openDurationTicks = 18000L
        var announceOpenings = true
        var announceClosings = true
        var startOpen = true
        var announceSound = true
    }

    class SafariEntry {
        var costType = "ITEMS"
        var itemCosts = mutableListOf(ItemCost("winterlanddimensions:safari_ticket", 3))
        var experienceLevelCost = 0
        var consumeOnEntry = true
        var refundOnEarlyExit = false
        var allowJoinDuringExpedition = true
    }

    class SafariTicket {
        var enabled = true
        var consumeOnUse = true
        var durationTicks = -1L
        var requireOpen = true
        var alsoChargeEntryCost = false
        var centerX = 0
        var centerZ = 0
        var spreadRadius = 192
        var avoidWater = true
        var cooldownTicks = 60
        var useTimeTicks = 30
    }

    class SafariBiomeTicket {
        var enabled = true
        var consumeOnUse = true
        var durationTicks = -1L
        var requireOpen = true
        var searchRadius = 6000
        var cooldownTicks = 60
    }

    class ItemCost(var item: String = "minecraft:emerald", var count: Int = 1)

    class SafariExpedition {
        var durationTicks = 36000L
        var sharedGroupTimers = false
        var warningSeconds = mutableListOf(600, 300, 60)
        var autoEvacuate = true
        var timerContinuesOffline = false
        var timerContinuesOutside = true
        var showTimerHud = true
        var warningSound = true
        var exemptAdmins = true
        var exemptCreativeAndSpectator = true
        var groupByScoreboardTeam = true
        var denyWhenDimensionDisabled = true
    }

    class SafariDeath {
        var keepInventory = true
        var keepExperience = true
        var endExpeditionOnDeath = true
        var respawnAtReturnPoint = true
    }

    class SafariBiomes {
        var arrivalBiome = "normal"
        var arrivalRadius = 0
        var disabledBiomes = mutableListOf<String>()
        var cellSize = 1088
        var warpStrength = 0.15
        var warpScale = 900.0
        var blendWidth = 128.0
        var terrainBlendWidth = 320.0
        var cellJitter = 0.3
        var layoutSeed = 5913927L
        var groups = mutableListOf(
            mutableListOf("grass", "bug", "normal"),
            mutableListOf("poison", "water", "ice"),
            mutableListOf("ghost", "dark", "psychic"),
            mutableListOf("fairy", "dragon", "flying"),
            mutableListOf("steel", "rock", "ground"),
            mutableListOf("fire", "electric", "fighting")
        )
        var terrainSourceSettings = "minecraft:overworld"
        var seaLevel = 63
        var worldHeight = 448
        var terrainCeilingY = 360
        var sourcePeakY = 300
        var vanillaAmbientMobs = true
        var ambientSoundChance = 0.0025
        var elevatedWater = false
        var landConversionThreshold = 0.2
        var landConversionStrength = 0.12
        var maxRiverDepth = 2.0
        var biomeTitles = true
        var biomeTitleSound = true
    }

    class SafariItems {
        var safariBallItem = "cobblemon:safari_ball"
        var safariBallsOnEntry = 30
        var removeSafariBallsOnExit = true
    }

    class SafariAmbience {
        var electricLightningEnabled = true
        var electricLightningChance = 0.004
        var lightningRadius = 48
        var cosmeticLightning = true
    }

    class SafariSpawning {
        var enabled = true
        var spawnRateMultiplier = 1.0
        var dualTypeSecondaryWeight = 0.5
        var rareMultiplier = 1.0
        var ultraRareMultiplier = 1.0
        var legendaryEnabled = false
        var nightBoostMultiplier = 1.5
        var nightBoostTypes = mutableListOf("ghost", "dark")
        var thunderBoostMultiplier = 2.0
        var thunderBoostTypes = mutableListOf("electric")
        var weatherSpawningEnabled = true
        var timeSpawningEnabled = true
        var restrictToSafariDimension = true
        var defaultPresets = mutableListOf("natural")
        var useCobblemonHabitatTags = true
        var habitatTags = mutableMapOf(
            "normal" to mutableListOf("is_plains", "is_grassland", "is_temperate"),
            "fire" to mutableListOf("is_volcanic", "is_badlands", "is_arid"),
            "water" to mutableListOf("is_ocean", "is_warm_ocean", "is_beach", "is_coast", "is_freshwater"),
            "electric" to mutableListOf("is_savanna", "is_grassland"),
            "grass" to mutableListOf("is_forest", "is_taiga", "is_temperate"),
            "ice" to mutableListOf("is_snowy", "is_tundra", "is_glacial"),
            "fighting" to mutableListOf("is_mountain", "is_hills"),
            "poison" to mutableListOf("is_swamp", "is_mushroom"),
            "ground" to mutableListOf("is_desert", "is_arid", "is_badlands"),
            "flying" to mutableListOf("is_highlands", "is_mountain", "is_peak"),
            "psychic" to mutableListOf("is_magical", "is_floral"),
            "bug" to mutableListOf("is_jungle", "is_forest", "is_tropical_island"),
            "rock" to mutableListOf("is_mountain", "is_peak", "is_hills"),
            "ghost" to mutableListOf("is_spooky", "is_taiga"),
            "dragon" to mutableListOf("is_mountain", "is_peak", "is_highlands"),
            "dark" to mutableListOf("is_spooky", "is_forest"),
            "steel" to mutableListOf("is_mountain", "is_hills", "is_peak"),
            "fairy" to mutableListOf("is_floral", "is_magical", "is_cherry_blossom")
        )
    }

    class Structures {
        var maxFloatHeight = 10
        var externalStructuresEnabled = true
        var winterStructureFrequency = 1.0
        var safariStructureFrequency = 1.0
        var structureWhitelist = mutableListOf<String>()
        var structureBlacklist = mutableListOf<String>()
        var namespaceBlacklist = mutableListOf<String>()
        var logDecisions = false
        var winterEnabled = true
        var winterIncludeVanilla = true
        var winterUseFallbackForModdedBiomes = true
        var winterBlacklistKeywords = mutableListOf("nether", "end_city", "bastion", "fortress", "warped", "crimson", "soul")
        var winterOverrides = mutableMapOf<String, MutableList<String>>()
        var safariEnabled = true
        var safariIncludeVanilla = false
        var safariRequireKeywordMatch = true
        var safariAllowedKeywords = mutableListOf(
            "camp", "outpost", "tower", "ranger", "station", "research", "lab", "cabin", "ruin", "hut", "shack",
            "lookout", "observatory", "tent", "house", "well", "lodge", "hideout", "shelter", "dock", "pier",
            "bridge", "garden", "shrine", "monument", "abandoned", "nest", "den", "grove", "pond", "oasis"
        )
        var safariBlacklistKeywords = mutableListOf(
            "village", "pillager", "mansion", "fortress", "bastion", "stronghold", "city", "dungeon",
            "nether", "end_", "castle", "illager", "raid"
        )
        var safariFallbackTypes = mutableListOf("normal")
        var safariOverrides = mutableMapOf<String, MutableList<String>>()
        var safariBiomeMapping = linkedMapOf(
            "cherry" to "fairy", "dark_forest" to "dark", "mushroom" to "poison", "swamp" to "poison",
            "mangrove" to "poison", "jungle" to "bug", "bamboo" to "bug", "badlands" to "fire",
            "volcan" to "fire", "desert" to "ground", "savanna" to "electric", "snowy" to "ice",
            "frozen" to "ice", "ice" to "ice", "grove" to "ice", "ocean" to "water", "beach" to "water",
            "river" to "water", "meadow" to "flying", "peak" to "rock", "stony" to "rock",
            "windswept" to "fighting", "taiga" to "grass", "birch" to "psychic", "flower" to "fairy",
            "forest" to "grass", "plains" to "normal"
        )
    }
}
