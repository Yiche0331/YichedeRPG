package com.yichede.yichederrpg.hubraid;

import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.blockentity.PsynergyTurretBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Main-thread index of the last confirmed home blocks. Never retains chunks, levels or inventories. */
final class HubDefenseIndex {
    private final Map<BlockPos, BlockState> states = new LinkedHashMap<>();
    private final Set<BlockPos> anchors = new LinkedHashSet<>();
    private final Map<Long, Set<BlockPos>> turrets = new LinkedHashMap<>();
    private final Map<BlockPos, Integer> unloadedFuel = new HashMap<>();

    void clear() {
        states.clear();
        anchors.clear();
        turrets.clear();
        unloadedFuel.clear();
    }

    static long chunkKey(BlockPos pos) {
        return chunkKey(pos.getX() >> 4, pos.getZ() >> 4);
    }

    private static long chunkKey(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    BlockState get(BlockPos pos) {
        return states.get(pos);
    }

    List<BlockPos> positions() {
        return List.copyOf(states.keySet());
    }

    boolean isTurret(BlockPos pos) {
        return states.containsKey(pos) && !anchors.contains(pos);
    }

    int anchorCount() {
        return anchors.size();
    }

    List<BlockPos> anchors() {
        return List.copyOf(anchors);
    }

    void set(BlockPos raw, BlockState state) {
        BlockPos pos = raw.immutable();
        unloadedFuel.remove(pos);
        if (states.put(pos, state) == state) return;
        if (state.is(ModBlocks.HUB_BARRIER_ANCHOR.get())) {
            anchors.add(pos);
            removeTurret(pos);
        } else {
            anchors.remove(pos);
            turrets.computeIfAbsent(chunkKey(pos), ignored -> new LinkedHashSet<>()).add(pos);
        }
    }

    void remove(BlockPos pos) {
        states.remove(pos);
        unloadedFuel.remove(pos);
        anchors.remove(pos);
        removeTurret(pos);
    }

    /** Capture only the final numeric amount before the level clears block entities. Never
     * instantiate an unloaded inventory. An absent snapshot means the tower needs checking. */
    void unloading(LevelChunk chunk) {
        var at = chunk.getPos();
        var bucket = turrets.get(chunkKey(at.x(), at.z()));
        if (bucket == null) return;
        for (BlockPos pos : bucket) {
            if (chunk.getBlockEntities().get(pos) instanceof PsynergyTurretBlockEntity turret) {
                unloadedFuel.put(pos, turret.storedEnergy());
            } else {
                unloadedFuel.remove(pos);
            }
        }
    }

    boolean mayHaveFuel(ServerLevel home, BlockPos pos, int needed) {
        if (needed <= 0) return true;
        var chunk = home.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return unloadedFuel.getOrDefault(pos, needed) >= needed;
        return !(chunk.getBlockEntity(pos) instanceof PsynergyTurretBlockEntity turret)
                || turret.storedEnergy() >= needed;
    }

    private void removeTurret(BlockPos pos) {
        long key = chunkKey(pos);
        Set<BlockPos> bucket = turrets.get(key);
        if (bucket != null && bucket.remove(pos) && bucket.isEmpty()) turrets.remove(key);
    }

    /** Broad phase only. Every shot still checks the exact three-dimensional distance. */
    List<BlockPos> nearbyTurrets(List<Mob> targets, double rangeSqr) {
        if (turrets.isEmpty() || targets.isEmpty()) return List.of();
        var candidates = new ArrayList<BlockPos>();
        for (var entry : turrets.entrySet()) {
            long key = entry.getKey();
            for (var target : targets) {
                if (intersects(key, target.position(), rangeSqr)) {
                    candidates.addAll(entry.getValue());
                    break;
                }
            }
        }
        return candidates;
    }

    static boolean intersects(long key, Vec3 point, double rangeSqr) {
        double dx = Math.max(0, Math.abs(point.x - ((int) (key >> 32) * 16.0 + 8.0)) - 7.5);
        double dz = Math.max(0, Math.abs(point.z - ((int) key * 16.0 + 8.0)) - 7.5);
        return dx * dx + dz * dz <= rangeSqr;
    }
}
