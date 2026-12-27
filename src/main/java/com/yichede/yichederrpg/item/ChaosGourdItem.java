package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.menu.ChaosGourdContainer;
import com.yichede.yichederrpg.menu.ChaosGourdMenu;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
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
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Consumer;

@SuppressWarnings({"null", "MissingNullability"})
public class ChaosGourdItem extends Item {
    private final ChaosGourdTier tier;

    public ChaosGourdItem(ChaosGourdTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public int capacity() {
        return tier.capacity();
    }

    public static int capacity(ItemStack stack) {
        return stack.getItem() instanceof ChaosGourdItem gourd ? gourd.capacity() : 0;
    }

    public static int storedNutrients(ItemStack stack) {
        if (!(stack.getItem() instanceof ChaosGourdItem)) {
            return 0;
        }
        return Math.max(0, Math.min(capacity(stack),
                RpgItemDataBridge.getOrDefault(stack, ModDataComponents.CHAOS_GOURD_NUTRIENTS, 0)));
    }

    public static int addNutrients(ItemStack stack, int amount) {
        int capacity = capacity(stack);
        if (capacity <= 0 || amount <= 0) {
            return 0;
        }
        int stored = storedNutrients(stack);
        int accepted = Math.min(capacity - stored, amount);
        if (accepted <= 0) {
            return 0;
        }
        setNutrients(stack, stored + accepted);
        return accepted;
    }

    public static int removeNutrients(ItemStack stack, int amount) {
        if (amount <= 0) {
            return 0;
        }
        int stored = storedNutrients(stack);
        int removed = Math.min(stored, amount);
        if (removed <= 0) {
            return 0;
        }
        setNutrients(stack, stored - removed);
        return removed;
    }

    private static void setNutrients(ItemStack stack, int value) {
        int clamped = Math.max(0, Math.min(capacity(stack), value));
        RpgItemDataBridge.set(stack, ModDataComponents.CHAOS_GOURD_NUTRIENTS, clamped);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack gourd = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, menuPlayer) -> new ChaosGourdMenu(id, inventory, new ChaosGourdContainer(gourd)),
                    Component.translatable("screen.yichederrpg.chaos_gourd.title")
            ));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return storedNutrients(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int capacity = capacity(stack);
        return capacity <= 0 ? 0 : Math.max(1, Math.min(13, storedNutrients(stack) * 13 / capacity));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return tier == ChaosGourdTier.CHAOS ? 0xC45CFF : 0x54C8C2;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.yichederrpg.chaos_gourd.nutrients",
                format(storedNutrients(stack)), format(capacity())).withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.chaos_gourd.use")
                .withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.chaos_gourd.tree")
                .withStyle(ChatFormatting.DARK_AQUA));
    }

    private static String format(int value) {
        if (value >= 1_000_000) {
            return compact(value, 1_000_000, "M");
        }
        if (value >= 1_000) {
            return compact(value, 1_000, "K");
        }
        return Integer.toString(value);
    }

    private static String compact(int value, int unit, String suffix) {
        int whole = value / unit;
        int decimal = value * 10 / unit % 10;
        if (decimal == 0 || whole >= 10) {
            return whole + suffix;
        }
        return whole + "." + decimal + suffix;
    }
}
