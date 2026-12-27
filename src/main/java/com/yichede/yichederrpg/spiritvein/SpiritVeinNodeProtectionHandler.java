package com.yichede.yichederrpg.spiritvein;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class SpiritVeinNodeProtectionHandler {
    private SpiritVeinNodeProtectionHandler() {
    }

    @SubscribeEvent
    public static void onBreak(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel) || !event.getState().is(ModBlocks.SPIRIT_VEIN_NODE.get())) {
            return;
        }

        event.setCanceled(true);
        Player player = event.getPlayer();
        if (player != null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("靈脈節點不可破壞，也不能手動採集。")
                    .withStyle(ChatFormatting.RED), true);
        }
    }
}
