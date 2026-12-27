package com.yichede.yichederrpg.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.AbstractList;
import java.util.List;
import java.util.RandomAccess;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/** A fixed, ordered plan relative to zero. Never retain a job, world or translated position. */
final class DungeonTemplate<E extends DungeonTemplate.Edit> {
    interface Edit {
        BlockPos pos();
        BlockState state();
        int flags();
    }

    @FunctionalInterface
    interface Factory<E> {
        E create(BlockPos pos, BlockState state, int flags);
    }

    // Five primitive bytes and a shared state reference per edit. The herb route extends past Z=127.
    private final byte[] x, y, flags;
    private final short[] z;
    private final BlockState[] states;
    private final Factory<E> factory;
    private final int minX, maxX, minZ, maxZ;

    DungeonTemplate(List<E> relative, Factory<E> factory) {
        this.factory = factory;
        int count = relative.size();
        x = new byte[count];
        y = new byte[count];
        z = new short[count];
        flags = new byte[count];
        states = new BlockState[count];
        int left = Integer.MAX_VALUE, right = Integer.MIN_VALUE;
        int front = Integer.MAX_VALUE, back = Integer.MIN_VALUE;
        int i = 0;
        for (E edit : relative) {
            BlockPos p = edit.pos();
            x[i] = (byte) p.getX();
            y[i] = (byte) p.getY();
            z[i] = (short) p.getZ();
            flags[i] = (byte) edit.flags();
            if (x[i] != p.getX() || y[i] != p.getY() || z[i] != p.getZ() || flags[i] != edit.flags()) {
                throw new IllegalArgumentException("Dungeon template edit outside supported range: " + edit);
            }
            states[i] = edit.state();
            left = Math.min(left, x[i]);
            right = Math.max(right, x[i]);
            front = Math.min(front, z[i]);
            back = Math.max(back, z[i]);
            i++;
        }
        minX = left;
        maxX = right;
        minZ = front;
        maxZ = back;
    }

    List<E> at(BlockPos origin) {
        return new View(origin.immutable());
    }

    private final class View extends AbstractList<E> implements RandomAccess {
        private final BlockPos origin;

        private View(BlockPos origin) { this.origin = origin; }

        @Override public int size() { return states.length; }
        @Override public E get(int i) {
            return factory.create(origin.offset(x[i], y[i], z[i]), states[i], flags[i]);
        }

        private boolean boundsCoveredBy(Set<Long> chunks) {
            if (isEmpty()) return true;
            for (int cx = (origin.getX() + minX) >> 4; cx <= (origin.getX() + maxX) >> 4; cx++) {
                for (int cz = (origin.getZ() + minZ) >> 4; cz <= (origin.getZ() + maxZ) >> 4; cz++) {
                    if (!chunks.contains(ChunkPos.pack(cx, cz))) return false;
                }
            }
            return true;
        }
    }

    static boolean coveredBy(List<? extends Edit> edits, Set<Long> chunks) {
        if (edits instanceof DungeonTemplate<?>.View view && view.boundsCoveredBy(chunks)) return true;
        // Sparse footprints and non-template jobs still require the exact original check.
        for (Edit edit : edits) if (!chunks.contains(ChunkPos.pack(edit.pos()))) return false;
        return true;
    }

    /** Skipped air clears still consume their slot, so turn lengths and completion timing do not change. */
    static int applySlice(List<? extends Edit> edits, int index, int budget,
                          Function<BlockPos, BlockState> currentState, Consumer<Edit> write) {
        int end = Math.min(edits.size(), index + budget);
        BlockState air = Blocks.AIR.defaultBlockState();
        while (index < end) {
            Edit edit = edits.get(index++);
            if (edit.flags() == 2 && edit.state() == air && currentState.apply(edit.pos()) == air) continue;
            write.accept(edit);
        }
        return index;
    }
}
