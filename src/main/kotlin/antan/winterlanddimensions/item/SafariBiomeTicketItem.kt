package antan.winterlanddimensions.item

import antan.winterlanddimensions.config.ConfigManager
import antan.winterlanddimensions.network.BiomeTicketPayloads
import antan.winterlanddimensions.safari.SafariAccess
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.Item
import net.minecraft.item.ItemStack
import net.minecraft.item.tooltip.TooltipType
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.text.Text
import net.minecraft.util.Formatting
import net.minecraft.util.Hand
import net.minecraft.util.TypedActionResult
import net.minecraft.world.World

class SafariBiomeTicketItem(settings: Settings) : Item(settings) {
    override fun use(world: World, user: PlayerEntity, hand: Hand): TypedActionResult<ItemStack> {
        val stack = user.getStackInHand(hand)
        if (!ConfigManager.config.safari.biomeTicket.enabled) return TypedActionResult.pass(stack)
        if (world.isClient || user !is ServerPlayerEntity) return TypedActionResult.success(stack, true)
        if (!SafariAccess.canUseTicket(user, ConfigManager.config.safari.biomeTicket.requireOpen)) return TypedActionResult.fail(stack)
        BiomeTicketPayloads.open(user)
        return TypedActionResult.success(stack, false)
    }

    override fun hasGlint(stack: ItemStack): Boolean = true

    override fun appendTooltip(stack: ItemStack, context: TooltipContext, tooltip: MutableList<Text>, type: TooltipType) {
        val cfg = ConfigManager.config.safari
        val ticks = when {
            cfg.biomeTicket.durationTicks > 0 -> cfg.biomeTicket.durationTicks
            cfg.ticket.durationTicks > 0 -> cfg.ticket.durationTicks
            else -> cfg.expedition.durationTicks
        }
        tooltip.add(Text.translatable("tooltip.winterlanddimensions.safari_biome_ticket.use").formatted(Formatting.GRAY))
        tooltip.add(Text.translatable("tooltip.winterlanddimensions.safari_ticket.duration", SafariAccess.formatTicks(ticks)).formatted(Formatting.GOLD))
    }
}
