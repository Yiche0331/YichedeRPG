package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dimension.TeleportManager;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import com.yichede.yichederrpg.network.packet.SyncMonsterDataPacket;
import com.yichede.yichederrpg.network.packet.dungeon.SyncDungeonTimerPacket;
import com.yichede.yichederrpg.party.PartyAPI;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.platform.RpgPlatform;
import com.yichede.yichederrpg.worldevent.AncientCaveWorldEventManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import com.yichede.yichederrpg.platform.TerrainChunkBridge;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.EndSpikeFeature;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class DungeonManager {
    private static final Random RANDOM = new Random();
    private static final int MAX_INSTANCES = 100;
    public static final int INSTANCE_RADIUS = DungeonTerrainLayout.RADIUS;
    public static final int INSTANCE_EDGE_GAP = DungeonTerrainLayout.EDGE_GAP;
    private static final int SPAWN_PLATFORM_Y = 80;
    private static final int END_SPAWN_PLATFORM_Y = 49;
    private static final int END_SPAWN_PLATFORM_X = 118;
    private static final int END_SPAWN_PLATFORM_Z = 0;
    static final int SPAWN_PLATFORM_RADIUS = 5;
    static final int SPAWN_STAIR_LENGTH = 10;
    private static final int END_DRAGON_SPAWN_Y = 128;
    private static final int END_MAIN_ISLAND_RADIUS = 122;
    private static final int END_MAIN_ISLAND_SURFACE_Y = 60;
    private static final int END_MAIN_ISLAND_SKIN_DEPTH = 5;
    private static final int END_MAIN_ISLAND_AIR_CLEAR_Y = 76;
    private static final int END_OUTER_SEARCH_ATTEMPTS = 96;
    private static final int END_OUTER_LOCAL_SCAN_RADIUS = 320;
    private static final int END_OUTER_LOCAL_SCAN_STEP = 16;
    private static final int END_OUTER_MIN_SUPPORT_POINTS = 12;
    private static final int PRELOAD_CHUNKS_PER_TICK = 1;
    private static final int ENTRY_PRELOAD_CONCURRENCY = 4;
    private static final int ENTRY_PREPARATION_WINDOW = 4;
    private static final int POOL_PRELOAD_CONCURRENCY = 2;
    private static final int PREP_BLOCKS_PER_TICK = 700;
    private static final int POOL_PREP_BLOCKS_PER_TICK = 180;
    private static final int TELEPORTS_PER_TICK = 1;
    private static int preparedSlotLimit() { return DungeonConfig.PREPARED_SLOTS.get(); }
    private static final int POOL_WORK_INTERVAL_TICKS = 3;
    private static final long POOL_FAST_TICK_NANOS = 22_000_000L;
    private static final long POOL_MAX_AVERAGE_TICK_NANOS = 35_000_000L;
    private static final int INSTANCE_TIMEOUT_SECONDS = 30 * 60;
    private static final long INSTANCE_TIMEOUT_MS = INSTANCE_TIMEOUT_SECONDS * 1000L;
    private static final long END_DRAGON_DEFEATED_GRACE_MS = 5L * 60L * 1000L;
    private static final Map<ResourceKey<Level>, Long> PENDING_DESTRUCTIONS = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Long> PENDING_END_COMPLETIONS = new ConcurrentHashMap<>();
    private static final Deque<DungeonPreparationJob> PENDING_ENTRIES = new ArrayDeque<>();
    private static final Set<CompletableFuture<?>> ACTIVE_PRELOADS = new HashSet<>();
    private static final Set<UUID> PLAYERS_IN_PENDING_ENTRY = ConcurrentHashMap.newKeySet();
    private static final EnumMap<DungeonType, Deque<PreparedDungeonSlot>> PREPARED_ENTRY_SLOTS = new EnumMap<>(DungeonType.class);
    private static final Map<ResourceKey<Level>, DungeonTerrainLayout> TERRAIN_LAYOUTS = new HashMap<>();
    private static final Set<ResourceKey<Level>> CLEAN_TERRAIN_LEVELS = new HashSet<>();
    private static final List<DungeonType> POOLABLE_ENTRY_TYPES = List.of(
            DungeonType.PLAINS,
            DungeonType.DESERT,
            DungeonType.ICE,
            DungeonType.NETHER,
            DungeonType.RIFT,
            DungeonType.HERB_REALM,
            DungeonType.ANCIENT_CAVE,
            DungeonType.END_OUTER,
            DungeonType.END
    );
    private static final List<int[]> END_OUTER_SCAN_OFFSETS = createEndOuterScanOffsets();
    private static final List<int[]> END_OUTER_SUPPORT_OFFSETS = createEndOuterSupportOffsets();
    private static DungeonPoolPreparationJob pendingPoolPreparation;
    private static int poolTypeCursor;
    private static long nextPoolWorkTick;

    public enum DungeonType {
        PLAINS("plains", ModDimensions.DUNGEON_PLAINS_LEVEL, ModDimensions.DUNGEON_PLAINS_TYPE, 20, Items.GOLD_INGOT),
        DESERT("desert", ModDimensions.DUNGEON_DESERT_LEVEL, ModDimensions.DUNGEON_DESERT_TYPE, 20, Items.GOLD_INGOT),
        ICE("ice", ModDimensions.DUNGEON_ICE_LEVEL, ModDimensions.DUNGEON_ICE_TYPE, 20, Items.GOLD_INGOT),
        NETHER("nether", ModDimensions.DUNGEON_NETHER_LEVEL, ModDimensions.DUNGEON_NETHER_TYPE, 50, Items.DIAMOND),
        END("end", ModDimensions.DUNGEON_END_LEVEL, ModDimensions.DUNGEON_END_TYPE, 100, Items.NETHERITE_INGOT),
        END_OUTER("end_outer", ModDimensions.DUNGEON_END_OUTER_LEVEL, ModDimensions.DUNGEON_END_OUTER_TYPE, 100, Items.ENDER_PEARL),
        RIFT("rift", ModDimensions.DUNGEON_RIFT_LEVEL, ModDimensions.DUNGEON_RIFT_TYPE, 50, Items.EMERALD),
        HERB_REALM("herb_realm", ModDimensions.DUNGEON_HERB_REALM_LEVEL, ModDimensions.DUNGEON_HERB_REALM_TYPE, 20, Items.EMERALD),
        ANCIENT_CAVE("ancient_cave", ModDimensions.DUNGEON_ANCIENT_CAVE_LEVEL, ModDimensions.DUNGEON_RIFT_TYPE, 1, Items.AIR);

        public final String id;
        public final ResourceKey<Level> levelKey;
        public final ResourceKey<DimensionType> typeKey;
        public final int minLevel;
        public final Item ticketItem;

        DungeonType(String id, ResourceKey<Level> levelKey, ResourceKey<DimensionType> typeKey, int minLevel, Item ticketItem) {
            this.id = id;
            this.levelKey = levelKey;
            this.typeKey = typeKey;
            this.minLevel = minLevel;
            this.ticketItem = ticketItem;
        }

        public static Optional<DungeonType> fromId(String id) {
            return Arrays.stream(values()).filter(t -> t.id.equalsIgnoreCase(id)).findFirst();
        }
    }

    public static void onServerAboutToStart(MinecraftServer server) {
        clearRuntime();
        cleanupDungeonDimensionFolders(server, "startup");
    }

    /** Drop references only. Never cancel shared chunk futures or touch save folders here. */
    static void clearRuntime() {
        PENDING_DESTRUCTIONS.clear();
        PENDING_END_COMPLETIONS.clear();
        PENDING_ENTRIES.clear();
        ACTIVE_PRELOADS.clear();
        PLAYERS_IN_PENDING_ENTRY.clear();
        PREPARED_ENTRY_SLOTS.clear();
        pendingPoolPreparation = null;
        nextPoolWorkTick = 0L;
        CLEAN_TERRAIN_LEVELS.clear();
        TERRAIN_LAYOUTS.clear();
    }

    public static void onServerStopping(MinecraftServer server) {
        CLEAN_TERRAIN_LEVELS.clear(); // Stop admission and pre-generation before saving/closing levels.
        for (DungeonPreparationJob job : PENDING_ENTRIES) {
            job.fail(server, true);
        }
        for (UUID id : DungeonSessionData.get(server.overworld()).allIds()) {
            boolean finished = DungeonSessionData.get(server.overworld()).session(id).getStringOr("state", "").equals("EXTRACTING");
            DungeonSessions.abort(server, id, "SERVER_STOPPING", !finished);
        }
        clearRuntime();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (ModDimensions.isDungeonDimension(player.level().dimension())) {
                TeleportManager.returnToOverworld(player, true);
            }
        }
        DungeonSavedData registry = DungeonSavedData.get(server.overworld());
        registry.clearInstances();
    }

    public static void onServerStopped(MinecraftServer server) {
        cleanupDungeonDimensionFolders(server, "shutdown");
    }

    private static void cleanupDungeonDimensionFolders(MinecraftServer server, String phase) {
        Set<ResourceKey<Level>> owned = new HashSet<>(ModDimensions.dungeonEndPoolLevels());
        for (DungeonType type : DungeonType.values()) owned.add(type.levelKey);
        for (ResourceKey<Level> key : owned) {
            try {
                DungeonTerrainStorage.clean(server.getWorldPath(LevelResource.ROOT),
                        YiCheDeRPG.MOD_ID, key.identifier().getPath());
                if ("startup".equals(phase)) {
                    TERRAIN_LAYOUTS.remove(key);
                    CLEAN_TERRAIN_LEVELS.add(key);
                }
            } catch (IOException | RuntimeException e) {
                CLEAN_TERRAIN_LEVELS.remove(key);
                YiCheDeRPG.LOGGER.error("[Dungeon] {} cleanup failed for {}; this dimension is unavailable until a successful restart cleanup.",
                        phase, key.identifier(), e);
            }
        }
    }

    private static boolean terrainAvailable(ResourceKey<Level> key) {
        return CLEAN_TERRAIN_LEVELS.contains(key);
    }

    private static boolean terrainReadyForEntry(ServerPlayer leader, DungeonType type) {
        boolean ready = type == DungeonType.END
                ? ModDimensions.dungeonEndPoolLevels().stream().anyMatch(DungeonManager::terrainAvailable)
                : terrainAvailable(type.levelKey);
        if (!ready) DungeonSessions.tell(leader, "副本地圖清理未完成，暫停入場；未扣除門票。請管理員檢查伺服器日誌並排除檔案占用或磁碟問題後重新開服。");
        return ready;
    }

    private static BlockPos reserveTerrain(ServerLevel level, boolean outer) {
        ResourceKey<Level> key = level.dimension();
        if (!terrainAvailable(key)) throw new IllegalStateException("Dungeon terrain did not pass startup cleanup: " + key.identifier());
        DungeonTerrainLayout.Center center = TERRAIN_LAYOUTS.computeIfAbsent(key,
                ignored -> new DungeonTerrainLayout(outer ? END_OUTER_LOCAL_SCAN_RADIUS : 0, outer)).reserve();
        int margin = INSTANCE_RADIUS + (outer ? END_OUTER_LOCAL_SCAN_RADIUS : 0);
        if (!level.getWorldBorder().isWithinBounds(new BlockPos(center.x() - margin, SPAWN_PLATFORM_Y, center.z() - margin))
                || !level.getWorldBorder().isWithinBounds(new BlockPos(center.x() + margin, SPAWN_PLATFORM_Y, center.z() + margin)))
            throw new IllegalStateException("No fresh dungeon slot inside the configured world border");
        return new BlockPos(center.x(), SPAWN_PLATFORM_Y, center.z());
    }

    public static void enterDungeon(ServerPlayer player, DungeonType type) {
        enterDungeon(player, type, 0, DungeonDifficulty.NORMAL);
    }

    public static void enterDungeon(ServerPlayer player, DungeonType type, int requestedLevel, DungeonDifficulty difficulty) {
        MinecraftServer server = player.level().getServer();
        if (server == null) return;
        if (type == DungeonType.ANCIENT_CAVE) return; // World-event authority only.
        if (!terrainReadyForEntry(player, type)) return;
        long now = server.getTickCount();
        if (now < player.getPersistentData().getLongOr("dungeon_request_after", 0L)) return;
        player.getPersistentData().putLong("dungeon_request_after", now + 20);

        DungeonSavedData registry = DungeonSavedData.get(server.overworld());
        
        // Remove registry entries whose dynamic dimensions are no longer loaded.
        cleanupStaleRegistryEntries(server, registry);
        
        if (activeOrPreparingInstanceCount(registry) >= MAX_INSTANCES) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dungeon_too_many_instances", activeOrPreparingInstanceCount(registry), MAX_INSTANCES), false);
            return;
        }

        var partyOpt = PartyAPI.rosterOf(server, player.getUUID());

        if (partyOpt.isPresent()) {
            var party = partyOpt.get();
            ServerPlayer leader = server.getPlayerList().getPlayer(party.leader());
            if (leader == null) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dungeon_leader_offline"), false);
                return;
            }
            if (!party.isLeader(player.getUUID())) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dungeon_only_leader_start"), false);
                return;
            }
            if (party.members().size() > 1) {
                int challenge = DungeonRules.challenge(requestedLevel, party.members().stream()
                        .map(server.getPlayerList()::getPlayer).filter(Objects::nonNull)
                        .mapToInt(p -> p.experienceLevel).max().orElse(type.minLevel), type.minLevel);
                if (!DungeonAdmission.check(leader, type, party.members(), challenge, null)) return;
                DungeonEntryInviteManager.start(server, leader, party, type, challenge, difficulty);
                return;
            }
        }

        enterDungeonWithConfirmedMembers(player, type, Set.of(player.getUUID()),
                DungeonRules.challenge(requestedLevel, player.experienceLevel, type.minLevel), difficulty);
    }

    public static void enterDungeonWithConfirmedMembers(ServerPlayer leader, DungeonType type, Set<UUID> confirmedMembers) {
        enterDungeonWithConfirmedMembers(leader, type, confirmedMembers, 0, DungeonDifficulty.NORMAL);
    }

    public static void enterDungeonWithConfirmedMembers(ServerPlayer leader, DungeonType type, Set<UUID> confirmedMembers,
                                                        int requestedLevel, DungeonDifficulty difficulty) {
        MinecraftServer server = leader.level().getServer();
        if (server == null) return;
        if (!terrainReadyForEntry(leader, type)) return;

        DungeonSavedData registry = DungeonSavedData.get(server.overworld());
        cleanupStaleRegistryEntries(server, registry);

        if (activeOrPreparingInstanceCount(registry) >= MAX_INSTANCES) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(leader, Component.translatable("message.yichederrpg.dungeon_too_many_instances", activeOrPreparingInstanceCount(registry), MAX_INSTANCES), false);
            return;
        }

        List<ServerPlayer> membersEntering = confirmedMembers.stream().map(server.getPlayerList()::getPlayer).filter(Objects::nonNull).toList();
        int targetLevel = DungeonRules.challenge(requestedLevel, calculateTargetLevelFromList(membersEntering), type.minLevel);
        if (!DungeonAdmission.check(leader, type, confirmedMembers, targetLevel, null)) return;
        int totalTickets = membersEntering.size();

        ResourceKey<Level> levelKey;
        if (type == DungeonType.END) {
            Optional<ResourceKey<Level>> endSlot = findAvailableEndPoolLevel(server, registry);
            if (endSlot.isEmpty()) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(leader, Component.translatable("message.yichederrpg.dungeon_end_pool_full"), false);
                return;
            }
            levelKey = endSlot.get();
        } else {
            levelKey = type.levelKey;
        }

        LinkedHashSet<UUID> entryMembers = new LinkedHashSet<>();
        entryMembers.add(leader.getUUID());
        for (ServerPlayer member : membersEntering) {
            entryMembers.add(member.getUUID());
        }
        for (UUID memberId : entryMembers) {
            if (PLAYERS_IN_PENDING_ENTRY.contains(memberId)) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(leader, Component.translatable("message.yichederrpg.dungeon_preparing"), false);
                return;
            }
        }

        ServerLevel dungeonLevel = server.getLevel(levelKey);
        if (dungeonLevel == null || !terrainAvailable(levelKey)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(leader, Component.translatable("message.yichederrpg.dungeon_create_failed"), false);
            return;
        }

        UUID uuid = DungeonLootSavedData.get(server.overworld()).allocateReceiptScope();
        DungeonSessionData.get(server.overworld()).create(uuid, leader.getUUID(), entryMembers, type.id, targetLevel, difficulty.getId());
        PreparedDungeonSlot preparedSlot = takePreparedSlot(type, levelKey);
        PLAYERS_IN_PENDING_ENTRY.addAll(entryMembers);
        PENDING_ENTRIES.addLast(new DungeonPreparationJob(uuid, type, levelKey, leader.getUUID(), new ArrayList<>(entryMembers), targetLevel, type.ticketItem, totalTickets, preparedSlot));
        for (UUID memberId : entryMembers) {
            ServerPlayer member = server.getPlayerList().getPlayer(memberId);
            if (member != null) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(member, Component.translatable("message.yichederrpg.dungeon_preparing"), true);
            }
        }
        YiCheDeRPG.LOGGER.info("[Dungeon] Queued {} instance {} for {} member(s){}", type.id, uuid, entryMembers.size(), preparedSlot != null ? " using prepared slot" : "");
    }

    public static Optional<UUID> enterAncientCaveEvent(ServerPlayer leader, Collection<UUID> entrantIds) {
        MinecraftServer server = leader.level().getServer();
        if (server == null) {
            return Optional.empty();
        }

        DungeonSavedData registry = DungeonSavedData.get(server.overworld());
        cleanupStaleRegistryEntries(server, registry);
        if (activeOrPreparingInstanceCount(registry) >= MAX_INSTANCES) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(leader,
                    Component.translatable("message.yichederrpg.dungeon_too_many_instances",
                            activeOrPreparingInstanceCount(registry), MAX_INSTANCES), false);
            return Optional.empty();
        }

        LinkedHashSet<UUID> members = new LinkedHashSet<>();
        members.add(leader.getUUID());
        members.addAll(entrantIds);
        List<ServerPlayer> onlineMembers = new ArrayList<>();
        for (UUID memberId : members) {
            ServerPlayer member = server.getPlayerList().getPlayer(memberId);
            if (member != null && member.level().dimension().equals(Level.OVERWORLD)) {
                onlineMembers.add(member);
            }
        }
        if (onlineMembers.isEmpty() || onlineMembers.stream().anyMatch(player -> PLAYERS_IN_PENDING_ENTRY.contains(player.getUUID()))) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(leader,
                    Component.translatable("message.yichederrpg.dungeon_preparing"), true);
            return Optional.empty();
        }

        ServerLevel dungeonLevel = server.getLevel(DungeonType.ANCIENT_CAVE.levelKey);
        if (dungeonLevel == null || !terrainAvailable(DungeonType.ANCIENT_CAVE.levelKey)) {
            return Optional.empty();
        }

        List<UUID> memberIds = onlineMembers.stream().map(ServerPlayer::getUUID).toList();
        int targetLevel = calculateTargetLevelFromList(onlineMembers);
        if (memberIds.size() > DungeonConfig.MAX_MEMBERS.get() || memberIds.stream().anyMatch(id -> DungeonSessionData.get(server.overworld()).instance(id) != null)) return Optional.empty();
        UUID instanceId = DungeonLootSavedData.get(server.overworld()).allocateReceiptScope();
        DungeonSessionData.get(server.overworld()).create(instanceId, leader.getUUID(), memberIds, DungeonType.ANCIENT_CAVE.id, targetLevel, "normal");
        PreparedDungeonSlot preparedSlot = takePreparedSlot(DungeonType.ANCIENT_CAVE,
                DungeonType.ANCIENT_CAVE.levelKey);
        PLAYERS_IN_PENDING_ENTRY.addAll(memberIds);
        PENDING_ENTRIES.addLast(new DungeonPreparationJob(
                instanceId,
                DungeonType.ANCIENT_CAVE,
                DungeonType.ANCIENT_CAVE.levelKey,
                leader.getUUID(),
                memberIds,
                targetLevel,
                Items.AIR,
                0,
                preparedSlot
        ));
        YiCheDeRPG.LOGGER.info("[WorldEvent] Queued ancient cave instance {} for {} player(s){}",
                instanceId, memberIds.size(), preparedSlot != null ? " using prepared slot" : "");
        return Optional.of(instanceId);
    }

    public static boolean joinAncientCaveInstance(ServerPlayer player, UUID instanceId) {
        MinecraftServer server = player.level().getServer();
        if (server == null || ModDimensions.isDungeon(player.level())) {
            return false;
        }
        DungeonSavedData.InstanceInfo info = DungeonSavedData.get(server.overworld()).getInstances().get(instanceId);
        if (info == null || !DungeonType.ANCIENT_CAVE.id.equals(info.typeId())) {
            return false;
        }
        ServerLevel level = server.getLevel(levelKey(info));
        if (level == null) {
            return false;
        }
        var sessions = DungeonSessionData.get(level);
        var session = sessions.session(instanceId);
        if (session == null || !session.getStringOr("state", "").equals("RUNNING")
                || session.getBooleanOr("combatStarted", false) || session.getIntOr("objectives", 0) > 0 || sessions.members(instanceId).size() >= DungeonConfig.MAX_MEMBERS.get()
                || sessions.instance(player.getUUID()) != null) return false;
        sessions.join(instanceId, player.getUUID());
        TeleportManager.teleportPlayerToDimension(player, level,
                info.centerX() + 0.5D, SPAWN_PLATFORM_Y + 1.1D, info.centerZ() + 0.5D);
        syncDungeonTimer(player, info);
        RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.RESISTANCE, 100, 255, false, false));
        RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 20, 0, false, false));
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                Component.translatable("message.yichederrpg.dungeon_entered_invulnerable"), false);
        return true;
    }

    public static ResourceKey<Level> levelKey(DungeonSavedData.InstanceInfo info) {
        return RpgPlatform.levelKeyFromId(info.levelKey());
    }

    public static void syncDungeonTimer(ServerPlayer player, DungeonSavedData.InstanceInfo info) {
        long now = System.currentTimeMillis();
        long deadline = instanceDeadlineMillis(info);
        var session = DungeonSessionData.get((ServerLevel) player.level()).session(info.uuid());
        if (session != null && session.getStringOr("state", "").equals("EXTRACTING")) deadline = Math.min(deadline, session.getLongOr("extractUntil", deadline));
        int remainingSeconds = (int) Math.max(0L, Math.min(Integer.MAX_VALUE,
                (deadline - now + 999L) / 1000L));
        int totalSeconds = INSTANCE_TIMEOUT_SECONDS;
        Long endCompletion = "end".equals(info.typeId()) ? PENDING_END_COMPLETIONS.get(levelKey(info)) : null;
        if (endCompletion != null && endCompletion <= info.createdTime() + INSTANCE_TIMEOUT_MS) {
            totalSeconds = (int) (END_DRAGON_DEFEATED_GRACE_MS / 1000L);
        }
        RpgNetworkBridge.sendToPlayer(player, new SyncDungeonTimerPacket(
                true, info.typeId(), remainingSeconds, totalSeconds,
                DungeonSessions.objectiveText((ServerLevel) player.level(), info.uuid())));
    }

    public static void clearDungeonTimer(ServerPlayer player) {
        RpgNetworkBridge.sendToPlayer(player, SyncDungeonTimerPacket.inactive());
    }

    public static void onInstanceReleased(DungeonSavedData.InstanceInfo info) {
        if ("end".equals(info.typeId())) PENDING_END_COMPLETIONS.remove(levelKey(info));
    }

    private static long instanceDeadlineMillis(DungeonSavedData.InstanceInfo info) {
        long deadline = info.createdTime() + INSTANCE_TIMEOUT_MS;
        if ("end".equals(info.typeId())) {
            Long completionDeadline = PENDING_END_COMPLETIONS.get(levelKey(info));
            if (completionDeadline != null) {
                deadline = Math.min(deadline, completionDeadline);
            }
        }
        return deadline;
    }

    private static void cleanupStaleRegistryEntries(MinecraftServer server, DungeonSavedData registry) {
        List<UUID> toRemove = new ArrayList<>();
        registry.getInstances().forEach((uuid, info) -> {
            ResourceKey<Level> key = RpgPlatform.levelKeyFromId(info.levelKey());
            if (server.getLevel(key) == null) {
                // Drop stale entries so missing dynamic levels do not block new instances.
                toRemove.add(uuid);
            }
        });
        toRemove.forEach(registry::removeInstance);
        if (!toRemove.isEmpty()) {
            YiCheDeRPG.LOGGER.info("[Dungeon] Removed {} stale dungeon instance registry entries", toRemove.size());
        }
    }


    private static int activeOrPreparingInstanceCount(DungeonSavedData registry) {
        return registry.getInstances().size() + PENDING_ENTRIES.size();
    }

    private static boolean isPoolableEntryType(DungeonType type) {
        return POOLABLE_ENTRY_TYPES.contains(type);
    }

    private static Deque<PreparedDungeonSlot> preparedSlots(DungeonType type) {
        return PREPARED_ENTRY_SLOTS.computeIfAbsent(type, ignored -> new ArrayDeque<>());
    }

    private static PreparedDungeonSlot takePreparedSlot(DungeonType type, ResourceKey<Level> levelKey) {
        if (!isPoolableEntryType(type)) {
            return null;
        }
        Deque<PreparedDungeonSlot> slots = preparedSlots(type);
        PreparedDungeonSlot slot = null;
        if (type == DungeonType.END) {
            for (Iterator<PreparedDungeonSlot> iterator = slots.iterator(); iterator.hasNext();) {
                PreparedDungeonSlot candidate = iterator.next();
                if (candidate.levelKey().equals(levelKey)) {
                    slot = candidate;
                    iterator.remove();
                    break;
                }
            }
        } else {
            slot = slots.pollFirst();
        }
        return slot;
    }


    private static int calculateTargetLevelFromList(List<ServerPlayer> players) {
        return players.stream().mapToInt(PlayerEffectiveLevel::forDungeonScaling).max().orElse(1);
    }

    private static Optional<ResourceKey<Level>> findAvailableEndPoolLevel(MinecraftServer server, DungeonSavedData registry) {
        Set<String> activeEndLevels = new HashSet<>();
        for (DungeonSavedData.InstanceInfo info : registry.getInstances().values()) {
            if ("end".equals(info.typeId())) {
                activeEndLevels.add(info.levelKey());
            }
        }

        for (PreparedDungeonSlot slot : preparedSlots(DungeonType.END)) {
            ResourceKey<Level> levelKey = slot.levelKey();
            if (!activeEndLevels.contains(levelKey.identifier().toString())
                    && PENDING_ENTRIES.stream().noneMatch(job -> job.levelKey.equals(levelKey))
                    && server.getLevel(levelKey) != null && terrainAvailable(levelKey)) {
                return Optional.of(levelKey);
            }
        }

        for (ResourceKey<Level> levelKey : ModDimensions.dungeonEndPoolLevels()) {
            if (activeEndLevels.contains(levelKey.identifier().toString())) {
                continue;
            }
            if (PENDING_ENTRIES.stream().anyMatch(job -> job.levelKey.equals(levelKey))) {
                continue;
            }
            if (pendingPoolPreparation != null && pendingPoolPreparation.levelKey.equals(levelKey)) {
                continue;
            }
            if (server.getLevel(levelKey) != null && terrainAvailable(levelKey)) {
                return Optional.of(levelKey);
            }
        }
        return Optional.empty();
    }

    private static BlockPos chooseInstanceCenter(ServerLevel level, DungeonType type) {
        // Vanilla dragon fight owns a fixed origin in each dedicated End pool level.
        if (type == DungeonType.END)
            return new BlockPos(END_SPAWN_PLATFORM_X, END_SPAWN_PLATFORM_Y, END_SPAWN_PLATFORM_Z);
        return reserveTerrain(level, false);
    }

    public static Optional<DungeonSavedData.InstanceInfo> findInstanceAt(ServerLevel level, BlockPos pos) {
        if (!ModDimensions.isDungeon(level)) return Optional.empty();
        String key = level.dimension().identifier().toString();
        DungeonSavedData registry = DungeonSavedData.get(level);
        DungeonSavedData.InstanceInfo nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (DungeonSavedData.InstanceInfo info : registry.nearby(key, pos.getX(), pos.getZ())) {
            if (!info.levelKey().equals(key)) continue;
            double dx = pos.getX() - info.centerX();
            double dz = pos.getZ() - info.centerZ();
            double distance = dx * dx + dz * dz;
            if (distance <= (INSTANCE_RADIUS + 128.0) * (INSTANCE_RADIUS + 128.0) && distance < nearestDistance) {
                nearest = info;
                nearestDistance = distance;
            }
        }
        return Optional.ofNullable(nearest);
    }

    private static void ensureDungeonEndDragon(ServerLevel level, BlockPos center, int targetLevel) {
        removeExistingEndDragons(level);

        EnderDragon dragon = createTrackedEndDragon(level, center);
        if (dragon == null) {
            return;
        }
        removeDuplicateEndDragons(level, dragon);

        int dragonLevel = com.yichede.yichederrpg.boss.BossBalance.level(targetLevel + 10);
        RPGSystemAPI.getMonsterAPI().ifPresent(api -> api.initializeMonster(dragon, dragonLevel, Rarity.LEGENDARY));
        SyncMonsterDataPacket packet = new SyncMonsterDataPacket(dragon.getId(), Rarity.LEGENDARY.ordinal(), dragonLevel);
        net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket mcPacket =
                new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(packet);
        level.players().forEach(player -> player.connection.send(mcPacket));
        YiCheDeRPG.LOGGER.info("[Dungeon] Spawned ender dragon for end dungeon at {}, {}", center.getX(), center.getZ());
    }

    private static EnderDragon createTrackedEndDragon(ServerLevel level, BlockPos center) {
        EnderDragonFight fight = level.getDragonFight();
        if (fight != null) {
            try {
                setEndFightField(fight, "needsStateScanning", false);
                setEndFightField(fight, "dragonKilled", false);
                setEndFightField(fight, "previouslyKilled", false);
                setEndFightField(fight, "dragonUUID", null);
                setEndFightField(fight, "ticksSinceDragonSeen", 0);
                setEndFightField(fight, "respawnStage", null);

                Method createNewDragon = EnderDragonFight.class.getDeclaredMethod("createNewDragon");
                createNewDragon.setAccessible(true);
                Object created = createNewDragon.invoke(fight);
                if (created instanceof EnderDragon dragon) {
                    return dragon;
                }
            } catch (Exception e) {
                YiCheDeRPG.LOGGER.warn("[Dungeon] Failed to create tracked end dragon through EndDragonFight, falling back", e);
            }
        }

        EnderDragon dragon = EntityTypes.ENDER_DRAGON.create(level, EntitySpawnReason.EVENT);
        if (dragon == null) {
            return null;
        }
        if (fight != null) {
            dragon.setDragonFight(fight);
        }
        dragon.setFightOrigin(new BlockPos(center.getX(), 0, center.getZ()));
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        dragon.snapTo(center.getX() + 0.5, END_DRAGON_SPAWN_Y, center.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        level.addFreshEntity(dragon);
        if (fight != null) {
            setEndFightField(fight, "dragonUUID", dragon.getUUID());
            setEndFightField(fight, "dragonKilled", false);
            setEndFightField(fight, "ticksSinceDragonSeen", 0);
        }
        return dragon;
    }

    private static void setEndFightField(EnderDragonFight fight, String name, Object value) {
        try {
            Field field = EnderDragonFight.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(fight, value);
        } catch (Exception e) {
            YiCheDeRPG.LOGGER.debug("[Dungeon] Failed to update EndDragonFight field {}", name, e);
        }
    }

    private static void removeExistingEndDragons(ServerLevel level) {
        List<EnderDragon> dragons = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof EnderDragon dragon) {
                dragons.add(dragon);
            }
        }
        dragons.forEach(Entity::discard);
    }

    private static void removeDuplicateEndDragons(ServerLevel level, EnderDragon keep) {
        List<EnderDragon> dragons = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof EnderDragon dragon && !dragon.isRemoved()) {
                dragons.add(dragon);
            }
        }
        for (EnderDragon dragon : dragons) {
            if (dragon != keep) {
                dragon.discard();
            }
        }
        EnderDragonFight fight = level.getDragonFight();
        if (fight != null && keep != null && !keep.isRemoved()) {
            keep.setDragonFight(fight);
            keep.setFightOrigin(new BlockPos(0, 0, 0));
            setEndFightField(fight, "dragonUUID", keep.getUUID());
            setEndFightField(fight, "dragonKilled", false);
            setEndFightField(fight, "previouslyKilled", false);
            setEndFightField(fight, "ticksSinceDragonSeen", 0);
            setEndFightField(fight, "needsStateScanning", false);
        }
    }

    private static void keepSingleEndDungeonDragon(ServerLevel level) {
        EnderDragon keep = null;
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof EnderDragon dragon && !dragon.isRemoved()) {
                if (keep == null || (RPGSystemAPI.getMonsterAPI().isPresent()
                        && RPGSystemAPI.getMonsterAPI().get().isRPGMonster(dragon)
                        && !RPGSystemAPI.getMonsterAPI().get().isRPGMonster(keep))) {
                    keep = dragon;
                }
            }
        }
        if (keep != null) {
            removeDuplicateEndDragons(level, keep);
        }
    }

    private static void syncDungeonEndDragonToPlayer(ServerLevel level, BlockPos center, ServerPlayer player) {
        AABB searchBox = AABB.ofSize(
                new Vec3(center.getX() + 0.5, END_DRAGON_SPAWN_Y, center.getZ() + 0.5),
                INSTANCE_RADIUS * 2.0,
                256.0,
                INSTANCE_RADIUS * 2.0
        );
        RPGSystemAPI.getMonsterAPI().ifPresent(api -> {
            for (EnderDragon dragon : level.getEntitiesOfClass(EnderDragon.class, searchBox, entity -> !entity.isRemoved())) {
                if (!api.isRPGMonster(dragon)) continue;
                player.connection.send(new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(
                        new SyncMonsterDataPacket(dragon.getId(), api.getRarity(dragon).ordinal(), api.getMonsterLevel(dragon))
                ));
            }
        });
    }

    public static void completeEndDungeon(ServerLevel level, String reason) {
        if (!ModDimensions.isEndPoolDimension(level.dimension()) && !level.dimension().equals(ModDimensions.DUNGEON_END_LEVEL)) {
            return;
        }

        PENDING_END_COMPLETIONS.remove(level.dimension());
        DungeonSavedData registry = DungeonSavedData.get(level);
        UUID toRemove = null;
        String levelKey = level.dimension().identifier().toString();
        for (DungeonSavedData.InstanceInfo info : registry.getInstances().values()) {
            if ("end".equals(info.typeId()) && info.levelKey().equals(levelKey)) {
                toRemove = info.uuid();
                break;
            }
        }
        if (toRemove != null) {
            registry.removeInstance(toRemove);
            clearEndArena(level);
            YiCheDeRPG.LOGGER.info("[Dungeon] End dungeon {} released: {}", level.dimension().identifier(), reason);
        }
    }

    public static void scheduleEndDungeonCompletionAfterDragonDeath(ServerLevel level) {
        if (!ModDimensions.isEndPoolDimension(level.dimension()) && !level.dimension().equals(ModDimensions.DUNGEON_END_LEVEL)) {
            return;
        }
        long completionTime = System.currentTimeMillis() + END_DRAGON_DEFEATED_GRACE_MS;
        PENDING_END_COMPLETIONS.put(level.dimension(), completionTime);
        DungeonSavedData registry = DungeonSavedData.get(level);
        DungeonSavedData.InstanceInfo info = registry.getInstances().values().stream()
                .filter(candidate -> "end".equals(candidate.typeId())
                        && candidate.levelKey().equals(level.dimension().identifier().toString()))
                .findFirst()
                .orElse(null);
        if (info != null) {
            DungeonCompletionReward.grantToInstancePlayers(level, info, "end_dragon");
            DungeonSessions.complete(level, info);
        }
        level.players().forEach(player -> {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                    Component.translatable("message.yichederrpg.dungeon_dragon_defeated_closing"),
                    false);
            if (info != null) {
                syncDungeonTimer(player, info);
            }
        });
        YiCheDeRPG.LOGGER.info("[Dungeon] End dungeon {} will close in 5 minutes", level.dimension().identifier());
    }

    private static void clearEndArena(ServerLevel level) {
        removeExistingEndDragons(level);
        AABB arenaBox = AABB.ofSize(new Vec3(0.5, 96.0, 0.5), INSTANCE_RADIUS * 2.0, 384.0, INSTANCE_RADIUS * 2.0);
        List<Entity> toRemove = new ArrayList<>();
        level.getEntities((Entity) null, arenaBox, entity -> !(entity instanceof ServerPlayer)).forEach(toRemove::add);
        toRemove.forEach(Entity::discard);
    }

    private static boolean isProtectedEndArenaBlock(BlockState state) {
        return state.is(Blocks.OBSIDIAN)
                || state.is(Blocks.BEDROCK)
                || state.is(Blocks.IRON_BARS);
    }

    public static void requestDestruction(ServerLevel level) {
        if (!ModDimensions.isDungeon(level)) return;
        if (DungeonSavedData.get(level).getInstances().values().stream().anyMatch(info -> info.levelKey().equals(level.dimension().identifier().toString())
                && DungeonSessionData.get(level).session(info.uuid()) != null)) return;
        PENDING_DESTRUCTIONS.put(level.dimension(), System.currentTimeMillis() + 5000);
    }

    static void tick(MinecraftServer server, TerrainTickBudget work) {
        ACTIVE_PRELOADS.removeIf(CompletableFuture::isDone);
        boolean hadEntries = !PENDING_ENTRIES.isEmpty();
        tickPendingDungeonEntries(server, work);
        if (server.getPlayerList().getPlayerCount() == 0) {
            // Abandon unpublished preparation, without cancelling shared chunk futures or deleting blocks.
            pendingPoolPreparation = null;
        } else if (!hadEntries && PENDING_ENTRIES.isEmpty()) {
            tickDungeonEntryPool(server, work);
        }
        if (server.getTickCount() % 20 != 0) return;

        long now = System.currentTimeMillis();
        DungeonSavedData registry = DungeonSavedData.get(server.overworld());
        List<DungeonSavedData.InstanceInfo> expiredInstances = new ArrayList<>();
        for (DungeonSavedData.InstanceInfo info : registry.getInstances().values()) {
            if (now >= instanceDeadlineMillis(info)) {
                expiredInstances.add(info);
            }
        }
        for (DungeonSavedData.InstanceInfo info : expiredInstances) {
            ResourceKey<Level> key = levelKey(info);
            ServerLevel level = server.getLevel(key);
            if (level != null) {
                List<ServerPlayer> players = level.players().stream()
                        .filter(player -> findInstanceAt(level, player.blockPosition())
                                .filter(found -> found.uuid().equals(info.uuid()))
                                .isPresent())
                        .toList();
                for (ServerPlayer player : players) {
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                            Component.translatable("message.yichederrpg.dungeon_time_expired"), false);
                    clearDungeonTimer(player);
                }

                if ("end".equals(info.typeId())) {
                    completeEndDungeon(level, "timeout");
                } else {
                    DungeonEventHandler.expireInstance(level, info);
                }

                for (ServerPlayer player : players) {
                    if (DungeonType.ANCIENT_CAVE.id.equals(info.typeId())) {
                        TeleportManager.returnDungeonPlayerToLastOverworldPosition(player);
                    } else {
                        TeleportManager.teleportToRPGHub(player);
                    }
                }
            } else {
                registry.removeInstance(info.uuid());
                DungeonEncounterManager.clearInstance(info.uuid());
                PENDING_END_COMPLETIONS.remove(key);
                if (DungeonType.ANCIENT_CAVE.id.equals(info.typeId())) {
                    AncientCaveWorldEventManager.onInstanceFailedOrAbandoned(server, info.uuid());
                }
            }
        }

        for (DungeonSavedData.InstanceInfo info : registry.getInstances().values()) {
            if (!"end".equals(info.typeId())) {
                continue;
            }
            ResourceKey<Level> key = RpgPlatform.levelKeyFromId(info.levelKey());
            ServerLevel level = server.getLevel(key);
            if (level != null && !level.players().isEmpty()) {
                keepSingleEndDungeonDragon(level);
            }
        }

        PENDING_END_COMPLETIONS.entrySet().removeIf(entry -> {
            if (now < entry.getValue()) {
                return false;
            }
            ServerLevel level = server.getLevel(entry.getKey());
            if (level != null) {
                for (ServerPlayer player : List.copyOf(level.players())) {
                    TeleportManager.teleportToRPGHub(player);
                }
                completeEndDungeon(level, "dragon defeated grace expired");
            }
            return true;
        });

        PENDING_DESTRUCTIONS.entrySet().removeIf(entry -> {
            if (now >= entry.getValue()) {
                ServerLevel level = server.getLevel(entry.getKey());
                if (level != null && level.players().isEmpty()) {
                    if (DungeonSavedData.get(level).getInstances().values().stream().anyMatch(info -> info.levelKey().equals(level.dimension().identifier().toString())
                            && DungeonSessionData.get(level).session(info.uuid()) != null)) return false;
                    executeDestroy(level);
                    return true;
                }
            }
            return false;
        });
    }

    private static void tickPendingDungeonEntries(MinecraftServer server, TerrainTickBudget work) {
        // Retire cancelled/offline/timed-out entries even when they are not at the queue head.
        for (Iterator<DungeonPreparationJob> it = PENDING_ENTRIES.iterator(); it.hasNext();) {
            DungeonPreparationJob pending = it.next();
            if (pending.expired(server)) {
                it.remove();
                PLAYERS_IN_PENDING_ENTRY.removeAll(pending.memberIds);
                pending.fail(server, true);
            }
        }
        DungeonPreparationJob job = PENDING_ENTRIES.peekFirst();
        if (job == null) {
            return;
        }

        try {
            if (job.tick(server, work)) {
                PENDING_ENTRIES.removeFirst();
                PLAYERS_IN_PENDING_ENTRY.removeAll(job.memberIds);
            } else {
                // One bounded quantum per tick; waiting on one team's chunks cannot starve others.
                PENDING_ENTRIES.removeFirst();
                rotatePreparationWindow(job);
            }
        } catch (Exception e) {
            PENDING_ENTRIES.removeFirst();
            PLAYERS_IN_PENDING_ENTRY.removeAll(job.memberIds);
            job.fail(server, true);
            YiCheDeRPG.LOGGER.error("[Dungeon] Failed while preparing dungeon {}", job.instanceId, e);
        }
    }

    private static void rotatePreparationWindow(DungeonPreparationJob current) {
        // Only the first four jobs are active. The rest remain queued, avoiding 100 partly loaded arenas.
        List<DungeonPreparationJob> next = new ArrayList<>(ENTRY_PREPARATION_WINDOW - 1);
        while (next.size() < ENTRY_PREPARATION_WINDOW - 1 && !PENDING_ENTRIES.isEmpty())
            next.add(PENDING_ENTRIES.removeFirst());
        PENDING_ENTRIES.addFirst(current);
        for (int i = next.size() - 1; i >= 0; i--) PENDING_ENTRIES.addFirst(next.get(i));
    }

    private static void tickDungeonEntryPool(MinecraftServer server, TerrainTickBudget work) {
        long now = server.getTickCount();
        long averageTickNanos = server.getAverageTickTimeNanos();
        if (now < nextPoolWorkTick || averageTickNanos > POOL_MAX_AVERAGE_TICK_NANOS) {
            return;
        }
        nextPoolWorkTick = now + (averageTickNanos <= POOL_FAST_TICK_NANOS ? 1 : POOL_WORK_INTERVAL_TICKS);

        if (pendingPoolPreparation == null) {
            PoolPreparationTarget target = findPoolTargetNeedingSlot(server);
            if (target == null) {
                return;
            }
            pendingPoolPreparation = new DungeonPoolPreparationJob(target.type(), target.levelKey());
            YiCheDeRPG.LOGGER.debug("[Dungeon] Preparing cached {} dungeon entry slot in {}", target.type().id, target.levelKey().identifier());
        }

        try {
            if (pendingPoolPreparation.tick(server, work)) {
                pendingPoolPreparation = null;
            }
        } catch (Exception e) {
            YiCheDeRPG.LOGGER.warn("[Dungeon] Failed while preparing cached dungeon entry slot", e);
            pendingPoolPreparation = null;
            nextPoolWorkTick = now + 20 * 30; // Do not retry a failed/exhausted allocator every tick.
        }
    }

    private static PoolPreparationTarget findPoolTargetNeedingSlot(MinecraftServer server) {
        for (int i = 0; i < POOLABLE_ENTRY_TYPES.size(); i++) {
            int index = (poolTypeCursor + i) % POOLABLE_ENTRY_TYPES.size();
            DungeonType type = POOLABLE_ENTRY_TYPES.get(index);
            if (preparedSlots(type).size() >= preparedSlotLimit()) {
                continue;
            }
            ResourceKey<Level> levelKey = type.levelKey;
            if (type == DungeonType.END) {
                levelKey = findEndPoolLevelNeedingPreparedSlot(server);
                if (levelKey == null) {
                    continue;
                }
            } else if (server.getLevel(levelKey) == null || !terrainAvailable(levelKey)) {
                continue;
            }
            poolTypeCursor = (index + 1) % POOLABLE_ENTRY_TYPES.size();
            return new PoolPreparationTarget(type, levelKey);
        }
        return null;
    }

    private static ResourceKey<Level> findEndPoolLevelNeedingPreparedSlot(MinecraftServer server) {
        DungeonSavedData registry = DungeonSavedData.get(server.overworld());
        Set<String> occupiedLevels = new HashSet<>();
        for (DungeonSavedData.InstanceInfo info : registry.getInstances().values()) {
            if ("end".equals(info.typeId())) {
                occupiedLevels.add(info.levelKey());
            }
        }
        for (DungeonPreparationJob job : PENDING_ENTRIES) {
            if (job.type == DungeonType.END) {
                occupiedLevels.add(job.levelKey.identifier().toString());
            }
        }
        for (PreparedDungeonSlot slot : preparedSlots(DungeonType.END)) {
            occupiedLevels.add(slot.levelKey().identifier().toString());
        }
        for (ResourceKey<Level> levelKey : ModDimensions.dungeonEndPoolLevels()) {
            if (!occupiedLevels.contains(levelKey.identifier().toString()) && server.getLevel(levelKey) != null && terrainAvailable(levelKey)) {
                return levelKey;
            }
        }
        return null;
    }

    private interface DungeonPrepTask {
        boolean tick(MinecraftServer server, DungeonPreparationJob job, TerrainTickBudget work);
    }

    private interface PoolPrepTask {
        boolean tick(MinecraftServer server, DungeonPoolPreparationJob job, TerrainTickBudget work);
    }

    private record ChunkCoord(int x, int z) {
    }

    static boolean hasPreloadCapacity(int encounterRequests) {
        ACTIVE_PRELOADS.removeIf(CompletableFuture::isDone);
        return ACTIVE_PRELOADS.size() + encounterRequests < ENTRY_PRELOAD_CONCURRENCY;
    }

    private static CompletableFuture<?> requestPreload(ServerLevel level, ChunkCoord chunk, TerrainTickBudget work) {
        ACTIVE_PRELOADS.removeIf(CompletableFuture::isDone);
        if (ACTIVE_PRELOADS.size() >= ENTRY_PRELOAD_CONCURRENCY
                || !work.requestPreparationChunk(ACTIVE_PRELOADS.size() + BudgetedTerrainWork.inFlight(), ENTRY_PRELOAD_CONCURRENCY))
            return null;
        CompletableFuture<?> future = TerrainChunkBridge.preload(level, chunk.x(), chunk.z());
        ACTIVE_PRELOADS.add(future);
        return future;
    }

    record BlockEdit(BlockPos pos, BlockState state, int flags) implements DungeonTemplate.Edit {
    }

    private record PreparedDungeonSlot(DungeonType type, ResourceKey<Level> levelKey, BlockPos spawnCenter) {
    }

    private record PoolPreparationTarget(DungeonType type, ResourceKey<Level> levelKey) {
    }

    private static final class DungeonPoolPreparationJob {
        private final long createdAt = System.currentTimeMillis();
        private final DungeonType type;
        private final ResourceKey<Level> levelKey;
        private final Deque<PoolPrepTask> tasks = new ArrayDeque<>();
        private BlockPos spawnCenter;
        private boolean initialized;

        private DungeonPoolPreparationJob(DungeonType type, ResourceKey<Level> levelKey) {
            this.type = type;
            this.levelKey = levelKey;
        }

        private boolean tick(MinecraftServer server, TerrainTickBudget work) {
            if (System.currentTimeMillis() - createdAt > DungeonConfig.PREPARATION_SECONDS.get() * 1000L)
                throw new IllegalStateException("Cached dungeon preparation timed out");
            ServerLevel level = server.getLevel(levelKey);
            if (level == null) {
                return true;
            }
            if (!initialized) {
                if (type == DungeonType.END_OUTER) {
                    tasks.addLast(new PoolEndOuterSpawnSelectionTask());
                } else {
                    spawnCenter = chooseInstanceCenter(level, type);
                    buildPreparationTasks(level);
                }
                initialized = true;
            }

            PoolPrepTask task = tasks.peekFirst();
            if (task == null) {
                return true;
            }
            if (task.tick(server, this, work)) {
                tasks.removeFirst();
            }
            return tasks.isEmpty();
        }

        private void buildPreparationTasks(ServerLevel level) {
            tasks.addLast(new PoolPreloadChunksTask(createSpawnPreloadChunks(type, spawnCenter)));
            if (type == DungeonType.END) {
                DungeonPreparationJob taskContext = createPoolTaskContext();
                tasks.addLast(new PoolDungeonPrepTaskAdapter(new ClearEndArenaTask(), taskContext));
                tasks.addLast(new PoolPreloadChunksTask(createEndArenaPreloadChunks()));
                tasks.addLast(new PoolDungeonPrepTaskAdapter(new EndMainIslandResetTask(), taskContext));
                for (EndSpikeFeature.EndSpike spike : EndSpikeFeature.getSpikesForLevel(level)) {
                    tasks.addLast(new PoolDungeonPrepTaskAdapter(new EndSpikeResetTask(spike), taskContext));
                }
            }
            tasks.addLast(new PoolBlockEditTask(createSpawnPlatformEdits(type, spawnCenter)));
            if (type == DungeonType.HERB_REALM) {
                tasks.addLast(new PoolBlockEditTask(createHerbRealmEdits(spawnCenter)));
            } else if (type == DungeonType.ANCIENT_CAVE) {
                tasks.addLast(new PoolBlockEditTask(createAncientCaveArenaEdits(spawnCenter)));
            }
            tasks.addLast(new PoolPublishSlotTask());
        }

        private DungeonPreparationJob createPoolTaskContext() {
            DungeonPreparationJob context = new DungeonPreparationJob(
                    UUID.randomUUID(), type, levelKey, UUID.randomUUID(), List.of(), 1, Items.AIR, 0, null);
            context.spawnCenter = spawnCenter;
            return context;
        }
    }

    private static final class PoolDungeonPrepTaskAdapter implements PoolPrepTask {
        private final DungeonPrepTask delegate;
        private final DungeonPreparationJob context;

        private PoolDungeonPrepTaskAdapter(DungeonPrepTask delegate, DungeonPreparationJob context) {
            this.delegate = delegate;
            this.context = context;
        }

        @Override
        public boolean tick(MinecraftServer server, DungeonPoolPreparationJob job, TerrainTickBudget work) {
            boolean done = delegate.tick(server, context, work);
            if (context.failed) {
                throw new IllegalStateException("Failed to prepare cached " + job.type.id + " dungeon slot");
            }
            return done;
        }
    }

    private static final class PoolPreloadChunksTask implements PoolPrepTask {
        private final List<ChunkCoord> chunks;
        private int index;
        private final Deque<CompletableFuture<?>> inFlight = new ArrayDeque<>();

        private PoolPreloadChunksTask(List<ChunkCoord> chunks) {
            this.chunks = chunks;
        }

        @Override
        public boolean tick(MinecraftServer server, DungeonPoolPreparationJob job, TerrainTickBudget work) {
            ServerLevel level = server.getLevel(job.levelKey);
            if (level == null) {
                return true;
            }

            for (Iterator<CompletableFuture<?>> iterator = inFlight.iterator(); iterator.hasNext();) {
                CompletableFuture<?> future = iterator.next();
                if (future.isDone()) {
                    checkLoaded(future);
                    iterator.remove();
                }
            }

            while (index < chunks.size() && inFlight.size() < POOL_PRELOAD_CONCURRENCY) {
                ChunkCoord chunk = chunks.get(index);
                CompletableFuture<?> future = requestPreload(level, chunk, work);
                if (future == null) break;
                inFlight.addLast(future);
                index++;
            }
            return index >= chunks.size() && inFlight.isEmpty();
        }
    }

    private static int applyPreparationEdits(ServerLevel level, List<? extends DungeonTemplate.Edit> edits,
                                             int index, int budget, SampleChunk sample, TerrainTickBudget work) {
        return DungeonTemplate.applySlice(edits, index, budget, level::getBlockState, level::setBlock,
                (x, z) -> sample.ready(level, x, z, work));
    }

    private static final class PoolBlockEditTask implements PoolPrepTask {
        private final List<? extends DungeonTemplate.Edit> edits;
        private final SampleChunk sample = new SampleChunk();
        private int index;

        private PoolBlockEditTask(List<? extends DungeonTemplate.Edit> edits) {
            this.edits = edits;
        }

        @Override
        public boolean tick(MinecraftServer server, DungeonPoolPreparationJob job, TerrainTickBudget work) {
            ServerLevel level = server.getLevel(job.levelKey);
            if (level == null) {
                return true;
            }

            index = applyPreparationEdits(level, edits, index,
                    work.claimPreparation(Math.min(edits.size() - index, POOL_PREP_BLOCKS_PER_TICK)), sample, work);
            return index >= edits.size();
        }
    }

    private static final class PoolEndOuterSpawnSelectionTask implements PoolPrepTask {
        private int attempt;
        private int offsetIndex;
        private int baseX;
        private int baseZ;
        private boolean hasAttempt;
        private EndOuterSupportScan supportScan;
        private final SampleChunk sample = new SampleChunk();

        @Override
        public boolean tick(MinecraftServer server, DungeonPoolPreparationJob job, TerrainTickBudget work) {
            ServerLevel level = server.getLevel(job.levelKey);
            if (level == null) {
                return true;
            }

            int chunkOps = 0;
            while (chunkOps < PRELOAD_CHUNKS_PER_TICK) {
                if (supportScan != null) {
                    if (!supportScan.step(level, sample, work)) return false;
                    chunkOps++;
                    if (supportScan.done()) {
                        if (supportScan.accepted()) {
                            job.spawnCenter = supportScan.spawn();
                            job.buildPreparationTasks(level);
                            return true;
                        }
                        supportScan = null;
                    }
                    continue;
                }

                if (!hasAttempt) {
                    if (attempt >= END_OUTER_SEARCH_ATTEMPTS) {
                        job.spawnCenter = new BlockPos(baseX, SPAWN_PLATFORM_Y, baseZ);
                        YiCheDeRPG.LOGGER.warn("[Dungeon] Failed to find a natural cached outer end island spawn after {} staged attempts, using guarded fallback.", END_OUTER_SEARCH_ATTEMPTS);
                        job.buildPreparationTasks(level);
                        return true;
                    }
                    BlockPos reserved = reserveTerrain(level, true);
                    baseX = reserved.getX();
                    baseZ = reserved.getZ();
                    offsetIndex = 0;
                    hasAttempt = true;
                    attempt++;
                }

                if (offsetIndex >= END_OUTER_SCAN_OFFSETS.size()) {
                    hasAttempt = false;
                    continue;
                }

                int[] offset = END_OUTER_SCAN_OFFSETS.get(offsetIndex);
                int x = baseX + offset[0];
                int z = baseZ + offset[1];
                if (!sample.ready(level, x, z, work)) return false;
                offsetIndex++;
                chunkOps++;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (isEndOuterSurfaceCandidate(level, x, y, z)) {
                    supportScan = new EndOuterSupportScan(x, y, z);
                }
            }
            return false;
        }
    }

    private static final class PoolPublishSlotTask implements PoolPrepTask {
        private boolean done;

        @Override
        public boolean tick(MinecraftServer server, DungeonPoolPreparationJob job, TerrainTickBudget work) {
            if (!done && preparedSlots(job.type).size() < preparedSlotLimit()) {
                preparedSlots(job.type).addLast(new PreparedDungeonSlot(job.type, job.levelKey, job.spawnCenter));
                YiCheDeRPG.LOGGER.info("[Dungeon] Cached {} dungeon entry slot at {}, {}", job.type.id, job.spawnCenter.getX(), job.spawnCenter.getZ());
                done = true;
            }
            return true;
        }
    }

    private static final class DungeonPreparationJob {
        private final UUID instanceId;
        private final DungeonType type;
        private final ResourceKey<Level> levelKey;
        private final UUID leaderId;
        private final List<UUID> memberIds;
        private final int targetLevel;
        private final Item ticketItem;
        private final int ticketCount;
        private final PreparedDungeonSlot preparedSlot;
        private final Deque<DungeonPrepTask> tasks = new ArrayDeque<>();
        private BlockPos spawnCenter;
        private boolean initialized;
        private boolean failed;
        private final long queuedAt = System.currentTimeMillis();
        private long lastStatus;

        private DungeonPreparationJob(UUID instanceId, DungeonType type, ResourceKey<Level> levelKey, UUID leaderId,
                List<UUID> memberIds, int targetLevel, Item ticketItem, int ticketCount, PreparedDungeonSlot preparedSlot) {
            this.instanceId = instanceId;
            this.type = type;
            this.levelKey = levelKey;
            this.leaderId = leaderId;
            this.memberIds = memberIds;
            this.targetLevel = targetLevel;
            this.ticketItem = ticketItem;
            this.ticketCount = ticketCount;
            this.preparedSlot = preparedSlot;
            this.spawnCenter = preparedSlot != null ? preparedSlot.spawnCenter() : null;
        }

        private boolean expired(MinecraftServer server) {
            return System.currentTimeMillis() - queuedAt > DungeonConfig.PREPARATION_SECONDS.get() * 1000L
                    || DungeonSessionData.get(server.overworld()).session(instanceId) == null
                    || memberIds.stream().noneMatch(id -> server.getPlayerList().getPlayer(id) != null);
        }

        private boolean tick(MinecraftServer server, TerrainTickBudget work) {
            if (expired(server)) {
                fail(server, true); return true;
            }
            if (System.currentTimeMillis() - lastStatus > 5000) {
                lastStatus = System.currentTimeMillis();
                for (UUID id : memberIds) {
                    ServerPlayer p = server.getPlayerList().getPlayer(id);
                    if (p != null) com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(p,
                            Component.literal("[副本] 準備場地中，尚未扣票；可用 /rpg dungeon cancel 取消。"), true);
                }
            }
            ServerLevel level = server.getLevel(levelKey);
            if (level == null) {
                fail(server, true);
                return true;
            }

            if (!initialized) {
                if (preparedSlot != null) {
                    spawnCenter = preparedSlot.spawnCenter();
                    tasks.addLast(new PreloadChunksTask(createPreparedEntryPreloadChunks(type, spawnCenter)));
                    if (type == DungeonType.HERB_REALM) {
                        tasks.addLast(new HerbRealmGatekeeperTask());
                    } else if (type == DungeonType.END) {
                        tasks.addLast(new EndDragonTask());
                    }
                    tasks.addLast(new RegisterInstanceTask());
                    tasks.addLast(new TeleportMembersTask());
                } else if (type == DungeonType.END_OUTER) {
                    tasks.addLast(new EndOuterSpawnSelectionTask());
                } else {
                    spawnCenter = chooseInstanceCenter(level, type);
                    buildPreparationTasks(level);
                }
                initialized = true;
            }

            DungeonPrepTask task = tasks.peekFirst();
            if (task == null) {
                return true;
            }
            if (task.tick(server, this, work)) {
                if (failed) {
                    return true;
                }
                tasks.removeFirst();
            }
            return tasks.isEmpty();
        }

        private void buildPreparationTasks(ServerLevel level) {
            tasks.addLast(new PreloadChunksTask(createSpawnPreloadChunks(type, spawnCenter)));
            if (type == DungeonType.END) {
                tasks.addLast(new ClearEndArenaTask());
                tasks.addLast(new PreloadChunksTask(createEndArenaPreloadChunks()));
                tasks.addLast(new EndMainIslandResetTask());
                for (EndSpikeFeature.EndSpike spike : EndSpikeFeature.getSpikesForLevel(level)) {
                    tasks.addLast(new EndSpikeResetTask(spike));
                }
                tasks.addLast(new BlockEditTask(createSpawnPlatformEdits(type, spawnCenter)));
                tasks.addLast(new EndDragonTask());
            } else {
                tasks.addLast(new BlockEditTask(createSpawnPlatformEdits(type, spawnCenter)));
                if (type == DungeonType.HERB_REALM) {
                    tasks.addLast(new BlockEditTask(createHerbRealmEdits(spawnCenter)));
                    tasks.addLast(new HerbRealmGatekeeperTask());
                } else if (type == DungeonType.ANCIENT_CAVE) {
                    tasks.addLast(new BlockEditTask(createAncientCaveArenaEdits(spawnCenter)));
                }
            }
            tasks.addLast(new RegisterInstanceTask());
            tasks.addLast(new TeleportMembersTask());
        }

        private void fail(MinecraftServer server, boolean refund) {
            if (failed) {
                return;
            }
            failed = true;
            tasks.clear(); // Drop our references; shared vanilla chunk futures are allowed to settle normally.
            if (type == DungeonType.ANCIENT_CAVE) {
                AncientCaveWorldEventManager.onInstanceFailedOrAbandoned(server, instanceId);
            }
            if (refund) DungeonSessions.abort(server, instanceId, "PREPARATION_FAILED", true);
            for (UUID memberId : memberIds) {
                ServerPlayer member = server.getPlayerList().getPlayer(memberId);
                if (member != null) {
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(member, Component.translatable("message.yichederrpg.dungeon_create_failed"), false);
                }
            }
        }
    }

    private static final class PreloadChunksTask implements DungeonPrepTask {
        private final List<ChunkCoord> chunks;
        private int index;
        private final Deque<CompletableFuture<?>> inFlight = new ArrayDeque<>();

        private PreloadChunksTask(List<ChunkCoord> chunks) {
            this.chunks = chunks;
        }

        @Override
        public boolean tick(MinecraftServer server, DungeonPreparationJob job, TerrainTickBudget work) {
            ServerLevel level = server.getLevel(job.levelKey);
            if (level == null) {
                job.fail(server, true);
                return true;
            }

            for (Iterator<CompletableFuture<?>> iterator = inFlight.iterator(); iterator.hasNext();) {
                CompletableFuture<?> future = iterator.next();
                if (future.isDone()) {
                    checkLoaded(future);
                    iterator.remove();
                }
            }

            while (index < chunks.size() && inFlight.size() < ENTRY_PRELOAD_CONCURRENCY) {
                ChunkCoord chunk = chunks.get(index);
                CompletableFuture<?> future = requestPreload(level, chunk, work);
                if (future == null) break;
                inFlight.addLast(future);
                index++;
            }
            return index >= chunks.size() && inFlight.isEmpty();
        }
    }

    private static final class BlockEditTask implements DungeonPrepTask {
        private final List<? extends DungeonTemplate.Edit> edits;
        private final SampleChunk sample = new SampleChunk();
        private int index;

        private BlockEditTask(List<? extends DungeonTemplate.Edit> edits) {
            this.edits = edits;
        }

        @Override
        public boolean tick(MinecraftServer server, DungeonPreparationJob job, TerrainTickBudget work) {
            ServerLevel level = server.getLevel(job.levelKey);
            if (level == null) {
                job.fail(server, true);
                return true;
            }

            index = applyPreparationEdits(level, edits, index,
                    work.claimPreparation(Math.min(edits.size() - index, PREP_BLOCKS_PER_TICK)), sample, work);
            return index >= edits.size();
        }
    }

    private static final class HerbRealmGatekeeperTask implements DungeonPrepTask {
        private final SampleChunk sample = new SampleChunk();
        private boolean done;

        @Override
        public boolean tick(MinecraftServer server, DungeonPreparationJob job, TerrainTickBudget work) {
            if (!done) {
                ServerLevel level = server.getLevel(job.levelKey);
                if (level == null) {
                    job.fail(server, true);
                    return true;
                }
                BlockPos arena = HerbRealmDungeon.arenaFloorCenter(job.spawnCenter);
                if (!sample.readyBox(level, arena, 2, work) || work.claimPreparation(125) != 125) return false;
                if (!HerbRealmDungeon.spawnGatekeeper(level, job.spawnCenter, job.targetLevel)) {
                    YiCheDeRPG.LOGGER.warn("[Dungeon] Failed to spawn herb realm gatekeeper for instance {}", job.instanceId);
                    job.fail(server, true);
                    return true;
                }
                done = true;
            }
            return true;
        }
    }

    private static final class EndOuterSpawnSelectionTask implements DungeonPrepTask {
        private int attempt;
        private int offsetIndex;
        private int baseX;
        private int baseZ;
        private boolean hasAttempt;
        private EndOuterSupportScan supportScan;
        private final SampleChunk sample = new SampleChunk();

        @Override
        public boolean tick(MinecraftServer server, DungeonPreparationJob job, TerrainTickBudget work) {
            ServerLevel level = server.getLevel(job.levelKey);
            if (level == null) {
                job.fail(server, true);
                return true;
            }

            int chunkOps = 0;
            while (chunkOps < PRELOAD_CHUNKS_PER_TICK) {
                if (supportScan != null) {
                    if (!supportScan.step(level, sample, work)) return false;
                    chunkOps++;
                    if (supportScan.done()) {
                        if (supportScan.accepted()) {
                            job.spawnCenter = supportScan.spawn();
                            job.buildPreparationTasks(level);
                            return true;
                        }
                        supportScan = null;
                    }
                    continue;
                }

                if (!hasAttempt) {
                    if (attempt >= END_OUTER_SEARCH_ATTEMPTS) {
                        job.spawnCenter = new BlockPos(baseX, SPAWN_PLATFORM_Y, baseZ);
                        YiCheDeRPG.LOGGER.warn("[Dungeon] Failed to find a natural outer end island spawn after {} staged attempts, using guarded fallback.", END_OUTER_SEARCH_ATTEMPTS);
                        job.buildPreparationTasks(level);
                        return true;
                    }
                    BlockPos reserved = reserveTerrain(level, true);
                    baseX = reserved.getX();
                    baseZ = reserved.getZ();
                    offsetIndex = 0;
                    hasAttempt = true;
                    attempt++;
                }

                if (offsetIndex >= END_OUTER_SCAN_OFFSETS.size()) {
                    hasAttempt = false;
                    continue;
                }

                int[] offset = END_OUTER_SCAN_OFFSETS.get(offsetIndex);
                int x = baseX + offset[0];
                int z = baseZ + offset[1];
                if (!sample.ready(level, x, z, work)) return false;
                offsetIndex++;
                chunkOps++;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (isEndOuterSurfaceCandidate(level, x, y, z)) {
                    supportScan = new EndOuterSupportScan(x, y, z);
                }
            }
            return false;
        }
    }

    /** One outstanding sample at most per job. Never advance a cursor until that chunk is available. */
    private static final class SampleChunk {
        private CompletableFuture<?> pending;
        private TerrainTickBudget lastTurn;
        private int lastX, lastZ;
        boolean readyBox(ServerLevel level, BlockPos center, int radius, TerrainTickBudget work) {
            int maxX = (center.getX() + radius) >> 4, maxZ = (center.getZ() + radius) >> 4;
            for (int cx = (center.getX() - radius) >> 4; cx <= maxX; cx++)
                for (int cz = (center.getZ() - radius) >> 4; cz <= maxZ; cz++)
                    if (!ready(level, cx << 4, cz << 4, work)) return false;
            return true;
        }
        boolean ready(ServerLevel level, int x, int z, TerrainTickBudget work) {
            int cx = x >> 4, cz = z >> 4;
            if (lastTurn == work && cx == lastX && cz == lastZ) return true;
            if (pending != null) {
                if (!pending.isDone()) return false;
                checkLoaded(pending);
                pending = null;
            }
            if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                lastTurn = work;
                lastX = cx;
                lastZ = cz;
                return true;
            }
            pending = requestPreload(level, new ChunkCoord(cx, cz), work);
            return false;
        }
    }

    private static void checkLoaded(CompletableFuture<?> future) {
        if (future.resultNow() instanceof net.minecraft.server.level.ChunkResult<?> result && !result.isSuccess())
            throw new IllegalStateException("Dungeon chunk preload failed: " + result.getError());
    }

    private static final class EndOuterSupportScan {
        private final int x;
        private final int y;
        private final int z;
        private int index;
        private int support;

        private EndOuterSupportScan(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        private boolean step(ServerLevel level, SampleChunk sample, TerrainTickBudget work) {
            if (done()) return true;
            int[] offset = END_OUTER_SUPPORT_OFFSETS.get(index);
            int sampleX = x + offset[0];
            int sampleZ = z + offset[1];
            if (!sample.ready(level, sampleX, sampleZ, work)) return false;
            index++;
            int sampleY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sampleX, sampleZ);
            if (Math.abs(sampleY - y) <= 10 && level.getBlockState(new BlockPos(sampleX, sampleY - 1, sampleZ)).is(Blocks.END_STONE)) {
                support++;
            }
            return true;
        }

        private boolean done() {
            return index >= END_OUTER_SUPPORT_OFFSETS.size();
        }

        private boolean accepted() {
            return support >= END_OUTER_MIN_SUPPORT_POINTS;
        }

        private BlockPos spawn() {
            return new BlockPos(x, y, z);
        }
    }

    private static final class ClearEndArenaTask implements DungeonPrepTask {
        private boolean done;

        @Override
        public boolean tick(MinecraftServer server, DungeonPreparationJob job, TerrainTickBudget work) {
            if (!done) {
                ServerLevel level = server.getLevel(job.levelKey);
                if (level == null) {
                    job.fail(server, true);
                    return true;
                }
                clearEndArena(level);
                done = true;
            }
            return true;
        }
    }

    private static final class EndMainIslandResetTask implements DungeonPrepTask {
        private final SampleChunk sample = new SampleChunk();
        private int x = -END_MAIN_ISLAND_RADIUS;
        private int z = -END_MAIN_ISLAND_RADIUS;
        private int y;
        private int surfaceY;
        private boolean columnReady;
        private boolean clearingAir;

        @Override
        public boolean tick(MinecraftServer server, DungeonPreparationJob job, TerrainTickBudget work) {
            ServerLevel level = server.getLevel(job.levelKey);
            if (level == null) {
                job.fail(server, true);
                return true;
            }

            int budget = work.claimPreparation(PREP_BLOCKS_PER_TICK);
            BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
            while (budget > 0 && x <= END_MAIN_ISLAND_RADIUS) {
                if (!columnReady) {
                    int distanceSqr = x * x + z * z;
                    if (distanceSqr > END_MAIN_ISLAND_RADIUS * END_MAIN_ISLAND_RADIUS) {
                        advanceColumn();
                        continue;
                    }
                    double normalized = Math.sqrt(distanceSqr) / END_MAIN_ISLAND_RADIUS;
                    surfaceY = END_MAIN_ISLAND_SURFACE_Y - (int) Math.round(normalized * normalized * 22.0);
                    y = surfaceY - END_MAIN_ISLAND_SKIN_DEPTH;
                    clearingAir = false;
                    columnReady = true;
                }

                if (!sample.ready(level, x, z, work)) return false;
                mutable.set(x, y, z);
                if (!clearingAir) {
                    if (!isProtectedEndArenaBlock(level.getBlockState(mutable))) {
                        level.setBlock(mutable, Blocks.END_STONE.defaultBlockState(), 2);
                    }
                    y++;
                    if (y > surfaceY) {
                        clearingAir = true;
                        y = surfaceY + 1;
                    }
                } else {
                    BlockState state = level.getBlockState(mutable);
                    if (!state.isAir() && !isProtectedEndArenaBlock(state)) {
                        level.setBlock(mutable, Blocks.AIR.defaultBlockState(), 2);
                    }
                    y++;
                    if (y > END_MAIN_ISLAND_AIR_CLEAR_Y) {
                        advanceColumn();
                    }
                }
                budget--;
            }
            return x > END_MAIN_ISLAND_RADIUS;
        }

        private void advanceColumn() {
            columnReady = false;
            z++;
            if (z > END_MAIN_ISLAND_RADIUS) {
                z = -END_MAIN_ISLAND_RADIUS;
                x++;
            }
        }
    }

    private static final class EndSpikeResetTask implements DungeonPrepTask {
        private final SampleChunk sample = new SampleChunk();
        private final EndSpikeFeature.EndSpike spike;
        private final int minX;
        private final int maxX;
        private final int minZ;
        private final int maxZ;
        private final int minY = DimensionType.MIN_Y;
        private final int maxY;
        private int x;
        private int y;
        private int z;
        private boolean blocksDone;
        private boolean crystalDone;
        private List<BlockEdit> cageEdits;
        private int cageIndex;

        private EndSpikeResetTask(EndSpikeFeature.EndSpike spike) {
            this.spike = spike;
            int radius = spike.getRadius();
            this.minX = spike.getCenterX() - radius;
            this.maxX = spike.getCenterX() + radius;
            this.minZ = spike.getCenterZ() - radius;
            this.maxZ = spike.getCenterZ() + radius;
            this.maxY = spike.getHeight() + 10;
            this.x = minX;
            this.y = minY;
            this.z = minZ;
        }

        @Override
        public boolean tick(MinecraftServer server, DungeonPreparationJob job, TerrainTickBudget work) {
            ServerLevel level = server.getLevel(job.levelKey);
            if (level == null) {
                job.fail(server, true);
                return true;
            }

            if (!blocksDone) {
                tickBlocks(level, work);
                return false;
            }
            if (!tickCage(level, work)) {
                return false;
            }
            if (!crystalDone) {
                if (!sample.ready(level, spike.getCenterX(), spike.getCenterZ(), work)) return false;
                if (work.claimPreparation(2) != 2) return false;
                spawnCrystal(level);
                crystalDone = true;
            }
            return true;
        }

        private void tickBlocks(ServerLevel level, TerrainTickBudget work) {
            int radius = spike.getRadius();
            int budget = work.claimPreparation(PREP_BLOCKS_PER_TICK);
            while (budget > 0 && x <= maxX) {
                if (!sample.ready(level, x, z, work)) return;
                BlockPos pos = new BlockPos(x, y, z);
                double dx = x - spike.getCenterX();
                double dz = z - spike.getCenterZ();
                if (dx * dx + dz * dz <= radius * radius + 1 && y < spike.getHeight()) {
                    level.setBlock(pos, Blocks.OBSIDIAN.defaultBlockState(), 2);
                } else if (y > END_SPAWN_PLATFORM_Y) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                }
                advance();
                budget--;
            }
            blocksDone = x > maxX;
        }

        private void advance() {
            y++;
            if (y > maxY) {
                y = minY;
                z++;
                if (z > maxZ) {
                    z = minZ;
                    x++;
                }
            }
        }

        private boolean tickCage(ServerLevel level, TerrainTickBudget work) {
            if (!spike.isGuarded()) {
                return true;
            }
            if (cageEdits == null) {
                cageEdits = createSpikeCageEdits(spike);
            }
            int allowance = work.claimPreparation(cageEdits.size() - cageIndex);
            int applied = 0;
            while (cageIndex < cageEdits.size() && applied < allowance) {
                BlockEdit edit = cageEdits.get(cageIndex);
                if (!sample.ready(level, edit.pos().getX(), edit.pos().getZ(), work)) return false;
                cageIndex++;
                level.setBlock(edit.pos(), edit.state(), edit.flags());
                applied++;
            }
            return cageIndex >= cageEdits.size();
        }

        private void spawnCrystal(ServerLevel level) {
            EndCrystal crystal = EntityTypes.END_CRYSTAL.create(level, EntitySpawnReason.EVENT);
            if (crystal != null) {
                crystal.setBeamTarget(null);
                crystal.setPermanentlyInvulnerable(false);
                crystal.snapTo(spike.getCenterX() + 0.5, spike.getHeight() + 1, spike.getCenterZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
                level.addFreshEntity(crystal);
                BlockPos crystalPos = crystal.blockPosition();
                level.setBlock(crystalPos.below(), Blocks.BEDROCK.defaultBlockState(), 2);
                level.setBlock(crystalPos, FireBlock.getState(level, crystalPos), 2);
            }
        }
    }

    private static final class EndDragonTask implements DungeonPrepTask {
        private final SampleChunk sample = new SampleChunk();
        private boolean done;

        @Override
        public boolean tick(MinecraftServer server, DungeonPreparationJob job, TerrainTickBudget work) {
            if (!done) {
                ServerLevel level = server.getLevel(job.levelKey);
                if (level == null) {
                    job.fail(server, true);
                    return true;
                }
                if (!sample.ready(level, 0, 0, work)
                        || !sample.ready(level, job.spawnCenter.getX(), job.spawnCenter.getZ(), work)) return false;
                ensureDungeonEndDragon(level, job.spawnCenter, job.targetLevel);
                if (level.getEntitiesOfClass(EnderDragon.class, new AABB(job.spawnCenter).inflate(INSTANCE_RADIUS, 512, INSTANCE_RADIUS)).isEmpty()) {
                    job.fail(server, true); return true;
                }
                done = true;
            }
            return true;
        }
    }

    private static final class RegisterInstanceTask implements DungeonPrepTask {
        private boolean done;

        @Override
        public boolean tick(MinecraftServer server, DungeonPreparationJob job, TerrainTickBudget work) {
            if (!done) {
                DungeonSavedData registry = DungeonSavedData.get(server.overworld());
                registry.addInstance(new DungeonSavedData.InstanceInfo(
                        job.instanceId,
                        job.type.id,
                        job.levelKey.identifier().toString(),
                        System.currentTimeMillis(),
                        job.spawnCenter.getX(),
                        job.spawnCenter.getZ(),
                        job.targetLevel,
                        0.0f,
                        false,
                        false
                ));
                var journal = DungeonSessionData.get(server.overworld());
                var session = journal.session(job.instanceId);
                if (session == null) { job.fail(server, true); return true; }
                session.putString("dimension", job.levelKey.identifier().toString());
                session.putInt("x", job.spawnCenter.getX()); session.putInt("y", job.spawnCenter.getY()); session.putInt("z", job.spawnCenter.getZ());
                DungeonSessionData.transition(session, DungeonLifecycle.READY); journal.setDirty();
                ServerLevel preparedLevel = server.getLevel(job.levelKey);
                var preparedInfo = registry.getInstances().get(job.instanceId);
                if (preparedLevel != null) {
                    var bounds = new AABB(job.spawnCenter).inflate(INSTANCE_RADIUS, 512, INSTANCE_RADIUS);
                    for (Mob mob : preparedLevel.getEntitiesOfClass(Mob.class, bounds)) DungeonSessionEvents.bind(mob, preparedLevel, preparedInfo);
                }
                YiCheDeRPG.LOGGER.info("[Dungeon] Prepared {} instance {} at {}, {}", job.type.id, job.instanceId, job.spawnCenter.getX(), job.spawnCenter.getZ());
                if (job.type == DungeonType.ANCIENT_CAVE) {
                    AncientCaveWorldEventManager.onInstancePrepared(server, job.instanceId);
                }
                done = true;
            }
            return true;
        }
    }

    private static final class TeleportMembersTask implements DungeonPrepTask {
        private final SampleChunk sample = new SampleChunk();
        private int index;
        private int skipped;
        private int teleported;
        private boolean charged;

        @Override
        public boolean tick(MinecraftServer server, DungeonPreparationJob job, TerrainTickBudget work) {
            ServerLevel level = server.getLevel(job.levelKey);
            if (level == null) {
                job.fail(server, true);
                return true;
            }

            var journal = DungeonSessionData.get(server.overworld());
            var session = journal.session(job.instanceId);
            if (session == null) { job.fail(server, true); return true; }
            if (!sample.readyBox(level, job.spawnCenter, 1, work)) return false;
            if (!charged) {
                ServerPlayer leader = server.getPlayerList().getPlayer(job.leaderId);
                if (leader == null || job.type != DungeonType.ANCIENT_CAVE
                        && !DungeonAdmission.check(leader, job.type, job.memberIds, job.targetLevel, job.instanceId)) {
                    job.fail(server, true); return true;
                }
                // No yielding between validation of ALL members and their individual debits.
                boolean debited = DungeonTicketTransaction.charge(job.memberIds,
                        id -> server.getPlayerList().getPlayer(id) != null && (job.ticketItem == Items.AIR || DungeonAdmission.hasTicket(server.getPlayerList().getPlayer(id), job.type)),
                        id -> {
                            DungeonAdmission.charge(server.getPlayerList().getPlayer(id), job.type);
                            if (job.ticketItem != Items.AIR) DungeonSessionData.add(session, "paid", id.toString());
                            journal.setDirty();
                        }, id -> DungeonSessions.refund(server, job.instanceId, id));
                if (!debited) { job.fail(server, true); return true; }
                charged = true; DungeonSessionData.transition(session, DungeonLifecycle.ENTERING); journal.setDirty();
            }

            int moved = 0;
            while (index < job.memberIds.size() && moved < TELEPORTS_PER_TICK) {
                UUID memberId = job.memberIds.get(index++);
                ServerPlayer player = server.getPlayerList().getPlayer(memberId);
                if (player == null || DungeonSessionData.has(session, "left", memberId.toString()) || !job.instanceId.equals(journal.instance(memberId))) {
                    skipped++;
                    DungeonSessions.refund(server, job.instanceId, memberId);
                    continue;
                }
                TeleportManager.teleportPlayerToDimension(player, level, job.spawnCenter.getX() + 0.5, job.spawnCenter.getY() + 1.1, job.spawnCenter.getZ() + 0.5);
                if (player.level() != level) { DungeonSessions.refund(server, job.instanceId, memberId); skipped++; continue; }
                DungeonSessionData.add(session, "arrived", memberId.toString()); journal.setDirty();
                DungeonSavedData.InstanceInfo info = DungeonSavedData.get(server.overworld())
                        .getInstances().get(job.instanceId);
                if (info != null) {
                    syncDungeonTimer(player, info);
                }
                if (job.type == DungeonType.END) {
                    syncDungeonEndDragonToPlayer(level, job.spawnCenter, player);
                }
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.RESISTANCE, 100, 255, false, false));
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 20, 0, false, false));
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dungeon_entered_invulnerable"), false);
                teleported++;
                moved++;
            }

            if (index >= job.memberIds.size()) {
                DungeonSessionData.transition(session, DungeonLifecycle.RUNNING);
                session.putLong("started", System.currentTimeMillis()); journal.setDirty();
                if (teleported <= 0) {
                    DungeonSessions.abort(server, job.instanceId, "NO_ARRIVALS", true);
                    DungeonSavedData.get(server.overworld()).removeInstance(job.instanceId);
                    if (job.type == DungeonType.ANCIENT_CAVE) {
                        AncientCaveWorldEventManager.onInstanceFailedOrAbandoned(server, job.instanceId);
                    }
                }
                return true;
            }
            return false;
        }
    }


    private static List<ChunkCoord> createSpawnPreloadChunks(DungeonType type, BlockPos center) {
        int reach = SPAWN_PLATFORM_RADIUS + SPAWN_STAIR_LENGTH + 8;
        int minX = center.getX() - reach;
        int maxX = center.getX() + reach;
        int minZ = center.getZ() - reach;
        int maxZ = center.getZ() + reach;
        if (type == DungeonType.END) {
            minX = center.getX() - SPAWN_PLATFORM_RADIUS - SPAWN_STAIR_LENGTH - 8;
            maxX = center.getX() + SPAWN_PLATFORM_RADIUS + 2;
            minZ = center.getZ() - SPAWN_PLATFORM_RADIUS - 4;
            maxZ = center.getZ() + SPAWN_PLATFORM_RADIUS + 4;
        } else if (type == DungeonType.HERB_REALM) {
            minX = center.getX() - 64;
            maxX = center.getX() + 64;
            minZ = center.getZ() - 16;
            maxZ = center.getZ() + 196;
        } else if (type == DungeonType.ANCIENT_CAVE) {
            minX = center.getX() - 24;
            maxX = center.getX() + 24;
            minZ = center.getZ() - 16;
            maxZ = center.getZ() + AncientCaveArenaLayout.EVENT_OFFSET_Z + 20;
        }
        return chunksInBlockBox(minX, minZ, maxX, maxZ);
    }

    private static List<ChunkCoord> createPreparedEntryPreloadChunks(DungeonType type, BlockPos center) {
        if (type == DungeonType.ANCIENT_CAVE) {
            return chunksInBlockBox(
                    center.getX() - 24,
                    center.getZ() - 16,
                    center.getX() + 24,
                    center.getZ() + AncientCaveArenaLayout.EVENT_OFFSET_Z + 20
            );
        }
        int centerChunkX = Math.floorDiv(center.getX(), 16);
        int centerChunkZ = Math.floorDiv(center.getZ(), 16);
        List<ChunkCoord> chunks = new ArrayList<>(9);
        chunks.add(new ChunkCoord(centerChunkX, centerChunkZ));
        for (int radius = 1; radius <= 1; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue;
                    }
                    chunks.add(new ChunkCoord(centerChunkX + dx, centerChunkZ + dz));
                }
            }
        }
        return chunks;
    }

    private static List<ChunkCoord> createEndArenaPreloadChunks() {
        int reach = END_MAIN_ISLAND_RADIUS + 24;
        return chunksInBlockBox(-reach, -reach, reach, reach);
    }

    private static List<ChunkCoord> chunksInBlockBox(int minX, int minZ, int maxX, int maxZ) {
        LinkedHashSet<ChunkCoord> chunks = new LinkedHashSet<>();
        for (int chunkX = Math.floorDiv(minX, 16); chunkX <= Math.floorDiv(maxX, 16); chunkX++) {
            for (int chunkZ = Math.floorDiv(minZ, 16); chunkZ <= Math.floorDiv(maxZ, 16); chunkZ++) {
                chunks.add(new ChunkCoord(chunkX, chunkZ));
            }
        }
        return new ArrayList<>(chunks);
    }

    private static List<int[]> createEndOuterScanOffsets() {
        List<int[]> offsets = new ArrayList<>();
        for (int radius = 0; radius <= END_OUTER_LOCAL_SCAN_RADIUS; radius += END_OUTER_LOCAL_SCAN_STEP) {
            for (int dx = -radius; dx <= radius; dx += END_OUTER_LOCAL_SCAN_STEP) {
                for (int dz = -radius; dz <= radius; dz += END_OUTER_LOCAL_SCAN_STEP) {
                    if (radius != 0 && Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue;
                    }
                    offsets.add(new int[]{dx, dz});
                }
            }
        }
        return offsets;
    }

    private static List<int[]> createEndOuterSupportOffsets() {
        List<int[]> offsets = new ArrayList<>();
        for (int dx = -8; dx <= 8; dx += 4) {
            for (int dz = -8; dz <= 8; dz += 4) {
                offsets.add(new int[]{dx, dz});
            }
        }
        return offsets;
    }

    private static boolean isEndOuterSurfaceCandidate(ServerLevel level, int x, int y, int z) {
        return y >= 48 && y <= 120 && level.getBlockState(new BlockPos(x, y - 1, z)).is(Blocks.END_STONE);
    }

    private static List<BlockEdit> createSpawnPlatformEdits(DungeonType type, BlockPos center) {
        return DungeonSpawnPlatformLayout.create(type, center);
    }

    private static List<AncientCaveArenaLayout.Placement> createAncientCaveArenaEdits(BlockPos spawnCenter) {
        BlockPos eventCenter = AncientCaveArenaLayout.centerForSpawn(spawnCenter);
        return AncientCaveArenaLayout.createPlacements(eventCenter);
    }

    private static List<HerbRealmDungeon.Edit> createHerbRealmEdits(BlockPos center) {
        return HerbRealmDungeon.createPreparationEdits(center, RANDOM);
    }

    private static List<BlockEdit> createSpikeCageEdits(EndSpikeFeature.EndSpike spike) {
        List<BlockEdit> edits = new ArrayList<>();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                for (int y = 0; y <= 3; y++) {
                    boolean edgeX = Math.abs(x) == 2;
                    boolean edgeZ = Math.abs(z) == 2;
                    boolean roof = y == 3;
                    if (edgeX || edgeZ || roof) {
                        BlockState bars = Blocks.IRON_BARS.defaultBlockState()
                                .setValue(IronBarsBlock.NORTH, (edgeX || roof) && z != -2)
                                .setValue(IronBarsBlock.SOUTH, (edgeX || roof) && z != 2)
                                .setValue(IronBarsBlock.WEST, (edgeZ || roof) && x != -2)
                                .setValue(IronBarsBlock.EAST, (edgeZ || roof) && x != 2);
                        edits.add(new BlockEdit(new BlockPos(spike.getCenterX() + x, spike.getHeight() + y, spike.getCenterZ() + z), bars, 2));
                    }
                }
            }
        }
        return edits;
    }

    private static void executeDestroy(ServerLevel level) {
        // Metadata only. Terrain/entities remain on disk until shutdown; vanilla unloads unneeded chunks.
        ResourceKey<Level> key = level.dimension();
        if (ModDimensions.isEndPoolDimension(key) || key.equals(ModDimensions.DUNGEON_END_LEVEL)) {
            completeEndDungeon(level, "empty");
            return;
        }
        DungeonSavedData registry = DungeonSavedData.get(level);
        for (DungeonSavedData.InstanceInfo info : List.copyOf(registry.getInstances().values())) {
            if (info.levelKey().equals(key.identifier().toString()))
                DungeonEventHandler.expireInstance(level, info);
        }
    }
}
