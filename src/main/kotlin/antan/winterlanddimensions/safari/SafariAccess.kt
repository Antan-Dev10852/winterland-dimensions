package antan.winterlanddimensions.safari

import antan.winterlanddimensions.command.WinterlandCommands
import antan.winterlanddimensions.config.ConfigManager
import antan.winterlanddimensions.dimension.safari.SafariDimension
import antan.winterlanddimensions.state.ExpeditionRecord
import antan.winterlanddimensions.state.ReturnPoint
import antan.winterlanddimensions.state.WinterlandState
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
import net.minecraft.server.MinecraftServer
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.server.world.ServerWorld
import net.minecraft.sound.SoundCategory
import net.minecraft.sound.SoundEvents
import net.minecraft.text.Text
import net.minecraft.util.Formatting
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

object SafariAccess {
    private val lastOutside = ConcurrentHashMap<UUID, ReturnPoint>()
    private val pendingChecks = ConcurrentHashMap.newKeySet<UUID>()
    private val diedInSafari = ConcurrentHashMap.newKeySet<UUID>()
    private val ticketEntries = ConcurrentHashMap<UUID, Long>()

    fun register() {
        ServerTickEvents.END_SERVER_TICK.register(::tick)
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register { player, origin, destination ->
            if (SafariDimension.isSafari(destination) && !SafariDimension.isSafari(origin)) onArrive(player)
        }
        ServerPlayConnectionEvents.JOIN.register { handler, _, _ -> pendingChecks.add(handler.player.uuid) }
        ServerPlayConnectionEvents.DISCONNECT.register { handler, _ -> lastOutside.remove(handler.player.uuid) }
        ServerLivingEntityEvents.AFTER_DEATH.register { entity, _ ->
            if (entity is ServerPlayerEntity && SafariDimension.isSafari(entity.world)) diedInSafari.add(entity.uuid)
        }
        ServerPlayerEvents.COPY_FROM.register { oldPlayer, newPlayer, alive ->
            if (alive || !diedInSafari.contains(oldPlayer.uuid)) return@register
            val death = ConfigManager.config.safari.death
            if (death.keepInventory) newPlayer.inventory.clone(oldPlayer.inventory)
            if (death.keepExperience) {
                newPlayer.experienceLevel = oldPlayer.experienceLevel
                newPlayer.totalExperience = oldPlayer.totalExperience
                newPlayer.experienceProgress = oldPlayer.experienceProgress
            }
        }
        ServerPlayerEvents.AFTER_RESPAWN.register { _, newPlayer, alive ->
            if (alive || !diedInSafari.remove(newPlayer.uuid)) return@register
            val death = ConfigManager.config.safari.death
            val state = WinterlandState.get(newPlayer.server)
            if (death.endExpeditionOnDeath) {
                state.expeditions.remove(newPlayer.uuid)
                state.markDirty()
            }
            if (death.respawnAtReturnPoint) sendBack(newPlayer, null)
        }
    }

    @JvmStatic
    fun keepsInventory(player: ServerPlayerEntity): Boolean =
        SafariDimension.isSafari(player.world) && ConfigManager.config.safari.death.keepInventory

    @JvmStatic
    fun keepsExperience(player: ServerPlayerEntity): Boolean =
        SafariDimension.isSafari(player.world) && ConfigManager.config.safari.death.keepExperience

    fun isExempt(player: ServerPlayerEntity): Boolean {
        val cfg = ConfigManager.config
        if (cfg.safari.expedition.exemptAdmins && player.hasPermissionLevel(cfg.permissions.adminPermissionLevel)) return true
        if (cfg.safari.expedition.exemptCreativeAndSpectator && (player.isCreative || player.isSpectator)) return true
        return false
    }

    private fun message(player: ServerPlayerEntity, text: Text, color: Formatting = Formatting.GOLD) {
        player.sendMessage(text.copy().formatted(color), false)
    }

