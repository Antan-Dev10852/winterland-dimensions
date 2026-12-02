package antan.winterlanddimensions.network

import antan.winterlanddimensions.WinterlandDimensions
import io.netty.buffer.ByteBuf
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.minecraft.network.codec.PacketCodec
import net.minecraft.network.codec.PacketCodecs
import net.minecraft.network.packet.CustomPayload

data class WinterStormPayload(val active: Boolean) : CustomPayload {
    override fun getId(): CustomPayload.Id<out CustomPayload> = ID

    companion object {
        val ID: CustomPayload.Id<WinterStormPayload> = CustomPayload.Id(WinterlandDimensions.id("winter_storm"))
        val CODEC: PacketCodec<ByteBuf, WinterStormPayload> = PacketCodecs.BOOL.xmap({ WinterStormPayload(it) }, { it.active })

        fun register() {
            PayloadTypeRegistry.playS2C().register(ID, CODEC)
        }
    }
}
