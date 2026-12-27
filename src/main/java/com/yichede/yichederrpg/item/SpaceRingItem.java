package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgArmorBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.TridentItem;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class SpaceRingItem extends Item {
    public static final int MAX_SLOT_COUNT = 36;
    public static final int MAX_TIER = 3;
    private static final int[] TIER_SLOTS = {9, 18, 27, 36};
    private static final int[] UPGRADE_COSTS = {4, 8, 12};
    private static final int[] UPGRADE_SUCCESS_RATES = {70, 50, 35};

    public SpaceRingItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        int tier = getTier(stack);
        tooltip.add(Component.translatable("tooltip.yichederrpg.space_ring.line1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.space_ring.no_attribute").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.space_ring.tier", tier + 1, MAX_TIER + 1)
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.yichederrpg.space_ring.capacity", getSlotCountForTier(tier), MAX_SLOT_COUNT)
                .withStyle(ChatFormatting.AQUA));
        if (tier < MAX_TIER) {
            tooltip.add(Component.translatable("tooltip.yichederrpg.space_ring.upgrade", getUpgradeCostForNextTier(tier))
                    .withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.yichederrpg.space_ring.max").withStyle(ChatFormatting.GOLD));
        }
    }

    public static int getTier(ItemStack stack) {
        return clampTier(RpgItemDataBridge.getOrDefault(stack, ModDataComponents.SPACE_RING_TIER, 0));
    }

    public static int getSlotCount(ItemStack stack) {
        return getSlotCountForTier(getTier(stack));
    }

    public static int getSlotCountForTier(int tier) {
        return TIER_SLOTS[clampTier(tier)];
    }

    public static int getUpgradeCostForNextTier(int tier) {
        int clamped = clampTier(tier);
        return clamped >= MAX_TIER ? 0 : UPGRADE_COSTS[clamped];
    }

    public static int getUpgradeSuccessRateForNextTier(int tier) {
        int clamped = clampTier(tier);
        return clamped >= MAX_TIER ? 0 : UPGRADE_SUCCESS_RATES[clamped];
    }

    public static int clampTier(int tier) {
        return Math.max(0, Math.min(MAX_TIER, tier));
    }

    public static boolean isAllowedItem(ItemStack stack) {
        return !stack.isEmpty() && !(stack.getItem() instanceof SpaceRingItem);
    }

    public static int sortCategory(ItemStack stack) {
        Item item = stack.getItem();
        if (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.SPEARS) || stack.is(ItemTags.AXES)
                || stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES)
                || RpgArmorBridge.isHumanoidArmor(stack)
                || item instanceof ShieldItem
                || item instanceof BowItem || item instanceof CrossbowItem || item instanceof ProjectileWeaponItem
                || item instanceof TridentItem) {
            return 10;
        }
        if (item instanceof BlockItem) {
            return 20;
        }
        if (stack.has(DataComponents.FOOD) || item instanceof PotionItem) {
            return 30;
        }
        return 40;
    }

    public static List<ItemStack> normalizeStoredItems(ItemStack ring) {
        List<ItemStack> stored = RpgItemDataBridge.getOrDefault(ring, ModDataComponents.SPACE_RING_ITEMS, List.of());
        List<ItemStack> normalized = new ArrayList<>(MAX_SLOT_COUNT);
        for (int i = 0; i < MAX_SLOT_COUNT; i++) {
            ItemStack stack = i < stored.size() ? stored.get(i).copy() : ItemStack.EMPTY;
            normalized.add(!stack.isEmpty() && isAllowedItem(stack) ? stack : ItemStack.EMPTY);
        }
        return normalized;
    }

    public static boolean hasStoredItems(ItemStack ring) {
        for (ItemStack stack : normalizeStoredItems(ring)) {
            if (!stack.isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
