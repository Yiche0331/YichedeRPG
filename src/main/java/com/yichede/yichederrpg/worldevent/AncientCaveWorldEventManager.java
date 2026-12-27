package com.yichede.yichederrpg.worldevent;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.dimension.TeleportManager;
import com.yichede.yichederrpg.dungeon.DungeonEncounterManager;
import com.yichede.yichederrpg.dungeon.DungeonManager;
import com.yichede.yichederrpg.dungeon.DungeonSavedData;
import com.yichede.yichederrpg.network.packet.dungeon.SyncDungeonEventMarkersPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AncientCaveWorldEventManager {
    private static final int SPAWN_MIN_DISTANCE = 176;
    private static final int SPAWN_MAX_DISTANCE = 320;
    private static final int SPAWN_ATTEMPTS = 28;
    private static final int ENTRANCE_PARTY_RADIUS = 12;
    private static final long INITIAL_DELAY_MIN = 20L * 60L * 20L;
    private static final long INITIAL_DELAY_MAX = 40L * 60L * 20L;
    private static final long REPEAT_DELAY_MIN = 60L * 60L * 20L;
    private static final long REPEAT_DELAY_MAX = 120L * 60L * 20L;
    private static final long UNUSED_EVENT_LIFETIME = 90L * 60L * 20L;
    private static final long PREPARATION_TIMEOUT = 5L * 60L * 20L;
    private static final long COMPLETION_RETURN_DELAY = 5L * 20L;
    private static final long MAX_WILDERNESS_INHABITED_TICKS = 10L * 60L * 20L;
    private static final int MARKER_COLOR = 0xA970FF;
    private static final Map<UUID, Long> COMPLETION_RETURN_TICKS = new ConcurrentHashMap<>();

    private AncientCaveWorldEventManager() {
    }

    public static void onServerAboutToStart(MinecraftServer server) {
        COMPLETION_RETURN_TICKS.clear();
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }
        AncientCaveWorldEventSavedData data = AncientCaveWorldEventSavedData.get(overworld);
        data.instanceId().ifPresent(instanceId -> {
            DungeonEncounterManager.clearInstance(instanceId);
            DungeonSavedData.get(overworld).removeInstance(instanceId);
        });
        if (data.state() == AncientCaveWorldEventSavedData.State.COMPLETING && data.hasEvent()) {
            data.entrancePos().ifPresent(pos -> removeEntrance(overworld, pos));
            data.clearEvent(overworld.getGameTime() + randomDelay(overworld, REPEAT_DELAY_MIN, REPEAT_DELAY_MAX));
        } else if (data.state() != AncientCaveWorldEventSavedData.State.AVAILABLE) {
            data.resetAvailable(overworld.getGameTime());
        }
    }

    public static void onServerStopping() {
        COMPLETION_RETURN_TICKS.clear();
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }

        long now = overworld.getGameTime();
        AncientCaveWorldEventSavedData data = AncientCaveWorldEventSavedData.get(overworld);
        tickCompletedInstances(server, overworld, data);

        if (!data.hasEvent()) {
            if (data.nextEventGameTime() <= 0L) {
                data.scheduleNext(now + randomDelay(overworld, INITIAL_DELAY_MIN, INITIAL_DELAY_MAX));
                return;
            }
            if (now >= data.nextEventGameTime()) {
                trySpawnEvent(overworld, data, now);
            }
            return;
        }

        if (data.state() == AncientCaveWorldEventSavedData.State.AVAILABLE
                && now - data.createdGameTime() >= UNUSED_EVENT_LIFETIME) {
            data.entrancePos().ifPresent(pos -> removeEntrance(overworld, pos));
            data.clearEvent(now + randomDelay(overworld, REPEAT_DELAY_MIN, REPEAT_DELAY_MAX));
            syncAllOverworldPlayers(overworld, data);
            return;
        }

        if (data.state() == AncientCaveWorldEventSavedData.State.PREPARING
                && now - data.stateChangedGameTime() >= PREPARATION_TIMEOUT) {
            data.resetAvailable(now);
        }

        if (server.getTickCount() % 100 == 0) {
            data.entrancePos().ifPresent(pos -> ensureEntranceCore(overworld, pos));
            syncAllOverworldPlayers(overworld, data);
        }
    }

    public static boolean onEntranceUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!level.dimension().equals(Level.OVERWORLD)) {
            return false;
        }
        AncientCaveWorldEventSavedData data = AncientCaveWorldEventSavedData.get(level);
        BlockPos entrance = data.entrancePos().orElse(null);
        if (entrance == null || !entrance.above().equals(pos)) {
            return false;
        }

        if (data.state() == AncientCaveWorldEventSavedData.State.COMPLETING) {
            send(player, Component.translatable("message.yichederrpg.ancient_cave_entrance_closing"), true);
            return true;
        }
        if (data.state() == AncientCaveWorldEventSavedData.State.PREPARING) {
            send(player, Component.translatable("message.yichederrpg.ancient_cave_preparing"), true);
            return true;
        }
        if (data.state() == AncientCaveWorldEventSavedData.State.ACTIVE) {
            UUID instanceId = data.instanceId().orElse(null);
            if (instanceId != null && DungeonManager.joinAncientCaveInstance(player, instanceId)) {
                return true;
            }
            data.resetAvailable(level.getGameTime());
        }

        List<UUID> entrants = level.players().stream()
                .filter(candidate -> !candidate.isSpectator())
                .filter(candidate -> candidate.distanceToSqr(
                        entrance.getX() + 0.5D, entrance.getY() + 1.0D, entrance.getZ() + 0.5D)
                        <= ENTRANCE_PARTY_RADIUS * ENTRANCE_PARTY_RADIUS)
                .map(ServerPlayer::getUUID)
                .toList();
        if (!entrants.contains(player.getUUID())) {
            entrants = new ArrayList<>(entrants);
            entrants.add(player.getUUID());
        }

        Optional<UUID> instance = DungeonManager.enterAncientCaveEvent(player, entrants);
        if (instance.isEmpty()) {
            send(player, Component.translatable("message.yichederrpg.ancient_cave_entry_failed"), false);
            return true;
        }
        data.markPreparing(instance.get(), level.getGameTime());
        level.playSound(null, entrance, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 1.4F, 0.82F);
        for (UUID entrantId : entrants) {
            ServerPlayer entrant = level.getServer().getPlayerList().getPlayer(entrantId);
            if (entrant != null) {
                send(entrant, Component.translatable("message.yichederrpg.ancient_cave_preparing"), true);
            }
        }
        return true;
    }

    public static boolean onEntranceBlockBreak(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!level.dimension().equals(Level.OVERWORLD)) {
            return false;
        }
        AncientCaveWorldEventSavedData data = AncientCaveWorldEventSavedData.get(level);
        BlockPos entrance = data.entrancePos().orElse(null);
        if (entrance == null || !entrancePlacements(entrance).containsKey(pos)) {
            return false;
        }
        send(player, Component.translatable("message.yichederrpg.ancient_cave_entrance_protected"), true);
        return true;
    }

    public static void onInstancePrepared(MinecraftServer server, UUID instanceId) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }
        AncientCaveWorldEventSavedData data = AncientCaveWorldEventSavedData.get(overworld);
        if (data.instanceId().filter(instanceId::equals).isPresent()) {
            data.markActive(overworld.getGameTime());
        }
    }

    public static void onInstanceFailedOrAbandoned(MinecraftServer server, UUID instanceId) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }
        AncientCaveWorldEventSavedData data = AncientCaveWorldEventSavedData.get(overworld);
        if (data.instanceId().filter(instanceId::equals).isPresent()
                && data.state() != AncientCaveWorldEventSavedData.State.COMPLETING) {
            data.resetAvailable(overworld.getGameTime());
            syncAllOverworldPlayers(overworld, data);
        }
    }

    public static void onDungeonCompleted(MinecraftServer server, UUID instanceId) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }
        AncientCaveWorldEventSavedData data = AncientCaveWorldEventSavedData.get(overworld);
        if (data.instanceId().filter(instanceId::equals).isEmpty()) {
            return;
        }
        data.markCompleting(overworld.getGameTime());
        COMPLETION_RETURN_TICKS.put(instanceId, server.getTickCount() + COMPLETION_RETURN_DELAY);
    }

    public static void syncPlayerMarker(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level) || !level.dimension().equals(Level.OVERWORLD)) {
            return;
        }
        syncMarker(player, AncientCaveWorldEventSavedData.get(level));
    }

    public static boolean forceSpawnNear(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level) || !level.dimension().equals(Level.OVERWORLD)) {
            send(player, Component.translatable("message.yichederrpg.ancient_cave_force_overworld_only"), false);
            return false;
        }

        AncientCaveWorldEventSavedData data = AncientCaveWorldEventSavedData.get(level);
        if (data.hasEvent()) {
            send(player, Component.translatable("message.yichederrpg.ancient_cave_force_already_active"), false);
            syncMarker(player, data);
            return false;
        }

        BlockPos entrance = findWildernessEntrance(level, player.blockPosition()).orElse(null);
        if (entrance == null) {
            send(player, Component.translatable("message.yichederrpg.ancient_cave_force_no_location"), false);
            return false;
        }

        spawnEventAt(level, data, entrance, level.getGameTime());
        return true;
    }

    private static void tickCompletedInstances(MinecraftServer server, ServerLevel overworld,
            AncientCaveWorldEventSavedData data) {
        for (Map.Entry<UUID, Long> entry : List.copyOf(COMPLETION_RETURN_TICKS.entrySet())) {
            if (server.getTickCount() < entry.getValue()) {
                continue;
            }
            UUID instanceId = entry.getKey();
            COMPLETION_RETURN_TICKS.remove(instanceId);
            DungeonSavedData registry = DungeonSavedData.get(overworld);
            DungeonSavedData.InstanceInfo info = registry.getInstances().get(instanceId);
            if (info != null) {
                ServerLevel dungeonLevel = server.getLevel(DungeonManager.levelKey(info));
                if (dungeonLevel != null) {
                    List<ServerPlayer> returning = dungeonLevel.players().stream()
                            .filter(player -> DungeonManager.findInstanceAt(dungeonLevel, player.blockPosition())
                                    .filter(found -> found.uuid().equals(instanceId)).isPresent())
                            .toList();
                    for (ServerPlayer player : returning) {
                        send(player, Component.translatable("message.yichederrpg.ancient_cave_completed_return"), false);
                        TeleportManager.returnDungeonPlayerToLastOverworldPosition(player);
                    }
                    DungeonEncounterManager.clearInstance(instanceId);
                    registry.removeInstance(instanceId);
                    if (dungeonLevel.players().isEmpty()) {
                        DungeonManager.requestDestruction(dungeonLevel);
                    }
                } else {
                    registry.removeInstance(instanceId);
                }
            }

            data.entrancePos().ifPresent(pos -> removeEntrance(overworld, pos));
            data.clearEvent(overworld.getGameTime() + randomDelay(overworld, REPEAT_DELAY_MIN, REPEAT_DELAY_MAX));
            syncAllOverworldPlayers(overworld, data);
        }
    }

    private static void trySpawnEvent(ServerLevel level, AncientCaveWorldEventSavedData data, long now) {
        List<ServerPlayer> candidates = level.players().stream()
                .filter(player -> !player.isSpectator())
                .toList();
        if (candidates.isEmpty()) {
            return;
        }
        ServerPlayer anchor = candidates.get(level.getRandom().nextInt(candidates.size()));
        BlockPos entrance = findWildernessEntrance(level, anchor.blockPosition()).orElse(null);
        if (entrance == null) {
            data.scheduleNext(now + 5L * 60L * 20L);
            return;
        }

        spawnEventAt(level, data, entrance, now);
    }

    private static void spawnEventAt(ServerLevel level, AncientCaveWorldEventSavedData data,
            BlockPos entrance, long now) {
        placeEntrance(level, entrance);
        data.createEvent(UUID.randomUUID(), entrance, now);
        announceSpawn(level, data, entrance);
        syncAllOverworldPlayers(level, data);
        YiCheDeRPG.LOGGER.info("[WorldEvent] Ancient cultivator cave entrance appeared at {}", entrance);
    }

    private static Optional<BlockPos> findWildernessEntrance(ServerLevel level, BlockPos anchor) {
        for (int attempt = 0; attempt < SPAWN_ATTEMPTS; attempt++) {
            double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
            int distance = SPAWN_MIN_DISTANCE + level.getRandom().nextInt(SPAWN_MAX_DISTANCE - SPAWN_MIN_DISTANCE + 1);
            int x = anchor.getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = anchor.getZ() + (int) Math.round(Math.sin(angle) * distance);
            BlockPos horizontal = new BlockPos(x, 0, z);
            if (!level.getWorldBorder().isWithinBounds(horizontal)) {
                continue;
            }

            var chunk = level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
            if (chunk.getInhabitedTime() > MAX_WILDERNESS_INHABITED_TICKS) {
                continue;
            }

            int minY = Integer.MAX_VALUE;
            int maxY = Integer.MIN_VALUE;
            boolean valid = true;
            for (int dx = -4; dx <= 4 && valid; dx += 2) {
                for (int dz = -4; dz <= 4; dz += 2) {
                    int sampleY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
                    BlockPos support = new BlockPos(x + dx, sampleY - 1, z + dz);
                    BlockState supportState = level.getBlockState(support);
                    if (!supportState.getFluidState().isEmpty()
                            || !supportState.isFaceSturdy(level, support, Direction.UP)) {
                        valid = false;
                        break;
                    }
                    minY = Math.min(minY, sampleY);
                    maxY = Math.max(maxY, sampleY);
                }
            }
            if (!valid || maxY - minY > 2 || maxY < level.getMinY() + 8 || maxY > level.getMaxY() - 8) {
                continue;
            }

            BlockPos entrance = new BlockPos(x, maxY, z);
            if (hasClearance(level, entrance)) {
                return Optional.of(entrance);
            }
        }
        return Optional.empty();
    }

    private static boolean hasClearance(ServerLevel level, BlockPos entrance) {
        for (BlockPos pos : entrancePlacements(entrance).keySet()) {
            BlockState state = level.getBlockState(pos);
            if (!level.getWorldBorder().isWithinBounds(pos)
                    || (!state.isAir() && !state.canBeReplaced())
                    || level.getBlockEntity(pos) != null) {
                return false;
            }
        }
        return true;
    }

    private static void placeEntrance(ServerLevel level, BlockPos entrance) {
        entrancePlacements(entrance).forEach((pos, state) -> level.setBlock(pos, state, 3));
        double x = entrance.getX() + 0.5D;
        double y = entrance.getY() + 1.25D;
        double z = entrance.getZ() + 0.5D;
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, 56, 3.4D, 1.8D, 3.4D, 0.04D);
        level.sendParticles(ParticleTypes.GLOW, x, y + 0.5D, z, 42, 2.8D, 1.2D, 2.8D, 0.025D);
        SkillVisualEffects.play(level, SkillVisualEffects.DUNGEON_EVENT_MARKER, new Vec3(x, y, z), 6.0D, 1.25F, 0);
        level.playSound(null, entrance, SoundEvents.BEACON_ACTIVATE, SoundSource.AMBIENT, 2.0F, 0.72F);
    }

    private static void ensureEntranceCore(ServerLevel level, BlockPos entrance) {
        BlockPos core = entrance.above();
        if (level.hasChunkAt(core) && level.getBlockState(core).isAir()) {
            level.setBlock(core, ModBlocks.DUNGEON_EVENT_CORE.get().defaultBlockState(), 3);
        }
    }

    private static void removeEntrance(ServerLevel level, BlockPos entrance) {
        level.getChunk(entrance.getX() >> 4, entrance.getZ() >> 4, ChunkStatus.FULL, true);
        entrancePlacements(entrance).forEach((pos, expected) -> {
            if (level.getBlockState(pos).equals(expected)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        });
    }

    private static Map<BlockPos, BlockState> entrancePlacements(BlockPos center) {
        LinkedHashMap<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int distanceSqr = dx * dx + dz * dz;
                if (distanceSqr <= 17 && distanceSqr >= 5) {
                    BlockState floor = Math.floorMod(dx * 5 + dz * 7, 6) == 0
                            ? Blocks.GILDED_BLACKSTONE.defaultBlockState()
                            : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                    blocks.put(center.offset(dx, 0, dz), floor);
                }
            }
        }
        blocks.put(center, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        blocks.put(center.above(), ModBlocks.DUNGEON_EVENT_CORE.get().defaultBlockState());

        for (int[] offset : List.of(new int[]{-4, 0}, new int[]{4, 0}, new int[]{0, -4}, new int[]{0, 4})) {
            BlockPos base = center.offset(offset[0], 1, offset[1]);
            blocks.put(base, Blocks.CRYING_OBSIDIAN.defaultBlockState());
            blocks.put(base.above(), Blocks.AMETHYST_BLOCK.defaultBlockState());
            blocks.put(base.above(2), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
            blocks.put(base.above(3), Blocks.END_ROD.defaultBlockState());
        }

        for (int x : List.of(-2, 2)) {
            for (int dy = 1; dy <= 4; dy++) {
                blocks.put(center.offset(x, dy, -3), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            }
            blocks.put(center.offset(x, 5, -3), Blocks.AMETHYST_BLOCK.defaultBlockState());
        }
        for (int x = -2; x <= 2; x++) {
            blocks.put(center.offset(x, 5, -3), x == 0
                    ? Blocks.GILDED_BLACKSTONE.defaultBlockState()
                    : Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        }
        return blocks;
    }

    private static void announceSpawn(ServerLevel level, AncientCaveWorldEventSavedData data, BlockPos entrance) {
        for (ServerPlayer player : level.players()) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(12, 65, 18));
            player.connection.send(new ClientboundSetTitleTextPacket(
                    Component.translatable("world_event.yichederrpg.ancient_cave")));
            player.connection.send(new ClientboundSetSubtitleTextPacket(
                    Component.translatable("world_event.yichederrpg.ancient_cave.subtitle")));
            send(player, discoveryMessage(player, entrance), false);
        }
    }

    private static Component discoveryMessage(ServerPlayer player, BlockPos entrance) {
        if (!hasCarriedItem(player, ModItems.SPIRIT_VEIN_COMPASS.get())) {
            return Component.translatable("message.yichederrpg.ancient_cave_appeared");
        }
        int dx = entrance.getX() - player.blockPosition().getX();
        int dy = entrance.getY() - player.blockPosition().getY();
        int dz = entrance.getZ() - player.blockPosition().getZ();
        int distance = (int) Math.round(Math.sqrt((double) dx * dx + (double) dz * dz));
        Component height = Math.abs(dy) <= 5
                ? Component.empty()
                : Component.translatable(dy > 0
                        ? "message.yichederrpg.dungeon_event_height_above"
                        : "message.yichederrpg.dungeon_event_height_below");
        return Component.translatable(
                "message.yichederrpg.ancient_cave_appeared_compass",
                Component.translatable(directionKey(dx, dz)),
                distance,
                height
        );
    }

    private static boolean hasCarriedItem(ServerPlayer player, Item item) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(item)) {
                return true;
            }
        }
        return false;
    }

    private static String directionKey(int dx, int dz) {
        boolean east = dx > 8;
        boolean west = dx < -8;
        boolean south = dz > 8;
        boolean north = dz < -8;
        if (east && north) return "direction.yichederrpg.northeast";
        if (east && south) return "direction.yichederrpg.southeast";
        if (west && north) return "direction.yichederrpg.northwest";
        if (west && south) return "direction.yichederrpg.southwest";
        if (east) return "direction.yichederrpg.east";
        if (west) return "direction.yichederrpg.west";
        if (north) return "direction.yichederrpg.north";
        if (south) return "direction.yichederrpg.south";
        return "direction.yichederrpg.nearby";
    }

    private static void syncAllOverworldPlayers(ServerLevel level, AncientCaveWorldEventSavedData data) {
        for (ServerPlayer player : level.players()) {
            syncMarker(player, data);
        }
    }

    private static void syncMarker(ServerPlayer player, AncientCaveWorldEventSavedData data) {
        List<SyncDungeonEventMarkersPacket.Marker> markers = new ArrayList<>();
        appendMarker(data, markers);
        if (player.level() instanceof ServerLevel level) {
            WorldBossEventManager.appendMarker(WorldBossEventSavedData.get(level), markers);
        }
        RpgNetworkBridge.sendToPlayer(player, new SyncDungeonEventMarkersPacket(
                Level.OVERWORLD.identifier().toString(),
                markers
        ));
    }

    public static void appendMarker(AncientCaveWorldEventSavedData data,
            List<SyncDungeonEventMarkersPacket.Marker> markers) {
        if (data.hasEvent() && data.state() != AncientCaveWorldEventSavedData.State.COMPLETING) {
            UUID id = data.eventId().orElse(null);
            BlockPos pos = data.entrancePos().orElse(null);
            if (id != null && pos != null) {
                markers.add(new SyncDungeonEventMarkersPacket.Marker(
                        "overworld-ancient-cave:" + id,
                        pos.above(),
                        MARKER_COLOR,
                        1
                ));
            }
        }
    }

    private static long randomDelay(ServerLevel level, long min, long max) {
        int range = (int) Math.max(1L, max - min + 1L);
        return min + level.getRandom().nextInt(range);
    }

    private static void send(ServerPlayer player, Component message, boolean overlay) {
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, message, overlay);
    }
}
