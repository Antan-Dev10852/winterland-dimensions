package antan.winterlanddimensions.state

import net.minecraft.nbt.NbtCompound
import net.minecraft.registry.RegistryKey
import net.minecraft.registry.RegistryKeys
import net.minecraft.util.Identifier
import net.minecraft.world.World
import java.util.UUID

data class ReturnPoint(val world: RegistryKey<World>, val x: Double, val y: Double, val z: Double, val yaw: Float, val pitch: Float) {
    fun toNbt(): NbtCompound = NbtCompound().apply {
        putString("world", world.value.toString())
        putDouble("x", x)
        putDouble("y", y)
        putDouble("z", z)
        putFloat("yaw", yaw)
        putFloat("pitch", pitch)
    }

    companion object {
        fun fromNbt(nbt: NbtCompound) = ReturnPoint(
            RegistryKey.of(RegistryKeys.WORLD, Identifier.of(nbt.getString("world"))),
            nbt.getDouble("x"), nbt.getDouble("y"), nbt.getDouble("z"),
            nbt.getFloat("yaw"), nbt.getFloat("pitch")
        )
    }
}

data class ExpeditionRecord(
    val player: UUID,
    var remainingTicks: Long,
    var groupId: UUID? = null,
    val sentWarnings: MutableSet<Int> = mutableSetOf()
) {
    fun toNbt(): NbtCompound = NbtCompound().apply {
        putUuid("player", player)
        putLong("remaining", remainingTicks)
        groupId?.let { putUuid("group", it) }
        putIntArray("warnings", sentWarnings.toIntArray())
    }

    companion object {
        fun fromNbt(nbt: NbtCompound) = ExpeditionRecord(
            nbt.getUuid("player"),
            nbt.getLong("remaining"),
            if (nbt.containsUuid("group")) nbt.getUuid("group") else null,
            nbt.getIntArray("warnings").toMutableSet()
        )
    }
}
