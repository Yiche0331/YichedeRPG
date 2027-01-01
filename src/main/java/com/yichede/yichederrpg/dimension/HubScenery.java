package com.yichede.yichederrpg.dimension;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseColumn;

import java.util.Arrays;

import static com.yichede.yichederrpg.dimension.HubLandscape.*;
import static net.minecraft.world.level.block.Blocks.*;

/** Compact, immutable per-chunk stencil. Builders die after baking; no per-tick scans or chunk tickets. */
final class HubScenery {
    private static final int SIDE = 2 * (LIMIT / 16 + 1);
    private final Stroke[] chunks = new Stroke[SIDE * SIDE];

    private record Stroke(int[] starts, short[] y, BlockState[] states) {}

    private static int index(int x, int z) {
        return (z / 16 + SIDE / 2) * SIDE + x / 16 + SIDE / 2;
    }

    static HubScenery create(boolean mirror) {
        Builder b = new Builder(mirror);
        b.groves();
        b.streets();
        b.grounds();
        b.harbor();
        b.gardens();
        b.eastMarket();
        b.outposts();
        b.suspension();
        return b.freeze();
    }

    void write(ChunkAccess chunk, int x0, int z0, BlockPos.MutableBlockPos pos) {
        Stroke stroke = chunks[index(x0, z0)];
        if (stroke == null) return;
        for (int col = 0; col < 256; col++) {
            for (int i = stroke.starts[col]; i < stroke.starts[col + 1]; i++) {
                int y = stroke.y[i];
                if (y >= chunk.getMinY() && y <= chunk.getMaxY())
                    chunk.setBlockState(pos.set(x0 + (col & 15), y, z0 + (col >> 4)), stroke.states[i]);
            }
        }
    }

    void column(NoiseColumn result, int x, int z, LevelHeightAccessor height) {
        Stroke stroke = chunks[index(x & ~15, z & ~15)];
        if (stroke == null) return;
        int col = (x & 15) + (z & 15) * 16;
        for (int i = stroke.starts[col]; i < stroke.starts[col + 1]; i++) {
            int y = stroke.y[i];
            if (y >= height.getMinY() && y <= height.getMaxY()) result.setSolid(y);
        }
    }

    private static final class Builder extends HubMasonry {
        private final Long2ObjectOpenHashMap<BlockState> map = new Long2ObjectOpenHashMap<>(65536);

        Builder(boolean mirror) { super(mirror); }

        @Override void set(int x, int y, int z, BlockState state) {
            if (Math.abs(x) > LIMIT || Math.abs(z) > LIMIT || state.hasBlockEntity() || state.isAir())
                throw new IllegalStateException("Invalid sky stencil at " + x + "," + y + "," + z + ": " + state);
            map.put(BlockPos.asLong(x, y, z), state);
        }

        HubScenery freeze() {
            var scene = new HubScenery();
            long[] ordered = new long[map.size()];
            int i = 0;
            for (var entry : map.long2ObjectEntrySet()) {
                long key = entry.getLongKey();
                int x = BlockPos.getX(key), z = BlockPos.getZ(key);
                int chunk = index(x & ~15, z & ~15);
                int col = (x & 15) + (z & 15) * 16;
                ordered[i++] = ((long) chunk << 24) | (long) col << 16 | (BlockPos.getY(key) & 65535);
            }
            Arrays.sort(ordered);
            for (int start = 0; start < ordered.length;) {
                int chunk = (int) (ordered[start] >> 24), end = start + 1;
                while (end < ordered.length && ordered[end] >> 24 == chunk) end++;
                int x0 = (chunk % SIDE - SIDE / 2) * 16;
                int z0 = (chunk / SIDE - SIDE / 2) * 16;
                var stroke = new Stroke(new int[257], new short[end - start], new BlockState[end - start]);
                int p = start;
                for (int c = 0; c < 256; c++) {
                    while (p < end && (ordered[p] >> 16 & 255) == c) {
                        short y = (short) ordered[p];
                        stroke.y[p - start] = y;
                        long key = BlockPos.asLong(x0 + (c & 15), y, z0 + (c >> 4));
                        stroke.states[p - start] = map.get(key);
                        p++;
                    }
                    stroke.starts[c + 1] = p - start;
                }
                scene.chunks[chunk] = stroke;
                start = end;
            }
            return scene;
        }

