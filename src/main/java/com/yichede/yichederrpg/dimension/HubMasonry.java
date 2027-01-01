package com.yichede.yichederrpg.dimension;

import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import static net.minecraft.world.level.block.Blocks.*;

/** Shared architectural vocabulary. Fixed scenery and the incremental service building use different sinks. */
abstract class HubMasonry {
    static final Block COPPER = CUT_COPPER.waxed().pick(WeatheringCopper.WeatherState.UNAFFECTED);
    static final Block JADE = CUT_COPPER.waxed().pick(WeatheringCopper.WeatherState.OXIDIZED);
    static final Block INK = DEEPSLATE_TILES;
    static final Block PEARL = POLISHED_CALCITE_BRICKS;
    static final int[] SIDES = {-1, 1};

    final boolean mirror;
    final Block tile, roofSlab, beam, metal, lens, light, flame, inlay, pillar;

    HubMasonry(boolean mirror) {
        this.mirror = mirror;
        tile = mirror ? POLISHED_BLACKSTONE_BRICKS : DARK_PRISMARINE;
        roofSlab = mirror ? POLISHED_BLACKSTONE_BRICK_SLAB : DARK_PRISMARINE_SLAB;
        beam = mirror ? STRIPPED_DARK_OAK_LOG : STRIPPED_SPRUCE_LOG;
        metal = mirror ? POLISHED_CALCITE : COPPER;
        lens = STAINED_GLASS.pick(mirror ? DyeColor.MAGENTA : DyeColor.CYAN);
        light = mirror ? PEARLESCENT_FROGLIGHT : SEA_LANTERN;
        flame = mirror ? SOUL_LANTERN : LANTERN;
        inlay = mirror ? CONCRETE.pick(DyeColor.PURPLE) : JADE;
        pillar = mirror ? STRIPPED_WARPED_STEM : STRIPPED_MANGROVE_LOG;
    }

    abstract void set(int x, int y, int z, BlockState state);

    final void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    final void post(int x, int base, int end, int z, Block block) {
        for (int y = base; y <= end; y++) set(x, y, z, block);
    }

    final void lineX(int x0, int x1, int y, int z, Block block) {
        for (int x = x0; x <= x1; x++) set(x, y, z, block);
    }

    final void lineZ(int x, int y, int z0, int z1, Block block) {
        for (int z = z0; z <= z1; z++) set(x, y, z, block);
    }

    static BlockState stairs(Block block, Direction dir, boolean upsideDown) {
        return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir)
                .setValue(BlockStateProperties.HALF, upsideDown ? Half.TOP : Half.BOTTOM);
    }

    static BlockState upper(Block block) {
        return block.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP);
    }

    final void pendant(int x, int supportY, int z, int drop) {
        post(x, supportY - drop + 1, supportY - 1, z, IRON_CHAIN);
        set(x, supportY - drop, z, flame.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    final void lamp(int x, int y, int z) {
        set(x, y, z, CHISELED_TUFF_BRICKS);
        set(x, y + 1, z, light);
        set(x, y + 2, z, roofSlab);
    }

    final void finial(int x, int y, int z, int size) {
        set(x, y, z, metal);
        set(x, y + 1, z, light);
        set(x, y + 2, z, tile);
        post(x, y + 3, y + 2 + size, z, IRON_CHAIN);
    }

    // Half-block courses, a copper ridge, ivory soffits and raised hip ends, not a stack of solid boxes.
    final void roof(int cx, int y, int cz, int rx, int rz, int rise, int opening) {
        int span = Math.min(rx, rz);
        for (int x = -rx; x <= rx; x++) {
            for (int z = -rz; z <= rz; z++) {
                int a = rx - Math.abs(x), b = rz - Math.abs(z);
                int edge = Math.min(a, b), corner = Math.max(a, b);
                if (opening > 0 && edge >= opening) continue;
                int lift = corner == 0 ? 4 : corner == 1 ? 2 : corner <= 3 ? 1 : 0;
                double t = (double) edge / (opening > 0 ? opening : span);
                int h = (int) Math.round(rise * 2 * (0.5 * t + 0.5 * t * t)) + lift;
                int px = cx + x, pz = cz + z, py = y + h / 2;
                boolean rib = a == b || edge == span;
                Block course = rib ? metal : edge == 0 ? INK : edge == 1 ? inlay : tile;
                set(px, py, pz, (h & 1) != 0 || rib ? course : edge < 2 ?
                        (edge == 0 ? DEEPSLATE_TILE_SLAB : course) : roofSlab);
                if (edge == 0) set(px, py - 1, pz, upper(POLISHED_CALCITE_SLAB));
                else set(px, py - 1, pz, edge == 1 ? beam : tile);
                if (rib) set(px, py + 1, pz, DEEPSLATE_TILE_SLAB);
            }
        }
    }
}
