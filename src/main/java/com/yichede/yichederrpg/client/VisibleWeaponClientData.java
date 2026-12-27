package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.client.playeranimation.RpgPlayerAnimationClientData;
import com.yichede.yichederrpg.equipment.BowDrawSpeedHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VisibleWeaponClientData {
    private static final Map<UUID, ItemStack> WEAPONS = new ConcurrentHashMap<>();
    private static final Map<UUID, BowChargeState> BOW_CHARGES = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> WEAPON_ATTACK_UNTIL = new ConcurrentHashMap<>();

    private VisibleWeaponClientData() {
    }

    public static void update(UUID playerId, ItemStack weapon) {
        if (weapon == null || weapon.isEmpty()) {
            WEAPONS.remove(playerId);
            BOW_CHARGES.remove(playerId);
            WEAPON_ATTACK_UNTIL.remove(playerId);
            return;
        }
        WEAPONS.put(playerId, weapon.copy());
        if (!isChargeRenderedWeapon(weapon)) {
            BOW_CHARGES.remove(playerId);
        }
    }

    public static void clear(UUID playerId) {
        WEAPONS.remove(playerId);
        BOW_CHARGES.remove(playerId);
        WEAPON_ATTACK_UNTIL.remove(playerId);
    }

    public static void updateBowCharge(UUID playerId, boolean charging, double drawSpeedBonus) {
        if (!charging) {
            BOW_CHARGES.remove(playerId);
            return;
        }
        BOW_CHARGES.put(playerId, new BowChargeState(currentGameTime(), BowDrawSpeedHelper.clampTotalPercent(drawSpeedBonus)));
    }

    public static void markWeaponAttack(UUID playerId, int durationTicks) {
        if (playerId == null) {
            return;
        }
        if (durationTicks <= 0) {
            clearWeaponAttack(playerId);
            return;
        }
        WEAPON_ATTACK_UNTIL.put(playerId, currentGameTime() + durationTicks);
    }

    public static void clearWeaponAttack(UUID playerId) {
        if (playerId != null) {
            WEAPON_ATTACK_UNTIL.remove(playerId);
        }
    }

    public static boolean isWeaponAttackActive(Player player) {
        if (player == null) {
            return false;
        }
        Long until = WEAPON_ATTACK_UNTIL.get(player.getUUID());
        if (until == null) {
            return false;
        }
        if (currentGameTime() <= until) {
            return true;
        }
        WEAPON_ATTACK_UNTIL.remove(player.getUUID());
        return false;
    }

    public static boolean shouldRenderWeaponSlotItem(Player player, ItemStack weapon) {
        if (player == null || weapon == null || weapon.isEmpty()) {
            return false;
        }
        if (isLocalPlayer(player) && !isLocalWeaponSlotRenderAllowed(player, weapon)) {
            return false;
        }
        if (isChargeRenderedWeapon(weapon)) {
            return isBowCharging(player) || isWeaponAttackActive(player);
        }
        return isWeaponAttackActive(player) || RpgPlayerAnimationClientData.isWeaponSlotRenderActive(player.getUUID());
    }

    public static ItemStack getVisibleWeapon(Player player) {
        if (player == null) {
            return ItemStack.EMPTY;
        }
        if (player == Minecraft.getInstance().player) {
            return EquippedWeaponHelper.getEquippedWeapon(player);
        }
        ItemStack stack = WEAPONS.get(player.getUUID());
        return stack == null ? ItemStack.EMPTY : stack;
    }

    public static boolean isBowCharging(Player player) {
        if (player == null) {
            return false;
        }
        if (isLocalPlayer(player) && VirtualBowChargeClient.isCharging()) {
            return true;
        }
        return BOW_CHARGES.containsKey(player.getUUID());
    }

    public static float getBowDrawProgress(Player player) {
        if (player == null) {
            return 0.0F;
        }
        ItemStack weapon = getVisibleWeapon(player);
        if (player == Minecraft.getInstance().player && VirtualBowChargeClient.isCharging()) {
            if (weapon.getItem() instanceof CrossbowItem) {
                return crossbowPullProgress(weapon, player, VirtualBowChargeClient.getUsedTicks(Minecraft.getInstance().player));
            }
            return BowDrawSpeedHelper.pullProgress(player, VirtualBowChargeClient.getUsedTicks(Minecraft.getInstance().player));
        }
        BowChargeState state = BOW_CHARGES.get(player.getUUID());
        if (state == null) {
            return 0.0F;
        }
        int usedTicks = (int) Math.max(0L, currentGameTime() - state.startGameTime());
        if (weapon.getItem() instanceof CrossbowItem) {
            return crossbowPullProgress(weapon, player, usedTicks);
        }
        return BowDrawSpeedHelper.pullProgress(usedTicks, state.drawSpeedBonus());
    }

    public static int getBowChargeTicks(Player player) {
        if (player == null) {
            return 0;
        }
        if (player == Minecraft.getInstance().player && VirtualBowChargeClient.isCharging()) {
            return VirtualBowChargeClient.getUsedTicks(Minecraft.getInstance().player);
        }
        BowChargeState state = BOW_CHARGES.get(player.getUUID());
        return state == null ? 0 : (int) Math.max(0L, currentGameTime() - state.startGameTime());
    }

    public static void clearAll() {
        WEAPONS.clear();
        BOW_CHARGES.clear();
        WEAPON_ATTACK_UNTIL.clear();
    }

    private static long currentGameTime() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? 0L : minecraft.level.getGameTime();
    }

    public static boolean isChargeRenderedWeapon(ItemStack weapon) {
        return weapon != null
                && !weapon.isEmpty()
                && (weapon.getItem() instanceof BowItem || weapon.getItem() instanceof CrossbowItem);
    }

    private static boolean isLocalWeaponSlotRenderAllowed(Player player, ItemStack weapon) {
        if (SkillHotbarModeClient.isActive()) {
            return true;
        }
        return isChargeRenderedWeapon(weapon) && isBowCharging(player);
    }

    private static boolean isLocalPlayer(Player player) {
        return player != null && player == Minecraft.getInstance().player;
    }

    private static float crossbowPullProgress(ItemStack weapon, Player player, int usedTicks) {
        if (weapon == null || weapon.isEmpty() || player == null) {
            return 0.0F;
        }
        int duration = Math.max(1, CrossbowItem.getChargeDuration(weapon, player));
        return Math.min(1.0F, Math.max(0.0F, usedTicks / (float) duration));
    }

    private record BowChargeState(long startGameTime, double drawSpeedBonus) {
    }
}
