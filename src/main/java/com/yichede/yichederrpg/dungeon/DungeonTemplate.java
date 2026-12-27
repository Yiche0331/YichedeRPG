package com.yichede.yichederrpg.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.AbstractList;
import java.util.List;
import java.util.RandomAccess;
import java.util.Set;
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

    @FunctionalInterface
    interface Writer {
        void set(BlockPos pos, BlockState state, int flags);
    }

    @FunctionalInterface
    interface Readiness {
        boolean ready(int x, int z);
    }

    interface Parts {
        List<? extends List<? extends Edit>> parts();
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

    @FunctionalInterface
    interface ChunkRun { void accept(int cx, int cz, int end); }

    private final class View extends AbstractList<E> implements RandomAccess {
        private final BlockPos origin;

        private View(BlockPos origin) { this.origin = origin; }

        @Override public int size() { return states.length; }
        @Override public E get(int i) {
            return factory.create(origin.offset(x[i], y[i], z[i]), states[i], flags[i]);
        }

        // Use the compact template directly. Writers can retain the position, so never reuse it.
        private int apply(int start, int end, Function<BlockPos, BlockState> currentState, Writer write, Readiness ready) {
            BlockState air = Blocks.AIR.defaultBlockState();
            int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();
            for (int i = start; i < end; i++) {
                int px = ox + x[i], pz = oz + z[i];
                if (ready != null && !ready.ready(px, pz)) return i;
                var pos = new BlockPos(px, oy + y[i], pz);
                if (flags[i] == 2 && states[i] == air && currentState.apply(pos) == air) continue;
                write.set(pos, states[i], flags[i]);
            }
            return end;
        }

        private void visit(int offset, ChunkRun visit) {
            int lastX = 0, lastZ = 0;
            for (int i = 0; i < states.length; i++) {
                int cx = (origin.getX() + x[i]) >> 4, cz = (origin.getZ() + z[i]) >> 4;
                if (i > 0 && (cx != lastX || cz != lastZ)) visit.accept(lastX, lastZ, offset + i);
                lastX = cx;
                lastZ = cz;
            }
            if (!isEmpty()) visit.accept(lastX, lastZ, offset + size());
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

    /** Report only the end of each X/Z chunk run, so the cache knows the final use of
     * each chunk without allocating a position, edit or callback per block. */
    static int visitChunks(List<? extends Edit> edits, int offset, ChunkRun visit) {
        if (edits instanceof DungeonTemplate<?>.View view) {
            view.visit(offset, visit);
        } else if (edits instanceof Parts joined) {
            for (var part : joined.parts()) offset = visitChunks(part, offset, visit);
            return offset;
        } else {
            int x = 0, z = 0;
            for (int i = 0; i < edits.size(); i++) {
                var pos = edits.get(i).pos();
                int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
                if (i > 0 && (x != cx || z != cz)) visit.accept(x, z, offset + i);
                x = cx;
                z = cz;
            }
            if (!edits.isEmpty()) visit.accept(x, z, offset + edits.size());
        }
        return offset + edits.size();
    }

    static boolean coveredBy(List<? extends Edit> edits, Set<Long> chunks) {
        if (edits instanceof DungeonTemplate<?>.View view && view.boundsCoveredBy(chunks)) return true;
        // Sparse footprints and non-template jobs still require the exact original check.
        for (Edit edit : edits) if (!chunks.contains(ChunkPos.pack(edit.pos()))) return false;
        return true;
    }

    /** Skipped air clears still consume their slot, so turn lengths and completion timing do not change. */
    static int applySlice(List<? extends Edit> edits, int index, int budget,
                          Function<BlockPos, BlockState> currentState, Writer write) {
        return applySlice(edits, index, budget, currentState, write, null);
    }

    /** A cold chunk stops *before* the first edit in it. Never skip later parts of a joined plan. */
    static int applySlice(List<? extends Edit> edits, int index, int budget,
                          Function<BlockPos, BlockState> currentState, Writer write, Readiness ready) {
        int end = Math.min(edits.size(), index + budget);
        if (index >= end) return index;
        if (edits instanceof DungeonTemplate<?>.View view) {
            return view.apply(index, end, currentState, write, ready);
        }
        if (edits instanceof Parts joined) {
            // Keep overlaps and per-run edits in order, even across a tick boundary.
            int offset = 0;
            for (var part : joined.parts()) {
                int limit = offset + part.size();
                if (index < limit) {
                    index = offset + applySlice(part, index - offset, end - index, currentState, write, ready);
                    if (index < limit || index == end) break;
                }
                offset = limit;
            }
            return index;
        }
        BlockState air = Blocks.AIR.defaultBlockState();
        while (index < end) {
            Edit edit = edits.get(index);
            if (ready != null && !ready.ready(edit.pos().getX(), edit.pos().getZ())) return index;
            index++;
            if (edit.flags() == 2 && edit.state() == air && currentState.apply(edit.pos()) == air) continue;
            write.set(edit.pos(), edit.state(), edit.flags());
        }
        return index;
    }
}