        private void groves() {
            // The central aprons and the four outer mob fans are kept clear of random obstructions.
            for (int u = -22; u <= 22; u++) {
                for (int v = -22; v <= 22; v++) {
                    int bits = hash(u, v, 412);
                    if ((bits & 31) < 11) continue;
                    int x = u * 8 + (bits >> 5 & 3), z = v * 8 + (bits >> 7 & 3);
                    if (levelGround(x, z) || reserved(x, z)) continue;
                    Rock base = rock(x, z);
                    if (base == Rock.EMPTY || base.water() || base.top() > 100) continue;
                    tree(x, z, 5 + (bits >> 9 & 7), bits >> 12 & 7);
                }
            }
            for (int x = -135; x <= 135; x++) {
                for (int z = -135; z <= 135; z++) {
                    int bits = hash(x, z, 77);
                    if ((bits & 15) != 0 || levelGround(x, z) || reserved(x, z)) continue;
                    Rock base = rock(x, z);
                    if (base == Rock.EMPTY || base.water() || base.top() >= 78) continue;
                    int y = base.top() + 1;
                    if (map.containsKey(BlockPos.asLong(x, y, z))) continue;
                    Block plant = switch (bits >> 4 & 15) {
                        case 0 -> ALLIUM;
                        case 1 -> OXEYE_DAISY;
                        case 2 -> AZURE_BLUET;
                        case 3, 4, 5 -> FERN;
                        case 6 -> MOSSY_COBBLESTONE_SLAB;
                        default -> SHORT_GRASS;
                    };
                    set(x, y, z, plant);
                }
            }
            for (int s : SIDES) {
                tree(16 * s, -12, 10, 5);
                tree(14 * s, 10, 9, 7);
                tree(21 * s, -45, 13, 0);
                tree(16 * s, -64, 9, 6);
                tree(29 * s, 47, 10, 7);
                tree(28 * s, 70, 12, 1);
                tree(20 * s, -73, 11, 3);
            }
        }

        private boolean reserved(int x, int z) {
            int a = Math.abs(x), b = Math.abs(z);
            return Math.min(a, b) < 17 || Math.max(a, b) >= 75 && Math.min(a, b) <= 49
                    || x >= -81 && x <= 82 && z >= -47 && z < 0
                    || a <= 46 && z < -36 && z >= -84
                    || a <= 37 && z > 9 && z < 89
                    || a > 99 && b > 91 && b < 130;
        }

        private void tree(int x, int z, int height, int variety) {
            Rock ground = rock(x, z);
            if (ground == Rock.EMPTY || ground.water()) return;
            int y = ground.top(), wind = (hash(x, z, 19) & 1) == 0 ? -1 : 1;
            boolean pine = variety < 4;
            Block bark = pine ? SPRUCE_LOG : variety == 5 ? CHERRY_LOG : DARK_OAK_LOG;
            post(x, y + 1, y + height, z, bark);
            Block leaf = switch (variety) {
                case 0, 1, 2 -> SPRUCE_LEAVES;
                case 3 -> mirror ? PALE_OAK_LEAVES : DARK_OAK_LEAVES;
                case 4 -> mirror ? PALE_OAK_LEAVES : ORANGE_POPLAR_LEAVES;
                case 5, 6 -> mirror ? FLOWERING_AZALEA_LEAVES : CHERRY_LEAVES;
                default -> mirror ? PALE_OAK_LEAVES : YELLOW_POPLAR_LEAVES;
            };
            BlockState leaves = leaf.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            if (pine) {
                for (int n = 0; n < height - 2; n++) {
                    int r = n == 0 ? 0 : Math.min(4, 1 + n / 3 - (n % 3 == 2 ? 1 : 0));
                    canopy(x + (n > 3 ? wind : 0), y + height + 1 - n, z, r, leaves);
                }
            } else {
                for (int n = 0; n < 5; n++) {
                    int sx = n == 0 ? 0 : n < 3 ? wind : -wind;
                    int sz = n == 0 ? 0 : (n & 1) == 1 ? -1 : 1;
                    int h = y + height - (n == 0 ? 0 : (n + 1) % 3 + 1);
                    if (sx != 0) {
                        set(x + sx, h - 1, z, bark);
                        set(x + sx, h, z, bark);
                        set(x + sx, h, z + sz, bark);
                        set(x + 2 * sx, h, z + sz, bark);
                    }
                    for (int q = -1; q <= 2; q++) {
                        canopy(x + 2 * sx, h + q, z + 2 * sz, q == 2 ? 1 : q == 0 ? 3 : 2, leaves);
                    }
                }
            }
        }

