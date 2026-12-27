package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.List;
import java.util.UUID;

public final class WarshipShadowSpace {
    private static final int CELL_SIZE = 256;
    private static final int BASE_Y = 64;
    static final int TRANSFER_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
    private WarshipShadowSpace() {}

    /** Creation transaction; it owns only this call's writes and newly added chunk tickets. */
    public record Allocation(ServerLevel level, BlockPos anchor, MutationJournal<BlockPos> writes,
                             MutationJournal<ChunkPos> forcedChunks, java.util.Set<Long> acquiredChunks) {
        public void rollback() {
            writes.rollback(pos -> {
                level.removeBlockEntity(pos);
                if (!level.getBlockState(pos).isAir() && !level.setBlock(pos, Blocks.AIR.defaultBlockState(), TRANSFER_FLAGS))
                    throw new IllegalStateException("Cannot clear staged shadow block " + pos);
            });
            // Retain tickets if cleanup fails, leaving recovery data accessible.
            forcedChunks.rollback(chunk -> level.setChunkForced(chunk.x(), chunk.z(), false));
        }
        public void commit() { writes.commit(); forcedChunks.commit(); }
    }

    public static Allocation create(MinecraftServer server, UUID shipId, List<ShipBlockData> structure,
                                    int width, int depth) {
        ServerLevel shadow = server.getLevel(WarshipDimensions.MACHINE_SPACE);
        if (shadow == null) return null;
        BlockPos anchor = anchorFor(shipId);
        if (WarshipShadowTickets.get(server).occupied(anchor)) return null;
        // Committed or retained recovery cells own their anchor chunk even if their shapes do not overlap.
        if (shadow.getForceLoadedChunks().contains(ChunkPos.pack(anchor.getX() >> 4, anchor.getZ() >> 4))
                || SpiritWarshipEntity.findByShadowPosition(shadow, anchor) != null) return null;
        // Check the WHOLE footprint before writes or chunk-ticket mutation.
        for (ShipBlockData block : structure) {
            BlockPos pos = anchor.offset(block.localPos());
            if (WarshipShadowTickets.get(server).ownerAt(pos) != null
                    || shadow.getForceLoadedChunks().contains(ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4))) return null;
            if (!shadow.getBlockState(pos).isAir() || shadow.getBlockEntity(pos) != null) return null;
        }
        Allocation allocation = new Allocation(shadow, anchor, new MutationJournal<>(), new MutationJournal<>(), new java.util.HashSet<>());
        for (int x = anchor.getX() >> 4; x <= (anchor.getX() + Math.max(1, width) - 1) >> 4; x++)
            for (int z = anchor.getZ() >> 4; z <= (anchor.getZ() + Math.max(1, depth) - 1) >> 4; z++)
                if (shadow.getForceLoadedChunks().contains(ChunkPos.pack(x, z))
                        || WarshipShadowTickets.get(server).ownerAt(new BlockPos(x << 4, BASE_Y, z << 4)) != null) return null;
        try {
            for (int x = anchor.getX() >> 4; x <= (anchor.getX() + Math.max(1, width) - 1) >> 4; x++) {
                for (int z = anchor.getZ() >> 4; z <= (anchor.getZ() + Math.max(1, depth) - 1) >> 4; z++) {
                    ChunkPos chunk = new ChunkPos(x, z);
                    if (!shadow.getForceLoadedChunks().contains(ChunkPos.pack(x, z))) {
                        allocation.forcedChunks().mutate(chunk, p -> shadow.setChunkForced(p.x(), p.z(), true));
                        allocation.acquiredChunks().add(ChunkPos.pack(x, z));
                    }
                }
            }
            for (ShipBlockData block : structure) {
                BlockPos target = anchor.offset(block.localPos());
                if (!shadow.getBlockState(target).isAir() || shadow.getBlockEntity(target) != null)
                    throw new IllegalStateException("Shadow space changed during creation: " + target);
                allocation.writes().mutate(target, pos -> {
                    if (!shadow.setBlock(pos, block.state(), TRANSFER_FLAGS)) throw new IllegalStateException("Shadow write rejected: " + pos);
                    if (block.blockEntityTag() != null) {
                        BlockEntity loaded = BlockEntity.loadStatic(pos, block.state(), block.blockEntityTag().copy(), shadow.registryAccess());
                        if (loaded == null) throw new IllegalStateException("Shadow block entity failed to load: " + pos);
                        shadow.removeBlockEntity(pos);
                        shadow.setBlockEntity(loaded);
                    }
                });
            }
            return allocation;
        } catch (RuntimeException failure) {
            try { allocation.rollback(); }
            catch (RuntimeException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
                YiCheDeRPG.LOGGER.error("Shadow creation recovery incomplete at {}; recovery data retained", anchor, failure);
                throw failure;
            }
            YiCheDeRPG.LOGGER.warn("Shadow creation rolled back at {}", anchor, failure);
            return null;
        }
    }

    private static BlockPos anchorFor(UUID shipId) {
        long mixed = shipId.getMostSignificantBits() ^ Long.rotateLeft(shipId.getLeastSignificantBits(), 23);
        return new BlockPos((Math.floorMod((int)mixed,80_000)-40_000)*CELL_SIZE, BASE_Y,
                (Math.floorMod((int)(mixed>>>32),80_000)-40_000)*CELL_SIZE);
    }
}
