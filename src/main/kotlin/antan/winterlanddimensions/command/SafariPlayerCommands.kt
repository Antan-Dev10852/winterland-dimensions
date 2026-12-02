package antan.winterlanddimensions.command

import antan.winterlanddimensions.config.ConfigManager
import antan.winterlanddimensions.safari.SafariAccess
import antan.winterlanddimensions.safari.SafariPayment
import antan.winterlanddimensions.state.ExpeditionRecord
import antan.winterlanddimensions.state.WinterlandState
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import net.minecraft.command.argument.EntityArgumentType
import net.minecraft.server.command.CommandManager.argument
import net.minecraft.server.command.CommandManager.literal
import net.minecraft.server.command.ServerCommandSource
import net.minecraft.text.Text
import net.minecraft.util.Formatting

object SafariPlayerCommands {
    fun register(dispatcher: CommandDispatcher<ServerCommandSource>) {
        dispatcher.register(literal("safari").executes(::info).then(literal("info").executes(::info)))
    }

    private fun info(ctx: CommandContext<ServerCommandSource>): Int {
        val state = WinterlandState.get(ctx.source.server)
        val status = Text.translatable(if (state.safariOpen) "message.winterlanddimensions.safari.status_open" else "message.winterlanddimensions.safari.status_closed")
        val change = SafariAccess.timeUntilChange(state)?.let { SafariAccess.formatTicks(it) } ?: "-"
        ctx.source.sendFeedback({
            Text.translatable("message.winterlanddimensions.safari.info", status, change, SafariPayment.describe(),
                SafariAccess.formatTicks(ConfigManager.config.safari.expedition.durationTicks)).formatted(Formatting.AQUA)
        }, false)
        ctx.source.player?.let { player ->
            state.expeditions[player.uuid]?.let { record ->
                ctx.source.sendFeedback({ Text.translatable("message.winterlanddimensions.safari.your_time", SafariAccess.formatTicks(record.remainingTicks)).formatted(Formatting.GREEN) }, false)
            }
        }
        return 1
    }

    fun adminNode(): LiteralArgumentBuilder<ServerCommandSource> = literal("expedition")
        .then(literal("list").executes { ctx ->
            val server = ctx.source.server
            val state = WinterlandState.get(server)
            if (state.expeditions.isEmpty()) {
                ctx.source.sendFeedback({ Text.translatable("command.winterlanddimensions.expedition.none") }, false)
                return@executes 0
            }
            state.expeditions.values.forEach { r ->
                val name = server.playerManager.getPlayer(r.player)?.name?.string ?: r.player.toString()
                ctx.source.sendFeedback({ Text.translatable("command.winterlanddimensions.expedition.entry", name, SafariAccess.formatTicks(r.remainingTicks)) }, false)
            }
            state.expeditions.size
        })
        .then(literal("start").then(argument("targets", EntityArgumentType.players())
            .executes { ctx -> start(ctx, ConfigManager.config.safari.expedition.durationTicks) }
            .then(argument("seconds", IntegerArgumentType.integer(1)).executes { ctx -> start(ctx, IntegerArgumentType.getInteger(ctx, "seconds") * 20L) })))
        .then(literal("add").then(argument("targets", EntityArgumentType.players())
            .then(argument("seconds", IntegerArgumentType.integer()).executes { ctx ->
                val state = WinterlandState.get(ctx.source.server)
                val delta = IntegerArgumentType.getInteger(ctx, "seconds") * 20L
                val players = EntityArgumentType.getPlayers(ctx, "targets")
                players.forEach { p -> state.expeditions[p.uuid]?.let { it.remainingTicks = (it.remainingTicks + delta).coerceAtLeast(1); it.sentWarnings.clear() } }
                state.markDirty()
                ctx.source.sendFeedback({ Text.translatable("command.winterlanddimensions.expedition.adjusted", players.size) }, true)
                players.size
            })))
        .then(literal("end").then(argument("targets", EntityArgumentType.players()).executes { ctx ->
            val players = EntityArgumentType.getPlayers(ctx, "targets")
            players.forEach { SafariAccess.endExpedition(ctx.source.server, it.uuid, true) }
            ctx.source.sendFeedback({ Text.translatable("command.winterlanddimensions.expedition.ended", players.size) }, true)
            players.size
        }))

    private fun start(ctx: CommandContext<ServerCommandSource>, ticks: Long): Int {
        val state = WinterlandState.get(ctx.source.server)
        val players = EntityArgumentType.getPlayers(ctx, "targets")
        players.forEach { state.expeditions[it.uuid] = ExpeditionRecord(it.uuid, ticks) }
        state.markDirty()
        ctx.source.sendFeedback({ Text.translatable("command.winterlanddimensions.expedition.started", players.size, SafariAccess.formatTicks(ticks)) }, true)
        return players.size
    }
}
