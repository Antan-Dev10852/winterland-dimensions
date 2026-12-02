package antan.winterlanddimensions.item

import antan.winterlanddimensions.WinterlandDimensions
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents
import net.minecraft.item.Item
import net.minecraft.item.ItemGroups
import net.minecraft.registry.Registries
import net.minecraft.registry.Registry
import net.minecraft.util.Rarity

object WinterlandItems {
    val SAFARI_TICKET: Item = SafariTicketItem(Item.Settings().maxCount(64).rarity(Rarity.UNCOMMON))
    val SAFARI_BIOME_TICKET: Item = SafariBiomeTicketItem(Item.Settings().maxCount(16).rarity(Rarity.RARE))

    fun register() {
        register("safari_ticket", SAFARI_TICKET)
        register("safari_biome_ticket", SAFARI_BIOME_TICKET)
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register { entries ->
            listOf(SAFARI_TICKET, SAFARI_BIOME_TICKET).forEach { entries.add(it) }
        }
    }

    private fun register(path: String, item: Item) {
        Registry.register(Registries.ITEM, WinterlandDimensions.id(path), item)
    }
}