    private fun onArrive(player: ServerPlayerEntity) {
        val server = player.server
        val state = WinterlandState.get(server)
        val cfg = ConfigManager.config
        lastOutside[player.uuid]?.let {
            state.returnPoints[player.uuid] = it
            state.markDirty()
        }
        val ticketDuration = ticketEntries.remove(player.uuid)
        if (isExempt(player)) return
        if (!cfg.general.safariDimensionEnabled && cfg.safari.expedition.denyWhenDimensionDisabled) {
            deny(player, Text.translatable("message.winterlanddimensions.safari.disabled"))
            return
        }
        val existing = state.expeditions[player.uuid]
        if (existing != null && existing.remainingTicks > 0) {
            message(player, Text.translatable("message.winterlanddimensions.safari.resumed", formatTicks(existing.remainingTicks)), Formatting.GREEN)
            return
        }
        if (ticketDuration != null) {
            if (cfg.safari.ticket.alsoChargeEntryCost) SafariPayment.charge(player)
            antan.winterlanddimensions.item.SafariKit.giveEntryKit(player)
            val record = createExpedition(player, state)
            if (ticketDuration > 0) record.remainingTicks = ticketDuration
            state.expeditions[player.uuid] = record
            state.markDirty()
            message(player, Text.translatable("message.winterlanddimensions.safari.welcome", formatTicks(record.remainingTicks)), Formatting.GREEN)
            return
        }
        if (!state.safariOpen) {
            deny(player, Text.translatable("message.winterlanddimensions.safari.closed"))
            return
        }
        val missing = SafariPayment.missing(player)
        if (missing.isNotEmpty()) {
            val text = Text.translatable("message.winterlanddimensions.safari.cannot_pay", SafariPayment.describe()).copy()
            missing.forEach { text.append(Text.literal("\n - ")).append(it) }
            deny(player, text)
            return
        }
        SafariPayment.charge(player)
        antan.winterlanddimensions.item.SafariKit.giveEntryKit(player)
        val record = createExpedition(player, state)
        state.expeditions[player.uuid] = record
        state.markDirty()
        message(player, Text.translatable("message.winterlanddimensions.safari.welcome", formatTicks(record.remainingTicks)), Formatting.GREEN)
    }

    fun canUseTicket(player: ServerPlayerEntity, requireOpen: Boolean): Boolean {
        val cfg = ConfigManager.config
        if (SafariDimension.isSafari(player.world)) return fail(player, "message.winterlanddimensions.ticket.already_inside")
        if (!cfg.general.safariDimensionEnabled) return fail(player, "message.winterlanddimensions.safari.disabled")
        if (requireOpen && !WinterlandState.get(player.server).safariOpen) return fail(player, "message.winterlanddimensions.safari.closed")
        if (cfg.safari.ticket.alsoChargeEntryCost && SafariPayment.missing(player).isNotEmpty()) return fail(player, "message.winterlanddimensions.ticket.cannot_pay")
        return true
    }

    fun enterWithTicket(player: ServerPlayerEntity, biome: String? = null): Boolean {
        val server = player.server
        val cfg = ConfigManager.config
        val ticket = cfg.safari.ticket
        val biomeTicket = cfg.safari.biomeTicket
        val state = WinterlandState.get(server)
        if (biome == null && !ticket.enabled) return fail(player, "message.winterlanddimensions.ticket.disabled")
        if (biome != null && !biomeTicket.enabled) return fail(player, "message.winterlanddimensions.ticket.disabled")
        if (!canUseTicket(player, if (biome == null) ticket.requireOpen else biomeTicket.requireOpen)) return false
        val world = server.getWorld(SafariDimension.WORLD) ?: return fail(player, "command.winterlanddimensions.dimension_missing")
        val target = if (biome == null) arrivalPoint(world, ticket) else biomeArrival(world, biome) ?: return fail(player, "message.winterlanddimensions.ticket.biome_not_found")
        val point = ReturnPoint(player.world.registryKey, player.x, player.y, player.z, player.yaw, player.pitch)
        lastOutside[player.uuid] = point
        state.returnPoints[player.uuid] = point
        state.markDirty()
        val existing = state.expeditions[player.uuid]
        if (existing == null || existing.remainingTicks <= 0) {
            ticketEntries[player.uuid] = when {
                biome != null && biomeTicket.durationTicks > 0 -> biomeTicket.durationTicks
                ticket.durationTicks > 0 -> ticket.durationTicks
                else -> cfg.safari.expedition.durationTicks
            }
        }
        moveTo(player, world, target.x + 0.5, target.y.toDouble(), target.z + 0.5, player.yaw, player.pitch)
        world.playSound(null, player.blockPos, net.minecraft.sound.SoundEvents.ENTITY_ENDERMAN_TELEPORT, net.minecraft.sound.SoundCategory.PLAYERS, 0.8f, 1.2f)
        return true
    }

