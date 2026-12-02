package antan.winterlanddimensions.spawn

import com.google.gson.JsonObject

class SafariSpawnTable {
    var entries = mutableListOf<SpeciesEntry>()

    class SpeciesEntry {
        var species = "pikachu"
        var types = mutableListOf("normal")
        var bucket = "common"
        var level = "5-20"
        var weight = 1.0
        var context: String? = null
        var time = "any"
        var weather = "any"
        var habitat = "land"
        var legendary = false
        var enabled = true
        var biomes: MutableList<String>? = null
        var presets: MutableList<String>? = null
        var condition: JsonObject? = null
        var anticondition: JsonObject? = null
    }
}
