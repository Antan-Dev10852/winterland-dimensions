package antan.winterlanddimensions.item

import antan.winterlanddimensions.config.ConfigManager
import antan.winterlanddimensions.dimension.safari.SafariDimension
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents
import net.minecraft.item.Item
import net.minecraft.item.ItemStack
import net.minecraft.registry.Registries
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.util.Identifier

object SafariKit {
    fun register() {
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register { player, origin, destination ->
            if (SafariDimension.isSafari(origin) && !SafariDimension.isSafari(destination)) onLeave(player)
        }
    }

    private fun item(id: String): Item? {
        val identifier = Identifier.tryParse(id) ?: return null
        return if (Registries.ITEM.containsId(identifier)) Registries.ITEM.get(identifier) else null
    }

    private fun give(player: ServerPlayerEntity, item: Item?, count: Int) {
        if (item == null || count <= 0) return
        var remaining = count
        while (remaining > 0) {
            val size = minOf(remaining, item.maxCount)
            val stack = ItemStack(item, size)
            if (!player.inventory.insertStack(stack)) player.dropItem(stack, false)
            remaining -= size
        }
    }

    fun giveEntryKit(player: ServerPlayerEntity) {
        val cfg = ConfigManager.config.safari.items
        give(player, item(cfg.safariBallItem), cfg.safariBallsOnEntry)
    }

    private fun onLeave(player: ServerPlayerEntity) {
        val cfg = ConfigManager.config.safari.items
        if (!cfg.removeSafariBallsOnExit) return
        val ball = item(cfg.safariBallItem) ?: return
        for (i in 0 until player.inventory.size()) {
            if (player.inventory.getStack(i).isOf(ball)) player.inventory.setStack(i, ItemStack.EMPTY)
        }
        player.inventory.markDirty()
    }
}