        private final int[] heights = new int[(2 * LIMIT + 1) * (2 * LIMIT + 1)];

        private int surface(int x, int z) {
            int ix = (z + LIMIT) * (2 * LIMIT + 1) + x + LIMIT;
            if (heights[ix] == 0) heights[ix] = rock(x, z).surface();
            return heights[ix];
        }

        private void canopy(int x, int y, int z, int r, BlockState leaf) {
            for (int a = -r; a <= r; a++) {
                for (int b = -r; b <= r; b++) {
                    if (a * a + b * b > r * r + (hash(x + a, z + b, y) & 3) / 2) continue;
                    if (Math.abs(x + a) <= LIMIT && Math.abs(z + b) <= LIMIT && surface(x + a, z + b) < y)
                        map.putIfAbsent(BlockPos.asLong(x + a, y, z + b), leaf);
                }
            }
        }

        private void streets() {
            for (int i = -130; i <= 130; i++) {
                for (int j = -3; j <= 3; j++) {
                    pave(i, j, j);
                    if (i < -77 || i > -23 && i < 55 || i > 75) pave(j, i, j);
                }
            }
            for (int side : SIDES) {
                for (int z = -82; z <= -10; z++) {
                    for (int w = -2; w <= 2; w++) pave((15 + w) * side, z, w);
                }
                for (int z = 20; z <= 83; z++) {
                    for (int w = -2; w <= 2; w++) pave((19 + w) * side, z, w);
                }
                for (int i = 18; i <= 70; i += 16) {
                    lamp(i * side, 65, 5);
                    if (i > 30) lamp(i * side, 65, -5);
                }
                for (int x = 8; x <= 31; x++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        pave(side * x, -20 + dz, dz);
                        if (side < 0 || x <= 23) pave(side * x, -32 + dz, dz);
                    }
                }
                for (int x = -19; x <= 19; x++) {
                    for (int dz = -2; dz <= 2; dz++) pave(x, (side == 1 ? 24 : 82) + dz, dz);
                }
                for (int dz : new int[]{-16, 17}) lamp(side * 9, 65, dz);
            }
            for (int s : SIDES) {
                for (int k = 82; k <= 122; k += 8) {
                    for (int dx : SIDES) {
                        set(k * s, 64, dx * 3, light);
                        set(dx * 3, 64, k * s, light);
                    }
                }
            }
            for (int x = -73; x <= -13; x++)
                for (int dz = -2; dz <= 2; dz++) pave(x, -32 + dz, dz);
            for (int x = -16; x <= 33; x++)
                for (int dz = -2; dz <= 2; dz++) pave(x, -57 + dz, dz);
            for (int z = -60; z <= -24; z++)
                for (int dx = -2; dx <= 2; dx++) pave(33 + dx, z, dx);
            for (int x = -15; x <= 15; x++)
                for (int dz = -2; dz <= 2; dz++) pave(x, -80 + dz, dz);
        }

        private void pave(int x, int z, int cross) {
            int r = Math.abs(cross), bits = hash(x, z, 3) & 15;
            set(x, 64, z, r == 3 ? tile : r == 2 ? TUFF_BRICKS :
                    cross == 0 && (x + z) % 8 == 0 ? light : bits < 3 ? STONE_BRICKS :
                            bits == 4 ? POLISHED_TUFF : POLISHED_ANDESITE);
        }


