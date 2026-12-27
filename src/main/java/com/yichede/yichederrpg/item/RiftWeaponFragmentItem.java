package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.equipment.EquipmentLevelHelper;
import com.yichede.yichederrpg.equipment.RiftGuardianWeaponHelper;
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

public class RiftWeaponFragmentItem extends Item {
    public static final int FRAGMENTS_PER_WEAPON = 30;

    public RiftWeaponFragmentItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            boolean strippedLegacyLevel = stripLegacyLevel(stack);
            if (stack.getCount() < FRAGMENTS_PER_WEAPON) {
                if (strippedLegacyLevel) {
                    serverPlayer.getInventory().setChanged();
                }
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable(
                        "message.yichederrpg.rift_weapon_fragment.not_enough",
                        FRAGMENTS_PER_WEAPON
                ).withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }

            boolean exchangeBowBox = serverPlayer.isShiftKeyDown();
            int equipmentLevel = getExchangeEquipmentLevel(serverPlayer);
            ItemStack reward = exchangeBowBox
                    ? RiftHunterBowHelper.createBowBox(equipmentLevel)
                    : RiftGuardianWeaponHelper.createRandomWeapon(
                            new Random(serverPlayer.getRandom().nextLong()),
                            equipmentLevel
            );
            stack.shrink(FRAGMENTS_PER_WEAPON);
            PlayerRewardDelivery.giveOrDrop(serverPlayer, reward);
            serverPlayer.getInventory().setChanged();
            Component message = exchangeBowBox
                    ? Component.translatable("message.yichederrpg.rift_weapon_fragment.exchanged_bow_box", reward.getHoverName())
                    : Component.translatable("message.yichederrpg.rift_weapon_fragment.exchanged", reward.getHoverName());
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, message.copy().withStyle(ChatFormatting.GOLD), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.rift_weapon_fragment.level")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.rift_weapon_fragment.use", FRAGMENTS_PER_WEAPON)
                .withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.translatable("tooltip.yichederrpg.rift_weapon_fragment.use_bow_box", FRAGMENTS_PER_WEAPON)
                .withStyle(ChatFormatting.GOLD));
    }

    private static int getExchangeEquipmentLevel(ServerPlayer player) {
        return EquipmentLevelHelper.clampLevel(player.experienceLevel);
    }

    private static boolean stripLegacyLevel(ItemStack stack) {
        if (RpgItemDataBridge.has(stack, ModDataComponents.EQUIPMENT_LEVEL)) {
            RpgItemDataBridge.remove(stack, ModDataComponents.EQUIPMENT_LEVEL);
            return true;
        }
        return false;
    }
}
