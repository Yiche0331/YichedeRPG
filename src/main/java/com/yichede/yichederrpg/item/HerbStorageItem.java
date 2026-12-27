package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.menu.HerbStorageContainer;
import com.yichede.yichederrpg.menu.HerbStorageMenu;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class HerbStorageItem extends Item {
    public static final int MAX_SLOT_COUNT = 54;
    public static final int MAX_TIER = 3;
    private static final int[] TIER_SLOTS = {27, 36, 45, 54};
    private static final int[] UPGRADE_COSTS = {4, 8, 12};
    private static final int[] UPGRADE_SUCCESS_RATES = {70, 50, 35};

    public HerbStorageItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal("\u9748\u8349\u7d0d\u6212").withStyle(ChatFormatting.GREEN);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, menuPlayer) -> new HerbStorageMenu(id, inventory, new HerbStorageContainer(stack)),
                    Component.literal("\u9748\u8349\u7d0d\u6212")
            ));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        int tier = getTier(stack);
        tooltip.add(Component.literal("\u53ef\u5b58\u653e\u85e5\u8349\u8207\u7149\u4e39\u6750\u6599\u3002").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("\u968e\u7d1a\uff1a" + (tier + 1) + " / " + (MAX_TIER + 1)).withStyle(ChatFormatting.DARK_GREEN));
        tooltip.add(Component.literal("\u5bb9\u91cf\uff1a" + getSlotCountForTier(tier) + " / " + MAX_SLOT_COUNT + " \u683c").withStyle(ChatFormatting.DARK_GREEN));
        if (tier < MAX_TIER) {
            tooltip.add(Component.literal("\u53ef\u5728\u935b\u9020\u5e2b\u8655\u6d88\u8017 " + getUpgradeCostForNextTier(tier)
                    + " \u500b\u7a7a\u9593\u77f3\u5617\u8a66\u5347\u7d1a\u3002").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.literal("\u5df2\u9054\u6700\u9ad8\u968e\u3002").withStyle(ChatFormatting.GOLD));
        }
    }

    public static int getTier(ItemStack stack) {
        return clampTier(RpgItemDataBridge.getOrDefault(stack, ModDataComponents.HERB_STORAGE_TIER, 0));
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
        if (stack.isEmpty() || stack.is(ModItems.SPIRIT_HERB_RING.get())) {
            return false;
        }
        return stack.is(ModItems.BLOODBUD_HERB.get())
                || stack.is(ModItems.MANADEW_FLOWER.get())
                || stack.is(ModItems.WINDBREATH_HERB.get())
                || stack.is(ModItems.SPIRITROOT_HERB.get())
                || stack.is(ModItems.EMBERCAP_FUNGUS.get())
                || stack.is(ModItems.FROSTLOTUS_FLOWER.get())
                || stack.is(ModItems.THUNDERVEIN_HERB.get())
                || stack.is(ModItems.MOONSHADE_LEAF.get())
                || stack.is(ModItems.SUNFLARE_BLOSSOM.get())
                || stack.is(ModItems.EARTHMARROW_ROOT.get())
                || stack.is(ModItems.JADEHEART_HERB.get())
                || stack.is(ModItems.SOULBLOOM_ORCHID.get())
                || stack.is(ModItems.HERB_ESSENCE.get())
                || stack.is(ModItems.MUTATED_HERB_ESSENCE.get())
                || stack.is(ModItems.WHEAT_SPIRIT_POWDER.get())
                || stack.is(ModItems.POTATO_STARCH_GEL.get())
                || stack.is(ModItems.BRIGHT_EYE_EXTRACT.get())
                || stack.is(ModItems.SPIRIT_ESSENCE.get())
                || stack.is(ModItems.FLAME_ESSENCE.get())
                || stack.is(ModItems.FROST_ESSENCE.get())
                || stack.is(ModItems.THUNDER_ESSENCE.get())
                || stack.is(ModItems.UNSTABLE_CHAOS_ESSENCE.get())
                || stack.is(ModItems.STABILIZING_POWDER.get())
                || stack.is(ModItems.PILL_GUARD_JADE.get());
    }

    public static int sortCategory(ItemStack stack) {
        if (stack.is(ModItems.BLOODBUD_HERB.get())
                || stack.is(ModItems.MANADEW_FLOWER.get())
                || stack.is(ModItems.WINDBREATH_HERB.get())
                || stack.is(ModItems.SPIRITROOT_HERB.get())
                || stack.is(ModItems.EMBERCAP_FUNGUS.get())
                || stack.is(ModItems.FROSTLOTUS_FLOWER.get())
                || stack.is(ModItems.THUNDERVEIN_HERB.get())
                || stack.is(ModItems.MOONSHADE_LEAF.get())
                || stack.is(ModItems.SUNFLARE_BLOSSOM.get())
                || stack.is(ModItems.EARTHMARROW_ROOT.get())
                || stack.is(ModItems.JADEHEART_HERB.get())
                || stack.is(ModItems.SOULBLOOM_ORCHID.get())) {
            return 0;
        }
        if (stack.is(ModItems.HERB_ESSENCE.get())
                || stack.is(ModItems.MUTATED_HERB_ESSENCE.get())
                || stack.is(ModItems.WHEAT_SPIRIT_POWDER.get())
                || stack.is(ModItems.POTATO_STARCH_GEL.get())
                || stack.is(ModItems.BRIGHT_EYE_EXTRACT.get())
                || stack.is(ModItems.SPIRIT_ESSENCE.get())
                || stack.is(ModItems.FLAME_ESSENCE.get())
                || stack.is(ModItems.FROST_ESSENCE.get())
                || stack.is(ModItems.THUNDER_ESSENCE.get())
                || stack.is(ModItems.UNSTABLE_CHAOS_ESSENCE.get())) {
            return 1;
        }
        return 2;
    }
}
