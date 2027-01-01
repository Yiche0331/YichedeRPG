package com.yichede.yichederrpg.dimension;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static net.minecraft.world.level.block.Blocks.*;
import static com.yichede.yichederrpg.dimension.HubIslandGenerator.TOP_Y;

/** Service floors use the original interaction coordinates. Signed and functional blocks stay in their own phases. */
final class HubPalace extends HubMasonry {
    private final HubBuildPlan plan;

    HubPalace(HubBuildPlan plan, boolean mirror) {
        super(mirror);
        this.plan = plan;
    }

    @Override void set(int x, int y, int z, BlockState state) {
        plan.setBlock(new BlockPos(x, y, z), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    void compass() {
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                int r = Math.round((float) Math.sqrt(x * x + z * z));
                if (r > 12) continue;
                int a = Math.abs(x), b = Math.abs(z);
                int major = Math.max(a, b), minor = Math.min(a, b);
                boolean spoke = minor == 0 || major + minor <= 7 && major - minor <= 1;
                Block stone = switch (r) {
                    case 12 -> CHISELED_TUFF_BRICKS;
                    case 11, 4 -> metal;
                    case 10, 5 -> INK;
                    default -> (x + z & 1) == 0 ? POLISHED_CALCITE : PEARL;
                };
                if (spoke || minor <= 2 && major + 2 * minor <= 8) stone = minor == 0 ? inlay : tile;
                if (r == 4 && spoke || r == 10 && (minor == 0 || a == b)) stone = light;
                set(x, TOP_Y, z, stone);
            }
        }
        set(0, TOP_Y, 0, LODESTONE);
        for (int side : SIDES) {
            for (int z : new int[]{6, -6}) {
                int x = side * 6;
                set(x, 65, z, CHISELED_TUFF_BRICKS);
                directory(x, 66, z, side * Integer.signum(z) < 0 ? 2 : 14,
                        "north", "east", "south", "west");
                lamp(side * 8, 65, z < 0 ? -7 : 7);
            }
        }
    }