        private void grounds() {
            // Clipped courtyard gardens: small beds and benches, not a ring of obstructions around the spawn.
            for (int s : SIDES) {
                for (int t : SIDES) {
                    bed(23 * s, 8 * t, 6, 2);
                    bed(10 * s, 28 + 8 * t, 4, 2);
                    bed(27 * s, 29 + 6 * t, 3, 2);
                }
                bed(8 * s, 43, 4, 2);
                bed(23 * s, -14, 4, 2);
                for (int offset : new int[]{10, 27, 47}) {
                    int x = 6 * s;
                    for (int z = offset; z < offset + 3; z++) {
                        set(x, 65, z, stairs(SPRUCE_STAIRS, s < 0 ? Direction.WEST : Direction.EAST, false));
                    }
                    for (int z : new int[]{offset - 1, offset + 3}) {
                        set(x, 65, z, CHISELED_TUFF);
                        set(x, 66, z, SPRUCE_SLAB);
                    }
                }
                for (int i = 0; i < 2; i++) {
                    int x = (12 + 3 * i) * s;
                    int z = 32 + i;
                    post(x, 65, 67 - i, z, ANDESITE);
                    set(x, 68 - i, z, MOSSY_COBBLESTONE_SLAB);
                    set(x + s, 65, z, TUFF);
                    set(x - s, 65, z + 1, MOSSY_COBBLESTONE);
                }
            }
            bed(26, -33, 3, 3);
            bed(-41, -27, 5, 2);
            bed(38, -14, 3, 2);
            // A paved link leads from the guild's side aisle to the existing garden path.
            for (int x = 11; x <= 24; x++) {
                for (int dz = -1; dz <= 1; dz++) pave(x, -24 + dz, dz);
            }
        }

        private void bed(int cx, int cz, int rx, int rz) {
            BlockState bush = (mirror ? PALE_OAK_LEAVES : FLOWERING_AZALEA_LEAVES)
                    .defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            for (int dx = -rx; dx <= rx; dx++) {
                for (int dz = -rz; dz <= rz; dz++) {
                    int x = cx + dx, z = cz + dz;
                    double r = (double) (dx * dx) / (rx * rx) + (double) (dz * dz) / (rz * rz);
                    if (r > 1.05 || surface(x, z) != 64 || map.containsKey(BlockPos.asLong(x, 65, z))
                            || map.containsKey(BlockPos.asLong(x, 64, z))) continue;
                    int bits = hash(x, z, 117);
                    if (r > 0.81) {
                        set(x, 65, z, (bits & 1) == 0 ? MOSSY_STONE_BRICK_SLAB : TUFF_BRICK_SLAB);
                    } else if (dz == 0 && (bits & 3) != 0) {
                        set(x, 65, z, bush);
                    } else {
                        set(x, 64, z, GRASS_BLOCK);
                        set(x, 65, z, switch (bits & 7) {
                            case 0, 1 -> mirror ? ALLIUM : ORANGE_TULIP;
                            case 2, 3 -> OXEYE_DAISY;
                            case 4 -> mirror ? AZURE_BLUET : RED_TULIP;
                            default -> FERN;
                        });
                    }
                }
            }
        }

        private void harbor() {
            // Open-sided longhouse at the animal quay with a sweeping, barrel-vaulted ridge.
            for (int s : SIDES) {
                int center = s * 15;
                for (int z = 53; z <= 77; z++) {
                    int gable = Math.min(z - 53, 77 - z);
                    for (int w = -4; w <= 4; w++) {
                        int x = center + w, a = Math.abs(w);
                        int h = 71 + (4 - a) / 2 + (gable < 2 ? 1 : 0);
                        set(x, h, z, a == 0 ? metal : a == 4 ? inlay : tile);
                        set(x, h - 1, z, upper(a == 4 ? POLISHED_CALCITE_SLAB : SPRUCE_SLAB));
                        if (a <= 3) set(x, 64, z, a == 3 ? beam : SPRUCE_PLANKS);
                    }
                    if ((z - 55) % 5 == 0) {
                        for (int t : SIDES) {
                            post(center + t * 3, 65, 69, z, beam);
                            set(center + t * 3, 65, z, CHISELED_TUFF);
                        }
                        lineX(center - 3, center + 3, 70, z, pillar);
                        pendant(center, 70, z, 2);
                    }
                }
                for (int z : new int[]{53, 77}) {
                    post(center, 65, 70, z, pillar);
                    set(center, 67, z, light);
                }
            }

            for (int z : new int[]{52, 78}) {
                for (int s : SIDES) {
                    post(s * 5, 65, 70, z, pillar);
                    set(s * 5, 66, z, metal);
                    pendant(s * 4, 69, z, 2);
                }
                lineX(-6, 6, 69, z, beam);
                lineX(-7, 7, 70, z, inlay);
                lineX(-7, 7, 71, z, roofSlab);
                set(0, 70, z, light);
            }
        }

