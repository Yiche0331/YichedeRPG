package com.yichede.yichederrpg.accessory;

import com.yichede.yichederrpg.item.LightCharmItem;
import com.yichede.yichederrpg.network.packet.SyncAccessoryLightPacket;
import com.yichede.yichederrpg.network.packet.SyncAccessoriesPacket;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class LightCharmHelper {
    public static final int MAX_DURATION_SECONDS = LightCharmItem.DEFAULT_DURATION_SECONDS;

    private LightCharmHelper() {
    }

    public static int getLuminance(ItemStack stack) {
        if (!(stack.getItem() instanceof LightCharmItem charm)) {
            return 0;
        }
        if (getRemainingSeconds(stack) <= 0) {
            return 0;
        }
        return charm.getLuminance();
    }

    public static Component remainingTimeTooltip(ItemStack stack) {
        if (!RpgItemDataBridge.has(stack, ModDataComponents.LIGHT_CHARM_REMAINING_SECONDS)) {
            return Component.translatable("tooltip.yichederrpg.light_charm.remaining_inactive")
                    .withStyle(ChatFormatting.GREEN);
        }

        int remainingSeconds = getRemainingSeconds(stack);
        ChatFormatting color = remainingSeconds > 0 ? ChatFormatting.AQUA : ChatFormatting.RED;
        return Component.translatable(
                "tooltip.yichederrpg.light_charm.remaining",
                formatDuration(remainingSeconds)
        ).withStyle(color);
    }

    public static void tickLanternSlot(ServerPlayer player) {
        if ((player.tickCount % 20) != 0) {
            return;
        }

        AccessoryContainer container = RpgPlayerBridge.accessories(player);
        ItemStack stack = container.getItem(AccessoryContainer.SLOT_LANTERN);
        if (!(stack.getItem() instanceof LightCharmItem)) {
            return;
        }

        int remainingSeconds = RpgItemDataBridge.has(stack, ModDataComponents.LIGHT_CHARM_REMAINING_SECONDS)
                ? getRemainingSeconds(stack)
                : getMaxDurationSeconds(stack);
        remainingSeconds = Math.max(0, remainingSeconds - 1);

        if (remainingSeconds <= 0) {
            container.setItem(AccessoryContainer.SLOT_LANTERN, new ItemStack(ModItems.BROKEN_LIGHT_CHARM.get()));
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.light_charm_expired")
                    .withStyle(ChatFormatting.YELLOW), true);
            SyncAccessoriesPacket.sync(player);
            SyncAccessoryLightPacket.syncTrackingAndSelf(player);
            return;
        }

        RpgItemDataBridge.set(stack, ModDataComponents.LIGHT_CHARM_REMAINING_SECONDS, remainingSeconds);
        if (player.tickCount % 200 == 0) {
            SyncAccessoriesPacket.sync(player);
        }
    }

    private static int getRemainingSeconds(ItemStack stack) {
        return Math.max(0, RpgItemDataBridge.getOrDefault(stack, ModDataComponents.LIGHT_CHARM_REMAINING_SECONDS,
                getMaxDurationSeconds(stack)
        ));
    }

    private static int getMaxDurationSeconds(ItemStack stack) {
        if (stack.getItem() instanceof LightCharmItem charm) {
            return charm.getMaxDurationSeconds();
        }
        return MAX_DURATION_SECONDS;
    }

    public static String formatDuration(int totalSeconds) {
        int seconds = Math.max(0, totalSeconds);
        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        int remainingSeconds = seconds % 60;
        return String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hours, minutes, remainingSeconds);
    }
}
