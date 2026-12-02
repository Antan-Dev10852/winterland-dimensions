package antan.winterlanddimensions.config

import antan.winterlanddimensions.WinterlandDimensions
import com.google.gson.GsonBuilder
import net.fabricmc.loader.api.FabricLoader
import java.nio.file.Files
import java.nio.file.Path

object ConfigManager {
    private val gson = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()
    private val path: Path = FabricLoader.getInstance().configDir.resolve("winterlanddimensions.json")

    var config: WinterlandConfig = WinterlandConfig()
        private set

    fun load(): Boolean {
        return try {
            if (Files.exists(path)) {
                config = Files.newBufferedReader(path).use { gson.fromJson(it, WinterlandConfig::class.java) } ?: WinterlandConfig()
            } else {
                config = WinterlandConfig()
            }
            save()
            true
        } catch (e: Exception) {
            WinterlandDimensions.LOGGER.error("Failed to load config, keeping previous values", e)
            false
        }
    }

    fun save() {
        try {
            Files.createDirectories(path.parent)
            Files.newBufferedWriter(path).use { gson.toJson(config, it) }
        } catch (e: Exception) {
            WinterlandDimensions.LOGGER.error("Failed to save config", e)
        }
    }

    fun update(action: (WinterlandConfig) -> Unit) {
        action(config)
        save()
    }
}
