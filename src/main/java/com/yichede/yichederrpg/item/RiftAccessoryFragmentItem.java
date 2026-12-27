package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.util.PlayerRewardDelivery;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class RiftAccessoryFragmentItem extends Item {
    public static final int FRAGMENTS_PER_BOX = 80;

    public RiftAccessoryFragmentItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            boolean necklace = serverPlayer.isShiftKeyDown();
            ItemStack reward = new ItemStack(necklace
                    ? ModItems.RIFT_NECKLACE_ACCESSORY_BOX.get()
                    : ModItems.RIFT_RING_ACCESSORY_BOX.get());

            if (!serverPlayer.getAbilities().instabuild && countFragments(serverPlayer) < FRAGMENTS_PER_BOX) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable(
                        "message.yichederrpg.rift_accessory_fragment.not_enough",
                        FRAGMENTS_PER_BOX
                ).withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }

            if (serverPlayer.getAbilities().instabuild && serverPlayer.getInventory().getFreeSlot() < 0) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable(
                        "message.yichederrpg.rift_accessory_box.inventory_full"
                ).withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }

            if (!serverPlayer.getAbilities().instabuild) {
                consumeFragments(serverPlayer, FRAGMENTS_PER_BOX);
            }

            if (serverPlayer.getItemInHand(hand).isEmpty()) {
                serverPlayer.setItemInHand(hand, reward.copy());
            } else {
                PlayerRewardDelivery.giveOrDrop(serverPlayer, reward);
            }
            serverPlayer.getInventory().setChanged();
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable(
                    "message.yichederrpg.rift_accessory_fragment.exchanged",
                    reward.getHoverName()
            ).withStyle(ChatFormatting.GOLD), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.rift_accessory_fragment.use", FRAGMENTS_PER_BOX)
                .withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.translatable("tooltip.yichederrpg.rift_accessory_fragment.use_necklace", FRAGMENTS_PER_BOX)
                .withStyle(ChatFormatting.GRAY));
    }

    private static int countFragments(ServerPlayer player) {
        int count = countFragments(player.getInventory().getNonEquipmentItems());
        count += countFragments(java.util.List.of(player.getOffhandItem()));
        return count;
    }

    private static int countFragments(List<ItemStack> stacks) {
        int count = 0;
        for (ItemStack stack : stacks) {
            if (stack.is(ModItems.RIFT_ACCESSORY_FRAGMENT.get())) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void consumeFragments(ServerPlayer player, int amount) {
        int remaining = consumeFragments(player.getInventory().getNonEquipmentItems(), amount);
        if (remaining > 0) {
            consumeFragments(java.util.List.of(player.getOffhandItem()), remaining);
        }
    }

    private static int consumeFragments(List<ItemStack> stacks, int amount) {
        int remaining = amount;
        for (ItemStack stack : stacks) {
            if (!stack.is(ModItems.RIFT_ACCESSORY_FRAGMENT.get())) {
                continue;
            }
            int consumed = Math.min(remaining, stack.getCount());
            stack.shrink(consumed);
            remaining -= consumed;
            if (remaining <= 0) {
                return 0;
            }
        }
        return remaining;
    }
}
