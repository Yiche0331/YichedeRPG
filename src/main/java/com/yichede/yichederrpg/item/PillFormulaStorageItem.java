package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.menu.HerbStorageMenu;
import com.yichede.yichederrpg.menu.PillFormulaStorageContainer;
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
public class PillFormulaStorageItem extends Item {
    public static final int MAX_SLOT_COUNT = HerbStorageItem.MAX_SLOT_COUNT;
    public static final int MAX_TIER = HerbStorageItem.MAX_TIER;
    private static final int[] TIER_SLOTS = {27, 36, 45, 54};
    private static final int[] UPGRADE_COSTS = {4, 8, 12};
    private static final int[] UPGRADE_SUCCESS_RATES = {70, 50, 35};

    public PillFormulaStorageItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal("\u4e39\u85e5\u7d0d\u6212").withStyle(ChatFormatting.LIGHT_PURPLE);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, menuPlayer) -> new HerbStorageMenu(id, inventory, new PillFormulaStorageContainer(stack)),
                    Component.literal("\u4e39\u85e5\u7d0d\u6212")
            ));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        int tier = getTier(stack);
        tooltip.add(Component.literal("\u53ef\u5b58\u653e\u4e39\u65b9\u3001\u4e39\u85e5\u8207\u7149\u4e39\u6210\u54c1\u3002").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("\u968e\u7d1a\uff1a" + (tier + 1) + " / " + (MAX_TIER + 1)).withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.literal("\u5bb9\u91cf\uff1a" + getSlotCountForTier(tier) + " / " + MAX_SLOT_COUNT + " \u683c").withStyle(ChatFormatting.DARK_PURPLE));
        if (tier < MAX_TIER) {
            tooltip.add(Component.literal("\u53ef\u5728\u935b\u9020\u5e2b\u8655\u6d88\u8017 " + getUpgradeCostForNextTier(tier)
                    + " \u500b\u7a7a\u9593\u77f3\u5617\u8a66\u5347\u7d1a\u3002").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.literal("\u5df2\u9054\u6700\u9ad8\u968e\u3002").withStyle(ChatFormatting.GOLD));
        }
    }

    public static int getTier(ItemStack stack) {
        return clampTier(RpgItemDataBridge.getOrDefault(stack, ModDataComponents.PILL_FORMULA_STORAGE_TIER, 0));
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
        return HerbStorageItem.clampTier(tier);
    }

    public static boolean isAllowedItem(ItemStack stack) {
        if (stack.isEmpty()
                || stack.is(ModItems.SPIRIT_HERB_RING.get())
                || stack.is(ModItems.ALCHEMY_STORAGE_RING.get())) {
            return false;
        }
        return stack.getItem() instanceof AlchemyFormulaItem
                || stack.getItem() instanceof AlchemyPillItem
                || stack.is(ModItems.BROKEN_ALCHEMY_FORMULA.get())
                || stack.is(ModItems.ALCHEMY_FORMULA_FRAGMENT.get())
                || stack.is(ModItems.ALCHEMY_FORMULA_CLUE.get())
                || stack.is(ModItems.FAILED_PILL.get())
                || stack.is(ModItems.PILL_ASH.get());
    }

    public static int sortCategory(ItemStack stack) {
        if (stack.getItem() instanceof AlchemyFormulaItem) {
            return 0;
        }
        if (stack.is(ModItems.BROKEN_ALCHEMY_FORMULA.get())
                || stack.is(ModItems.ALCHEMY_FORMULA_FRAGMENT.get())
                || stack.is(ModItems.ALCHEMY_FORMULA_CLUE.get())) {
            return 1;
        }
        if (stack.getItem() instanceof AlchemyPillItem) {
            return 2;
        }
        return 3;
    }
}
