package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import java.util.ArrayList;
import java.util.List;

/** Disk format uses stable names/properties. Numeric state IDs are only suitable for a live connection. */
public final class WarshipStateStorage {
    public static final int SCHEMA = 3;
    private WarshipStateStorage() {}

    public record Decoded(List<ShipBlockData> blocks, List<CompoundTag> recoveryCopy) {
        public Decoded { blocks = List.copyOf(blocks); recoveryCopy = recoveryCopy.stream().map(CompoundTag::copy).toList(); }
        public boolean needsRecovery() { return !recoveryCopy.isEmpty(); }
    }

    public static List<CompoundTag> encode(List<ShipBlockData> blocks) {
        List<CompoundTag> encoded = new ArrayList<>(blocks.size());
        for (ShipBlockData block : blocks) {
            CompoundTag tag = new CompoundTag();
            tag.putLong("Pos", block.localPos().asLong());
            // CODEC can write a bare string for default states. The ship format always uses a compound.
            tag.put("BlockState", BlockState.FULL_CODEC.encodeStart(NbtOps.INSTANCE, block.state()).getOrThrow());
            if (block.blockEntityTag() != null && !block.blockEntityTag().isEmpty())
                tag.put("BlockEntity", block.blockEntityTag().copy());
            encoded.add(tag);
        }
        return List.copyOf(encoded);
    }

    public static Decoded decode(List<CompoundTag> encoded) {
        List<ShipBlockData> blocks = new ArrayList<>(encoded.size());
        boolean recovery = false;
        for (CompoundTag tag : encoded) {
            // Deliberately never interpret legacy State ints using today's runtime registry.
            var state = tag.getCompound("BlockState").flatMap(WarshipStateStorage::readState);
            recovery |= state.isEmpty();
            blocks.add(new ShipBlockData(BlockPos.of(tag.getLongOr("Pos", 0)),
                    state.orElse(Blocks.AIR.defaultBlockState()), tag.getCompound("BlockEntity").map(CompoundTag::copy).orElse(null)));
        }
        return new Decoded(blocks, recovery ? encoded : List.of());
    }

    private static java.util.Optional<BlockState> readState(CompoundTag original) {
        CompoundTag state = original;
        // Convert only the two vanilla keys used by the 26.2 ship format. Never mutate the recovery copy.
        if (!original.contains("id") && original.contains("Name")) {
            state = new CompoundTag();
            state.putString("id", original.getStringOr("Name", ""));
            if (original.contains("Properties")) {
                if (original.getCompound("Properties").isEmpty()) return java.util.Optional.empty();
                state.put("properties", original.getCompoundOrEmpty("Properties"));
            }
        }
        return BlockState.FULL_CODEC.parse(NbtOps.INSTANCE, state).result();
    }

    /** Validate the entire recovery read before publishing any replacement to the entity. */
    public static java.util.Optional<List<ShipBlockData>> recover(List<ShipBlockData> snapshot,
            java.util.function.Function<BlockPos, ShipBlockData> read,
            java.util.function.Predicate<ShipBlockData> isCore,
            java.util.function.Predicate<ShipBlockData> ownedCore) {
        if (snapshot.isEmpty() || snapshot.size() > WarshipConstants.MAX_BLOCKS
                || !WarshipHullBounds.of(snapshot.stream().map(ShipBlockData::localPos).toList()).fits()) return java.util.Optional.empty();
        var seen = new java.util.HashSet<BlockPos>();
        var recovered = new ArrayList<ShipBlockData>(snapshot.size());
        int cores = 0;
        for (ShipBlockData previous : snapshot) {
            if (!seen.add(previous.localPos())) return java.util.Optional.empty();
            ShipBlockData current = read.apply(previous.localPos());
            if (current == null || !current.localPos().equals(previous.localPos()) || current.state().isAir())
                return java.util.Optional.empty();
            if (isCore.test(current) && (++cores > 1 || !ownedCore.test(current))) return java.util.Optional.empty();
            recovered.add(current);
        }
        return cores == 1 ? java.util.Optional.of(List.copyOf(recovered)) : java.util.Optional.empty();
    }
}