    private fun fail(player: ServerPlayerEntity, key: String): Boolean {
        player.sendMessage(Text.translatable(key).formatted(Formatting.RED), true)
        return false
    }

    private fun safeAt(world: ServerWorld, x: Int, z: Int, avoidWater: Boolean): net.minecraft.util.math.BlockPos? {
        val chunk = world.getChunk(x shr 4, z shr 4, net.minecraft.world.chunk.ChunkStatus.FULL, true) ?: return null
        val top = chunk.sampleHeightmap(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x and 15, z and 15) + 1
        if (top <= world.bottomY + 1 || top >= world.topY - 2) return null
        val pos = net.minecraft.util.math.BlockPos(x, top, z)
        val ground = world.getBlockState(pos.down())
        if (!ground.fluidState.isEmpty) return if (avoidWater) null else pos
        if (ground.isIn(net.minecraft.registry.tag.BlockTags.CAMPFIRES) || ground.isIn(net.minecraft.registry.tag.BlockTags.FIRE)) return null
        if (ground.isOf(net.minecraft.block.Blocks.MAGMA_BLOCK) || ground.isOf(net.minecraft.block.Blocks.CACTUS) || ground.isOf(net.minecraft.block.Blocks.POWDER_SNOW) || ground.isOf(net.minecraft.block.Blocks.SWEET_BERRY_BUSH)) return null
        if (!ground.isSideSolidFullSquare(world, pos.down(), net.minecraft.util.math.Direction.UP)) return null
        for (offset in 0..1) {
            val state = world.getBlockState(pos.up(offset))
            if (!state.fluidState.isEmpty || !state.getCollisionShape(world, pos.up(offset)).isEmpty) return null
        }
        return pos
    }

    fun arrivalPoint(world: ServerWorld, ticket: antan.winterlanddimensions.config.WinterlandConfig.SafariTicket = ConfigManager.config.safari.ticket): net.minecraft.util.math.BlockPos {
        val random = world.random
        val radius = ticket.spreadRadius.coerceAtLeast(0)
        repeat(8) { attempt ->
            val spread = radius
            val x = ticket.centerX + if (spread > 0) random.nextBetween(-spread, spread) else 0
            val z = ticket.centerZ + if (spread > 0) random.nextBetween(-spread, spread) else 0
            safeAt(world, x, z, ticket.avoidWater)?.let { return it }
        }
        for (r in 0..64 step 8) {
            for (dx in -r..r step 8) for (dz in -r..r step 8) {
                if (maxOf(kotlin.math.abs(dx), kotlin.math.abs(dz)) != r) continue
                safeAt(world, ticket.centerX + dx, ticket.centerZ + dz, false)?.let { return it }
            }
        }
        val chunk = world.getChunk(ticket.centerX shr 4, ticket.centerZ shr 4, net.minecraft.world.chunk.ChunkStatus.FULL, true)
        val y = (chunk?.sampleHeightmap(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, ticket.centerX and 15, ticket.centerZ and 15) ?: world.seaLevel) + 1
        return net.minecraft.util.math.BlockPos(ticket.centerX, y.coerceIn(world.bottomY + 2, world.topY - 2), ticket.centerZ)
    }

