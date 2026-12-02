package antan.winterlanddimensions

import antan.winterlanddimensions.command.SafariPlayerCommands
import antan.winterlanddimensions.command.WinterlandCommands
import antan.winterlanddimensions.item.SafariKit
import antan.winterlanddimensions.item.WinterlandItems
import antan.winterlanddimensions.safari.SafariAccess
import antan.winterlanddimensions.config.ConfigManager
import antan.winterlanddimensions.dimension.safari.SafariDimension
import antan.winterlanddimensions.dimension.winter.WinterDimension
import antan.winterlanddimensions.dimension.winter.WinterSounds
import antan.winterlanddimensions.dimension.winter.WinterWeatherManager
import antan.winterlanddimensions.network.WinterStormPayload
import antan.winterlanddimensions.spawn.SafariSpawnGenerator
import antan.winterlanddimensions.structure.ExternalStructures
import antan.winterlanddimensions.state.WinterlandState
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.util.Identifier
import org.slf4j.Logger
import org.slf4j.LoggerFactory

object WinterlandDimensions : ModInitializer {
    const val MOD_ID = "winterlanddimensions"
    val LOGGER: Logger = LoggerFactory.getLogger(MOD_ID)

    val cobblemonLoaded: Boolean by lazy { FabricLoader.getInstance().isModLoaded("cobblemon") }
    val primalWinterLoaded: Boolean by lazy { FabricLoader.getInstance().isModLoaded("primalwinter") }

    fun id(path: String): Identifier = Identifier.of(MOD_ID, path)

    override fun onInitialize() {
        ConfigManager.load()
        SafariSpawnGenerator.generate()
        WinterlandItems.register()
        antan.winterlanddimensions.network.BiomeTicketPayloads.register()
        SafariKit.register()
        WinterDimension.register()
        SafariDimension.register()
        WinterSounds.register()
        WinterStormPayload.register()
        WinterWeatherManager.register()
        SafariAccess.register()
        ExternalStructures.register()
        CommandRegistrationCallback.EVENT.register { dispatcher, registryAccess, _ ->
            WinterlandCommands.register(dispatcher, registryAccess)
            SafariPlayerCommands.register(dispatcher)
        }
        ServerLifecycleEvents.SERVER_STARTED.register { server ->
            WinterlandState.get(server)
        }
        ServerLifecycleEvents.START_DATA_PACK_RELOAD.register { _, _ ->
            ConfigManager.load()
            SafariSpawnGenerator.generate()
            antan.winterlanddimensions.dimension.safari.SafariBiomeConfigManager.load()
        }
        LOGGER.info("Winterland Dimensions initialized. Cobblemon: {}, Primal Winter: {}", cobblemonLoaded, primalWinterLoaded)
    }
}
