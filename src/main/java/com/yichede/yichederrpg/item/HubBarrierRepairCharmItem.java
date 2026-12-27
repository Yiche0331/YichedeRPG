package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.hubraid.HubRaidManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

@SuppressWarnings({"null", "MissingNullability"})
public class HubBarrierRepairCharmItem extends NamedItem {
    public HubBarrierRepairCharmItem(Properties properties) {
        super("結界修復符", properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer && HubRaidManager.useBarrierRepairCharm(serverPlayer, stack)) {
            player.getCooldowns().addCooldown(stack, 20 * 5);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.FAIL;
    }
}