    fun biomeArrival(world: ServerWorld, type: String): net.minecraft.util.math.BlockPos? {
        val layout = antan.winterlanddimensions.dimension.safari.SafariLayout
        val index = layout.types().indexOf(type)
        if (index < 0) return null
        val cfg = ConfigManager.config.safari
        val step = (cfg.biomes.cellSize / 4).coerceAtLeast(32)
        val maxRing = (cfg.biomeTicket.searchRadius / step).coerceIn(1, 400)
        val cx = cfg.ticket.centerX
        val cz = cfg.ticket.centerZ
        val candidates = mutableListOf<Pair<Int, Int>>()
        for (ring in 0..maxRing) {
            for (dx in -ring..ring) for (dz in -ring..ring) {
                if (maxOf(kotlin.math.abs(dx), kotlin.math.abs(dz)) != ring) continue
                val x = cx + dx * step
                val z = cz + dz * step
                val column = layout.column(x, z)
                if (column.primary == index && column.blend >= 0.95 && layout.typeIndexAt(x, z) == index) candidates.add(x to z)
            }
            if (candidates.size >= 6) break
        }
        if (candidates.isEmpty()) return null
        val random = world.random
        candidates.shuffle(java.util.Random(random.nextLong()))
        var attempts = 0
        for ((x, z) in candidates) {
            repeat(3) {
                if (attempts++ >= 10) return null
                val px = x + random.nextBetween(-step / 3, step / 3)
                val pz = z + random.nextBetween(-step / 3, step / 3)
                if (layout.typeIndexAt(px, pz) != index) return@repeat
                safeAt(world, px, pz, true)?.let { return it }
            }
        }
        return null
    }

    fun moveTo(player: ServerPlayerEntity, world: ServerWorld, x: Double, y: Double, z: Double, yaw: Float, pitch: Float) {
        if (player.hasVehicle()) player.stopRiding()
        if (player.isSleeping) player.wakeUp()
        player.fallDistance = 0f
        player.teleport(world, x, y, z, yaw, pitch)
        player.fallDistance = 0f
        player.velocity = net.minecraft.util.math.Vec3d.ZERO
        player.velocityModified = true
    }

    private fun createExpedition(player: ServerPlayerEntity, state: WinterlandState): ExpeditionRecord {
        val exp = ConfigManager.config.safari.expedition
        val entry = ConfigManager.config.safari.entry
        val team = player.scoreboardTeam
        if (exp.sharedGroupTimers && exp.groupByScoreboardTeam && team != null) {
            val groupId = UUID.nameUUIDFromBytes("winterland-team-${team.name}".toByteArray())
            val active = state.expeditions.values.firstOrNull { it.groupId == groupId && it.remainingTicks > 0 }
            if (active != null && entry.allowJoinDuringExpedition) {
                return ExpeditionRecord(player.uuid, active.remainingTicks, groupId, active.sentWarnings.toMutableSet())
            }
            return ExpeditionRecord(player.uuid, exp.durationTicks, groupId)
        }
        return ExpeditionRecord(player.uuid, exp.durationTicks)
    }

    private fun deny(player: ServerPlayerEntity, reason: Text) {
        message(player, reason, Formatting.RED)
        pendingChecks.remove(player.uuid)
        sendBack(player, null)
    }

    fun sendBack(player: ServerPlayerEntity, notice: Text?) {
        val server = player.server
        val point = WinterlandState.get(server).returnPoints[player.uuid]
        val world: ServerWorld? = point?.let { server.getWorld(it.world) }
        if (point != null && world != null && !SafariDimension.isSafari(world)) {
            moveTo(player, world, point.x, point.y, point.z, point.yaw, point.pitch)
        } else {
            WinterlandCommands.sendHome(player)
        }
        notice?.let { message(player, it) }
    }

    fun endExpedition(server: MinecraftServer, uuid: UUID, evacuate: Boolean) {
        val state = WinterlandState.get(server)
        state.expeditions.remove(uuid)
        state.markDirty()
        val player = server.playerManager.getPlayer(uuid) ?: return
        if (evacuate && SafariDimension.isSafari(player.world) && !isExempt(player)) {
            sendBack(player, Text.translatable("message.winterlanddimensions.safari.expired"))
        }
    }

