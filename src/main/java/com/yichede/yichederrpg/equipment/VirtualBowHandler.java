package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import com.yichede.yichederrpg.network.packet.SyncVisibleBowChargePacket;
import com.yichede.yichederrpg.network.packet.SyncVisibleWeaponPacket;
import com.yichede.yichederrpg.network.packet.WeaponAttackVisualPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

public final class VirtualBowHandler {
    public static final String CHARGE_START_TAG = "yichederrpg:virtual_bow_charge_start";
    private static final float CROSSBOW_ARROW_POWER = 3.15F;
    private static final float CROSSBOW_INACCURACY = 1.0F;

    private VirtualBowHandler() {
    }

    public static void start(ServerPlayer player) {
        ItemStack bow = getUsableWeaponSlotBow(player);
        if (bow.isEmpty()) {
            clearCharge(player);
            SyncVisibleBowChargePacket.stopTrackingAndSelf(player);
            return;
        }
        if (bow.getItem() instanceof CrossbowItem crossbow && CrossbowItem.isCharged(bow)) {
            clearCharge(player);
            SyncVisibleBowChargePacket.stopTrackingAndSelf(player);
            crossbow.performShooting(player.level(), player, InteractionHand.MAIN_HAND, bow,
                    CROSSBOW_ARROW_POWER, CROSSBOW_INACCURACY, null);
            syncWeaponSlot(player, bow);
            WeaponAttackVisualPacket.refreshActive(player);
            return;
        }
        player.getPersistentData().putLong(CHARGE_START_TAG, player.level().getGameTime());
        SyncVisibleBowChargePacket.syncTrackingAndSelf(player);
        WeaponAttackVisualPacket.refreshActive(player);
    }

    public static void release(ServerPlayer player) {
        long startTick = player.getPersistentData().getLongOr(CHARGE_START_TAG, 0L);
        clearCharge(player);
        SyncVisibleBowChargePacket.stopTrackingAndSelf(player);
        if (startTick <= 0L) {
            return;
        }

        ItemStack bow = getUsableWeaponSlotBow(player);
        if (bow.isEmpty()) {
            return;
        }

        int rawChargeTicks = (int) Math.max(0L, player.level().getGameTime() - startTick);
        int effectiveChargeTicks = bow.getItem() instanceof CrossbowItem
                ? rawChargeTicks
                : BowDrawSpeedHelper.applyToCharge(player, rawChargeTicks);
        int useDuration = bow.getUseDuration(player);
        int remainingTicks = Math.max(0, useDuration - effectiveChargeTicks);
        bow.releaseUsing(player.level(), player, remainingTicks);

        syncWeaponSlot(player, bow);
        WeaponAttackVisualPacket.refreshActive(player);
    }

    public static void cancel(ServerPlayer player) {
        clearCharge(player);
        SyncVisibleBowChargePacket.stopTrackingAndSelf(player);
    }

    public static boolean canUseWeaponSlotBow(Player player) {
        return !getUsableWeaponSlotBow(player).isEmpty();
    }

    private static ItemStack getUsableWeaponSlotBow(Player player) {
        ItemStack bow = EquippedWeaponHelper.getEquippedWeapon(player);
        if (!VirtualBowAmmoHelper.isSupportedWeapon(bow)) {
            return ItemStack.EMPTY;
        }
        if (ItemDurabilityHandler.isBroken(bow) || !EquipmentSetHelper.canUse(player, bow)) {
            return ItemStack.EMPTY;
        }
        if (!VirtualBowAmmoHelper.hasUsableAmmo(player, bow)) {
            return ItemStack.EMPTY;
        }
        return bow;
    }

    private static void clearCharge(ServerPlayer player) {
        player.getPersistentData().remove(CHARGE_START_TAG);
    }

    public static boolean isCharging(ServerPlayer player) {
        return player.getPersistentData().getLongOr(CHARGE_START_TAG, 0L) > 0L;
    }

    private static void syncWeaponSlot(ServerPlayer player, ItemStack weapon) {
        SyncVisibleWeaponPacket.syncTrackingAndSelf(player);
    }
}
