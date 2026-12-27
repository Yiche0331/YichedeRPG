package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.equipment.EquipmentLevelHelper;
import com.yichede.yichederrpg.equipment.RiftHunterBowHelper;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.util.PlayerRewardDelivery;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Random;

@SuppressWarnings({"null", "MissingNullability"})
public class RiftHunterBowBoxItem extends Item {
    public RiftHunterBowBoxItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            stripLegacyLevel(stack);
            int equipmentLevel = EquipmentLevelHelper.clampLevel(serverPlayer.experienceLevel);
            ItemStack reward = RiftHunterBowHelper.createRandomBow(
                    new Random(serverPlayer.getRandom().nextLong()),
                    equipmentLevel
            );
            boolean consumesBox = !serverPlayer.getAbilities().instabuild;
            boolean replacesHeldStack = consumesBox && stack.getCount() == 1;
            if (!serverPlayer.getAbilities().instabuild) {
                stack.shrink(1);
            }
            if (replacesHeldStack) {
                serverPlayer.setItemInHand(hand, reward.copy());
            } else {
                PlayerRewardDelivery.giveOrDrop(serverPlayer, reward);
            }
            serverPlayer.getInventory().setChanged();
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable(
                    "message.yichederrpg.rift_hunter_bow_box.opened",
                    reward.getHoverName()
            ).withStyle(ChatFormatting.GOLD), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.rift_hunter_bow_box.use")
                .withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.translatable("tooltip.yichederrpg.rift_hunter_bow_box.level")
                .withStyle(ChatFormatting.GRAY));
    }

    private static void stripLegacyLevel(ItemStack stack) {
        if (RpgItemDataBridge.has(stack, ModDataComponents.EQUIPMENT_LEVEL)) {
            RpgItemDataBridge.remove(stack, ModDataComponents.EQUIPMENT_LEVEL);
        }
    }
}