        private void gardens() {
            // Red moon gate, cedar boardwalk and a lotus pavilion west of the central axis.
            int gx = -32;
            for (int z = -40; z <= -24; z++) {
                for (int j = -8; j <= 8; j++) {
                    int r = (z + 32) * (z + 32) + j * j;
                    if (r < 33 || r > 62 || j < -4) continue;
                    set(gx, 69 + j, z, r >= 51 ? tile : pillar);
                    if (r > 47) set(gx + 1, 69 + j, z, r > 55 ? metal : beam);
                }
            }
            for (int s : SIDES) {
                post(gx, 65, 69, -32 + s * 7, CHISELED_TUFF_BRICKS);
                post(gx, 65, 69, -32 + s * 6, pillar);
            }
            for (int z = -56; z <= -35; z++) {
                for (int x = -57; x <= -53; x++) set(x, 65, z, SPRUCE_PLANKS);
                if (z > -50 && z % 6 == 0) {
                    post(-53, 60, 66, z, beam);
                    post(-57, 60, 66, z, beam);
                    set(-53, 67, z, flame);
                }
            }
            for (int i = -2; i <= 2; i++) set(-55 + i, 65, -34, stairs(SPRUCE_STAIRS, Direction.NORTH, false));
            bower(-55, 65, -55, 5);
            bower(-62, 65, -32, 5);
            // Pair of reflecting gardens at the arrival court; bridge rails stop short of the cross street.
            for (int s : SIDES) {
                for (int z = 10; z <= 39; z++) {
                    int cx = s * gardenWalkX(z);
                    for (int i = -2; i <= 2; i++) set(cx + i, 66, z, i == 0 ? BAMBOO_MOSAIC : SPRUCE_PLANKS);
                    if (z % 6 == 0) {
                        for (int t : SIDES) {
                            int x = cx + t * 2;
                            post(x, 60, 67, z, beam);
                            set(x, 68, z, flame);
                        }
                    }
                }
                for (int x = 17; x <= 47; x++) {
                    int floor = x < 33 ? 64 : x < 36 ? 65 : 66;
                    for (int z = 37; z <= 40; z++) {
                        set(x * s, floor, z, SPRUCE_PLANKS);
                        if (floor > 64) post(x * s, 63, floor - 1, z, TUFF_BRICKS);
                    }
                }
                bower(43 * s, 66, 10, 4);
            }
        }

