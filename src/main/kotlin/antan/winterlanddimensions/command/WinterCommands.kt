package antan.winterlanddimensions.command

import antan.winterlanddimensions.dimension.winter.WinterDimension
import antan.winterlanddimensions.dimension.winter.WinterWeatherManager
import antan.winterlanddimensions.state.WinterlandState
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import net.minecraft.server.command.CommandManager.argument
import net.minecraft.server.command.CommandManager.literal
import net.minecraft.server.command.ServerCommandSource
import net.minecraft.text.Text
import net.minecraft.util.Formatting
import net.minecraft.world.Heightmap

object WinterCommands {
    fun node(): LiteralArgumentBuilder<ServerCommandSource> = literal("winter")
        .then(literal("goto").executes(::goto))
        .then(literal("status").executes { ctx ->
            val s = WinterlandState.get(ctx.source.server)
            val loaded = ctx.source.server.getWorld(WinterDimension.WORLD) != null
            feedback(ctx, Text.translatable("command.winterlanddimensions.winter.status", loaded, s.winterStormActive, s.winterStormTicks / 20))
        })
        .then(literal("storm")
            .then(literal("start")
                .executes { ctx -> startStorm(ctx, 6000) }
                .then(argument("seconds", IntegerArgumentType.integer(1)).executes { ctx ->
                    startStorm(ctx, IntegerArgumentType.getInteger(ctx, "seconds") * 20)
                }))
            .then(literal("stop").executes { ctx ->
                WinterWeatherManager.setStorm(ctx.source.server, false, 0)
                feedback(ctx, Text.translatable("command.winterlanddimensions.winter.storm_stopped"))
            }))

    private fun startStorm(ctx: CommandContext<ServerCommandSource>, ticks: Int): Int {
        WinterWeatherManager.setStorm(ctx.source.server, true, ticks.toLong())
        return feedback(ctx, Text.translatable("command.winterlanddimensions.winter.storm_started", ticks / 20))
    }

    private fun goto(ctx: CommandContext<ServerCommandSource>): Int {
        val player = ctx.source.playerOrThrow
        val world = ctx.source.server.getWorld(WinterDimension.WORLD)
        if (world == null) {
            ctx.source.sendError(Text.translatable("command.winterlanddimensions.winter.missing"))
            return 0
        }
        val chunk = world.getChunk(0, 0, net.minecraft.world.chunk.ChunkStatus.FULL, true)
        val y = (chunk?.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, 0, 0) ?: world.seaLevel) + 1
        antan.winterlanddimensions.safari.SafariAccess.moveTo(player, world, 0.5, y.toDouble() + 0.1, 0.5, player.yaw, player.pitch)
        return feedback(ctx, Text.translatable("command.winterlanddimensions.winter.teleported"))
    }

    private fun feedback(ctx: CommandContext<ServerCommandSource>, text: Text): Int {
        ctx.source.sendFeedback({ text.copy().formatted(Formatting.AQUA) }, true)
        return 1
    }
}
