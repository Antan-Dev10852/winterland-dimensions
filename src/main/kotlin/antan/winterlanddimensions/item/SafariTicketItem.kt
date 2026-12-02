package antan.winterlanddimensions.item

import antan.winterlanddimensions.config.ConfigManager
import antan.winterlanddimensions.safari.SafariAccess
import net.minecraft.entity.LivingEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.Item
import net.minecraft.item.ItemStack
import net.minecraft.item.tooltip.TooltipType
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.text.Text
import net.minecraft.util.Formatting
import net.minecraft.util.Hand
import net.minecraft.util.TypedActionResult
import net.minecraft.util.UseAction
import net.minecraft.world.World

class SafariTicketItem(settings: Settings) : Item(settings) {
    override fun getUseAction(stack: ItemStack): UseAction = UseAction.BOW

    override fun getMaxUseTime(stack: ItemStack, user: LivingEntity): Int = ConfigManager.config.safari.ticket.useTimeTicks.coerceAtLeast(1)

    override fun use(world: World, user: PlayerEntity, hand: Hand): TypedActionResult<ItemStack> {
        val stack = user.getStackInHand(hand)
        if (!ConfigManager.config.safari.ticket.enabled) return TypedActionResult.pass(stack)
        user.setCurrentHand(hand)
        return TypedActionResult.consume(stack)
    }

    override fun finishUsing(stack: ItemStack, world: World, user: LivingEntity): ItemStack {
        if (world.isClient || user !is ServerPlayerEntity) return stack
        val ticket = ConfigManager.config.safari.ticket
        if (SafariAccess.enterWithTicket(user)) {
            user.itemCooldownManager.set(this, ticket.cooldownTicks.coerceAtLeast(0))
            if (ticket.consumeOnUse) stack.decrementUnlessCreative(1, user)
        }
        return stack
    }

    override fun appendTooltip(stack: ItemStack, context: TooltipContext, tooltip: MutableList<Text>, type: TooltipType) {
        val cfg = ConfigManager.config.safari
        val ticks = if (cfg.ticket.durationTicks > 0) cfg.ticket.durationTicks else cfg.expedition.durationTicks
        tooltip.add(Text.translatable("tooltip.winterlanddimensions.safari_ticket.use").formatted(Formatting.GRAY))
        tooltip.add(Text.translatable("tooltip.winterlanddimensions.safari_ticket.duration", SafariAccess.formatTicks(ticks)).formatted(Formatting.GOLD))
    }
}
