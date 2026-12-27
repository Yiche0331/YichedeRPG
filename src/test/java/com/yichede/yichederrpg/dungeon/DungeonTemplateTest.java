package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.dungeon.HerbRealmDungeon.Edit;
import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;

/** Runs after the real event core is registered in the isolated maintenance fixture. */
public final class DungeonTemplateTest {
    private DungeonTemplateTest() {}

    public static List<Edit> uncachedGarden(BlockPos origin) {
        return HerbRealmArenaLayout.buildEdits(origin);
    }

    public static void run() throws Exception {
        registerHerbs();
        BlockPos first = new BlockPos(-8259, 73, 2049);
        BlockPos second = new BlockPos(14337, 108, -9091);
        int fixed = 0;
        for (var theme : DungeonEncounterLayouts.Theme.values()) {
            var view = DungeonEncounterLayouts.create(theme, first);
            check(DungeonEncounterLayouts.build(theme, first).equals(view), "ordered encounter " + theme);
            fixed += view.size();
        }
        var shell = DungeonEncounterLayouts.caveShell(second);
        var cave = AncientCaveArenaLayout.createPlacements(first);
        check(DungeonEncounterLayouts.buildShell(second).equals(shell), "ordered natural cave");
        check(AncientCaveArenaLayout.buildPlacements(first).equals(cave), "ordered dedicated cave");
        fixed += shell.size() + cave.size();
        for (var type : DungeonManager.DungeonType.values()) {
            fixed += DungeonSpawnPlatformLayout.create(type, second).size();
        }

        Random before = new Random(1234), after = new Random(1234);
        var expected = originalPreparation(first, before);
        var plan = HerbRealmDungeon.createPreparationEdits(first, after);
        check(expected.equals(plan) && before.nextLong() == after.nextLong(), "ordered herb plan and RNG");
        var next = HerbRealmDungeon.createPreparationEdits(second, new Random(243));
        check(originalPreparation(second, new Random(243)).equals(next), "second origin and seed");
        check(!plan.equals(HerbRealmDungeon.createPreparationEdits(first, new Random(243))), "per-run crop selection");
        check(expected.equals(plan), "new runs cannot alter an earlier plan");
        try {
            plan.set(0, next.getFirst());
            throw new AssertionError("mutable shared plan");
        } catch (UnsupportedOperationException expectedFailure) {
            // The fixed and randomized sections are read-only to consumers.
        }
        checkFootprintAndSnapshot();
        checkInterruptedSlices(plan);
        int writes = simulate(plan, 180);
        check(simulate(plan, 700) == writes, "same edits for both preparation budgets");
        fixed += plan.size() - 810; // 3 x 9 x 15 x 2 edits belong to the per-run crop selection.
        System.out.println("PASS: ordered dungeon templates / " + fixed + " fixed edits / "
                + plan.size() + " herb steps / " + writes + " writes on simulated initially empty terrain");
    }

    // Original ordering, absolute coordinates and spawn-relative offsets, without consulting caches.
    private static List<Edit> originalPreparation(BlockPos spawn, Random random) {
        var edits = new ArrayList<Edit>();
        HerbRealmDungeon.addEntryPath(edits, spawn);
        edits.addAll(HerbRealmArenaLayout.buildEdits(spawn.offset(0, -11, 34)));
        HerbRealmDungeon.addSpawnRouteAirWalls(edits, spawn);
        BlockPos field = spawn.offset(0, -11, 150);
        HerbRealmDungeon.addFieldBase(edits, field);
        edits.addAll(HerbRealmDungeon.createPlots(field, HerbRealmDungeon.selectHerbs(random)));
        edits.addAll(HerbRealmDungeon.createPortalEdits(spawn.offset(0, -11, 136)));
        return edits;
    }

    private static void checkFootprintAndSnapshot() {
        var source = new ArrayList<>(List.of(new Edit(BlockPos.ZERO, Blocks.AIR.defaultBlockState(), 2),
                new Edit(new BlockPos(32, -9, 0), Blocks.STONE.defaultBlockState(), 3)));
        int[] reads = {0};
        var template = new DungeonTemplate<>(source, (pos, state, flags) -> {
            reads[0]++;
            return new Edit(pos, state, flags);
        });
        var mutable = new BlockPos.MutableBlockPos(-1, 77, 15);
        var view = template.at(mutable);
        source.clear();
        mutable.set(0, 0, 0);
        Set<Long> chunks = new HashSet<>(Set.of(ChunkPos.pack(-1, 0), ChunkPos.pack(0, 0), ChunkPos.pack(1, 0)));
        check(DungeonTemplate.coveredBy(view, chunks) && reads[0] == 0, "bounds check without materializing edits");
        chunks.remove(ChunkPos.pack(0, 0));
        check(DungeonTemplate.coveredBy(view, chunks), "sparse plan footprint");
        chunks.remove(ChunkPos.pack(1, 0));
        check(!DungeonTemplate.coveredBy(view, chunks), "reject missing chunk");
        check(view.get(1).equals(new Edit(new BlockPos(31, 68, 15), Blocks.STONE.defaultBlockState(), 3)),
                "snapshot source and mutable origin");
        int previousReads = reads[0];
        List<Edit> writes = new ArrayList<>();
        check(DungeonTemplate.applySlice(view, 0, 2, p -> Blocks.STONE.defaultBlockState(),
                (pos, state, flags) -> writes.add(new Edit(pos, state, flags))) == 2, "template slice size");
        check(previousReads == reads[0] && view.equals(writes), "template writes directly without Edit factory");
        try {
            view.clear();
            throw new AssertionError("template accepted mutation");
        } catch (UnsupportedOperationException expectedFailure) {
            check(template.at(BlockPos.ZERO).size() == 2, "immutable shared template");
        }
    }

