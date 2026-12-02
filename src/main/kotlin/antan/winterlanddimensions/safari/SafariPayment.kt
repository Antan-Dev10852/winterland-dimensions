package antan.winterlanddimensions.safari

import antan.winterlanddimensions.config.ConfigManager
import net.minecraft.item.Item
import net.minecraft.registry.Registries
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.text.Text
import net.minecraft.util.Identifier

object SafariPayment {
    private fun itemCosts(): List<Pair<Item, Int>> = ConfigManager.config.safari.entry.itemCosts.mapNotNull { cost ->
        val id = Identifier.tryParse(cost.item) ?: return@mapNotNull null
        if (!Registries.ITEM.containsId(id)) return@mapNotNull null
        Registries.ITEM.get(id) to cost.count.coerceAtLeast(1)
    }

    private fun usesItems() = ConfigManager.config.safari.entry.costType.uppercase() in setOf("ITEMS", "BOTH")
    private fun usesXp() = ConfigManager.config.safari.entry.costType.uppercase() in setOf("EXPERIENCE", "BOTH")

    private fun count(player: ServerPlayerEntity, item: Item): Int {
        var total = 0
        for (i in 0 until player.inventory.size()) {
            val stack = player.inventory.getStack(i)
            if (stack.isOf(item)) total += stack.count
        }
        return total
    }

    fun missing(player: ServerPlayerEntity): List<Text> {
        val result = mutableListOf<Text>()
        if (usesItems()) {
            itemCosts().forEach { (item, amount) ->
                val have = count(player, item)
                if (have < amount) result.add(Text.translatable("message.winterlanddimensions.safari.missing_item", amount - have, item.name))
            }
        }
        val xp = ConfigManager.config.safari.entry.experienceLevelCost
        if (usesXp() && xp > 0 && player.experienceLevel < xp) {
            result.add(Text.translatable("message.winterlanddimensions.safari.missing_xp", xp - player.experienceLevel))
        }
        return result
    }

    fun charge(player: ServerPlayerEntity) {
        if (!ConfigManager.config.safari.entry.consumeOnEntry) return
        if (usesItems()) {
            itemCosts().forEach { (item, amount) ->
                var remaining = amount
                for (i in 0 until player.inventory.size()) {
                    if (remaining <= 0) break
                    val stack = player.inventory.getStack(i)
                    if (!stack.isOf(item)) continue
                    val taken = minOf(remaining, stack.count)
                    stack.decrement(taken)
                    remaining -= taken
                }
            }
            player.inventory.markDirty()
        }
        val xp = ConfigManager.config.safari.entry.experienceLevelCost
        if (usesXp() && xp > 0) player.addExperienceLevels(-xp)
    }

    fun describe(): Text {
        val parts = mutableListOf<String>()
        if (usesItems()) itemCosts().forEach { (item, amount) -> parts.add("${amount}x ${item.name.string}") }
        val xp = ConfigManager.config.safari.entry.experienceLevelCost
        if (usesXp() && xp > 0) parts.add("$xp XP levels")
        return if (parts.isEmpty()) Text.translatable("message.winterlanddimensions.safari.free") else Text.literal(parts.joinToString(", "))
    }
}