        private void bower(int cx, int y, int cz, int r) {
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (Math.abs(x) + Math.abs(z) > 2 * r - 2) continue;
                    set(cx + x, y, cz + z, Math.abs(x) == r || Math.abs(z) == r ? beam : BAMBOO_MOSAIC);
                }
            }
            for (int a : SIDES) {
                for (int b : SIDES) {
                    int x = cx + a * (r - 1), z = cz + b * (r - 1);
                    post(x, y - 7, y + 1, z, beam);
                    post(x, y + 2, y + 5, z, pillar);
                    set(x, y + 5, z, metal);
                    lineX(cx - r, cx + r, y + 6, z, beam);
                    lineZ(x, y + 6, cz - r, cz + r, beam);
                    pendant(x, y + 6, z + b, 2);
                }
            }
            roof(cx, y + 6, cz, r + 2, r + 2, 4, 0);
            finial(cx, y + 11, cz, 2);
        }

        private void eastMarket() {
            // Cloth stalls framing the medicinal garden. Keep all harvest squares in their original rows.
            for (int n = 0; n < 3; n++) {
                int cx = 49 + 10 * n;
                Block shade = CONCRETE.pick(switch (n) {
                    case 0 -> mirror ? DyeColor.BLUE : DyeColor.RED;
                    case 1 -> mirror ? DyeColor.PURPLE : DyeColor.CYAN;
                    default -> mirror ? DyeColor.MAGENTA : DyeColor.ORANGE;
                });
                for (int x = cx - 4; x <= cx + 4; x++) {
                    for (int z = -43; z <= -38; z++) {
                        set(x, 64, z, SPRUCE_PLANKS);
                        set(x, 69 + (z < -41 ? 1 : 0), z, (x - cx) % 3 == 0 ? PEARL : shade);
                    }
                    if ((x - cx) % 3 != 0) set(x, 68, -38, shade);
                    set(x, 65, -39, x == cx ? metal : BAMBOO_SLAB);
                }
                for (int side : SIDES) {
                    int x = cx + side * 4;
                    post(x, 65, 69, -42, beam);
                    post(x, 65, 68, -38, beam);
                    pendant(cx + side * 3, 69, -39, 2);
                }
            }

            // An irrigation wheel on a hewn axle with eight radial paddles.
            for (int dz = -6; dz <= 6; dz++) {
                for (int h = -6; h <= 6; h++) {
                    int r = dz * dz + h * h;
                    if (r < 31 && h != 0 && dz != 0 && Math.abs(dz) != Math.abs(h) || r > 42) continue;
                    for (int x = 75; x <= 77; x++)
                        set(x, 71 + h, dz - 24, r >= 31 ? x == 76 ? SPRUCE_PLANKS : metal : beam);
                }
            }
            for (int x : new int[]{74, 78}) {
                post(x, 65, 71, -24, CHISELED_TUFF_BRICKS);
                set(x, 71, -24, light);
            }
            for (int z : new int[]{-27, -21}) {
                post(42, 65, 69, z, pillar);
                set(42, 68, z, metal);
            }
            lineZ(42, 69, -28, -20, beam);
            roof(42, 70, -24, 2, 5, 2, 0);
        }

        private void outposts() {
            for (int side : SIDES) {
                for (int i = 125; i <= 166; i++) {
                    for (int w = -3; w <= 3; w++) {
                        boolean border = Math.abs(w) == 3;
                        Block deck = border ? beam : w == 0 ? BAMBOO_MOSAIC : SPRUCE_PLANKS;
                        set(i * side, 64, w, deck);
                        set(w, 64, i * side, deck);
                        if (!border) continue;
                        set(i * side, 65, w, tile);
                        // The south-west rail meets the open deck here. Keep the stairs clear.
                        if (side < 0 || w > 0 || i < 165) set(w, 65, i * side, tile);
                        int arch = Math.min(8, 1 + Math.abs(i - 141) / 2);
                        post(i * side, 63 - arch, 63, w, beam);
                        post(w, 63 - arch, 63, i * side, beam);
                        if (i % 9 == 0) {
                            set(i * side, 66, w, flame);
                            set(w, 66, i * side, flame);
                            pendant(i * side, 63 - arch, w, 3);
                            pendant(w, 63 - arch, i * side, 3);
                        }
                    }
                }
            }
            bower(0, 64, -171, 7);
            westernGrove();
            eastBeacon();
            sailQuay();
            watch(-119, 93, -112, 3);
            watch(115, 86, -116, 2);
            watch(103, 77, 119, 1);
            tree(-127, 95, 18, 5);
        }


        // Three different destinations beyond the four bridges: shaft, flowering shrine and sail quay.
        private void eastBeacon() {
            for (int h = 0; h < 22; h++) {
                int r = h < 2 ? 5 : h < 6 ? 4 : h < 16 ? 3 : h < 18 ? 5 : 4;
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        int a = Math.max(Math.abs(dx), Math.abs(dz)), b = Math.min(Math.abs(dx), Math.abs(dz));
                        if (a + b > r + r / 2 || a < r && h > 1 && h < 16 && a + b < r + r / 2) continue;
                        if (h < 5 && h > 0 && dx <= 0 && Math.abs(dz) < 2) continue;
                        Block stone = h == 0 || h == 1 || h == 6 || h == 16 || h == 17 ? tile :
                                h >= 18 ? b == 0 ? metal : a < r ? light : lens :
                                h % 4 == 0 ? inlay : b == 0 ? pillar : POLISHED_CALCITE;
                        set(173 + dx, 64 + h, dz, stone);
                    }
                }
            }
            for (int z = -4; z <= 4; z++) lineX(169, 177, 86, z, beam);
            roof(173, 87, 0, 6, 6, 5, 0);
            finial(173, 93, 0, 4);
            for (int i = 159; i <= 173; i++) {
                for (int j = -2; j <= 2; j++) set(i, 64, j, SPRUCE_PLANKS);
            }
            for (int z : SIDES) lamp(165, 65, z * 4);
        }

        private void westernGrove() {
            for (int x = -181; x <= -157; x++) {
                for (int z = -13; z <= 13; z++) {
                    int distance = (x + 170) * (x + 170) + z * z;
                    if (distance < 106 && distance > 77) set(x, 64, z, distance < 91 ? metal : PEARL);
                    if (x >= -167 && Math.abs(z) <= 2) set(x, 64, z, BAMBOO_MOSAIC);
                }
            }

            BlockState flowers = (mirror ? PALE_OAK_LEAVES : CHERRY_LEAVES)
                    .defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            BlockState tips = (mirror ? FLOWERING_AZALEA_LEAVES : CHERRY_LEAVES)
                    .defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            // A single rooted trunk and six irregular limbs. Each turn is connected on a block face.
            for (int x = -173; x <= -169; x++) {
                for (int z = -2; z <= 2; z++) {
                    int d = Math.abs(x + 171) + Math.abs(z);
                    if (d > 2) continue;
                    post(x, 64, d == 2 ? 66 : 78 - d * 4, z, CHERRY_LOG);
                }
            }
            for (int s : SIDES) {
                for (int k = 2; k <= 5; k++) {
                    set(-171 + k * s, 65, 0, k == 5 ? DARK_OAK_SLAB : CHERRY_LOG);
                    set(-171, 65, s * k, k == 5 ? MOSSY_COBBLESTONE_SLAB : CHERRY_LOG);
                }
                post(-161, 65, 71, 4 * s, pillar);
                set(-161, 66, 4 * s, metal);
                set(-161, 71, 5 * s, beam);
                lamp(-170, 65, s * 9);
                bed(-166, s * 6, 3, 2);
                bed(-176, s * 5, 3, 2);
                tree(-180, 7 * s, s < 0 ? 8 : 10, 1);
            }
            lineZ(-161, 70, -5, 5, beam);
            lineZ(-161, 72, -6, 6, tile);
            lineZ(-161, 73, -6, 6, roofSlab);
            for (int s : SIDES) pendant(-161, 70, 3 * s, 3);
            for (int[] limb : new int[][]{{5, 4, 74}, {6, -3, 76}, {-4, -6, 75}, {-6, 3, 78},
                    {-1, 7, 77}, {1, -2, 82}}) {
                int x = -171, y = 70, z = 0;
                int steps = Math.max(Math.abs(limb[0]), Math.abs(limb[1]));
                for (int i = 1; i <= steps; i++) {
                    double t = (double) i / steps;
                    int px = -171 + (int) Math.round(t * limb[0]), pz = (int) Math.round(t * limb[1]);
                    int py = 70 + (int) Math.round(Math.sqrt(t) * (limb[2] - 70));
                    post(x, y, py, z, CHERRY_LOG);
                    set(px, py, z, CHERRY_LOG);
                    set(px, py, pz, CHERRY_LOG);
                    x = px; y = py; z = pz;
                }
                for (int i = -1; i <= 3; i++)
                    canopy(x, y + i, z, i == 3 ? 2 : i <= 0 ? 3 : 5, i < 0 ? tips : flowers);
                if (Math.abs(limb[0]) >= 4) pendant(x, y, z, 4);
            }
        }

        private void sailQuay() {
            // Three stairs connect the south pier to a raised quarterdeck, clear of the bridge.
            for (int x = -9; x <= 6; x++) {
                for (int z = 157; z <= 176; z++) {
                    if (x > 0 && z > 170 - x / 2) continue;
                    set(x, 64, z, x % 5 == 0 ? beam : SPRUCE_PLANKS);
                    if (z == 176 || x == 6 || x == -9 && (z < 163 || z > 169)) {
                        set(x, 65, z, INK);
                        if ((x + z) % 5 == 0) set(x, 66, z, flame);
                    }
                }
            }
            for (int x = -24; x <= -4; x++) {
                int bow = x + 24, stern = -4 - x;
                int width = Math.min(5, Math.min(1 + bow / 2, 3 + stern));
                int floor = bow < 4 ? 67 - bow / 2 : stern < 4 ? 65 : 64;
                for (int dz = -width; dz <= width; dz++) {
                    int z = 166 + dz;
                    int edge = width - Math.abs(dz);
                    int keel = Math.min(63, 58 + Math.abs(dz) + Math.max(0, 4 - bow));
                    post(x, keel, floor, z, edge <= 1 ? DARK_OAK_PLANKS : beam);
                    set(x, floor, z, edge == 0 ? metal : x % 5 == 0 ? beam : SPRUCE_PLANKS);
                    if (edge == 0 && (x < -16 || x > -11 || dz > 0)) {
                        set(x, floor + 1, z, inlay);
                        if (x % 4 == 0) set(x, floor + 2, z, flame);
                    }
                }
            }
            for (int x = -16; x <= -9; x++) {
                for (int z = 158; z <= 160; z++) set(x, 64, z, SPRUCE_PLANKS);
                if (x % 4 == 0) {
                    post(x, 60, 65, 158, beam);
                    set(x, 66, 158, flame);
                }
            }
            for (int z = 165; z <= 167; z++) {
                set(-4, 65, z, stairs(SPRUCE_STAIRS, Direction.WEST, false));
            }
            for (int x : new int[]{-17, -9}) {
                int height = x == -17 ? 21 : 16;
                post(x, 65, 64 + height, 166, beam);
                for (int y = 0; y < height - 5; y++) {
                    int w = 1 + (height - 5 - y) / 3;
                    int curve = (int) Math.round(2.5 * Math.sin((double) y / (height - 5) * Math.PI));
                    int px = x - curve - 1;
                    for (int dz = -w; dz <= w; dz++) {
                        boolean emblem = Math.abs(dz) + Math.abs(y - (height - 5) / 2) == 2;
                        Block cloth = emblem ? metal : y == 0 || Math.abs(dz) == w ? inlay :
                                WOOL.pick(mirror ? DyeColor.LIGHT_BLUE : DyeColor.WHITE);
                        set(px, 69 + y, 166 + dz, cloth);
                    }
                    if (y % 4 == 0 || y == height - 6) {
                        lineZ(px + 1, 69 + y, 166 - w, 166 + w, beam);
                        lineX(px + 1, x, 69 + y, 166, beam);
                    }
                }
                lineZ(x, 68, 160, 172, metal);
                lineX(x, x + 4, 64 + height, 166, inlay);
                lineX(x + 1, x + 3, 63 + height, 166, WOOL.pick(mirror ? DyeColor.MAGENTA : DyeColor.RED));
                pendant(x, 68, 161, 2);
                pendant(x, 68, 171, 2);
            }
        }

        // Four inert resonators under the cliffs. No fluid sources, ticking blocks, loot or new particles.
        private void suspension() {
            for (int side : SIDES) {
                for (int sign : SIDES) {
                    int x = 63 * side, z = 57 * sign;
                    int y = -1;
                    for (int dx = -12; dx <= 12; dx++) {
                        for (int dz = -12; dz <= 12; dz++) {
                            int r = (int) Math.round(Math.hypot(dx, dz));
                            if (r == 12 || r == 11 || r == 8) {
                                set(x + dx, y, z + dz, r == 12 ? tile : r == 8 ? inlay : metal);
                                if (r == 11 && (dx == 0 || dz == 0 || Math.abs(dx) == Math.abs(dz))) {
                                    set(x + dx, y - 1, z + dz, light);
                                    int end = rock(x + dx, z + dz).bottom();
                                    post(x + dx, y + 1, end, z + dz, IRON_CHAIN);
                                }
                            }
                            if (r > 5) continue;
                            int span = Math.abs(dx) + Math.abs(dz);
                            for (int h = -16; h <= 8; h++) {
                                int width = (h < 0 ? 16 + h : 8 - h) / (h < 0 ? 3 : 2);
                                if (span > width) continue;
                                Block gem = span < width ? (span < 2 ? light : inlay) : lens;
                                if (h == 1 || h == -1) gem = tile;
                                if (h == -16 || h == 0 && (dx == 0 || dz == 0)) gem = light;
                                set(x + dx, y + h, z + dz, gem);
                            }
                        }
                    }
                }
            }
        }

        private void watch(int x, int y, int z, int floors) {
            for (int i = 0; i < floors; i++) {
                int r = 6 - i, base = y + 7 * i;
                for (int side : SIDES) {
                    for (int t = -r; t <= r; t++) {
                        for (int h = 1; h <= 6; h++) {
                            Block wall = h == 1 ? INK : h >= 5 || t % 3 == 0 ? pillar :
                                    h == 2 ? PEARL : h == 3 ? light : inlay;
                            set(x + side * r, base + h, z + t, wall);
                            set(x + t, base + h, z + side * r, wall);
                        }
                    }
                }
                roof(x, base + 6, z, r + 3, r + 3, i == floors - 1 ? 5 : 2, 0);
            }
            finial(x, y + 7 * floors + 5, z, 5);
        }
    }
}
