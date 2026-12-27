package com.yichede.yichederrpg.spiritpool;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class SpiritPoolProtectionHandler {
    private SpiritPoolProtectionHandler() {
    }

    @SubscribeEvent
    public static void onBreak(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel) || !isPoolBlock(event.getState())) {
            return;
        }
        event.setCanceled(true);
        Player player = event.getPlayer();
        if (player != null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                    Component.literal("\u805a\u9748\u6c60\u8207\u9748\u8108\u6838\u5fc3\u7121\u6cd5\u76f4\u63a5\u7834\u58de\u3002").withStyle(ChatFormatting.RED), true);
        }
    }

    private static boolean isPoolBlock(BlockState state) {
        return state.is(ModBlocks.SPIRIT_POOL_CORE.get())
                || state.is(ModBlocks.SPIRIT_POOL_FRAME.get())
                || state.is(ModBlocks.SPIRIT_POOL_LIQUID.get())
                || state.is(ModBlocks.HUB_RAID_CORE.get());
    }
}