    private fun tick(server: MinecraftServer) {
        val state = WinterlandState.get(server)
        val cfg = ConfigManager.config.safari
        server.playerManager.playerList.forEach { player ->
            if (!SafariDimension.isSafari(player.world)) {
                lastOutside[player.uuid] = ReturnPoint(player.world.registryKey, player.x, player.y, player.z, player.yaw, player.pitch)
            }
        }
        if (pendingChecks.isNotEmpty()) {
            pendingChecks.toList().forEach { uuid ->
                pendingChecks.remove(uuid)
                val player = server.playerManager.getPlayer(uuid) ?: return@forEach
                if (!SafariDimension.isSafari(player.world) || isExempt(player)) return@forEach
                val record = state.expeditions[uuid]
                if (record == null || record.remainingTicks <= 0) {
                    state.expeditions.remove(uuid)
                    sendBack(player, Text.translatable("message.winterlanddimensions.safari.expired"))
                }
            }
        }
        tickSchedule(server, state)
        if (state.expeditions.isEmpty()) return
        val expired = mutableListOf<UUID>()
        state.expeditions.values.forEach { record ->
            val player = server.playerManager.getPlayer(record.player)
            val inside = player != null && SafariDimension.isSafari(player.world)
            val counts = when {
                player == null -> cfg.expedition.timerContinuesOffline
                inside -> true
                else -> cfg.expedition.timerContinuesOutside
            }
            if (!counts) return@forEach
            record.remainingTicks -= 1
            if (player != null) {
                cfg.expedition.warningSeconds.forEach { seconds ->
                    if (record.remainingTicks <= seconds * 20L && record.remainingTicks > 0 && seconds !in record.sentWarnings) {
                        record.sentWarnings.add(seconds)
                        message(player, Text.translatable("message.winterlanddimensions.safari.warning", formatTicks(seconds * 20L)), Formatting.YELLOW)
                        if (cfg.expedition.warningSound) player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.MASTER, 1.0f, 1.0f)
                    }
                }
                if (inside && cfg.expedition.showTimerHud && record.remainingTicks % 20L == 0L) {
                    player.sendMessage(Text.translatable("message.winterlanddimensions.safari.hud", formatTicks(record.remainingTicks)).formatted(Formatting.AQUA), true)
                }
            }
            if (record.remainingTicks <= 0) expired.add(record.player)
        }
        expired.forEach { endExpedition(server, it, cfg.expedition.autoEvacuate) }
        if (server.ticks % 200 == 0) state.markDirty()
    }

    private fun tickSchedule(server: MinecraftServer, state: WinterlandState) {
        val schedule = ConfigManager.config.safari.schedule
        if (state.safariManualOverride || !schedule.scheduledOpeningsEnabled) return
        val closed = schedule.ticksBetweenOpenings.coerceAtLeast(20L)
        val open = schedule.openDurationTicks.coerceAtLeast(20L)
        val cycle = closed + open
        val ticks = state.safariScheduleTicks + 1
        val phase = ticks % cycle
        val shouldOpen = if (schedule.startOpen) phase < open else phase >= closed
        state.safariScheduleTicks = ticks
        if (shouldOpen != state.safariOpen) setOpen(server, shouldOpen, true)
    }

    fun setOpen(server: MinecraftServer, open: Boolean, announce: Boolean) {
        val state = WinterlandState.get(server)
        state.safariOpen = open
        val schedule = ConfigManager.config.safari.schedule
        if (!announce || (open && !schedule.announceOpenings) || (!open && !schedule.announceClosings)) return
        val text = Text.translatable(if (open) "message.winterlanddimensions.safari.now_open" else "message.winterlanddimensions.safari.now_closed")
            .formatted(if (open) Formatting.GREEN else Formatting.GOLD)
        server.playerManager.playerList.forEach {
            it.sendMessage(text, false)
            if (schedule.announceSound) it.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.MASTER, 1.0f, if (open) 1.2f else 0.8f)
        }
    }

    fun timeUntilChange(state: WinterlandState): Long? {
        val schedule = ConfigManager.config.safari.schedule
        if (state.safariManualOverride || !schedule.scheduledOpeningsEnabled) return null
        val closed = schedule.ticksBetweenOpenings.coerceAtLeast(20L)
        val open = schedule.openDurationTicks.coerceAtLeast(20L)
        val phase = state.safariScheduleTicks % (closed + open)
        return if (schedule.startOpen) {
            if (phase < open) open - phase else closed + open - phase
        } else {
            if (phase < closed) closed - phase else closed + open - phase
        }
    }

    fun formatTicks(ticks: Long): String {
        val total = (ticks.coerceAtLeast(0) + 19) / 20
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }
}
