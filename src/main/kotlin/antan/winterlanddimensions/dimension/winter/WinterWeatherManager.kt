package antan.winterlanddimensions.dimension.winter

import antan.winterlanddimensions.config.ConfigManager
import antan.winterlanddimensions.network.WinterStormPayload
import antan.winterlanddimensions.state.WinterlandState
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.server.MinecraftServer
import net.minecraft.server.network.ServerPlayerEntity

object WinterWeatherManager {
    fun register() {
        ServerTickEvents.END_SERVER_TICK.register(::tick)
        ServerPlayConnectionEvents.JOIN.register { handler, _, server -> sync(handler.player, server) }
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register { player, _, _ -> sync(player, player.server) }
    }

    private fun tick(server: MinecraftServer) {
        val world = server.getWorld(WinterDimension.WORLD) ?: return
        val cfg = ConfigManager.config.winter.weather
        val state = WinterlandState.get(server)
        if (state.winterStormActive) {
            state.winterStormTicks -= 1
            if (state.winterStormTicks <= 0 || !cfg.snowstormsEnabled) setStorm(server, false, 0)
        } else if (cfg.snowstormsEnabled && world.random.nextDouble() < cfg.snowstormChancePerDay / 24000.0) {
            val min = cfg.snowstormMinTicks.coerceAtLeast(20)
            val max = cfg.snowstormMaxTicks.coerceAtLeast(min)
            setStorm(server, true, (min + world.random.nextInt(max - min + 1)).toLong())
        }
    }

    fun setStorm(server: MinecraftServer, active: Boolean, ticks: Long) {
        val state = WinterlandState.get(server)
        state.winterStormActive = active
        state.winterStormTicks = if (active) ticks else 0L
        server.getWorld(WinterDimension.WORLD)?.players?.forEach { ServerPlayNetworking.send(it, WinterStormPayload(active)) }
    }

    private fun sync(player: ServerPlayerEntity, server: MinecraftServer) {
        val active = WinterDimension.isWinter(player.world) && WinterlandState.get(server).winterStormActive
        ServerPlayNetworking.send(player, WinterStormPayload(active))
    }
}
