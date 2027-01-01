package com.yichede.yichederrpg.dimension;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.function.BiFunction;

/** Uses the same 26.4.1 ProtoChunk fixture as the dungeon tests, not an approximation of a chunk. */
public final class HubLandscapeTest {
    public static void verify(HubChunkGenerator generator, LevelHeightAccessor height, RandomState seed,
                              HolderLookup.Provider registries, boolean mirror,
                              BiFunction<Integer, Integer, ChunkAccess> build) {
        var fresh = new HubIslandSavedData();
        check(fresh.selectLandscape(false), "new island not selected");
        fresh.startGeneration(3, 64);
        fresh.setStructureCursor(742);
        var tag = fresh.save(new CompoundTag(), registries);
        var resumed = HubIslandSavedData.load(tag, registries);
        check(resumed.selectLandscape(true) && resumed.structureCursor() == 742, "lost cloud court during construction");
        resumed.markGenerated(34);
        check(HubIslandSavedData.load(resumed.save(new CompoundTag(), registries), registries).selectLandscape(true),
                "lost completed landscape");
        tag.remove("cloudCourt");
        check(!HubIslandSavedData.load(tag, registries).selectLandscape(false), "replaced old construction");
        var old = new HubIslandSavedData();
        old.markGenerated(34);
        check(!old.selectLandscape(false), "replaced completed island");
        check(!new HubIslandSavedData().selectLandscape(true), "ignored orphan region");
        var keep = new HubIslandSavedData();
        check(!keep.selectLandscape(true) && !HubIslandSavedData.load(keep.save(new CompoundTag(), registries),
                registries).selectLandscape(false), "changing the launch flag switched an existing landscape");

        generator.bindLandscape(true, mirror);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int water = 0, peaks = 0, voids = 0;
        for (int x = -196; x <= 196; x++) {
            for (int z = -196; z <= 196; z++) {
                var rock = HubLandscape.rock(x, z);
                if (rock == HubLandscape.Rock.EMPTY) {
                    voids++;
                    continue;
                }
                check(rock.bottom() >= -64 && rock.bottom() <= rock.top(), "invalid cliff");
                if (rock.top() > 98) peaks++;
                if (!rock.water()) continue;
                water++;
                for (var dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    var next = HubLandscape.rock(x + dir.getStepX(), z + dir.getStepZ());
                    check(next.surface() >= 63 && next.bottom() <= rock.top(), "spill at " + x + "/" + z);
                }
            }
        }
        check(water >= 900 && peaks > 10 && voids > 60000, "lakes, relief or void missing");

        int checked = 0;
        for (int cx = -12; cx <= 11; cx++) {
            for (int cz = -12; cz <= 11; cz++) {
                int near = Math.min(Math.abs(cx), Math.abs(cz));
                if (near > 3 && !(cx == -4 && cz == -4) && (cx + 2 * cz) % 7 != 0) continue;
                ChunkAccess chunk = build.apply(cx, cz);
                for (int x = cx * 16; x < cx * 16 + 16; x++) {
                    for (int z = cz * 16; z < cz * 16 + 16; z++) {
                        int far = Math.max(Math.abs(x), Math.abs(z));
                        int cross = Math.min(Math.abs(x), Math.abs(z));
                        int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                        boolean lakePier = Math.abs(x + 55) <= 1 && z >= -55 && z <= -35;
                        boolean pavilion = Math.abs(x + 55) <= 3 && Math.abs(z + 55) <= 3;
                        if (lakePier || pavilion) {
                            check(!chunk.getBlockState(at.set(x, 65, z)).isAir(), "missing west pier floor");
                            for (int y = 66; y <= 68; y++)
                                check(chunk.getBlockState(at.set(x, y, z)).isAir(), "blocked west pavilion " + at);
                        }
                        if (z >= 10 && z <= 39 && Math.abs(Math.abs(x) - HubLandscape.gardenWalkX(z)) <= 1) {
                            check(!chunk.getBlockState(at.set(x, 66, z)).isAir(), "missing garden walkway");
                            for (int y = 67; y <= 68; y++)
                                check(chunk.getBlockState(at.set(x, y, z)).isAir(), "blocked garden walk " + at);
                        }
                        if (far >= 81 && far <= 122 && cross <= 43) {
                            if (top < 64 || top > 68 || !chunk.getBlockState(at.set(x, top, z)).getFluidState().isEmpty())
                                throw new AssertionError("obstructed spawn " + at.set(x, top, z));
                            checked++;
                        }
                        if (far >= 123 && far <= 163 && cross <= 2) {
                            check(!chunk.getBlockState(at.set(x, 64, z)).isAir(), "bridge gap");
                            for (int y = 65; y <= 66; y++)
                                check(chunk.getBlockState(at.set(x, y, z)).isAir(), "blocked bridge " + at);
                        }
                        if ((x + z) % 67 == 0 || x == 0 || z == 0) {
                            int predicted = generator.getBaseColumn(x, z, height, seed).topBlockY();
                            if (top != predicted) throw new AssertionError("height mismatch at " + x + "," + z
                                    + ": " + top + " vs " + predicted);
                        }
                    }
                }
            }
        }
        check(checked == 4 * 42 * 87, "raid bounds");

        var a = build.apply(0, 0);
        var b = build.apply(0, 0);
        for (int y = -64; y < 90; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    at.set(x, y, z);
                    check(a.getBlockState(at) == b.getBlockState(at), "non-deterministic landscape");
                }
            }
        }
        check(a.getBlockState(at.set(0, 64, 0)).is(mirror ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.SEA_LANTERN), "central pad");
        check(build.apply(10, 0).getBlockState(at.set(173, 92, 0)).is(mirror
                ? Blocks.POLISHED_CALCITE : HubMasonry.COPPER), "beacon ridge");
        var grove = build.apply(-11, 0);
        check(grove.getBlockState(at.set(-171, 75, 0)).is(Blocks.CHERRY_LOG), "hollow flowering tree");
        var quay = build.apply(-1, 10);
        for (int z = 165; z <= 167; z++) {
            check(quay.getBlockState(at.set(-4, 65, z)).is(Blocks.SPRUCE_STAIRS), "quarterdeck access");
            for (int y = 65; y <= 67; y++)
                check(quay.getBlockState(at.set(-3, y, z)).isAir(), "bridge rail obstructs quarterdeck");
        }
        check(quay.getBlockState(at.set(-9, 74, 166)).is(mirror ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.STRIPPED_SPRUCE_LOG), "missing mast");
        check(build.apply(1_000_000, 0).getHighestFilledSectionIndex() < 0, "distant phantom island");
        System.out.println("PASS: Cloud court mirror=" + mirror + " checked " + checked + " raid columns; water=" + water);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
