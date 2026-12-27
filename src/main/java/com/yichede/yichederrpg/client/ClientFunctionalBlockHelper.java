package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class ClientFunctionalBlockHelper {
    private ClientFunctionalBlockHelper() {
    }

    public static boolean isLookingAtFunctionalBlock(Minecraft mc) {
        if (mc.level == null || !(mc.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        return isFunctionalBlockInteractionTarget(mc.level, hit.getBlockPos());
    }

    public static boolean isFunctionalBlockInteractionTarget(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getMenuProvider(level, pos) != null) {
            return true;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof MenuProvider) {
            return true;
        }
        return isKnownRpgInteractiveBlock(state);
    }

    private static boolean isKnownRpgInteractiveBlock(BlockState state) {
        return state.is(ModBlocks.HERB_ESSENCE_EXTRACTOR.get())
                || state.is(ModBlocks.SPIRIT_GATHERING_PLATFORM.get())
                || state.is(ModBlocks.SPIRIT_TALISMAN_ALTAR.get())
                || state.is(ModBlocks.FIVE_DOMAIN_ALTAR.get())
                || state.is(ModBlocks.SPIRIT_STONE_GRINDING_TABLE.get())
                || state.is(ModBlocks.SPIRIT_ENERGY_FURNACE.get())
                || state.is(ModBlocks.PSYNERGY_COMPRESSOR.get())
                || state.is(ModBlocks.PSYNERGY_TURRET.get())
                || state.is(ModBlocks.PSYNERGY_TELEPORT_ARRAY.get())
                || state.is(ModBlocks.BROKEN_PSYNERGY_TELEPORT_ARRAY.get())
                || state.is(ModBlocks.PSYNERGY_TELEPORT_ARRAY_PART.get())
                || state.is(ModBlocks.QIANKUN_CHEST_I.get())
                || state.is(ModBlocks.QIANKUN_CHEST_II.get())
                || state.is(ModBlocks.QIANKUN_CHEST_III.get())
                || state.is(ModBlocks.XUMI_CHEST_I.get())
                || state.is(ModBlocks.XUMI_CHEST_II.get())
                || state.is(ModBlocks.XUMI_CHEST_III.get())
                || state.is(ModBlocks.JIEZI_CHEST.get())
                || state.is(ModBlocks.SPIRIT_FORGING_ANVIL.get())
                || state.is(ModBlocks.SPIRIT_FARMLAND_INFUSER.get())
                || state.is(ModBlocks.SPIRIT_VEIN_STABILIZER.get())
                || state.is(ModBlocks.SPIRIT_VEIN_NODE.get())
                || state.is(ModBlocks.SPIRIT_POOL_CORE.get())
                || state.is(ModBlocks.SPIRIT_POOL_FRAME.get())
                || state.is(ModBlocks.DORMANT_CHAOS_FRUIT_TREE_CORE.get())
                || state.is(ModBlocks.CHAOS_DAO_FRUIT_BLOCK.get())
                || state.is(ModBlocks.ROUGH_ALCHEMY_FURNACE.get())
                || state.is(ModBlocks.BRONZE_ALCHEMY_FURNACE.get())
                || state.is(ModBlocks.BLACK_IRON_ALCHEMY_FURNACE.get())
                || state.is(ModBlocks.SPIRIT_ALCHEMY_FURNACE.get())
                || state.is(ModBlocks.HEAVENLY_ALCHEMY_FURNACE.get())
                || state.is(ModBlocks.CHAOS_ALCHEMY_FURNACE.get());
    }
}
