package com.yichede.yichederrpg.event;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.equipment.EquipmentLevelHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class EquipmentLevelCapHandler {
    private EquipmentLevelCapHandler() {
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        normalizeEquipmentLevels(event.getEntity(), true);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 100 != 0) {
            return;
        }
        normalizeEquipmentLevels(player, false);
    }

    private static void normalizeEquipmentLevels(Player player, boolean notifyPlayer) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        int changed = 0;
        changed += capContainer(serverPlayer.getInventory());
        changed += capContainer(serverPlayer.getEnderChestInventory());
        if (changed <= 0 || !notifyPlayer) {
            return;
        }

        serverPlayer.sendSystemMessage(Component.translatable(
                "message.yichederrpg.equipment_level_cap_migrated",
                changed,
                EquipmentLevelHelper.getMaxEquipmentLevel()
        ).withStyle(ChatFormatting.YELLOW));
    }

    private static int capContainer(Container container) {
        int changed = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (EquipmentLevelHelper.capStoredLevel(stack)) {
                changed++;
            }
        }
        if (changed > 0) {
            container.setChanged();
        }
        return changed;
    }
}
