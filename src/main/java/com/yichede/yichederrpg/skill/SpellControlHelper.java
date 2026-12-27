package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.dungeon.DungeonEventHandler;
import com.yichede.yichederrpg.dungeon.RiftGuardianCombatRules;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;

public final class SpellControlHelper {

    private SpellControlHelper() {
    }

    public static boolean isControlImmune(LivingEntity target) {
        if (com.yichede.yichederrpg.boss.BossEncounterRules.managed(target)) return false;
        if (target instanceof Player || target instanceof EnderDragon) {
            return true;
        }
        EntityType<?> type = target.getType();
        return type == EntityTypes.WITHER
                || type == EntityTypes.WARDEN
                || type == EntityTypes.ELDER_GUARDIAN
                || target.getPersistentData().getBooleanOr(DungeonEventHandler.RIFT_GUARDIAN_TAG, false)
                || RiftGuardianCombatRules.isRiftGuardian(target)
                || RPGSystemAPI.getMonsterAPI().map(api -> api.isBoss(target)).orElse(false);
    }
}
