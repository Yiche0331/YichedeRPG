package com.yichede.yichederrpg.storage;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

public class ChestUpgradeItem extends Item {
    private final StorageChestTier targetTier;

    public ChestUpgradeItem(StorageChestTier targetTier, Properties properties) {
        super(properties);
        this.targetTier = targetTier;
    }

    public StorageChestTier targetTier() {
        return targetTier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.yichederrpg.chest_upgrade.line1")
                .withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.chest_upgrade.target",
                        Component.translatable(targetTier.translationKey()))
                .withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.chest_upgrade.use")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
