package com.yichede.yichederrpg.dungeon;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** Read-only combat queries. These do not open a dungeon session or access world save data. */
public final class RiftGuardianAPI {
    private RiftGuardianAPI() {}

    /** Spawn guards distinguish the presence of the marker from its value. */
    public static boolean hasMarker(LivingEntity entity) {
        return entity.getPersistentData().contains(DungeonEventHandler.RIFT_GUARDIAN_TAG);
    }

    public static boolean isGuardian(LivingEntity entity) {
        return RiftGuardianCombatRules.isRiftGuardian(entity);
    }

    public static double damageReduction(LivingEntity guardian) {
        return guardian.getPersistentData().getDoubleOr(DungeonEventHandler.RIFT_GUARDIAN_REDUCTION_TAG, 0.0D);
    }

    public static double experienceMultiplier(LivingEntity guardian) {
        return Math.max(1.0D, guardian.getPersistentData().getDoubleOr(DungeonEventHandler.RIFT_GUARDIAN_EXP_MULTIPLIER_TAG, 1.0D));
    }

    public static double lootMultiplier(LivingEntity guardian) {
        return Math.max(1.0D, guardian.getPersistentData().getDoubleOr(DungeonEventHandler.RIFT_GUARDIAN_LOOT_MULTIPLIER_TAG, 1.0D));
    }

    public static int level(LivingEntity guardian) {
        return RiftGuardianCombatRules.getGuardianLevel(guardian);
    }

    public enum Damage { NONE, PHYSICAL, MAGIC }

    public static Damage damageType(DamageSource source) {
        if (!RiftGuardianCombatRules.isRiftGuardianDamageSource(source)) return Damage.NONE;
        return RiftGuardianCombatRules.usesMagicReduction(source) ? Damage.MAGIC : Damage.PHYSICAL;
    }
}
