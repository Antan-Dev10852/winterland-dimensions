package antan.winterlanddimensions.command

import antan.winterlanddimensions.config.ConfigManager
import antan.winterlanddimensions.config.WinterlandConfig
import antan.winterlanddimensions.dimension.safari.SafariDimension
import antan.winterlanddimensions.dimension.winter.WinterDimension
import antan.winterlanddimensions.state.WinterlandState
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.BoolArgumentType
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.arguments.LongArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.context.CommandContext
import net.minecraft.command.CommandRegistryAccess
import net.minecraft.command.CommandSource
import net.minecraft.command.argument.ItemStackArgumentType
import net.minecraft.registry.Registries
import net.minecraft.registry.RegistryKey
import net.minecraft.server.command.CommandManager.argument
import net.minecraft.server.command.CommandManager.literal
import net.minecraft.server.command.ServerCommandSource
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.text.Text
import net.minecraft.util.Formatting
import net.minecraft.world.World

object WinterlandCommands {
    private fun state(ctx: CommandContext<ServerCommandSource>) = WinterlandState.get(ctx.source.server)

    private fun ok(ctx: CommandContext<ServerCommandSource>, key: String, vararg args: Any): Int {
        ctx.source.sendFeedback({ Text.translatable(key, *args).formatted(Formatting.AQUA) }, true)
        return 1
    }

    private fun fail(ctx: CommandContext<ServerCommandSource>, key: String, vararg args: Any): Int {
        ctx.source.sendError(Text.translatable(key, *args))
        return 0
    }

    fun register(dispatcher: CommandDispatcher<ServerCommandSource>, registryAccess: CommandRegistryAccess) {
        dispatcher.register(
            literal("winterland")
                .requires { it.hasPermissionLevel(ConfigManager.config.permissions.adminPermissionLevel) }
                .then(literal("reload").executes { ctx ->
                    if (ConfigManager.load()) {
                        antan.winterlanddimensions.spawn.SafariSpawnGenerator.generate()
                        ok(ctx, "command.winterlanddimensions.reload.success")
                    }
                    else fail(ctx, "command.winterlanddimensions.reload.failed")
                })
                .then(WinterCommands.node())
                .then(literal("structures").executes { ctx ->
                    val registry = ctx.source.server.registryManager.get(net.minecraft.registry.RegistryKeys.STRUCTURE)
                    registry.forEach { it.validBiomes }
                    val added = antan.winterlanddimensions.structure.ExternalStructures.additions()
                    if (added.isEmpty()) return@executes ok(ctx, "command.winterlanddimensions.structures.none")
                    added.forEach { (id, pair) ->
                        ctx.source.sendFeedback({ Text.translatable("command.winterlanddimensions.structures.entry", id.toString(), pair.first.size, pair.second.joinToString(", ")) }, false)
                    }
                    added.size
                })
                .then(safariNode(registryAccess))
                .then(literal("evacuate")
                    .then(literal("winter").executes { ctx -> evacuate(ctx, WinterDimension.WORLD) })
                    .then(literal("safari").executes { ctx -> evacuate(ctx, SafariDimension.WORLD) }))
        )
    }

    private fun evacuate(ctx: CommandContext<ServerCommandSource>, key: RegistryKey<World>): Int {
        val server = ctx.source.server
        val world = server.getWorld(key) ?: return fail(ctx, "command.winterlanddimensions.dimension_missing")
        val players = world.players.toList()
        players.forEach {
            if (key == SafariDimension.WORLD) antan.winterlanddimensions.safari.SafariAccess.sendBack(it, null) else sendHome(it)
        }
        return ok(ctx, "command.winterlanddimensions.evacuated", players.size)
    }

    fun sendHome(player: ServerPlayerEntity) {
        val server = player.server
        val spawnWorld = server.getWorld(player.spawnPointDimension) ?: server.overworld
        val spawn = player.spawnPointPosition?.takeIf { spawnWorld.registryKey == player.spawnPointDimension } ?: spawnWorld.spawnPos
        antan.winterlanddimensions.safari.SafariAccess.moveTo(player, spawnWorld, spawn.x + 0.5, spawn.y.toDouble() + 0.1, spawn.z + 0.5, player.yaw, player.pitch)
    }

