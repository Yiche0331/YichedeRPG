package com.yichede.yichederrpg.firearm;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.firearm.item.FirearmItem;
import net.minecraft.core.BlockPos;
import net.minecraft.util.TriState;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class FirearmInteractionHandler {
    private FirearmInteractionHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack held = event.getEntity().getItemInHand(event.getHand());
        if (!(held.getItem() instanceof FirearmItem) || !isMenuBlock(event.getLevel(), event.getPos())) {
            return;
        }

        event.setUseBlock(TriState.TRUE);
        event.setUseItem(TriState.FALSE);
    }

    private static boolean isMenuBlock(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getMenuProvider(level, pos) != null) {
            return true;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity instanceof MenuProvider;
    }
}
