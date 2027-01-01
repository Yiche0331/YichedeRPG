package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.block.DormantChaosFruitTreeCoreBlock;
import com.yichede.yichederrpg.blockentity.DormantChaosFruitTreeCoreBlockEntity;
import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static net.minecraft.world.level.block.Blocks.*;

/** A freestanding bower behind the crown. All coordinates below are offsets from the living core. */
final class ChaosGrove extends HubMasonry {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final String[] DIRECTORY = {"sign.yichederrpg.grove.title",
            "sign.yichederrpg.grove.use", "sign.yichederrpg.grove.target"};
    private final BlockPos core;
    private final BlockPos directory;
    private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    private final Block bark, gem;

    private ChaosGrove(boolean mirror, BlockPos core) {
        super(mirror);
        this.core = core;
        directory = core.offset(3, 1, 5);
        bark = mirror ? STRIPPED_WARPED_STEM : DARK_OAK_WOOD;
        gem = mirror ? SEA_LANTERN : PEARLESCENT_FROGLIGHT;
        paving();
        bower();
        flankingBeds();
        set(3, 0, 5, CHISELED_TUFF_BRICKS);
        set(3, 1, 5, DARK_OAK_SIGN.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 1));
    }

    @Override void set(int x, int y, int z, BlockState state) {
        if (x == 0 && y == 0 && z == 0 || Math.abs(x) > 10 || z < -12 || z > 7)
            throw new IllegalStateException("Grove outside its plot or in the core");
        blocks.put(core.offset(x, y, z), state);
    }

    static HubBuildPlan plan(boolean mirror, BlockPos core) {
        ChaosGrove grove = new ChaosGrove(mirror, core);
        HubBuildPlan plan = new HubBuildPlan();
        grove.blocks.forEach((pos, state) -> plan.setBlock(pos, state, FLAGS));
        plan.sign(grove.directory, DIRECTORY);
        return plan;
    }

    // A continuous light stone aisle, with a pair of fronds curling back to the pool of light.
    private void paving() {
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 5; z++) {
                int a = Math.abs(x), b = Math.abs(z), radius = x*x + z*z;
                if (radius > 64 || a + b > 10) continue;
                Block floor = radius > 49 ? tile : radius > 40 ? inlay :
                        radius > 27 ? INK : radius > 18 ? metal :
                                (a + b & 1) == 0 ? PEARL : POLISHED_CALCITE;
                if (b <= 1 && a > 4 || a <= 1 && z >= 3) floor = PEARL;
                if (a == 0 && z >= 1) floor = z % 3 == 2 ? gem : AMETHYST_BLOCK;
                if (a == 1 && z >= 2) floor = tile;
                if (a == 2 && z >= 3) floor = metal;
                if (a == b && a > 2) floor = gem;
                if (radius <= 2) floor = a + b == 1 ? gem : POLISHED_BLACKSTONE;
                set(x, -1, z, floor);
            }
        }
        for (int s : SIDES) {
            for (int[] p : new int[][]{{2,1},{3,1},{3,2},{4,2},{5,2},{5,1},{5,0},{4,-1},{3,-2},{2,-2},{1,-3}})
                set(p[0]*s, -1, p[1], p[1] == 0 ? gem : AMETHYST_BLOCK);
            for (int[] p : new int[][]{{1,-1},{2,-1},{2,0},{2,1},{3,1}})
                set(p[0]*s, 0, p[1], ModBlocks.CHAOS_FRUIT_TREE_ROOTS.get().defaultBlockState()
                        .setValue(BlockStateProperties.AXIS, p[0] == 2 ? Direction.Axis.Z : Direction.Axis.X));
        }
    }

    // The fruit layer starts at +7 and the crown spans +/-8. Keep all tall wood behind z=-8.
    private void bower() {
        for (int s : SIDES) {
            for (int d = 0; d < 4; d++) {
                int x = (4 + d) * s;
                post(x, 0, d / 2, -7 - d / 2, bark);
                post(x, 0, 2, -9, bark);
            }
            post(6*s, 0, 7, -9, bark);
            post(7*s, 0, 5, -9, bark);
            post(7*s, 4, 8, -10, bark);
            post(6*s, 6, 9, -10, bark);
            post(5*s, 8, 10, -10, bark);
            post(4*s, 9, 11, -10, bark);
            post(3*s, 10, 11, -10, bark);
            post(2*s, 11, 11, -10, bark);
            post(5*s, 2, 4, -9, bark);
            set(4*s, 4, -9, bark);
            set(4*s, 5, -9, bark);
            set(3*s, 5, -9, metal);
            set(3*s, 6, -9, gem);
            set(5*s, 3, -8, metal);
            set(6*s, 4, -8, metal);
            set(7*s, 5, -8, metal);
            set(8*s, 6, -10, bark);
            set(8*s, 7, -10, bark);
            set(9*s, 7, -10, bark);
            set(9*s, 7, -9, bark);
            pendant(9*s, 7, -9, s < 0 ? 2 : 3);
        }
        lineX(-1, 1, 11, -10, bark);
        set(0, 10, -10, bark);
        set(0, 10, -9, metal);
        post(-4, 11, 12, -11, bark);
        frond(-8, 8, -10, 2, 1);
        frond(-7, 9, -10, 3, 1);
        frond(-4, 12, -11, 3, 1);
        frond(-3, 12, -10, 2, 1);
        frond(-1, 13, -11, 3, 1);
        frond(2, 12, -10, 2, 1);
        frond(4, 11, -10, 2, 1);
        frond(6, 10, -11, 3, 1);
        frond(8, 8, -10, 2, 1);
        frond(4, 6, -10, 1, 1);
        frond(-5, 5, -10, 2, 1);

        // A single hanging seed: two jade sepals, a purple husk and a bright heart.
        set(0, 9, -9, bark);
        set(-1, 9, -9, JADE);
        set(-2, 10, -9, JADE);
        set(1, 9, -9, JADE);
        set(2, 9, -9, JADE);
        for (int h = 5; h <= 8; h++) {
            int span = h == 5 ? 0 : 1;
            for (int x = -span; x <= span; x++) {
                set(x, h, -10, AMETHYST_BLOCK);
                set(x, h, -9, x == -1 && h == 8 ? metal : AMETHYST_BLOCK);
            }
        }
        set(0, 7, -9, gem);
        set(0, 6, -9, mirror ? STAINED_GLASS.pick(DyeColor.CYAN) : STAINED_GLASS.pick(DyeColor.MAGENTA));
        set(0, 6, -10, gem);
        for (int s : SIDES) {
            set(2*s, 7, -9, metal);
            set(2*s, 6, -9, metal);
            set(s, 5, -9, metal);
        }
        set(0, 4, -9, metal);
        pendant(0, 4, -9, 2);
    }

    private void frond(int x, int y, int z, int rx, int rz) {
        BlockState leaf = mirror ? PALE_OAK_LEAVES.defaultBlockState() : FLOWERING_AZALEA_LEAVES.defaultBlockState();
        leaf = leaf.setValue(BlockStateProperties.PERSISTENT, true);
        for (int i = -rx; i <= rx; i++) {
            for (int j = -rz; j <= rz; j++) {
                int r = Math.abs(i) + Math.abs(j);
                if (r > rx || Math.abs(x+i) > 10) continue;
                int bits = HubLandscape.hash(x+i, z+j, y);
                set(x+i, y, z+j, leaf);
                if (r < rx && (bits & 3) != 0) set(x+i, y+1, z+j, leaf);
                if (r == rx && (bits & 3) == 0 && j == 1) set(x+i, y-1, z+j, leaf);
            }
        }
    }

    private void flankingBeds() {
        for (int s : SIDES) {
            // Bent exposed roots, with open sightlines from the road to the central bud.
            for (int i = 0; i <= 6; i++) {
                int x = (6 + (i < 2 ? 0 : i < 5 ? 1 : 0)) * s;
                int z = i - 7;
                post(x, 0, Math.max(0, 3-i), z, bark);
                set(x+s, 0, z, MOSS_BLOCK);
                if (i == 3 || i == 5) set(x+s, 1, z, ALLIUM);
                set(x-s, 0, z, i % 3 == 0 ? metal : tile);
            }
            for (int[] p : new int[][]{{4,0},{5,0},{6,0},{6,1},{6,2},{5,3},{5,4},{4,4}}) {
                set(p[0]*s, 0, p[1], MOSS_BLOCK);
                if ((p[0]+p[1]) % 3 == 0) set(p[0]*s, 1, p[1], ALLIUM);
                else set(p[0]*s, 1, p[1], FLOWERING_AZALEA);
            }
            int x = s*5;
            set(x, 0, 2, CHISELED_TUFF);
            set(x, 1, 2, metal);
            set(x, 2, 2, gem);
            set(x, 3, 2, roofSlab);
            set(4*s, 0, -3, tile);
            set(4*s, 1, -3, gem);
            set(4*s, 2, -3, roofSlab);
        }
    }

    // One preflight when a player naturally loads the existing service chunks. Do not place a
    // single block unless the old sign, platform, roots and every new destination are untouched.
    static void upgrade(ServerLevel level, BlockPos core) {
        BlockPos oldSign = core.south(4);
        if (!level.getBlockState(oldSign).is(JUNGLE_WALL_SIGN)
                || !(level.getBlockEntity(oldSign) instanceof SignBlockEntity sign)
                || !(level.getBlockEntity(core) instanceof DormantChaosFruitTreeCoreBlockEntity)
                || level.getBlockState(core).getValue(DormantChaosFruitTreeCoreBlock.WILD)) return;
        var original = SignText.EMPTY.asMutable().setColor(DyeColor.BLACK)
                .setLine(1, Component.translatable("sign.yichederrpg.dormant_chaos_tree"))
                .setTextGlowing(true).asImmutable();
        if (!original.equals(sign.getText(SignTextSlot.FRONT))
                || !SignText.EMPTY.equals(sign.getText(SignTextSlot.BACK)) || sign.isWaxed()) return;
        boolean grown = level.getBlockState(core).getValue(DormantChaosFruitTreeCoreBlock.GROWN);
        var grove = new ChaosGrove(ModDimensions.isRPGHubMirror(level), core);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 5; z++) {
                if (x == 0 && z == 0) continue;
                int a = Math.abs(x), b = Math.abs(z);
                BlockPos pos = core.offset(x, 0, z);
                if (grown && Math.max(a, b) <= 2) {
                    grove.blocks.remove(pos);
                    continue;
                }
                if (a + b <= 3 || a + b == 4 && Math.min(a, b) == 0 || x == 0 && z == 5)
                    grove.blocks.putIfAbsent(pos, AIR.defaultBlockState());
            }
        }

        for (BlockPos pos : grove.blocks.keySet()) {
            int x = pos.getX() - core.getX(), z = pos.getZ() - core.getZ();
            int y = pos.getY() - core.getY();
            if (level.getBlockState(pos) != originalAt(x, y, z)) return;
        }
        grove.blocks.forEach((pos, state) -> level.setBlock(pos, state, FLAGS));
        HubIslandGenerator.setSignLines(level, grove.directory, List.of(DIRECTORY));
    }

    private static BlockState originalAt(int x, int y, int z) {
        int a = Math.abs(x), b = Math.abs(z);
        if (y == -1) {
            if (a <= 4 && b <= 4 && a + b <= 5)
                return (a + b == 5 ? DEEPSLATE_TILES : MOSSY_STONE_BRICKS).defaultBlockState();
            return GRASS_BLOCK.defaultBlockState();
        }
        if (y == 0) {
            if (x == 0 && z == 5) return DARK_OAK_LOG.defaultBlockState();
            if (x == 0 && z == 4) return JUNGLE_WALL_SIGN.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
            if (a + b <= 3 || a + b == 4 && Math.min(a, b) == 0)
                return ModBlocks.CHAOS_FRUIT_TREE_ROOTS.get().defaultBlockState();
        }
        return AIR.defaultBlockState();
    }
}
