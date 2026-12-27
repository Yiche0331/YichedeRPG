package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.compute.TrialBench;
import com.yichede.yichederrpg.dungeon.HerbRealmDungeon.Edit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.Function;

import static java.lang.foreign.ValueLayout.*;

/** Pure planning costs only. No level, chunk or game writes; both sides consume every edit in order. */
public final class DungeonRustTrial {
    private static final int MAX_SLICE = 700;
    private static final int[] BUDGETS = {180, 256, 384, 512, 640, MAX_SLICE};
    private static final int NORMAL = DungeonTerrainLayout.CENTER_SPACING;
    private static final int OUTER = NORMAL + 2 * 320;
    private final MethodHandle translate, spiral;

    private DungeonRustTrial(SymbolLookup symbols) {
        var linker = Linker.nativeLinker();
        // Tiny bounded leaf functions only. No callback, waiting, allocation or pointer retention.
        translate = linker.downcallHandle(symbols.findOrThrow("yiche_trial_dungeon_translate"),
                FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, ADDRESS,
                        JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT, ADDRESS),
                Linker.Option.critical(true));
        spiral = linker.downcallHandle(symbols.findOrThrow("yiche_trial_dungeon_spiral"),
                FunctionDescriptor.of(JAVA_LONG, JAVA_LONG, JAVA_INT), Linker.Option.critical(false));
    }

    public static void run(SymbolLookup symbols) throws Throwable {
        var trial = new DungeonRustTrial(symbols);
        var random = new Random(0xD06E_0193L);
        trial.verifySpiral(random);
        var data = trial.new Template(HerbRealmArenaLayout.createEdits(BlockPos.ZERO));
        data.verify(random);
        System.out.println("PASS dungeon: real herb template " + data.x.length
                + " edits / full sweeps at 180, 256, 384, 512, 640 and 700 + 256 random slices / spiral edges + 16384 random centers");

        // The two separate cursors see identical sequences, one FFM call per reservation or tick slice.
        for (int spacing : new int[]{NORMAL, OUTER}) {
            var javaGrid = trial.new Reservations(spacing);
            var rustGrid = trial.new Reservations(spacing);
            TrialBench.compare("dungeon-spiral-" + spacing, 8192, javaGrid::javaOne, rustGrid::rustOne);
        }
        var origin = new BlockPos(-8192, 69, 4130);
        for (int budget : BUDGETS) {
            int repetitions = budget == 180 ? 128 : 32;
            TrialBench.compare("dungeon-view-" + budget, repetitions,
                    data.new Cursor(origin, budget)::fromView, data.new Cursor(origin, budget)::fromRust);
            // Same flattened inputs on both sides: distinguish a native win from bypassing List.get().
            TrialBench.compare("dungeon-flat-" + budget, repetitions,
                    data.new Cursor(origin, budget)::fromArrays, data.new Cursor(origin, budget)::fromRust);
            data.verifyApplication(origin, budget);
            TrialBench.compare("dungeon-old-" + budget, repetitions / 2,
                    data.new Application(origin, budget, false)::oldTick,
                    data.new Application(origin, budget, false)::rustTick);
            var javaTick = data.new Application(origin, budget, false);
            var rustTick = data.new Application(origin, budget, false);
            TrialBench.compare("dungeon-apply-" + budget, repetitions / 2, javaTick::javaTick, rustTick::rustTick);
            // Isolate language choice: same scratch array, readiness guard, cursor and writer.
            TrialBench.compare("dungeon-buffer-" + budget, repetitions / 2,
                    data.new Application(origin, budget, false)::bufferTick,
                    data.new Application(origin, budget, false)::rustTick);
        }
    }

    private final class Reservations {
        private final int spacing;
        private long next;

        Reservations(int spacing) {
            this.spacing = spacing;
            next = spacing == OUTER ? 1 : 0;
        }

        long javaOne() { return pack(DungeonTerrainLayout.at(next++, spacing)); }
        long rustOne() { return pack(rustCenter(next++, spacing)); }
    }

    private static long pack(DungeonTerrainLayout.Center center) {
        return (long) center.x() << 32 | Integer.toUnsignedLong(center.z());
    }

    private DungeonTerrainLayout.Center rustCenter(long index, int spacing) {
        try {
            long packed = (long) spiral.invokeExact(index, spacing);
            if (packed == Long.MIN_VALUE) throw new IllegalArgumentException("Rejected dungeon grid input");
            return new DungeonTerrainLayout.Center((int) (packed >> 32), (int) packed);
        } catch (RuntimeException | Error failure) {
            throw failure;
        } catch (Throwable failure) {
            throw new AssertionError(failure);
        }
    }

    private void verifySpiral(Random random) {
        for (int spacing : new int[]{NORMAL, OUTER, 8192}) {
            for (long i : new long[]{0, 1, 2, 8, 9, 24, 25, 999_999_999, 1_000_000_000}) {
                checkCenter(i, spacing);
            }
            for (long ring : new long[]{1, 2, 1024, 15810}) {
                long end = (2 * ring + 1) * (2 * ring + 1) - 1;
                for (int corner = 0; corner < 4; corner++) {
                    for (int d = -1; d <= 1; d++) checkCenter(end - 2 * ring * corner + d, spacing);
                }
            }
        }
        for (int i = 0; i < 16_384; i++) {
            checkCenter(random.nextInt(1_000_000_001), random.nextInt(NORMAL, 8193));
        }
        for (long[] bad : new long[][]{{-1, NORMAL}, {1_000_000_001L, NORMAL}, {1, NORMAL - 1}, {1, 8193}}) {
            try {
                rustCenter(bad[0], (int) bad[1]);
                throw new AssertionError("Accepted invalid coordinates");
            } catch (IllegalArgumentException expected) { /* matches DungeonTerrainLayout.at */ }
        }
    }

    private void checkCenter(long i, int spacing) {
        if (!DungeonTerrainLayout.at(i, spacing).equals(rustCenter(i, spacing))) {
            throw new AssertionError("Spiral mismatch: " + i + " @ " + spacing);
        }
    }

    /** Mirror DungeonTemplate's immutable arrays once, at template construction, not per spawn. */
    private final class Template {
        final byte[] x, y, flags;
        final short[] z;
        final BlockState[] states;
        final int[] xyz = new int[MAX_SLICE * 3];
        final MemorySegment sx, sy, sz, output = MemorySegment.ofArray(xyz);

        Template(List<Edit> relative) {
            int n = relative.size();
            x = new byte[n];
            y = new byte[n];
            z = new short[n];
            flags = new byte[n];
            states = new BlockState[n];
            for (int i = 0; i < n; i++) {
                Edit e = relative.get(i);
                x[i] = (byte) e.pos().getX();
                y[i] = (byte) e.pos().getY();
                z[i] = (short) e.pos().getZ();
                flags[i] = (byte) e.flags();
                states[i] = e.state();
            }
            sx = MemorySegment.ofArray(x);
            sy = MemorySegment.ofArray(y);
            sz = MemorySegment.ofArray(z);
        }

        private int call(BlockPos origin, int first, int count) {
            try {
                return (int) translate.invokeExact(sx, sy, sz, x.length, first, count,
                        origin.getX(), origin.getY(), origin.getZ(), output);
            } catch (Throwable failure) {
                throw new AssertionError(failure);
            }
        }

        private Edit read(int first, int i) {
            int p = i * 3;
            return new Edit(new BlockPos(xyz[p], xyz[p + 1], xyz[p + 2]), states[first + i], flags[first + i]);
        }

        void verify(Random random) {
            for (int n : BUDGETS) {
                var origin = new BlockPos(-8192, 69, 4130);
                for (int start = 0; start < x.length; start += n) {
                    checkSlice(origin, start, Math.min(n, x.length - start));
                }
            }
            for (int i = 0; i < 256; i++) {
                var origin = new BlockPos(random.nextInt(-29_000_000, 29_000_001), random.nextInt(-64, 320),
                        random.nextInt(-29_000_000, 29_000_001));
                int start = random.nextInt(x.length);
                checkSlice(origin, start, random.nextInt(Math.min(MAX_SLICE, x.length - start) + 1));
            }
            if (call(BlockPos.ZERO, x.length, 0) != 0 || call(BlockPos.ZERO, x.length, 1) != -1
                    || call(BlockPos.ZERO, -1, 1) != -1 || call(BlockPos.ZERO, 0, MAX_SLICE + 1) != -1) {
                throw new AssertionError("Slice bounds");
            }
        }

        void checkSlice(BlockPos origin, int start, int count) {
            var expected = HerbRealmArenaLayout.createEdits(origin);
            if (call(origin, start, count) != count) throw new AssertionError("Wrong translated count");
            for (int i = 0; i < count; i++) {
                if (!expected.get(start + i).equals(read(start, i))) {
                    throw new AssertionError("Translated edit " + (start + i) + " @ " + origin);
                }
            }
        }

        void verifyApplication(BlockPos origin, int budget) {
            var java = new Application(origin, budget, true);
            var rust = new Application(origin, budget, true);
            var old = new Application(origin, budget, true);
            var buffer = new Application(origin, budget, true);
            for (int first = 0; first < x.length; first += budget) {
                if (java.javaTick() != rust.rustTick() || java.next != rust.next
                        || old.oldTick() != rust.terrain.hash || old.next != rust.next
                        || buffer.bufferTick() != rust.terrain.hash || buffer.next != rust.next
                        || !buffer.terrain.trace.equals(rust.terrain.trace)
                        || !old.terrain.trace.equals(rust.terrain.trace)
                        || !java.terrain.trace.equals(rust.terrain.trace)) {
                    throw new AssertionError("Terrain access mismatch at " + first + " budget " + budget);
                }
                java.terrain.trace.clear();
                rust.terrain.trace.clear();
                old.terrain.trace.clear();
                buffer.terrain.trace.clear();
            }
            if (java.next != 0 || !Arrays.equals(java.terrain.written, rust.terrain.written)
                    || java.terrain.writes == 0 || java.terrain.writes >= x.length / 2) {
                throw new AssertionError("Unexpected final simulated terrain");
            }
            System.out.println("PASS dungeon-apply-" + budget + " / " + java.terrain.reads
                    + " reads, " + java.terrain.writes + " writes, matching ordered traces");
        }

        private final class Application {
            final List<Edit> view;
            final BlockPos origin;
            final int budget;
            final Terrain terrain;
            int next;

            Application(BlockPos origin, int budget, boolean verify) {
                this.origin = origin;
                this.budget = budget;
                view = HerbRealmArenaLayout.createEdits(origin);
                terrain = new Terrain(origin, verify);
            }

            long javaTick() {
                terrain.newTurn();
                next = DungeonTemplate.applySlice(view, next, budget, terrain, terrain, terrain);
                if (next == view.size()) next = 0;
                return terrain.hash;
            }

            long oldTick() {
                terrain.newTurn();
                int end = Math.min(view.size(), next + budget);
                BlockState air = Blocks.AIR.defaultBlockState();
                while (next < end) {
                    Edit edit = view.get(next++);
                    if (!terrain.ready(edit.pos().getX(), edit.pos().getZ())) throw new AssertionError();
                    if (edit.flags() == 2 && edit.state() == air && terrain.apply(edit.pos()) == air) continue;
                    terrain.set(edit.pos(), edit.state(), edit.flags());
                }
                if (next == view.size()) next = 0;
                return terrain.hash;
            }

            long bufferTick() {
                int count = Math.min(budget, x.length - next);
                for (int i = next, p = 0; i < next + count; i++, p += 3) {
                    xyz[p] = origin.getX() + x[i];
                    xyz[p + 1] = origin.getY() + y[i];
                    xyz[p + 2] = origin.getZ() + z[i];
                }
                return consumeBatch(count);
            }

            long rustTick() {
                int count = Math.min(budget, x.length - next);
                if (call(origin, next, count) != count) throw new AssertionError("Translation failed");
                return consumeBatch(count);
            }

            long consumeBatch(int count) {
                terrain.newTurn();
                next = applyTranslated(next, count, terrain, terrain, terrain);
                if (next == x.length) next = 0;
                return terrain.hash;
            }
        }

        private int applyTranslated(int start, int count, Function<BlockPos, BlockState> currentState,
                                    DungeonTemplate.Writer write, DungeonTemplate.Readiness ready) {
            BlockState air = Blocks.AIR.defaultBlockState();
            for (int i = start, p = 0; i < start + count; i++, p += 3) {
                int px = xyz[p], pz = xyz[p + 2];
                if (ready != null && !ready.ready(px, pz)) return i;
                var pos = new BlockPos(px, xyz[p + 1], pz);
                if (flags[i] == 2 && states[i] == air && currentState.apply(pos) == air) continue;
                write.set(pos, states[i], flags[i]);
            }
            return start + count;
        }

        private final class Cursor {
            final List<Edit> view;
            final BlockPos origin;
            final int budget;
            int next;

            Cursor(BlockPos origin, int budget) {
                this.origin = origin;
                this.budget = budget;
                view = HerbRealmArenaLayout.createEdits(origin);
            }

            int advance() {
                int count = Math.min(budget, x.length - next);
                next = next + count == x.length ? 0 : next + count;
                return count;
            }

            long fromView() {
                int first = next, count = advance();
                long hash = 1;
                for (int i = 0; i < count; i++) hash = consume(hash, view.get(first + i));
                return hash;
            }

            long fromArrays() {
                int first = next, count = advance();
                long hash = 1;
                for (int i = first; i < first + count; i++) {
                    var pos = origin.offset(x[i], y[i], z[i]);
                    hash = consume(hash, new Edit(pos, states[i], flags[i]));
                }
                return hash;
            }

            long fromRust() {
                int first = next, count = advance();
                if (call(origin, first, count) != count) throw new AssertionError("Translation failed");
                long hash = 1;
                for (int i = 0; i < count; i++) hash = consume(hash, read(first, i));
                return hash;
            }
        }
    }

    // Unique arena positions: a fixed input snapshot and a separate write target replay a fresh
    // site each sweep. This models palette reads and state writes, not server-side physics or I/O.
    private static final class Terrain implements Function<BlockPos, BlockState>, DungeonTemplate.Writer, DungeonTemplate.Readiness {
        private record Access(BlockPos pos, BlockState state, int flags, boolean write) {}
        private final BlockState[] palette = {Blocks.AIR.defaultBlockState(), Blocks.STONE.defaultBlockState()};
        private final byte[] snapshot = new byte[64 * 64 * 32];
        private final int[] written = new int[snapshot.length];
        private final BlockPos origin;
        private final List<Access> trace;
        private int reads, writes;
        private long chunk;

        void newTurn() { chunk = Long.MIN_VALUE; }

        // Equal warm-chunk gate on each path. No claimed model of real-world chunk latency.
        @Override public boolean ready(int x, int z) {
            long key = net.minecraft.world.level.ChunkPos.pack(x >> 4, z >> 4);
            if (key != chunk) {
                chunk = key;
                hash = hash * 31 + key;
            }
            return true;
        }
        private long hash = 1;

        Terrain(BlockPos origin, boolean verify) {
            this.origin = origin;
            trace = verify ? new ArrayList<>() : null;
            var rng = new Random(0xD06E_193L);
            for (int i = 0; i < snapshot.length; i++) {
                // Mostly empty overhead, with scattered low obstructions that must be cleared.
                if ((i >> 12) <= 6 && rng.nextInt(4) == 0) snapshot[i] = 1;
            }
        }

        private int index(BlockPos pos) {
            int x = pos.getX() - origin.getX() + 32;
            int z = pos.getZ() - origin.getZ() + 32;
            int y = pos.getY() - origin.getY() + 1;
            return (y << 12) | (z << 6) | x;
        }

        @Override public BlockState apply(BlockPos pos) {
            int at = index(pos);
            BlockState state = palette[snapshot[at]];
            reads++;
            hash = hash * 31 + at + snapshot[at];
            if (trace != null) trace.add(new Access(pos, state, 0, false));
            return state;
        }

        @Override public void set(BlockPos pos, BlockState state, int flags) {
            int at = index(pos);
            written[at] = Block.getId(state);
            writes++;
            hash = hash * 31 + at + written[at] + flags;
            if (trace != null) trace.add(new Access(pos, state, flags, true));
        }
    }

    private static long consume(long hash, Edit e) {
        return hash * 31 + e.pos().asLong() + System.identityHashCode(e.state()) + e.flags();
    }
}
