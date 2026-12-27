package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.accessory.AccessoryEffectHelper;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import net.minecraft.world.entity.player.Player;

public final class BowDrawSpeedHelper {
    public static final double BASE_FULL_DRAW_TICKS = 20.0;
    public static final double MAX_TOTAL_BONUS_PERCENT = 200.0;

    private BowDrawSpeedHelper() {
    }

    public static double getTotalDrawSpeedBonusPercent(Player player) {
        if (player == null) {
            return 0.0;
        }
        double equipmentBonus = RPGSystemAPI.getAttributeAPI()
                .map(api -> api.getAttribute(player, AttributeTypes.BOW_DRAW_SPEED))
                .orElse(0.0);
        double accessoryBonus = AccessoryEffectHelper.getBowDrawSpeedBonusPercent(player);
        return clampTotalPercent(equipmentBonus + accessoryBonus);
    }

    public static double clampTotalPercent(double bonusPercent) {
        return Math.max(0.0, Math.min(MAX_TOTAL_BONUS_PERCENT, bonusPercent));
    }

    public static int applyToCharge(Player player, int chargeTicks) {
        if (chargeTicks <= 0) {
            return chargeTicks;
        }
        double multiplier = drawSpeedMultiplier(getTotalDrawSpeedBonusPercent(player));
        return Math.max(chargeTicks, (int) Math.ceil(chargeTicks * multiplier));
    }

    public static float pullProgress(Player player, int usedTicks) {
        return pullProgress(usedTicks, getTotalDrawSpeedBonusPercent(player));
    }

    public static float pullProgress(int usedTicks, double bonusPercent) {
        if (usedTicks <= 0) {
            return 0.0F;
        }
        double multiplier = drawSpeedMultiplier(bonusPercent);
        return (float) Math.min(1.0, usedTicks * multiplier / BASE_FULL_DRAW_TICKS);
    }

    private static double drawSpeedMultiplier(double bonusPercent) {
        return 1.0 + clampTotalPercent(bonusPercent) / 100.0;
    }
}