    private static void checkInterruptedSlices(List<Edit> plan) {
        // A loaded stone fixture forces each operation to be observable, including air clears.
        var out = new ArrayList<Edit>();
        DungeonTemplate.Writer write = (pos, state, flags) -> out.add(new Edit(pos, state, flags));
        int stalled = DungeonTemplate.applySlice(plan, 0, 700, p -> { throw new AssertionError("read before load"); },
                write, (x, z) -> false);
        check(stalled == 0 && out.isEmpty(), "unloaded first position");
        int cursor = 0;
        var random = new Random(195);
        while (cursor < plan.size()) {
            int[] allowance = {1 + random.nextInt(699)};
            int expected = Math.min(plan.size(), cursor + allowance[0]);
            cursor = DungeonTemplate.applySlice(plan, cursor, 700, p -> Blocks.STONE.defaultBlockState(), write,
                    (x, z) -> allowance[0]-- > 0);
            check(cursor == expected && out.size() == expected, "cold chunk must not skip or repeat a step");
        }
        check(out.equals(plan), "every edit, flag and overlap preserved across cold chunks");
    }

    private static int simulate(List<Edit> plan, int budget) {
        var air = Blocks.AIR.defaultBlockState();
        Map<BlockPos, BlockState> actual = new HashMap<>(), expected = new HashMap<>();
        List<Edit> trace = new ArrayList<>(budget), reference = new ArrayList<>(budget);
        int[] writes = {0};
        for (int i = 0; i < plan.size();) {
            int start = i;
            trace.clear();
            reference.clear();
            i = DungeonTemplate.applySlice(plan, i, budget, pos -> actual.getOrDefault(pos, air), (pos, state, flags) -> {
                writes[0]++;
                trace.add(new Edit(pos, state, flags));
                actual.put(pos, state);
            });
            check(i == Math.min(plan.size(), start + budget), "skips consume budget");
            for (int j = start; j < i; j++) {
                Edit edit = plan.get(j);
                if (edit.flags() == 2 && edit.state() == air && expected.getOrDefault(edit.pos(), air) == air) continue;
                reference.add(edit);
                expected.put(edit.pos(), edit.state());
            }
            check(reference.equals(trace), "ordered writes and flags across preparation parts");
            for (int j = start; j < i; j++) {
                BlockPos pos = plan.get(j).pos();
                check(actual.getOrDefault(pos, air) == expected.getOrDefault(pos, air), "same state after each turn");
            }
        }
        check(writes[0] < plan.size(), "redundant air writes skipped");
        return writes[0];
    }

    @SuppressWarnings("unchecked")
    private static void registerHerbs() throws Exception {
        var field = DeferredRegister.class.getDeclaredField("entries");
        field.setAccessible(true);
        var entries = (Map<DeferredHolder<Block, ? extends Block>, Supplier<? extends Block>>) field.get(ModBlocks.BLOCKS);
        for (var holder : List.of(ModBlocks.SPIRIT_FARMLAND, ModBlocks.BLOODBUD_HERB, ModBlocks.MANADEW_FLOWER,
                ModBlocks.WINDBREATH_HERB, ModBlocks.SPIRITROOT_HERB, ModBlocks.EMBERCAP_FUNGUS,
                ModBlocks.FROSTLOTUS_FLOWER, ModBlocks.THUNDERVEIN_HERB, ModBlocks.MOONSHADE_LEAF,
                ModBlocks.SUNFLARE_BLOSSOM, ModBlocks.EARTHMARROW_ROOT, ModBlocks.JADEHEART_HERB,
                ModBlocks.SOULBLOOM_ORCHID)) {
            if (holder.isBound()) continue;
            Block block = entries.get(holder).get();
            Registry.register(BuiltInRegistries.BLOCK, holder.getId(), block);
            for (var state : block.getStateDefinition().getPossibleStates()) state.initCache();
        }
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