    private void directory(int x, int y, int z, int rotation, String... keys) {
        set(x, y, z, DARK_OAK_SIGN.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, rotation));
        for (int i = 0; i < keys.length; i++) keys[i] = "sign.yichederrpg.court." + keys[i];
        plan.sign(new BlockPos(x, y, z), keys);
    }

    void hall() {
        for (int floor = 0; floor < 4; floor++) {
            int y = TOP_Y + 5 * floor;
            boolean north = floor % 2 == 0;
            for (int x = -10; x <= 10; x++) {
                for (int z = -39; z <= -23; z++) {
                    int ax = Math.abs(x), az = Math.abs(z + 31);
                    if (ax + az > 17) continue;
                    int previous = north ? 7 : 5;
                    if (floor > 0 && ax >= previous && ax <= previous + 1 && az <= 2) continue;
                    Block base = ax == 10 || az == 8 ? INK : ax >= 6 || az >= 6 ? SPRUCE_PLANKS :
                            ax == 5 || az == 5 ? beam : floor == 0 ? PEARL : BAMBOO_MOSAIC;
                    if (ax == 2 && az < 6) base = metal;
                    if (ax <= 1 && az < 6) base = ax == 0 ? inlay : tile;
                    if (ax == 4 && (az == 2 || az == 5)) base = light;
                    set(x, y, z, base);
                }
            }
            if (floor > 0) roof(0, y - 1, -31, 14 - floor, 12 - floor, 2, 3);
            for (int side : SIDES) {
                int x = side * 9;
                for (int dz : new int[]{-6, 0, 6}) {
                    column(x, y, -31 + dz);
                    set(side * 10, y + 4, -31 + dz, stairs(DARK_OAK_STAIRS,
                            side < 0 ? Direction.EAST : Direction.WEST, true));
                }
                for (int dz : SIDES) {
                    column(5 * side, y, -31 + 6 * dz);
                    for (int dx = 1; dx <= 4; dx++) {
                        set(side * dx, y + 4, -31 + 6 * dz, beam);
                    }
                    pendant(4 * side, y + 4, -31 + 6 * dz, 1);
                }

                // Flush, alternating flights. Landings at z=-34 and -28 connect both balconies.
                if (floor < 3) {
                    Direction up = north ? Direction.NORTH : Direction.SOUTH;
                    for (int step = 0; step < 5; step++) {
                        int z = north ? -29 - step : -33 + step;
                        int run = north ? 5 : 7;
                        for (int dx = run; dx <= run + 1; dx++) {
                            set(side * dx, y + step + 1, z, stairs(SPRUCE_STAIRS, up, false));
                            if (step > 0) set(side * dx, y + step, z, stairs(DARK_OAK_STAIRS, up.getOpposite(), true));
                        }
                    }
                }
            }
            if (floor > 0) balcony(y, floor);
            service(y, floor);
            for (int s : SIDES) {
                int z = floor == 1 || floor == 3 ? -35 : -27;
                set(s * 7, y + 1, z, CHISELED_TUFF_BRICKS);
                directory(s * 7, y + 2, z, 0, "floor1", "floor2", "floor3", "floor4");
            }
            if (floor == 0 || floor == 3) {
                set(4, y + 1, -35, CHISELED_TUFF_BRICKS);
                directory(4, y + 2, -35, 0, "beyond", "arena");
            }
        }
        roof(0, 85, -31, 12, 10, 6, 0);
        for (int x = -4; x <= 4; x++) set(x, 92, -31, metal);
        for (int s : SIDES) {
            finial(4 * s, 93, -31, 1);
            for (int t : SIDES) {
                post(11 * s, 84, 86, -31 + t * 9, beam);
                pendant(11 * s, 84, -31 + t * 9, 3);
            }
        }
        crown();
        portico();
    }


    private void portico() {
        for (int x = -3; x <= 3; x++) {
            for (int z = -23; z <= -20; z++) {
                post(x, 67, 68, z, AIR);
                set(x, 69, z, z == -21 ? inlay : beam);
            }
        }
        // Fold the main doorway up into the second tier; keep a seven-wide, four-high raid approach.
        for (int s : SIDES) {
            int x = s * 5;
            set(x, 65, -20, CHISELED_TUFF_BRICKS);
            post(x, 66, 71, -20, pillar);
            set(x, 70, -20, metal);
            lineZ(x, 69, -25, -20, beam);
            set(x, 69, -19, beam);
            set(s * 4, 68, -20, stairs(DARK_OAK_STAIRS, s < 0 ? Direction.WEST : Direction.EAST, true));
            post(s * 6, 66, 68, -20, inlay);
            set(s * 6, 65, -20, metal);
            pendant(s * 5, 69, -19, 2);
        }
        lineX(-7, 7, 69, -20, beam);
        lineX(-6, 6, 70, -20, inlay);
        set(0, 70, -20, light);
        roof(0, 71, -20, 8, 3, 3, 0);
        for (int s : SIDES) finial(s * 5, 75, -20, 1);
    }

    private void column(int x, int y, int z) {
        set(x, y + 1, z, CHISELED_TUFF_BRICKS);
        post(x, y + 2, y + 3, z, pillar);
        set(x, y + 4, z, metal);
        if (y == 79) set(x, y + 5, z, beam);
    }

    private void balcony(int y, int floor) {
        for (int side : SIDES) {
            for (int i = -8; i <= 8; i++) {
                if (floor != 3 || side > 0 || Math.abs(i) > 3) {
                    set(i, y + 1, -31 + side * 7, i % 4 == 0 ? metal : DARK_OAK_SLAB);
                }
            }
            for (int z = -36; z <= -26; z++) {
                if (z == -31) continue;
                set(side * 9, y + 1, z, DARK_OAK_SLAB);
                if (Math.abs(z + 31) == 4) {
                    set(side * 9, y + 2, z, lens);
                    set(side * 9, y + 3, z, inlay);
                }
            }
        }
    }

    private void service(int y, int floor) {
        for (int s : SIDES) {
            // Banks of map scrolls, furnace screens, and a split service desk. No inventory or workstation loot.
            for (int x = 2; x <= 4; x++) {
                int px = x * s;
                Block wall = switch (floor) {
                    case 0 -> BOOKSHELF;
                    case 1 -> x == 3 ? SHROOMLIGHT : CHISELED_TUFF;
                    case 2 -> x == 2 ? inlay : POLISHED_CALCITE;
                    default -> x == 4 ? BOOKSHELF : lens;
                };
                set(px, y + 1, -36, beam);
                set(px, y + 2, -36, wall);
                set(px, y + 3, -36, x == 3 ? light : tile);
                if (floor == 3 && x <= 3) post(px, y + 1, y + 3, -36, AIR);
            }
            if (floor == 0) {
                set(s * 3, y + 1, -33, DARK_OAK_SLAB);
                set(s * 4, y + 1, -33, SPRUCE_PLANKS);
                set(s * 4, y + 2, -33, flame);
            } else if (floor == 1) {
                set(s * 3, y + 1, -34, POLISHED_BASALT);
                set(s * 3, y + 2, -34, CHISELED_POLISHED_BLACKSTONE);
            } else if (floor == 2 && s > 0) {
                lamp(3, y + 1, -34);
            }
        }
    }

    // Armillary dial above the guild: an upright brass ecliptic and a smaller transverse lens.
    private void crown() {
        for (int x = -7; x <= 7; x++) {
            for (int h = -7; h <= 7; h++) {
                int d = x * x + h * h;
                if (d >= 42 && d <= 56) set(x, 100 + h, -31, x == 0 || h == 0 ? light : metal);
                if (d >= 20 && d <= 29) set(0, 100 + h, -31 + x, h == 0 ? light : inlay);
                for (int z = -2; z <= 2; z++) {
                    int length = Math.abs(x) + Math.abs(z) + (Math.abs(h) + 1) / 2;
                    if (length <= 2) set(x, 100 + h, -31 + z, length < 2 ? light : lens);
                }
            }
        }
        finial(0, 108, -31, 2);
    }

    void training() {
        int y = HubIslandGenerator.TRAINING_ARENA_BASE_Y;
        int cz = HubIslandGenerator.TRAINING_ARENA_CENTER_Z;
        for (int z = -13; z <= 13; z++) {
            for (int x = -13; x <= 13; x++) {
                int ax = Math.abs(x), az = Math.abs(z);
                if (ax + az > 23) continue;
                int r = (int) Math.round(Math.hypot(x, z));
                boolean edge = ax == 13 || az == 13 || ax + az == 23;
                Block base = edge ? INK : r == 9 ? inlay : r == 8 ? metal :
                        r == 0 || r == 5 && (ax == 0 || az == 0) ? SEA_LANTERN :
                        r > 9 ? TUFF_BRICKS : (ax == az || x == 0 || z == 0) ? POLISHED_TUFF : POLISHED_CALCITE;
                set(x, y, cz + z, base);
                if (!edge || z == 13 && ax <= 2) continue;
                set(x, y - 1, cz + z, tile);
                set(x, y + 1, cz + z, Math.max(ax, az) == 13 ? PEARL : metal);
                boolean rib = ax % 5 == 0 && az == 13 || az % 5 == 0 && ax == 13 || ax + az == 23;
                if (rib) {
                    post(x, y + 2, y + 4, cz + z, pillar);
                    set(x, y + 5, cz + z, light);
                    set(x, y + 6, cz + z, roofSlab);
                } else {
                    post(x, y + 2, y + 3, cz + z, STAINED_GLASS.pick(mirror ? DyeColor.PURPLE : DyeColor.LIGHT_BLUE));
                    set(x, y + 4, cz + z, beam);
                }
            }
        }

        for (int s : SIDES) {
            for (int z = cz - 2; z <= cz + 2; z++)
                set(s * 12, y + 1, z, CARPET.pick(s < 0 ? DyeColor.RED : DyeColor.BLUE));
            for (int t : SIDES) {
                int x = s * 10, z = cz + t * 10;
                post(x, 65, 67, z, CHISELED_TUFF_BRICKS);
                post(x, 68, 73, z, pillar);
                post(x, 74, 78, z, tile);
                for (int k = 1; k <= 3; k++) {
                    set(x + k, 74 + k, z, beam);
                    set(x - k, 74 + k, z, beam);
                    set(x, 74 + k, z + k, beam);
                    set(x, 74 + k, z - k, beam);
                }
                roof(s * 11, y + 6, cz + t * 11, 4, 4, 3, 0);
                finial(s * 11, y + 10, cz + t * 11, 2);
            }
        }

        // Extend one course into the top balcony to cover the half-height roof at the threshold.
        for (int z = -50; z <= -38; z++) {
            for (int x = -3; x <= 3; x++) {
                int ax = Math.abs(x);
                set(x, y, z, ax == 3 ? beam : ax == 2 ? inlay : SPRUCE_PLANKS);
                if (ax == 3) {
                    set(x, y + 1, z, tile);
                    set(x, y - 1, z, beam);
                    if (Math.floorMod(z, 5) == 0) {
                        set(x, y + 2, z, flame);
                        pendant(x, y - 1, z, 2);
                    }
                }
            }
        }
        for (int x = -1; x <= 1; x++) {
            set(x, y + 1, -50, DARK_OAK_FENCE_GATE.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        }
        for (int s : SIDES) {
            set(s * 2, y + 1, -50, PEARL);
            post(s * 3, y + 1, y + 4, -50, pillar);
        }
        lineX(-4, 4, y + 5, -50, metal);
        lineX(-5, 5, y + 6, -50, tile);
        // High transverse arch supports the ring over the existing return portal.
        for (int s : SIDES) {
            int x = s * 5;
            post(x, 65, 71, -62, pillar);
            set(x, 70, -62, metal);
            set(s * 4, 71, -62, lens);
            set(s * 3, 72, -62, light);
            post(x, 73, 78, -62, tile);
        }
        lineX(-6, 6, 72, -62, beam);
        lineX(-7, 7, 73, -62, tile);
        for (int s : SIDES) pendant(s * 6, 72, -62, 3);
    }

    void pool() {
        for (int side : SIDES) {
            for (int dz : SIDES) {
                int x = side * 5, z = -48 + 5 * dz;
                set(x, 66, z, inlay);
                set(x, 67, z, lens);
                set(x, 68, z, light);
                set(x, 69, z, roofSlab);
            }
            for (int z = -53; z <= -43; z++) {
                set(side * 7, 64, z, z % 3 == 0 ? light : inlay);
            }
        }
    }
}
