package com.yichede.yichederrpg.worldevent;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dimension.TeleportManager;
import com.yichede.yichederrpg.dungeon.DungeonLootSavedData;
import com.yichede.yichederrpg.entity.WorldBossAvatarEntity;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import com.yichede.yichederrpg.network.packet.dungeon.SyncDungeonEventMarkersPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModEntities;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class WorldBossEventManager {
    private static final int SPAWN_MIN_DISTANCE = 100;
    private static final int SPAWN_MAX_DISTANCE = 200;
    private static final int SPAWN_ATTEMPTS = 32;
    private static final int ARENA_SIZE = 36;
    private static final int ARENA_HALF = ARENA_SIZE / 2;
    private static final int ARENA_FLOOR_Y = 80;
    private static final int ARENA_WALL_HEIGHT = 13;
    private static final int ARENA_CHUNK_TICKET_RADIUS = 3;
    private static final BlockPos ARENA_CENTER = new BlockPos(0, ARENA_FLOOR_Y, 0);
    private static final BlockPos ARENA_ENTRY = new BlockPos(0, ARENA_FLOOR_Y + 1, 14);
    private static final BlockPos ARENA_EXIT_CORE = new BlockPos(0, ARENA_FLOOR_Y + 1, 16);
    private static final BlockPos BOSS_SPAWN = new BlockPos(0, ARENA_FLOOR_Y + 1, -4);
    private static final long INITIAL_DELAY_MIN = 60L * 60L * 20L;
    private static final long INITIAL_DELAY_MAX = 120L * 60L * 20L;
    private static final long REPEAT_DELAY_MIN = 60L * 60L * 20L;
    private static final long REPEAT_DELAY_MAX = 120L * 60L * 20L;
    private static final long UNUSED_LIFETIME = 60L * 60L * 20L;
    private static final long ASSEMBLY_TIME = 2L * 60L * 20L;
    private static final long COMBAT_TIME = 20L * 60L * 20L;
    private static final long EMPTY_RESET_TIME = 60L * 20L;
    private static final int MARKER_COLOR = 0xE7B04B;
    private static final String IN_ARENA_TAG = "YichedeWorldBossArena";
    private static java.util.concurrent.CompletableFuture<?> settlementSave;
    private static UUID queuedArena, preparedArena;
    private static long nextSettlementSaveTick;

    private WorldBossEventManager() {
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        settlementSave = null;
        queuedArena = null; preparedArena = null;
        nextSettlementSaveTick = 0;
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        settlementSave = null;
        queuedArena = null; preparedArena = null;
        nextSettlementSaveTick = 0;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        tick(server);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntranceUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (handleUse(player, level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntranceBreak(BreakBlockEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (isProtectedEventBlock(level, event.getPos())) {
            RpgPlayerBridge.sendClientMessage(player,
                    Component.translatable("message.yichederrpg.world_boss_seal_protected"), true);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBossDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof WorldBossAvatarEntity boss)
                || !boss.isEventBoss()
                || event.getHealthDamage() <= 0.0F) {
            return;
        }
        ServerPlayer player = extractPlayer(event.getSource().getEntity());
        if (player == null) {
            player = extractPlayer(event.getSource().getDirectEntity());
        }
        if (player != null) {
            var data = WorldBossEventSavedData.get((ServerLevel) boss.level());
            if (data.eventId().filter(id -> id.equals(boss.eventId())).isPresent())
                data.recordDamage(player.getUUID(), event.getHealthDamage());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.isCanceled()) return;
        if (event.getEntity() instanceof WorldBossAvatarEntity boss && boss.isEventBoss()) {
            MinecraftServer server = boss.level().getServer();
            if (server != null) {
                UUID eventId = boss.eventId();
                server.execute(() -> {
                    if (WorldBossEventSavedData.get(server.overworld()).eventId().filter(id -> id.equals(eventId)).isPresent())
                        finishEvent(server, true);
                });
            }
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player
                && player.level().dimension().equals(ModDimensions.WORLD_BOSS_ARENA_LEVEL)) {
            player.getPersistentData().remove(IN_ARENA_TAG);
            RpgPlayerBridge.sendClientMessage(player,
                    Component.translatable("message.yichederrpg.world_boss_defeated_player"), false);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.level().dimension().equals(ModDimensions.WORLD_BOSS_ARENA_LEVEL)) {
            player.level().getServer().execute(() -> TeleportManager.returnDungeonPlayerToLastOverworldPosition(player));
        }
        if (player.level().dimension().equals(Level.OVERWORLD)) {
            syncPlayerMarker(player);
        }
    }

    public static boolean forceSpawnNear(ServerPlayer player) {
        if (!player.level().dimension().equals(Level.OVERWORLD)) {
            RpgPlayerBridge.sendClientMessage(player,
                    Component.translatable("message.yichederrpg.world_boss_overworld_only"), false);
            return false;
        }
        ServerLevel overworld = player.level();
        WorldBossEventSavedData data = WorldBossEventSavedData.get(overworld);
        if (data.hasEvent()) {
            RpgPlayerBridge.sendClientMessage(player,
                    Component.translatable("message.yichederrpg.world_boss_already_exists"), false);
            syncPlayerMarker(player);
            return false;
        }
        BlockPos pos = findEntrance(overworld, player.blockPosition()).orElse(null);
        if (pos == null) {
            RpgPlayerBridge.sendClientMessage(player,
                    Component.translatable("message.yichederrpg.world_boss_no_spawn"), false);
            return false;
        }
        spawnEvent(overworld, data, pos, overworld.getGameTime());
        return true;
    }

    public static void appendMarker(WorldBossEventSavedData data,
            List<SyncDungeonEventMarkersPacket.Marker> markers) {
        if (!data.hasEvent()) {
            return;
        }
        UUID id = data.eventId().orElse(null);
        BlockPos pos = data.entrancePos().orElse(null);
        if (id != null && pos != null) {
            markers.add(new SyncDungeonEventMarkersPacket.Marker(
                    "overworld-world-boss:" + id, entranceCorePos(pos), MARKER_COLOR, 2));
        }
    }

    public static void syncPlayerMarker(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level) || !level.dimension().equals(Level.OVERWORLD)) {
            return;
        }
        List<SyncDungeonEventMarkersPacket.Marker> markers = new ArrayList<>();
        AncientCaveWorldEventManager.appendMarker(AncientCaveWorldEventSavedData.get(level), markers);
        appendMarker(WorldBossEventSavedData.get(level), markers);
        RpgNetworkBridge.sendToPlayer(player, new SyncDungeonEventMarkersPacket(
                Level.OVERWORLD.identifier().toString(), markers));
    }

    private static void tick(MinecraftServer server) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }
        WorldBossEventSavedData data = WorldBossEventSavedData.get(overworld);
        long now = overworld.getGameTime();

        if (data.hasEvent() && data.eventId().filter(DungeonLootSavedData.get(overworld)::isReceiptScopeClosed).isPresent()
                && data.state() != WorldBossEventSavedData.State.SETTLING) data.beginSettlement(false);
        if (data.state() == WorldBossEventSavedData.State.SETTLING) {
            tickSettlement(server, overworld, data); return;
        }
        if (!data.hasEvent()) {
            if (data.nextEventGameTime() <= 0L) {
                data.scheduleNext(now + randomDelay(overworld, INITIAL_DELAY_MIN, INITIAL_DELAY_MAX));
            } else if (now >= data.nextEventGameTime()) {
                trySpawn(overworld, data, now);
            }
            return;
        }

        if (data.state() == WorldBossEventSavedData.State.AVAILABLE) {
            if (now - data.createdGameTime() >= UNUSED_LIFETIME) {
                finishEvent(server, false);
            } else if (server.getTickCount() % 100 == 0) {
                ensureEntrance(overworld, data.entrancePos().orElseThrow());
                syncAllMarkers(overworld);
            }
            return;
        }

        if (data.state() == WorldBossEventSavedData.State.ASSEMBLING) {
            UUID scope = data.eventId().orElseThrow();
            if (!scope.equals(preparedArena)) buildArena(server);
            if (scope.equals(preparedArena) && now - data.stateChangedGameTime() >= ASSEMBLY_TIME) {
                startCombat(server, overworld, data, now);
            } else if (server.getTickCount() % 100 == 0) {
                syncAllMarkers(overworld);
            }
            return;
        }

        if (data.state() == WorldBossEventSavedData.State.ACTIVE) {
            tickActiveCombat(server, overworld, data, now);
        }
    }

    private static void tickActiveCombat(MinecraftServer server, ServerLevel overworld,
            WorldBossEventSavedData data, long now) {
        ServerLevel arena = server.getLevel(ModDimensions.WORLD_BOSS_ARENA_LEVEL);
        if (arena == null || now >= data.combatDeadlineGameTime()) {
            finishEvent(server, false);
            return;
        }
        keepArenaLoaded(arena);

        WorldBossAvatarEntity boss = findBoss(arena, data);
        if (boss == null) {
            boss = spawnEventBoss(arena, data);
            if (boss == null) {
                YiCheDeRPG.LOGGER.error("[WorldBoss] Failed to restore missing event boss; event remains active until timeout");
                return;
            }
            broadcast(server, Component.translatable("message.yichederrpg.world_boss_restored")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (!boss.isAlive()) {
            return;
        }

        List<ServerPlayer> players = activeArenaPlayers(arena);
        for (ServerPlayer player : players) {
            data.recordParticipation(player.getUUID());
        }
        if (!players.isEmpty()) {
            data.clearEmptySince();
            int participantCount = Math.max(data.peakParticipants(), com.yichede.yichederrpg.boss.BossEncounterRules.participants(boss));
            data.updatePeakParticipants(participantCount);
            boss.scaleParticipantsUpTo(participantCount);
        } else if (data.emptySinceGameTime() == 0L) {
            data.setEmptySince(now);
        } else if (data.emptySinceGameTime() > 0L
                && now - data.emptySinceGameTime() >= EMPTY_RESET_TIME) {
            boss.resetEncounter();
            data.setEmptySince(-1L);
            broadcast(server, Component.translatable("message.yichederrpg.world_boss_full_reset")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        if (server.getTickCount() % 100 == 0) {
            long remaining = Math.max(0L, data.combatDeadlineGameTime() - now);
            Component status = Component.translatable(
                    "message.yichederrpg.world_boss_status",
                    remaining / 1200L,
                    (remaining / 20L) % 60L,
                    players.size(),
                    (int) Math.ceil(boss.getHealth()),
                    (int) Math.ceil(boss.getMaxHealth())
            );
            players.forEach(player -> RpgPlayerBridge.sendClientMessage(player, status, true));
        }
    }

    private static boolean handleUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (level.dimension().equals(ModDimensions.WORLD_BOSS_ARENA_LEVEL)
                && pos.equals(ARENA_EXIT_CORE)) {
            player.getPersistentData().remove(IN_ARENA_TAG);
            TeleportManager.returnDungeonPlayerToLastOverworldPosition(player);
            return true;
        }
        if (!level.dimension().equals(Level.OVERWORLD)) {
            return false;
        }
        WorldBossEventSavedData data = WorldBossEventSavedData.get(level);
        BlockPos entrance = data.entrancePos().orElse(null);
        if (entrance == null || !entranceCorePos(entrance).equals(pos)) {
            return false;
        }

        if (data.state() == WorldBossEventSavedData.State.AVAILABLE) {
            List<ServerPlayer> starters = level.players().stream()
                    .filter(candidate -> !candidate.isSpectator())
                    .filter(candidate -> candidate.distanceToSqr(Vec3.atCenterOf(entrance)) <= 20.0D * 20.0D)
                    .sorted(Comparator.comparingInt(PlayerEffectiveLevel::totalGrowthLevel).reversed())
                    .toList();
            if (starters.isEmpty()) {
                starters = List.of(player);
            }
            int bossLevel = lockedBossLevel(starters);
            // Level samples nearby challengers, but health only scales from players who actually enter.
            data.beginAssembly(level.getGameTime(), bossLevel, 1);
            buildArena(level.getServer());
            broadcast(level.getServer(), Component.translatable(
                    "message.yichederrpg.world_boss_assembly_started", bossLevel)
                    .withStyle(ChatFormatting.GOLD));
            level.playSound(null, entrance, SoundEvents.RESPAWN_ANCHOR_CHARGE,
                    SoundSource.BLOCKS, 1.6F, 0.72F);
            return true;
        }
        if (data.state() == WorldBossEventSavedData.State.ASSEMBLING) {
            long remaining = Math.max(0L, ASSEMBLY_TIME - (level.getGameTime() - data.stateChangedGameTime()));
            RpgPlayerBridge.sendClientMessage(player,
                    Component.translatable("message.yichederrpg.world_boss_assembling", (remaining + 19L) / 20L), true);
            return true;
        }
        if (data.state() == WorldBossEventSavedData.State.ACTIVE) {
            enterArena(player, data);
            return true;
        }
        return true;
    }

    private static void startCombat(MinecraftServer server, ServerLevel overworld,
            WorldBossEventSavedData data, long now) {
        ServerLevel arena = server.getLevel(ModDimensions.WORLD_BOSS_ARENA_LEVEL);
        if (arena == null) {
            finishEvent(server, false);
            return;
        }
        keepArenaLoaded(arena);
        clearArenaEntities(arena);
        WorldBossAvatarEntity boss = spawnEventBoss(arena, data);
        if (boss == null) {
            finishEvent(server, false);
            return;
        }
        data.beginCombat(now, now + COMBAT_TIME, boss.getUUID());
        settlementSave = null;
        nextSettlementSaveTick = 0;
        broadcast(server, Component.translatable("message.yichederrpg.world_boss_battle_open")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        overworld.playSound(null, data.entrancePos().orElse(BlockPos.ZERO),
                SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 2.0F, 0.7F);
    }

    private static void enterArena(ServerPlayer player, WorldBossEventSavedData data) {
        MinecraftServer server = player.level().getServer();
        ServerLevel arena = server.getLevel(ModDimensions.WORLD_BOSS_ARENA_LEVEL);
        if (arena == null || data.state() != WorldBossEventSavedData.State.ACTIVE) {
            RpgPlayerBridge.sendClientMessage(player,
                    Component.translatable("message.yichederrpg.world_boss_entry_unavailable"), true);
            return;
        }
        TeleportManager.saveLastOverworldPosition(player);
        player.getPersistentData().putBoolean(IN_ARENA_TAG, true);
        TeleportManager.teleportPlayerToDimension(player, arena,
                ARENA_ENTRY.getX() + 0.5D, ARENA_ENTRY.getY(), ARENA_ENTRY.getZ() + 0.5D);

    }

    private static void finishEvent(MinecraftServer server, boolean success) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }
        WorldBossEventSavedData data = WorldBossEventSavedData.get(overworld);
        if (!data.hasEvent()) {
            return;
        }
        data.beginSettlement(success);
        tickSettlement(server, overworld, data);
    }

    /** Save the loot+receipt before retiring event metadata. A stale event replay cannot award twice. */
    private static void tickSettlement(MinecraftServer server, ServerLevel overworld, WorldBossEventSavedData data) {
        if (settlementSave == null) {
            if (server.getTickCount() < nextSettlementSaveTick) return;
            if (data.settlementSuccess()) grantRewards(overworld, data);
            data.eventId().ifPresent(DungeonLootSavedData.get(overworld)::retireReceipts);
            UUID scope = data.eventId().orElseThrow();
            java.nio.file.Path worldRoot = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT);
            settlementSave = com.yichede.yichederrpg.platform.RpgSavedDataBridge.overworldStorage(overworld).scheduleSave().thenRunAsync(() -> {
                try {
                    com.yichede.yichederrpg.dungeon.SettlementDiskVerifier.requireClosedScope(worldRoot, DungeonLootSavedData.TYPE.id(), scope);
                } catch (java.io.IOException | RuntimeException failure) {
                    throw new java.util.concurrent.CompletionException(failure);
                }
            }, net.minecraft.util.Util.ioPool());
            return;
        }
        if (!settlementSave.isDone()) return;
        if (settlementSave.isCompletedExceptionally()) {
            YiCheDeRPG.LOGGER.error("[WorldBoss] Settlement did not reach disk; retaining event and retrying in 30 seconds");
            nextSettlementSaveTick = (long) server.getTickCount() + 600;
            data.setDirty(); DungeonLootSavedData.get(overworld).setDirty(); settlementSave = null; return;
        }
        settlementSave = null;
        broadcast(server, Component.translatable(data.settlementSuccess()
                ? "message.yichederrpg.world_boss_success" : "message.yichederrpg.world_boss_failed")
                .withStyle(data.settlementSuccess() ? ChatFormatting.GOLD : ChatFormatting.RED));

        ServerLevel arena = server.getLevel(ModDimensions.WORLD_BOSS_ARENA_LEVEL);
        if (arena != null) {
            for (ServerPlayer player : List.copyOf(arena.players())) {
                player.getPersistentData().remove(IN_ARENA_TAG);
                TeleportManager.returnDungeonPlayerToLastOverworldPosition(player);
            }
            clearArenaEntities(arena);
            releaseArenaTicket(arena);
        }
        data.entrancePos().ifPresent(pos -> removeEntrance(overworld, pos));
        data.eventId().ifPresent(com.yichede.yichederrpg.dungeon.BudgetedTerrainWork::cancel);
        queuedArena = null; preparedArena = null;
        data.clearEvent(overworld.getGameTime() + randomDelay(overworld, REPEAT_DELAY_MIN, REPEAT_DELAY_MAX));
        settlementSave = null;
        syncAllMarkers(overworld);
    }

    private static void grantRewards(ServerLevel overworld, WorldBossEventSavedData data) {
        DungeonLootSavedData loot = DungeonLootSavedData.get(overworld);
        UUID scope = data.eventId().orElseThrow();
        for (UUID id : data.participants()) {
            double damage = data.contribution(id);
            int seconds = data.participationSeconds(id);
            java.util.Random rewardRandom = new java.util.Random(scope.getMostSignificantBits() ^ scope.getLeastSignificantBits()
                    ^ id.getMostSignificantBits() ^ id.getLeastSignificantBits());
            List<ItemStack> rewards = new ArrayList<>();
            if (damage < 1.0D && seconds < 60) {
                continue;
            }
            double soloHealth = com.yichede.yichederrpg.boss.BossBalance.health(com.yichede.yichederrpg.boss.BossBalance.Profile.WORLD, data.bossLevel());
            double contributionScore = damage / Math.max(1.0D, soloHealth)
                    + seconds / (double) (20 * 60);
            int contributionTier = Math.clamp(1 + Mth.floor(contributionScore * 3.0D), 1, 4);
            rewards.add(new ItemStack(ModItems.WORLD_BOSS_MARK.get(), 1));
            if (rewardRandom.nextFloat() < 0.10F) {
                rewards.add(new ItemStack(ModItems.WORLD_BOSS_WEAPON_BILLET.get(), 1));
            }
            if (rewardRandom.nextFloat() < 0.15F) {
                rewards.add(new ItemStack(ModItems.WORLD_BOSS_ARMOR_SOUL.get(), 1));
            }
            rewards.add(new ItemStack(ModItems.SPIRIT_STONE_POWDER.get(),
                    4 + Math.min(8, data.bossLevel() / 50) + contributionTier * 2));
            rewards.add(new ItemStack(Items.EXPERIENCE_BOTTLE, 6 + contributionTier * 4));
            if (rewardRandom.nextFloat() < 0.12F + contributionTier * 0.06F) {
                rewards.add(new ItemStack(ModItems.HIGH_SPIRIT_STONE.get(), 1));
            }
            if (rewardRandom.nextFloat() < 0.06F + contributionTier * 0.04F) {
                rewards.add(new ItemStack(ModItems.RIFT_UNIDENTIFIED_ACCESSORY_BOX.get(), 1));
            }
            if (rewardRandom.nextFloat() < 0.03F + contributionTier * 0.03F) {
                rewards.add(new ItemStack(ModItems.SELECT_SKILL_BOOK.get(), 1));
            }
            loot.grantOnce(id, scope + "/world_boss", rewards);
        }
    }

    private static void trySpawn(ServerLevel level, WorldBossEventSavedData data, long now) {
        List<ServerPlayer> candidates = level.players().stream()
                .filter(player -> !player.isSpectator())
                .toList();
        if (candidates.isEmpty()) {
            return;
        }
        ServerPlayer anchor = candidates.get(level.getRandom().nextInt(candidates.size()));
        BlockPos entrance = findEntrance(level, anchor.blockPosition()).orElse(null);
        if (entrance == null) {
            data.scheduleNext(now + 5L * 60L * 20L);
            return;
        }
        spawnEvent(level, data, entrance, now);
    }

    private static void spawnEvent(ServerLevel level, WorldBossEventSavedData data, BlockPos entrance, long now) {
        placeEntrance(level, entrance);
        data.createEvent(entrance, now, DungeonLootSavedData.get(level).allocateReceiptScope());
        Component announcement = Component.literal("【封印碑現世】主世界座標 X: "
                + entrance.getX() + "、Y: " + entrance.getY() + "、Z: " + entrance.getZ()
                + " 出現界王分身封印石碑！").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        broadcast(level.getServer(), announcement);
        syncAllMarkers(level);
        YiCheDeRPG.LOGGER.info("[WorldBoss] Seal monument appeared at {}", entrance);
    }

    private static Optional<BlockPos> findEntrance(ServerLevel level, BlockPos anchor) {
        for (int attempt = 0; attempt < SPAWN_ATTEMPTS; attempt++) {
            double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
            int distance = SPAWN_MIN_DISTANCE + level.getRandom().nextInt(SPAWN_MAX_DISTANCE - SPAWN_MIN_DISTANCE + 1);
            int x = anchor.getX() + Mth.floor(Math.cos(angle) * distance);
            int z = anchor.getZ() + Mth.floor(Math.sin(angle) * distance);
            BlockPos horizontal = new BlockPos(x, 0, z);
            if (!level.getWorldBorder().isWithinBounds(horizontal)) {
                continue;
            }
            level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos center = new BlockPos(x, y, z);
            if (validEntranceTerrain(level, center)) {
                return Optional.of(center);
            }
        }
        return Optional.empty();
    }

    private static boolean validEntranceTerrain(ServerLevel level, BlockPos center) {
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (int dx = -3; dx <= 3; dx += 2) {
            for (int dz = -3; dz <= 3; dz += 2) {
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        center.getX() + dx, center.getZ() + dz);
                BlockPos support = new BlockPos(center.getX() + dx, y - 1, center.getZ() + dz);
                BlockState state = level.getBlockState(support);
                if (!state.getFluidState().isEmpty() || !state.isFaceSturdy(level, support, Direction.UP)) {
                    return false;
                }
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
            }
        }
        if (maxY - minY > 2) {
            return false;
        }
        for (BlockPos pos : entrancePlacements(center).keySet()) {
            BlockState state = level.getBlockState(pos);
            if ((!state.isAir() && !state.canBeReplaced()) || level.getBlockEntity(pos) != null) {
                return false;
            }
        }
        return true;
    }

    private static void placeEntrance(ServerLevel level, BlockPos center) {
        removeLegacyEntrance(level, center);
        entrancePlacements(center).forEach((pos, state) -> level.setBlock(pos, state, 3));
        Vec3 effect = Vec3.atCenterOf(entranceCorePos(center));
        level.sendParticles(ModParticles.RPG_RUNE_GLYPH.get(), effect.x, effect.y, effect.z,
                64, 2.8D, 1.8D, 2.8D, 0.04D);
        level.sendParticles(ModParticles.RPG_GOLDEN_SPARK.get(), effect.x, effect.y, effect.z,
                48, 2.2D, 2.2D, 2.2D, 0.05D);
        level.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.AMBIENT, 2.0F, 0.62F);
    }

    private static void ensureEntrance(ServerLevel level, BlockPos center) {
        removeLegacyEntrance(level, center);
        entrancePlacements(center).forEach((pos, state) -> {
            if (level.hasChunkAt(pos) && level.getBlockState(pos).isAir()) {
                level.setBlock(pos, state, 3);
            }
        });
    }

    private static void removeEntrance(ServerLevel level, BlockPos center) {
        level.getChunk(center.getX() >> 4, center.getZ() >> 4, ChunkStatus.FULL, true);
        entrancePlacements(center).forEach((pos, expected) -> {
            if (level.getBlockState(pos).equals(expected)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        });
        legacyEntrancePlacements(center).forEach((pos, expected) -> {
            if (level.getBlockState(pos).equals(expected)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        });
    }

    private static Map<BlockPos, BlockState> entrancePlacements(BlockPos center) {
        LinkedHashMap<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean inner = Math.abs(dx) <= 1 && dz == 0;
                blocks.put(center.offset(dx, 0, dz), inner
                        ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                        : Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState());
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            blocks.put(center.offset(dx, 1, 0), dx == 0
                    ? Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState()
                    : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        }
        for (int y = 2; y <= 4; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                BlockState state;
                if (dx == 0 && y == 3) {
                    state = ModBlocks.DUNGEON_EVENT_CORE.get().defaultBlockState();
                } else if ((dx == 0 && y == 2) || (Math.abs(dx) == 1 && y == 3)) {
                    state = Blocks.GILDED_BLACKSTONE.defaultBlockState();
                } else if (dx == 0) {
                    state = Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
                } else {
                    state = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                }
                blocks.put(center.offset(dx, y, 0), state);
            }
            blocks.put(center.offset(0, y, 1), Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        }
        for (int dx = -2; dx <= 2; dx++) {
            blocks.put(center.offset(dx, 5, 0), dx == 0
                    ? Blocks.GILDED_BLACKSTONE.defaultBlockState()
                    : Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState());
        }
        return blocks;
    }

    private static BlockPos entranceCorePos(BlockPos center) {
        return center.above(3);
    }

    private static void removeLegacyEntrance(ServerLevel level, BlockPos center) {
        Map<BlockPos, BlockState> replacement = entrancePlacements(center);
        legacyEntrancePlacements(center).forEach((pos, legacyState) -> {
            BlockState replacementState = replacement.get(pos);
            if ((replacementState == null || !replacementState.equals(legacyState))
                    && level.hasChunkAt(pos)
                    && level.getBlockState(pos).equals(legacyState)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        });
    }

    private static Map<BlockPos, BlockState> legacyEntrancePlacements(BlockPos center) {
        LinkedHashMap<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int distance = dx * dx + dz * dz;
                if (distance <= 10) {
                    BlockState state = Math.floorMod(dx * 7 + dz * 11, 5) == 0
                            ? Blocks.GILDED_BLACKSTONE.defaultBlockState()
                            : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                    blocks.put(center.offset(dx, 0, dz), state);
                }
            }
        }
        blocks.put(center.above(), ModBlocks.DUNGEON_EVENT_CORE.get().defaultBlockState());
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos base = center.relative(direction, 3).above();
            blocks.put(base, Blocks.CRYING_OBSIDIAN.defaultBlockState());
            blocks.put(base.above(), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
            blocks.put(base.above(2), Blocks.END_ROD.defaultBlockState());
        }
        return blocks;
    }

    private static void buildArena(MinecraftServer server) {
        ServerLevel level = server.getLevel(ModDimensions.WORLD_BOSS_ARENA_LEVEL);
        var data = WorldBossEventSavedData.get(server.overworld());
        UUID scope = data.eventId().orElse(null);
        if (level == null || scope == null || scope.equals(queuedArena) || scope.equals(preparedArena)) return;
        queuedArena = scope;
        clearArenaEntities(level);
        com.yichede.yichederrpg.dungeon.BudgetedTerrainWork.submit(scope, level,
                com.yichede.yichederrpg.dungeon.BudgetedTerrainWork.chunks(0, 0, ARENA_HALF),
                WorldBossEventManager::arenaPlan,
                () -> data.state() == WorldBossEventSavedData.State.ASSEMBLING && data.eventId().filter(scope::equals).isPresent(),
                () -> true, () -> { preparedArena = scope; queuedArena = null; },
                () -> { queuedArena = null; finishEvent(server, false); });
    }

    private static List<com.yichede.yichederrpg.dungeon.AncientCaveArenaLayout.Placement> arenaPlan() {
        List<com.yichede.yichederrpg.dungeon.AncientCaveArenaLayout.Placement> edits = new ArrayList<>();
        for (int x = -ARENA_HALF; x < ARENA_HALF; x++) {
            for (int z = -ARENA_HALF; z < ARENA_HALF; z++) {
                for (int depth = 0; depth < 3; depth++) {
                    BlockState floor = depth == 0 && Math.floorMod(x * 13 + z * 17, 11) == 0
                            ? Blocks.GILDED_BLACKSTONE.defaultBlockState()
                            : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                    edits.add(new com.yichede.yichederrpg.dungeon.AncientCaveArenaLayout.Placement(new BlockPos(x, ARENA_FLOOR_Y - depth, z), floor, 2));
                }
                for (int y = ARENA_FLOOR_Y + 1; y <= ARENA_FLOOR_Y + ARENA_WALL_HEIGHT; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    edits.add(new com.yichede.yichederrpg.dungeon.AncientCaveArenaLayout.Placement(pos, Blocks.AIR.defaultBlockState(), 2));
                }
            }
        }
        for (int x = -ARENA_HALF; x < ARENA_HALF; x++) {
            for (int y = ARENA_FLOOR_Y + 1; y <= ARENA_FLOOR_Y + ARENA_WALL_HEIGHT; y++) {
                BlockState wall = y % 4 == 0 ? Blocks.STAINED_GLASS.pick(DyeColor.LIGHT_BLUE).defaultBlockState()
                        : Blocks.TINTED_GLASS.defaultBlockState();
                edits.add(new com.yichede.yichederrpg.dungeon.AncientCaveArenaLayout.Placement(new BlockPos(x, y, -ARENA_HALF), wall, 2));
                edits.add(new com.yichede.yichederrpg.dungeon.AncientCaveArenaLayout.Placement(new BlockPos(x, y, ARENA_HALF - 1), wall, 2));
            }
        }
        for (int z = -ARENA_HALF; z < ARENA_HALF; z++) {
            for (int y = ARENA_FLOOR_Y + 1; y <= ARENA_FLOOR_Y + ARENA_WALL_HEIGHT; y++) {
                BlockState wall = y % 4 == 0 ? Blocks.STAINED_GLASS.pick(DyeColor.LIGHT_BLUE).defaultBlockState()
                        : Blocks.TINTED_GLASS.defaultBlockState();
                edits.add(new com.yichede.yichederrpg.dungeon.AncientCaveArenaLayout.Placement(new BlockPos(-ARENA_HALF, y, z), wall, 2));
                edits.add(new com.yichede.yichederrpg.dungeon.AncientCaveArenaLayout.Placement(new BlockPos(ARENA_HALF - 1, y, z), wall, 2));
            }
        }
        edits.add(new com.yichede.yichederrpg.dungeon.AncientCaveArenaLayout.Placement(ARENA_EXIT_CORE, ModBlocks.DUNGEON_EVENT_CORE.get().defaultBlockState(), 3));
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz <= 5) {
                    edits.add(new com.yichede.yichederrpg.dungeon.AncientCaveArenaLayout.Placement(ARENA_CENTER.offset(dx, 0, dz),
                            dx == 0 && dz == 0 ? Blocks.GILDED_BLACKSTONE.defaultBlockState()
                                    : Blocks.CHISELED_DEEPSLATE.defaultBlockState(), 2));
                }
            }
        }
        return edits;
    }

    private static void clearArenaEntities(ServerLevel level) {
        AABB bounds = new AABB(-ARENA_HALF - 8, level.getMinY(), -ARENA_HALF - 8,
                ARENA_HALF + 8, level.getMaxY(), ARENA_HALF + 8);
        for (Entity entity : level.getEntities((Entity) null, bounds,
                entity -> !(entity instanceof ServerPlayer))) {
            entity.discard();
        }
    }

    private static void keepArenaLoaded(ServerLevel arena) {
        ChunkPos centerChunk = ChunkPos.containing(ARENA_CENTER);
        arena.getChunkSource().addTicketWithRadius(
                TicketType.PORTAL, centerChunk, ARENA_CHUNK_TICKET_RADIUS);
        arena.getChunkAt(ARENA_CENTER);
    }

    private static void releaseArenaTicket(ServerLevel arena) {
        arena.getChunkSource().removeTicketWithRadius(
                TicketType.PORTAL, ChunkPos.containing(ARENA_CENTER), ARENA_CHUNK_TICKET_RADIUS);
    }

    private static WorldBossAvatarEntity findBoss(ServerLevel arena, WorldBossEventSavedData data) {
        Entity entity = data.bossId().map(arena::getEntity).orElse(null);
        if (entity instanceof WorldBossAvatarEntity boss) {
            return boss;
        }
        return arena.getEntitiesOfClass(WorldBossAvatarEntity.class,
                        new AABB(-ARENA_HALF, ARENA_FLOOR_Y - 8, -ARENA_HALF,
                                ARENA_HALF, ARENA_FLOOR_Y + 32, ARENA_HALF),
                        WorldBossAvatarEntity::isEventBoss)
                .stream().findFirst().orElse(null);
    }

    private static WorldBossAvatarEntity spawnEventBoss(ServerLevel arena, WorldBossEventSavedData data) {
        WorldBossAvatarEntity boss = ModEntities.WORLD_BOSS_AVATAR.get().create(arena, EntitySpawnReason.EVENT);
        if (boss == null) {
            return null;
        }
        boss.configureEventBoss(data.eventId().orElse(UUID.randomUUID()), data.bossLevel(), data.peakParticipants());
        boss.snapTo(BOSS_SPAWN.getX() + 0.5D, BOSS_SPAWN.getY(), BOSS_SPAWN.getZ() + 0.5D, 0.0F, 0.0F);
        if (!arena.addFreshEntity(boss)) {
            return null;
        }
        data.updateBossId(boss.getUUID());
        return boss;
    }

    private static List<ServerPlayer> activeArenaPlayers(ServerLevel arena) {
        return arena.players().stream()
                .filter(player -> !player.isSpectator())
                .toList();
    }

    private static int lockedBossLevel(List<ServerPlayer> players) {
        int average = players.stream()
                .sorted(Comparator.comparingInt(PlayerEffectiveLevel::totalGrowthLevel).reversed())
                .limit(3)
                .mapToInt(PlayerEffectiveLevel::totalGrowthLevel)
                .sum() / Math.max(1, Math.min(3, players.size()));
        return com.yichede.yichederrpg.boss.BossBalance.level(Math.clamp(average + 10, 1, RPGConfig.INSTANCE.maxPlayerLevel.get()));
    }

    private static boolean isProtectedEventBlock(ServerLevel level, BlockPos pos) {
        if (level.dimension().equals(ModDimensions.WORLD_BOSS_ARENA_LEVEL)) {
            return pos.getX() >= -ARENA_HALF && pos.getX() < ARENA_HALF
                    && pos.getZ() >= -ARENA_HALF && pos.getZ() < ARENA_HALF
                    && pos.getY() >= ARENA_FLOOR_Y - 2 && pos.getY() <= ARENA_FLOOR_Y + ARENA_WALL_HEIGHT;
        }
        if (!level.dimension().equals(Level.OVERWORLD)) {
            return false;
        }
        WorldBossEventSavedData data = WorldBossEventSavedData.get(level);
        BlockPos entrance = data.entrancePos().orElse(null);
        return entrance != null && entrancePlacements(entrance).containsKey(pos);
    }

    private static ServerPlayer extractPlayer(Entity entity) {
        if (entity instanceof ServerPlayer player) {
            return player;
        }
        if (entity instanceof Projectile projectile && projectile.getOwner() instanceof ServerPlayer player) {
            return player;
        }
        return null;
    }

    private static void syncAllMarkers(ServerLevel overworld) {
        overworld.players().forEach(WorldBossEventManager::syncPlayerMarker);
    }

    private static void broadcast(MinecraftServer server, Component message) {
        server.getPlayerList().broadcastSystemMessage(message, false);
    }

    private static long randomDelay(ServerLevel level, long min, long max) {
        int range = (int) Math.max(1L, max - min + 1L);
        return min + level.getRandom().nextInt(range);
    }
}
