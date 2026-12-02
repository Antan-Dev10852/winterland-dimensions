package antan.winterlanddimensions.state

import antan.winterlanddimensions.WinterlandDimensions
import net.minecraft.nbt.NbtCompound
import net.minecraft.nbt.NbtElement
import net.minecraft.nbt.NbtList
import net.minecraft.registry.RegistryWrapper
import net.minecraft.server.MinecraftServer
import net.minecraft.world.PersistentState
import net.minecraft.world.World
import java.util.UUID

class WinterlandState : PersistentState() {
    val expeditions: MutableMap<UUID, ExpeditionRecord> = mutableMapOf()
    val returnPoints: MutableMap<UUID, ReturnPoint> = mutableMapOf()
    var safariOpen: Boolean = false
        set(value) { field = value; markDirty() }
    var safariManualOverride: Boolean = false
        set(value) { field = value; markDirty() }
    var safariScheduleTicks: Long = 0L
        set(value) { field = value; markDirty() }

    var winterStormActive: Boolean = false
        set(value) { field = value; markDirty() }
    var winterStormTicks: Long = 0L
        set(value) { field = value; markDirty() }

    override fun writeNbt(nbt: NbtCompound, registries: RegistryWrapper.WrapperLookup): NbtCompound {
        nbt.put("expeditions", NbtList().apply { expeditions.values.forEach { add(it.toNbt()) } })
        nbt.put("returns", NbtList().apply {
            returnPoints.forEach { (id, rp) -> add(rp.toNbt().also { it.putUuid("player", id) }) }
        })
        nbt.putBoolean("safariOpen", safariOpen)
        nbt.putBoolean("safariOverride", safariManualOverride)
        nbt.putLong("safariSchedule", safariScheduleTicks)
        nbt.putBoolean("winterStorm", winterStormActive)
        nbt.putLong("winterStormTicks", winterStormTicks)
        return nbt
    }

    companion object {
        private const val KEY = WinterlandDimensions.MOD_ID

        private val TYPE = Type(
            { WinterlandState() },
            { nbt, _ -> fromNbt(nbt) },
            null
        )

        private fun fromNbt(nbt: NbtCompound): WinterlandState = WinterlandState().apply {
            nbt.getList("expeditions", NbtElement.COMPOUND_TYPE.toInt()).forEach {
                val record = ExpeditionRecord.fromNbt(it as NbtCompound)
                expeditions[record.player] = record
            }
            nbt.getList("returns", NbtElement.COMPOUND_TYPE.toInt()).forEach {
                val c = it as NbtCompound
                returnPoints[c.getUuid("player")] = ReturnPoint.fromNbt(c)
            }
            safariOpen = nbt.getBoolean("safariOpen")
            safariManualOverride = nbt.getBoolean("safariOverride")
            safariScheduleTicks = nbt.getLong("safariSchedule")
            winterStormActive = nbt.getBoolean("winterStorm")
            winterStormTicks = nbt.getLong("winterStormTicks")
        }

        fun get(server: MinecraftServer): WinterlandState =
            server.getWorld(World.OVERWORLD)!!.persistentStateManager.getOrCreate(TYPE, KEY)
    }
}
