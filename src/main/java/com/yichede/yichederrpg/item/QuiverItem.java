package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.menu.QuiverContainer;
import com.yichede.yichederrpg.menu.QuiverMenu;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class QuiverItem extends Item {
    public static final int SLOT_COUNT = 18;

    public QuiverItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, menuPlayer) -> new QuiverMenu(id, inventory, new QuiverContainer(stack)),
                    Component.translatable("screen.yichederrpg.quiver.title")
            ));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display,
            java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.quiver.line1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.quiver.order").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.quiver.count", storedArrowCount(stack), SLOT_COUNT * 64)
                .withStyle(ChatFormatting.AQUA));
    }

    public static boolean isAllowedItem(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ItemTags.ARROWS);
    }

    public static List<ItemStack> normalizeStoredItems(ItemStack quiver) {
        List<ItemStack> stored = RpgItemDataBridge.getOrDefault(quiver, ModDataComponents.QUIVER_ITEMS, List.of());
        List<ItemStack> normalized = new ArrayList<>(SLOT_COUNT);
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = i < stored.size() ? stored.get(i).copy() : ItemStack.EMPTY;
            normalized.add(isAllowedItem(stack) ? stack : ItemStack.EMPTY);
        }
        return normalized;
    }

    public static void saveStoredItems(ItemStack quiver, List<ItemStack> stored) {
        List<ItemStack> normalized = new ArrayList<>(SLOT_COUNT);
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = i < stored.size() ? stored.get(i).copy() : ItemStack.EMPTY;
            normalized.add(isAllowedItem(stack) ? stack : ItemStack.EMPTY);
        }
        RpgItemDataBridge.set(quiver, ModDataComponents.QUIVER_ITEMS, normalized);
    }

    public static int storedArrowCount(ItemStack quiver) {
        int count = 0;
        for (ItemStack stack : normalizeStoredItems(quiver)) {
            count += stack.getCount();
        }
        return count;
    }
}
