package antan.winterlanddimensions.network

import antan.winterlanddimensions.WinterlandDimensions
import antan.winterlanddimensions.config.ConfigManager
import antan.winterlanddimensions.dimension.safari.SafariLayout
import antan.winterlanddimensions.item.WinterlandItems
import antan.winterlanddimensions.safari.SafariAccess
import io.netty.buffer.ByteBuf
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.network.codec.PacketCodec
import net.minecraft.network.codec.PacketCodecs
import net.minecraft.network.packet.CustomPayload
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.util.Hand

data class OpenBiomeSelectorPayload(val types: String) : CustomPayload {
    override fun getId(): CustomPayload.Id<out CustomPayload> = ID

    companion object {
        val ID: CustomPayload.Id<OpenBiomeSelectorPayload> = CustomPayload.Id(WinterlandDimensions.id("open_biome_selector"))
        val CODEC: PacketCodec<ByteBuf, OpenBiomeSelectorPayload> = PacketCodecs.string(4096).xmap({ OpenBiomeSelectorPayload(it) }, { it.types })
    }
}

data class SelectBiomePayload(val type: String) : CustomPayload {
    override fun getId(): CustomPayload.Id<out CustomPayload> = ID

    companion object {
        val ID: CustomPayload.Id<SelectBiomePayload> = CustomPayload.Id(WinterlandDimensions.id("select_biome"))
        val CODEC: PacketCodec<ByteBuf, SelectBiomePayload> = PacketCodecs.string(64).xmap({ SelectBiomePayload(it) }, { it.type })
    }
}

object BiomeTicketPayloads {
    fun register() {
        PayloadTypeRegistry.playS2C().register(OpenBiomeSelectorPayload.ID, OpenBiomeSelectorPayload.CODEC)
        PayloadTypeRegistry.playC2S().register(SelectBiomePayload.ID, SelectBiomePayload.CODEC)
        ServerPlayNetworking.registerGlobalReceiver(SelectBiomePayload.ID) { payload, context ->
            val player = context.player()
            context.server().execute { handle(player, payload.type) }
        }
    }

    fun open(player: ServerPlayerEntity) {
        ServerPlayNetworking.send(player, OpenBiomeSelectorPayload(SafariLayout.types().joinToString(",")))
    }

    private fun handle(player: ServerPlayerEntity, type: String) {
        if (type !in SafariLayout.types()) return
        val hand = Hand.entries.firstOrNull { player.getStackInHand(it).isOf(WinterlandItems.SAFARI_BIOME_TICKET) } ?: return
        if (player.itemCooldownManager.isCoolingDown(WinterlandItems.SAFARI_BIOME_TICKET)) return
        val cfg = ConfigManager.config.safari.biomeTicket
        if (!cfg.enabled) return
        if (SafariAccess.enterWithTicket(player, type)) {
            player.itemCooldownManager.set(WinterlandItems.SAFARI_BIOME_TICKET, cfg.cooldownTicks.coerceAtLeast(0))
            if (cfg.consumeOnUse) player.getStackInHand(hand).decrementUnlessCreative(1, player)
        }
    }
}
