package antan.winterlanddimensions.client

import antan.winterlanddimensions.WinterlandDimensions
import antan.winterlanddimensions.client.safari.ClientSafariEffects
import antan.winterlanddimensions.client.safari.SafariDimensionEffects
import antan.winterlanddimensions.client.winter.ClientWinterEffects
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry
import antan.winterlanddimensions.network.WinterStormPayload
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking

@Environment(EnvType.CLIENT)
object WinterlandDimensionsClient : ClientModInitializer {
    override fun onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(WinterStormPayload.ID) { payload, _ ->
            ClientWinterEffects.stormActive = payload.active
        }
        ClientPlayNetworking.registerGlobalReceiver(antan.winterlanddimensions.network.OpenBiomeSelectorPayload.ID) { payload, context ->
            context.client().setScreen(antan.winterlanddimensions.client.screen.BiomeSelectorScreen(payload.types))
        }
        ClientTickEvents.END_CLIENT_TICK.register(ClientWinterEffects::tick)
        ClientTickEvents.END_CLIENT_TICK.register(ClientSafariEffects::tick)
        DimensionRenderingRegistry.registerDimensionEffects(WinterlandDimensions.id("safari"), SafariDimensionEffects())
    }
}