    private fun safariNode(registryAccess: CommandRegistryAccess) = literal("safari")
        .then(literal("goto").executes { ctx ->
            val player = ctx.source.playerOrThrow
            val world = ctx.source.server.getWorld(SafariDimension.WORLD) ?: return@executes fail(ctx, "command.winterlanddimensions.dimension_missing")
            val target = antan.winterlanddimensions.safari.SafariAccess.arrivalPoint(world)
            antan.winterlanddimensions.safari.SafariAccess.moveTo(player, world, target.x + 0.5, target.y.toDouble(), target.z + 0.5, player.yaw, player.pitch)
            ok(ctx, "command.winterlanddimensions.safari.teleported")
        })
        .then(SafariPlayerCommands.adminNode())
        .then(literal("open").executes { ctx ->
            state(ctx).safariManualOverride = true
            antan.winterlanddimensions.safari.SafariAccess.setOpen(ctx.source.server, true, true)
            ok(ctx, "command.winterlanddimensions.safari.opened")
        })
        .then(literal("close").executes { ctx ->
            state(ctx).safariManualOverride = true
            antan.winterlanddimensions.safari.SafariAccess.setOpen(ctx.source.server, false, true)
            ok(ctx, "command.winterlanddimensions.safari.closed")
        })
        .then(literal("resume_schedule").executes { ctx ->
            state(ctx).safariManualOverride = false
            ok(ctx, "command.winterlanddimensions.safari.schedule_resumed")
        })
        .then(literal("status").executes { ctx ->
            val s = state(ctx)
            val c = ConfigManager.config.safari
            ok(ctx, "command.winterlanddimensions.safari.status", s.safariOpen, s.safariManualOverride,
                s.expeditions.size, c.expedition.durationTicks / 20, c.schedule.ticksBetweenOpenings / 20, c.schedule.openDurationTicks / 20)
        })
        .then(literal("schedule")
            .then(literal("enabled").then(argument("value", BoolArgumentType.bool()).executes { ctx ->
                val v = BoolArgumentType.getBool(ctx, "value")
                ConfigManager.update { it.safari.schedule.scheduledOpeningsEnabled = v }
                ok(ctx, "command.winterlanddimensions.config.set", "schedule.enabled", v)
            }))
            .then(literal("interval").then(argument("seconds", LongArgumentType.longArg(60)).executes { ctx ->
                val v = LongArgumentType.getLong(ctx, "seconds")
                ConfigManager.update { it.safari.schedule.ticksBetweenOpenings = v * 20 }
                ok(ctx, "command.winterlanddimensions.config.set", "schedule.interval", v)
            }))
            .then(literal("open_duration").then(argument("seconds", LongArgumentType.longArg(10)).executes { ctx ->
                val v = LongArgumentType.getLong(ctx, "seconds")
                ConfigManager.update { it.safari.schedule.openDurationTicks = v * 20 }
                ok(ctx, "command.winterlanddimensions.config.set", "schedule.open_duration", v)
            })))
        .then(literal("duration").then(argument("seconds", LongArgumentType.longArg(10)).executes { ctx ->
            val v = LongArgumentType.getLong(ctx, "seconds")
            ConfigManager.update { it.safari.expedition.durationTicks = v * 20 }
            ok(ctx, "command.winterlanddimensions.config.set", "expedition.duration", v)
        }))
        .then(literal("cost")
            .then(literal("clear").executes { ctx ->
                ConfigManager.update { it.safari.entry.itemCosts.clear(); it.safari.entry.experienceLevelCost = 0 }
                ok(ctx, "command.winterlanddimensions.safari.cost_cleared")
            })
            .then(literal("type").then(argument("type", StringArgumentType.word())
                .suggests { _, b -> CommandSource.suggestMatching(listOf("ITEMS", "EXPERIENCE", "BOTH", "NONE"), b) }
                .executes { ctx ->
                    val v = StringArgumentType.getString(ctx, "type").uppercase()
                    if (v !in setOf("ITEMS", "EXPERIENCE", "BOTH", "NONE")) return@executes fail(ctx, "command.winterlanddimensions.safari.bad_cost_type")
                    ConfigManager.update { it.safari.entry.costType = v }
                    ok(ctx, "command.winterlanddimensions.config.set", "entry.cost_type", v)
                }))
            .then(literal("xp").then(argument("levels", IntegerArgumentType.integer(0)).executes { ctx ->
                val v = IntegerArgumentType.getInteger(ctx, "levels")
                ConfigManager.update { it.safari.entry.experienceLevelCost = v }
                ok(ctx, "command.winterlanddimensions.config.set", "entry.xp", v)
            }))
            .then(literal("add").then(argument("item", ItemStackArgumentType.itemStack(registryAccess))
                .then(argument("count", IntegerArgumentType.integer(1, 6400)).executes { ctx ->
                    val item = Registries.ITEM.getId(ItemStackArgumentType.getItemStackArgument(ctx, "item").item).toString()
                    val count = IntegerArgumentType.getInteger(ctx, "count")
                    ConfigManager.update { cfg ->
                        cfg.safari.entry.itemCosts.removeIf { it.item == item }
                        cfg.safari.entry.itemCosts.add(WinterlandConfig.ItemCost(item, count))
                    }
                    ok(ctx, "command.winterlanddimensions.safari.cost_added", count, item)
                }))))
}
