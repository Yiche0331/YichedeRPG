package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.equipment.RiftHunterBowHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class RiftHunterBowItem extends BowItem {
    private final RiftHunterBowHelper.Variant variant;

    public RiftHunterBowItem(RiftHunterBowHelper.Variant variant, Properties properties) {
        super(properties);
        this.variant = variant;
    }

    public RiftHunterBowHelper.Variant getVariant() {
        return variant;
    }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow, ItemStack projectileStack, ItemStack weaponStack) {
        arrow.getPersistentData().putString(RiftHunterBowHelper.BOW_ID_TAG, variant.id());
        if (projectileStack.getItem() instanceof PesticideItem) {
            arrow.getPersistentData().putBoolean(RiftHunterBowHelper.PESTICIDE_AMMO_TAG, true);
        }
        return arrow;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.rift_hunter_bow.series")
                .withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.translatable("tooltip.yichederrpg.rift_hunter_bow.fixed_draw_speed",
                String.format(java.util.Locale.ROOT, "%.0f", RiftHunterBowHelper.FIXED_DRAW_SPEED_PERCENT))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable(variant.tooltipKey()).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.yichederrpg.rift_hunter_bow.ammo")
                .withStyle(ChatFormatting.DARK_GREEN));
    }
}
