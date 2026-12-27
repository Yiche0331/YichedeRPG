package com.yichede.yichederrpg.spiritvein;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class SpiritVeinVillageScanner {
    private static final int SCAN_DISPATCH_INTERVAL_TICKS = 20;
    private static final int RESCAN_INTERVAL_TICKS = 20 * 60;
    private static final int RESCAN_CHUNK_DISTANCE = 8;
    private static final int STRUCTURE_SEARCH_RADIUS = 2;
    private static final int MAX_ANCHOR_DISTANCE = 360;
    private static final int POI_CENTER_RADIUS = 128;
    private final Map<UUID, ScanState> scanStates = new HashMap<>();
    private final SpiritVeinPhenomenonManager phenomena = new SpiritVeinPhenomenonManager();
    private int scanCursor;

    private record ScanState(int chunkX, int chunkZ, int tick) {
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        scanStates.clear();
        scanCursor = 0;
        phenomena.clear();
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ServerLevel overworld = server.overworld();
        SpiritVeinSavedData data = SpiritVeinSavedData.get(overworld);

        if (server.getTickCount() % SpiritVeinPhenomenonManager.OVERFLOW_INTERVAL_TICKS == 0) {
            data.recoverAll(overworld);
            phenomena.tick(overworld, data);
        }

        int now = server.getTickCount();
        if (now % SCAN_DISPATCH_INTERVAL_TICKS != SCAN_DISPATCH_INTERVAL_TICKS / 2) {
            return;
        }

        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        for (int attempt = 0; attempt < players.size(); attempt++) {
            ServerPlayer player = players.get(Math.floorMod(scanCursor++, players.size()));
            if (player.level() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
                int chunkX = player.getBlockX() >> 4;
                int chunkZ = player.getBlockZ() >> 4;
                ScanState previous = scanStates.get(player.getUUID());
                if (previous != null && now - previous.tick() < RESCAN_INTERVAL_TICKS
                        && Math.abs(chunkX - previous.chunkX()) < RESCAN_CHUNK_DISTANCE
                        && Math.abs(chunkZ - previous.chunkZ()) < RESCAN_CHUNK_DISTANCE) {
                    continue;
                }
                scanStates.put(player.getUUID(), new ScanState(chunkX, chunkZ, now));
                scanAround(level, player.blockPosition());
                break;
            }
        }
        if (now % RESCAN_INTERVAL_TICKS == SCAN_DISPATCH_INTERVAL_TICKS / 2) {
            Set<UUID> online = new HashSet<>();
            players.forEach(player -> online.add(player.getUUID()));
            scanStates.keySet().removeIf(uuid -> !online.contains(uuid));
        }
    }

    public static Optional<SpiritVein> scanAround(ServerPlayer player) {
        return scanAround(player.level(), player.blockPosition());
    }

    public static Optional<SpiritVein> scanAround(ServerLevel level, BlockPos origin) {
        if (level.dimension() != Level.OVERWORLD) {
            return Optional.empty();
        }

        BlockPos villageAnchor = level.findNearestMapStructure(StructureTags.VILLAGE, origin, STRUCTURE_SEARCH_RADIUS, false);
        if (villageAnchor == null || villageAnchor.distSqr(origin) > (double) MAX_ANCHOR_DISTANCE * MAX_ANCHOR_DISTANCE) {
            return Optional.empty();
        }

        BlockPos center = resolveVillageCenter(level, villageAnchor);
        SpiritVeinSavedData data = SpiritVeinSavedData.get(level);
        SpiritVein vein = data.getOrCreateForVillage(level, villageAnchor, center);
        if (SpiritVeinNodeManager.ensureNode(level, vein)) {
            data.setDirty();
        }
        SpiritVeinWardenManager.ensureWarden(level, vein);
        return Optional.of(vein);
    }

    private static BlockPos resolveVillageCenter(ServerLevel level, BlockPos villageAnchor) {
        List<BlockPos> poiPositions = level.getPoiManager()
                .getInRange(holder -> holder.is(PoiTypeTags.VILLAGE), villageAnchor, POI_CENTER_RADIUS, PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos)
                .toList();

        if (poiPositions.isEmpty()) {
            return surfaceAt(level, villageAnchor.getX(), villageAnchor.getZ());
        }

        int x = (int) Math.round(poiPositions.stream().mapToInt(BlockPos::getX).average().orElse(villageAnchor.getX()));
        int z = (int) Math.round(poiPositions.stream().mapToInt(BlockPos::getZ).average().orElse(villageAnchor.getZ()));
        return surfaceAt(level, x, z);
    }

    private static BlockPos surfaceAt(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new BlockPos(x, y, z);
    }
}
