package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.debug.RpgPerformance;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import com.yichede.yichederrpg.platform.TerrainChunkBridge;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class DungeonManager {
    private static final Random RANDOM = new Random();
    private static final int MAX_INSTANCES = 100;
    public static final int INSTANCE_RADIUS = DungeonTerrainLayout.RADIUS;
    public static final int INSTANCE_EDGE_GAP = DungeonTerrainLayout.EDGE_GAP;
    private static final int SPAWN_PLATFORM_Y = 80;
    static final int SPAWN_PLATFORM_RADIUS = 5;
    static final int SPAWN_STAIR_LENGTH = 10;
    private static final int END_OUTER_SEARCH_ATTEMPTS = 96;
    private static final int END_OUTER_LOCAL_SCAN_RADIUS = DungeonTerrainLayout.OUTER_SEARCH;
    private static final int END_OUTER_LOCAL_SCAN_STEP = 16;
    private static final int END_OUTER_MIN_SUPPORT_POINTS = 12;
    private static final int PRELOAD_CHUNKS_PER_TICK = 1;
    private static final int ENTRY_PRELOAD_CONCURRENCY = 4;
    static final int ENTRY_PREPARATION_WINDOW = 4;
    private static final int POOL_PRELOAD_CONCURRENCY = 2;
    private static final int PREP_BLOCKS_PER_TICK = 700;
    private static final int POOL_PREP_BLOCKS_PER_TICK = 180;
    private static final int TELEPORTS_PER_TICK = 1;
    private static int preparedSlotLimit() { return DungeonConfig.PREPARED_SLOTS.get(); }
    private static final int POOL_WORK_INTERVAL_TICKS = 3;
    private static final long POOL_FAST_TICK_NANOS = 22_000_000L;
    private static final long POOL_MAX_AVERAGE_TICK_NANOS = 35_000_000L;
    private static final Map<ResourceKey<Level>, Long> PENDING_DESTRUCTIONS = new ConcurrentHashMap<>();
    private static final Deque<DungeonPreparationJob> PENDING_ENTRIES = new ArrayDeque<>();
    private record PreloadKey(ServerLevel level, ChunkPos chunk) {}
    private static final Map<PreloadKey, CompletableFuture<?>> ACTIVE_PRELOADS = new HashMap<>();
    private static final Set<UUID> PLAYERS_IN_PENDING_ENTRY = ConcurrentHashMap.newKeySet();
    private static final EnumMap<DungeonType, Deque<PreparedDungeonSlot>> PREPARED_ENTRY_SLOTS = new EnumMap<>(DungeonType.class);
    private static final Map<ResourceKey<Level>, DungeonTerrainLayout> TERRAIN_LAYOUTS = new HashMap<>();
    private static final Map<ResourceKey<Level>, Long> TERRAIN_SEEDS = new HashMap<>();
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
    private static DungeonPreparationJob pendingPoolPreparation;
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
        PENDING_ENTRIES.clear();
        ACTIVE_PRELOADS.clear();
        PLAYERS_IN_PENDING_ENTRY.clear();
        PREPARED_ENTRY_SLOTS.clear();
        pendingPoolPreparation = null;
        nextPoolWorkTick = 0L;
        TERRAIN_SEEDS.clear();
        TERRAIN_LAYOUTS.clear();
        DragonBattle.clear();
        DungeonCapacity.clear();
    }

    public static void onServerStopping(MinecraftServer server) {
        TERRAIN_SEEDS.clear(); // Stop admission and pre-generation before saving/closing levels.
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
        Set<ResourceKey<Level>> owned = new HashSet<>(ModDimensions.legacyEndPoolLevels());
        for (DungeonType type : DungeonType.values()) owned.add(type.levelKey);
        for (ResourceKey<Level> key : owned) {
            try {
                DungeonTerrainStorage.clean(server.getWorldPath(LevelResource.ROOT),
                        YiCheDeRPG.MOD_ID, key.identifier().getPath());
                if ("startup".equals(phase) && !ModDimensions.isEndPoolDimension(key)) {
                    TERRAIN_LAYOUTS.remove(key);
                    TERRAIN_SEEDS.put(key, RANDOM.nextLong());
                }
            } catch (IOException | RuntimeException e) {
                TERRAIN_SEEDS.remove(key);
                YiCheDeRPG.LOGGER.error("[Dungeon] {} cleanup failed for {}; this dimension is unavailable until a successful restart cleanup.",
                        phase, key.identifier(), e);
            }
        }
    }

    private static boolean terrainAvailable(ResourceKey<Level> key) {
        return TERRAIN_SEEDS.containsKey(key);
    }

    /** The server constructor copies this value into both the noise and structure state. */
    public static LevelStem terrainStem(ResourceKey<Level> key,
            LevelStem original) {
        Long seed = TERRAIN_SEEDS.get(key);
        if (seed == null) return original;
        var generator = original.generator();
        if (generator instanceof DungeonChunkGenerator bounded) generator = bounded.forLevel();
        return new LevelStem(original.type(), generator, OptionalLong.of(seed));
    }

    private static boolean terrainReadyForEntry(ServerPlayer leader, DungeonType type) {
        String reason = DungeonCapacity.refusal();
        ServerLevel level = leader.level().getServer().getLevel(type.levelKey);
        if (level == null || !terrainAvailable(type.levelKey))
            reason = "message.yichederrpg.dungeon_world_unavailable";
        else if (reason == null && !hasPreparedSlot(type, level) && capacity(level).exhausted())
            reason = DungeonCapacity.FULL;
        if (reason != null) com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(leader, Component.translatable(reason), false);
        return reason == null;
    }

    private static boolean fits(ServerLevel level, int x, int z, int margin) {
        return level.getWorldBorder().isWithinBounds(x - margin, z - margin)
                && level.getWorldBorder().isWithinBounds(x + margin, z + margin);
    }

    private static boolean validSlot(PreparedDungeonSlot slot, ServerLevel level) {
        if (!slot.levelKey().equals(level.dimension())) return false;
        BlockPos p = slot.type() == DungeonType.END ? DragonArena.center(slot.spawnCenter()) : slot.spawnCenter();
        return fits(level, p.getX(), p.getZ(), INSTANCE_RADIUS);
    }

    private static boolean hasPreparedSlot(DungeonType type, ServerLevel level) {
        var slots = preparedSlots(type);
        slots.removeIf(slot -> !validSlot(slot, level)); // retired coordinates never return to the allocator
        return !slots.isEmpty();
    }

    private static DungeonTerrainLayout layout(ServerLevel level) {
        boolean outer = level.dimension().equals(ModDimensions.DUNGEON_END_OUTER_LEVEL);
        return TERRAIN_LAYOUTS.computeIfAbsent(level.dimension(),
                ignored -> new DungeonTerrainLayout(outer ? END_OUTER_LOCAL_SCAN_RADIUS : 0, outer));
    }
    private static DungeonTerrainLayout.Grid grid(ServerLevel level, DungeonTerrainLayout layout) {
        var border = level.getWorldBorder();
        return layout.grid(border.getMinX(), border.getMinZ(), border.getMaxX(), border.getMaxZ());
    }
    static DungeonTerrainLayout.Capacity capacity(ServerLevel level) {
        var layout = layout(level);
        return layout.capacity(grid(level, layout));
    }
    static List<String> capacityReport(MinecraftServer server, int dragonPage) {
        var lines = new ArrayList<String>();
        lines.add("[副本] " + DungeonCapacity.disk());
        for (DungeonType type : DungeonType.values()) {
            if (dragonPage > 0 && type != DungeonType.END) continue;
            var level = server.getLevel(type.levelKey);
            String name = type == DungeonType.END ? "終界龍巢 (end)" : type.id;
            if (level == null || !terrainAvailable(type.levelKey)) {
                lines.add(name + "｜未啟用，請檢查地圖清理及啟動日誌");
                continue;
            }
            long active = DungeonSavedData.get(level).getInstances().values().stream()
                    .filter(i -> i.levelKey().equals(type.levelKey.identifier().toString())).count();
            lines.add(name + "｜" + DungeonCapacity.coordinates(capacity(level)) + "｜已備 "
                    + preparedSlots(type).stream().filter(slot -> validSlot(slot, level)).count() + "｜已登記 " + active);
            if (dragonPage > 0) DragonBattle.describe(level, dragonPage, lines);
        }
        return List.copyOf(lines);
    }

    private static BlockPos reserveTerrain(ServerLevel level, boolean outer) {
        ResourceKey<Level> key = level.dimension();
        if (!terrainAvailable(key)) throw new IllegalStateException("Dungeon terrain did not pass startup cleanup: " + key.identifier());
        DungeonTerrainLayout layout = layout(level);
        var area = grid(level, layout);
        DungeonTerrainLayout.Center center = layout.reserve(area);
        for (var type : DungeonType.values()) if (type.levelKey.equals(key)) {
            DungeonCapacity.observe(type, layout.capacity(area));
            break;
        }
        int margin = INSTANCE_RADIUS + (outer ? END_OUTER_LOCAL_SCAN_RADIUS : 0);
        if (!fits(level, center.x(), center.z(), margin)) throw new DungeonTerrainLayout.Exhausted();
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

        ResourceKey<Level> levelKey = type.levelKey;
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
        PENDING_ENTRIES.addLast(new DungeonPreparationJob(uuid, type, levelKey, leader.getUUID(), new ArrayList<>(entryMembers), targetLevel, type.ticketItem, preparedSlot));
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
        if (!terrainReadyForEntry(leader, DungeonType.ANCIENT_CAVE) || dungeonLevel == null) {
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
        var session = DungeonSessionData.get((ServerLevel) player.level()).session(info.uuid());
        boolean extracting = session != null && session.getStringOr("state", "").equals("EXTRACTING");
        long deadline = extracting ? session.getLongOr("extractUntil", now)
                : info.createdTime() + DungeonRules.CHALLENGE_SECONDS * 1000L;
        int remainingSeconds = (int) Math.clamp((deadline - now + 999L) / 1000L, 0L, Integer.MAX_VALUE);
        int totalSeconds = extracting ? DungeonRules.extractionSeconds(info.typeId()) : DungeonRules.CHALLENGE_SECONDS;
        RpgNetworkBridge.sendToPlayer(player, new SyncDungeonTimerPacket(
                true, info.typeId(), remainingSeconds, totalSeconds,
                DungeonSessions.objectiveText((ServerLevel) player.level(), info.uuid())));
    }

    public static void clearDungeonTimer(ServerPlayer player) {
        RpgNetworkBridge.sendToPlayer(player, SyncDungeonTimerPacket.inactive());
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
        int count = registry.getInstances().size();
        for (var job : PENDING_ENTRIES) if (registry.instance(job.instanceId) == null) count++;
        return count;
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
        PreparedDungeonSlot first = slots.peekFirst();
        return first != null && first.levelKey().equals(levelKey) ? slots.pollFirst() : null;
    }


    private static int calculateTargetLevelFromList(List<ServerPlayer> players) {
        return players.stream().mapToInt(PlayerEffectiveLevel::forDungeonScaling).max().orElse(1);
    }

    private static BlockPos chooseEntry(ServerLevel level, DungeonType type) {
        BlockPos center = reserveTerrain(level, false);
        return type == DungeonType.END ? DragonArena.entry(center) : center;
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

    private static void syncDungeonEndDragonToPlayer(ServerLevel level, UUID instanceId, ServerPlayer player) {
        EnderDragon dragon = DragonBattle.boss(level, instanceId);
        if (dragon == null) return;
        RPGSystemAPI.getMonsterAPI().ifPresent(api -> {
            if (api.isRPGMonster(dragon))
                RpgNetworkBridge.sendToPlayer(player, new SyncMonsterDataPacket(dragon.getId(),
                        api.getRarity(dragon).ordinal(), api.getMonsterLevel(dragon)));
        });
    }

    public static void requestDestruction(ServerLevel level) {
        if (!ModDimensions.isDungeon(level)) return;
        if (DungeonSavedData.get(level).getInstances().values().stream().anyMatch(info -> info.levelKey().equals(level.dimension().identifier().toString())
                && DungeonSessionData.get(level).session(info.uuid()) != null)) return;
        PENDING_DESTRUCTIONS.put(level.dimension(), System.currentTimeMillis() + 5000);
    }

    static void tick(MinecraftServer server, TerrainTickBudget work) {
        DungeonCapacity.tick(server);
        ACTIVE_PRELOADS.values().removeIf(CompletableFuture::isDone);
        boolean hadEntries = !PENDING_ENTRIES.isEmpty();
        tickPendingDungeonEntries(server, work);
        if (server.getPlayerList().getPlayerCount() == 0 || !DungeonCapacity.prefetch()) {
            // Abandon unpublished preparation, without cancelling shared chunk futures or deleting blocks.
            pendingPoolPreparation = null;
        } else if (!hadEntries && PENDING_ENTRIES.isEmpty()) {
            tickDungeonEntryPool(server, work);
        }
        if (server.getTickCount() % 20 != 0) return;

        long now = System.currentTimeMillis();
        DungeonSavedData registry = DungeonSavedData.get(server.overworld());
        var sessions = DungeonSessionData.get(server.overworld());
        List<DungeonSavedData.InstanceInfo> expiredInstances = new ArrayList<>();
        for (DungeonSavedData.InstanceInfo info : registry.getInstances().values()) {
            // Extraction has one clock and one closer: DungeonSessions.tick, immediately after this tick.
            var session = sessions.session(info.uuid());
            if (session != null && session.getStringOr("state", "").equals("EXTRACTING")) continue;
            if (now >= info.createdTime() + DungeonRules.CHALLENGE_SECONDS * 1000L) {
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

                DungeonEventHandler.expireInstance(level, info);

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
                if (DungeonType.ANCIENT_CAVE.id.equals(info.typeId())) {
                    AncientCaveWorldEventManager.onInstanceFailedOrAbandoned(server, info.uuid());
                }
            }
        }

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
            if (e instanceof DungeonTerrainLayout.Exhausted) job.fail(server, true, DungeonCapacity.FULL);
            else {
                job.fail(server, true);
                YiCheDeRPG.LOGGER.error("[Dungeon] Failed while preparing dungeon {}", job.instanceId, e);
            }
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
                nextPoolWorkTick = now + 20; // all buffers full or unavailable
                return;
            }
            pendingPoolPreparation = new DungeonPreparationJob(target);
            YiCheDeRPG.LOGGER.debug("[Dungeon] Preparing cached {} dungeon entry slot in {}", target.type().id, target.levelKey().identifier());
        }

        try {
            if (pendingPoolPreparation.tick(server, work)) {
                pendingPoolPreparation = null;
            }
        } catch (DungeonTerrainLayout.Exhausted e) {
            pendingPoolPreparation = null; // The selector skips exhausted dimensions until capacity returns.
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
            ResourceKey<Level> levelKey = type.levelKey;
            ServerLevel level = server.getLevel(levelKey);
            if (level == null || !terrainAvailable(levelKey)) continue;
            hasPreparedSlot(type, level);
            if (preparedSlots(type).size() >= preparedSlotLimit() || !capacity(level).prefetch()) continue;
            poolTypeCursor = (index + 1) % POOLABLE_ENTRY_TYPES.size();
            return new PoolPreparationTarget(type, levelKey);
        }
        return null;
    }


    private interface DungeonPrepTask {
        boolean tick(MinecraftServer server, DungeonPreparationJob job, TerrainTickBudget work);
    }

    private record WindowAccess(ServerLevel level, TerrainTickBudget work) implements TerrainWindow.Access {
        @Override public CompletableFuture<?> request(ChunkPos p) { return requestPreload(level, p, work, false); }
        @Override public CompletableFuture<?> recover(ChunkPos p) { return requestPreload(level, p, work, true); }
        @Override public boolean loaded(ChunkPos p) { return level.getChunkSource().getChunkNow(p.x(), p.z()) != null; }
        @Override public void renew(ChunkPos p) {
            TerrainChunkBridge.renew(level, p);
            RpgPerformance.terrainRenewed();
        }
    }

    static boolean hasPreloadCapacity(int encounterRequests) {
        ACTIVE_PRELOADS.values().removeIf(CompletableFuture::isDone);
        return ACTIVE_PRELOADS.size() + encounterRequests < ENTRY_PRELOAD_CONCURRENCY;
    }

    private static CompletableFuture<?> requestPreload(ServerLevel level, ChunkPos chunk, TerrainTickBudget work, boolean onDemand) {
        ACTIVE_PRELOADS.values().removeIf(CompletableFuture::isDone);
        var key = new PreloadKey(level, chunk);
        var pending = ACTIVE_PRELOADS.get(key);
        if (pending != null) return pending;
        if (ACTIVE_PRELOADS.size() >= ENTRY_PRELOAD_CONCURRENCY
                || !work.requestPreparationChunk(ACTIVE_PRELOADS.size() + BudgetedTerrainWork.inFlight(), ENTRY_PRELOAD_CONCURRENCY))
            return null;
        CompletableFuture<?> future = TerrainChunkBridge.preload(level, chunk.x(), chunk.z());
        if (!future.isDone()) ACTIVE_PRELOADS.put(key, future);
        RpgPerformance.terrainRequest(onDemand);
        return future;
    }

    record BlockEdit(BlockPos pos, BlockState state, int flags) implements DungeonTemplate.Edit {
    }

    private record PreparedDungeonSlot(DungeonType type, ResourceKey<Level> levelKey, BlockPos spawnCenter) {
    }

    private record PoolPreparationTarget(DungeonType type, ResourceKey<Level> levelKey) {
    }

    private static int applyPreparationEdits(ServerLevel level, List<? extends DungeonTemplate.Edit> edits,
                                             int index, int budget, SampleChunk sample, TerrainTickBudget work) {
        return DungeonTemplate.applySlice(edits, index, budget, level::getBlockState, level::setBlock,
                (x, z) -> sample.ready(level, x, z, work));
    }

    private static final class PoolPublishSlotTask implements DungeonPrepTask {
        private boolean done;

        @Override
        public boolean tick(MinecraftServer server, DungeonPreparationJob job, TerrainTickBudget work) {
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
        private final PreparedDungeonSlot preparedSlot;
        private final boolean pool;
        private TerrainWindow window;
        private final Deque<DungeonPrepTask> tasks = new ArrayDeque<>();
        private BlockPos spawnCenter;
        private DragonArena arena;
        private boolean initialized;
        private boolean failed;
        private final long queuedAt = System.currentTimeMillis();
        private long lastStatus;

        private DungeonPreparationJob(UUID instanceId, DungeonType type, ResourceKey<Level> levelKey, UUID leaderId,
                List<UUID> memberIds, int targetLevel, Item ticketItem, PreparedDungeonSlot preparedSlot) {
            this.instanceId = instanceId;
            this.type = type;
            this.levelKey = levelKey;
            this.leaderId = leaderId;
            this.memberIds = memberIds;
            this.targetLevel = targetLevel;
            this.ticketItem = ticketItem;
            this.pool = false;
            this.preparedSlot = preparedSlot;
            this.spawnCenter = preparedSlot != null ? preparedSlot.spawnCenter() : null;
        }

        // Background jobs never enter PENDING_ENTRIES or own a session, roster, ticket or refund.
        private DungeonPreparationJob(PoolPreparationTarget target) {
            pool = true;
            type = target.type();
            levelKey = target.levelKey();
            memberIds = List.of();
            instanceId = leaderId = null;
            ticketItem = Items.AIR;
            targetLevel = 0;
            preparedSlot = null;
        }

        private int concurrency() {
            return pool ? POOL_PRELOAD_CONCURRENCY : ENTRY_PRELOAD_CONCURRENCY;
        }

        private boolean expired(MinecraftServer server) {
            return System.currentTimeMillis() - queuedAt > DungeonConfig.PREPARATION_SECONDS.get() * 1000L
                    || DungeonSessionData.get(server.overworld()).session(instanceId) == null
                    || memberIds.stream().noneMatch(id -> server.getPlayerList().getPlayer(id) != null);
        }

        private boolean tick(MinecraftServer server, TerrainTickBudget work) {
            if (pool && System.currentTimeMillis() - queuedAt > DungeonConfig.PREPARATION_SECONDS.get() * 1000L)
                throw new IllegalStateException("Cached dungeon preparation timed out");
            if (!pool && expired(server)) {
                fail(server, true); return true;
            }
            boolean paid = tasks.peekFirst() instanceof TeleportMembersTask teleport && teleport.charged;
            if (!pool && !paid && DungeonCapacity.refusal() != null) {
                fail(server, true, DungeonCapacity.refusal());
                return true;
            }
            if (!pool && !paid && System.currentTimeMillis() - lastStatus > 5000) {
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
                    buildPreparationTasks(level);
                } else if (type == DungeonType.END_OUTER) {
                    tasks.addLast(new EndOuterSpawnSelectionTask());
                } else {
                    spawnCenter = chooseEntry(level, type);
                    buildPreparationTasks(level);
                }
                initialized = true;
            }

            DungeonPrepTask task = tasks.peekFirst();
            if (task == null) {
                return true;
            }
            if (window != null && !(task instanceof PreloadChunksTask)
                    && !window.readyAfterPause(new WindowAccess(level, work), server.getTickCount(), concurrency())) return false;
            if (task.tick(server, this, work)) {
                if (failed) {
                    return true;
                }
                tasks.removeFirst();
            }
            return tasks.isEmpty();
        }

        private void buildPreparationTasks(ServerLevel level) {
            if (type == DungeonType.END_OUTER && level.getChunkSource().getGenerator() instanceof DungeonChunkGenerator generator) {
                generator.anchorIsland(spawnCenter.getX(), spawnCenter.getZ());
            }
            var entry = DungeonFootprints.entry(type, spawnCenter, preparedSlot != null);
            if (type == DungeonType.END) {
                BlockPos altar = DragonArena.center(spawnCenter);
                arena = DragonArena.at(level.getChunkSource().randomState().seed(), altar.getX(), altar.getZ());
                entry = DungeonFootprints.withDragon(entry, arena);
            }
            tasks.addLast(new PreloadChunksTask(entry));
            if (preparedSlot == null) {
                tasks.addLast(new BlockEditTask(createSpawnPlatformEdits(type, spawnCenter)));
                if (type == DungeonType.HERB_REALM) {
                    tasks.addLast(new BlockEditTask(createHerbRealmEdits(spawnCenter)));
                } else if (type == DungeonType.ANCIENT_CAVE) {
                    tasks.addLast(new BlockEditTask(createAncientCaveArenaEdits(spawnCenter)));
                }
            }
            if (pool) {
                tasks.addLast(new PoolPublishSlotTask());
                return;
            }
            if (type == DungeonType.HERB_REALM) tasks.addLast(new HerbRealmGatekeeperTask());
            tasks.addLast(new RegisterInstanceTask());
            if (type == DungeonType.END) tasks.addLast(new EndDragonTask());
            tasks.addLast(new TeleportMembersTask());
        }

        private void fail(MinecraftServer server, boolean refund) {
            fail(server, refund, null);
        }

        private void fail(MinecraftServer server, boolean refund, String reason) {
            if (failed) {
                return;
            }
            if (pool) throw new IllegalStateException("Cached dungeon preparation failed: " + type.id);
            failed = true;
            tasks.clear(); // Drop our references; shared vanilla chunk futures are allowed to settle normally.
            if (type == DungeonType.ANCIENT_CAVE) {
                AncientCaveWorldEventManager.onInstanceFailedOrAbandoned(server, instanceId);
            }
            if (refund) DungeonSessions.abort(server, instanceId, "PREPARATION_FAILED", true);
            for (UUID memberId : memberIds) {
                ServerPlayer member = server.getPlayerList().getPlayer(memberId);
                if (member != null) {
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(member,
                            reason == null ? Component.translatable("message.yichederrpg.dungeon_create_failed")
                                    : Component.translatable(reason), false);
                }
            }
        }
    }

    private static final class PreloadChunksTask implements DungeonPrepTask {
        private final DungeonFootprints.Plan plan;
        private TerrainWindow window;

        private PreloadChunksTask(DungeonFootprints.Plan plan) { this.plan = plan; }

        @Override
        public boolean tick(MinecraftServer server, DungeonPreparationJob job, TerrainTickBudget work) {
            ServerLevel level = server.getLevel(job.levelKey);
            if (level == null) {
                job.fail(server, true);
                return true;
            }
            if (window == null) job.window = window = new TerrainWindow(plan);
            var access = new WindowAccess(level, work);
            return window.advance(access, server.getTickCount(), job.concurrency());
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

            int before = index;
            index = applyPreparationEdits(level, edits, index,
                    work.claimPreparation(Math.min(edits.size() - index, job.pool ? POOL_PREP_BLOCKS_PER_TICK : PREP_BLOCKS_PER_TICK)), sample, work);
            job.window.advanced(index - before);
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
                    if (!supportScan.step(level, sample, work, job.concurrency())) return false;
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
                    if (attempt >= END_OUTER_SEARCH_ATTEMPTS || attempt > 0 &&
                            (capacity(level).exhausted() || job.pool && !capacity(level).prefetch())) {
                        job.spawnCenter = new BlockPos(baseX, SPAWN_PLATFORM_Y, baseZ);
                        YiCheDeRPG.LOGGER.warn("[Dungeon] Failed to find a natural outer end island spawn after {} staged attempts, using guarded fallback.", attempt);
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
            pending = requestPreload(level, new ChunkPos(cx, cz), work, true);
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
        private final TerrainWindow survey;
        private boolean started;

        private EndOuterSupportScan(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
            survey = new TerrainWindow(DungeonFootprints.outerSupport(x, z));
        }

        private boolean step(ServerLevel level, SampleChunk sample, TerrainTickBudget work, int concurrency) {
            if (done()) return true;
            var access = new WindowAccess(level, work);
            int now = level.getServer().getTickCount();
            if (!started) {
                if (!survey.advance(access, now, concurrency)) return false;
                started = true;
            } else if (!survey.readyAfterPause(access, now, concurrency)) return false;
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

    /** Actor activation is deferred until after session registration, before any ticket debit. */
    private static final class EndDragonTask implements DungeonPrepTask {
        private final SampleChunk sample = new SampleChunk();

        @Override
        public boolean tick(MinecraftServer server, DungeonPreparationJob job, TerrainTickBudget work) {
            ServerLevel level = server.getLevel(job.levelKey);
            if (level == null) { job.fail(server, true); return true; }
            var arena = job.arena;
            if (!sample.readyBox(level, job.spawnCenter, 1, work)
                    || !sample.readyBox(level, DragonArena.center(job.spawnCenter), 2, work)) return false;
            for (var spire : arena.spires())
                if (!sample.readyBox(level, spire.crystal(), 1, work)) return false;
            if (work.claimPreparation(64) != 64) return false;
            if (!DragonBattle.start(level, job.instanceId, arena, job.targetLevel)) job.fail(server, true);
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
                        job.arena == null ? job.spawnCenter.getX() : job.arena.x(),
                        job.arena == null ? job.spawnCenter.getZ() : job.arena.z(),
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
                if (preparedLevel != null && job.arena == null) {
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
                if (DungeonCapacity.refusal() != null) {
                    job.fail(server, true, DungeonCapacity.refusal()); return true;
                }
                var p = job.arena == null ? job.spawnCenter : DragonArena.center(job.spawnCenter);
                if (!fits(level, p.getX(), p.getZ(), INSTANCE_RADIUS)) {
                    job.fail(server, true, "message.yichederrpg.dungeon_outside_border"); return true;
                }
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
                    syncDungeonEndDragonToPlayer(level, job.instanceId, player);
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
                } else if (job.arena != null) {
                    DragonBattle.update(level, job.instanceId, DragonBattle.participants(level, job.instanceId));
                }
                return true;
            }
            return false;
        }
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

    private static void executeDestroy(ServerLevel level) {
        // Metadata only. Terrain/entities remain on disk until shutdown; vanilla unloads unneeded chunks.
        ResourceKey<Level> key = level.dimension();
        DungeonSavedData registry = DungeonSavedData.get(level);
        for (DungeonSavedData.InstanceInfo info : List.copyOf(registry.getInstances().values())) {
            if (info.levelKey().equals(key.identifier().toString()))
                DungeonEventHandler.expireInstance(level, info);
        }
    }
}
