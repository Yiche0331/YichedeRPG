package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.boss.BossBalance;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class RiftGuardianCombatRules {
    public static final String RIFT_GUARDIAN_LEVEL_TAG = "yichederrpg:rift_guardian_level";
    public static final String TELEGRAPH_DAMAGE_MULTIPLIER_TAG = "yichederrpg:rift_guardian_telegraph_damage_multiplier";

    private static final String PHASE_TAG = "yichederrpg:boss_phase";
    private static final int BALANCE_LEVEL = 260;

    private RiftGuardianCombatRules() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onGuardianIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        LivingEntity guardian = resolveGuardian(event.getSource());
        if (guardian == null || guardian.level().isClientSide() || event.getAmount() <= 0) {
            return;
        }

        event.setAmount((float) getScaledDamage(guardian, event.getSource()));
    }

    public static boolean isRiftGuardian(LivingEntity entity) {
        return entity.getPersistentData().getBooleanOr(DungeonEventHandler.RIFT_GUARDIAN_TAG, false);
    }

    public static boolean isRiftGuardianDamageSource(DamageSource source) {
        return resolveGuardian(source) != null;
    }

    public static boolean usesMagicReduction(DamageSource source) {
        if (source.is(DamageTypes.MAGIC)
                || source.is(DamageTypes.INDIRECT_MAGIC)
                || source.is(DamageTypes.SONIC_BOOM)
                || source.is(DamageTypes.DRAGON_BREATH)) {
            return true;
        }

        LivingEntity guardian = resolveGuardian(source);
        if (guardian == null) {
            return false;
        }

        return guardian.getType() == EntityTypes.EVOKER || guardian.getType() == EntityTypes.WITCH;
    }

    public static double getTargetHealth(EntityType<?> type, int level) {
        return BossBalance.health(BossBalance.Profile.RIFT, level) * healthFactor(type);
    }

    public static double getPrimaryDamage(EntityType<?> type, int level) {
        return BossBalance.attack(BossBalance.Profile.RIFT, level) * attackFactor(type);
    }

    public static int getGuardianLevel(LivingEntity guardian) {
        int taggedLevel = guardian.getPersistentData().getIntOr(RIFT_GUARDIAN_LEVEL_TAG, 0);
        if (taggedLevel > 0) {
            return BossBalance.level(taggedLevel);
        }
        return RPGSystemAPI.getMonsterAPI()
                .map(api -> api.getMonsterLevel(guardian))
                .filter(level -> level > 0).map(BossBalance::level)
                .orElse(BALANCE_LEVEL);
    }

    private static double getScaledDamage(LivingEntity guardian, DamageSource source) {
        double baseDamage = baseDamageAt260(guardian, source);
        double phaseMultiplier = getPhaseDamageMultiplier(guardian);
        double telegraphMultiplier = guardian.getPersistentData().getDoubleOr(TELEGRAPH_DAMAGE_MULTIPLIER_TAG, 0.0D);
        if (telegraphMultiplier <= 0.0D) {
            telegraphMultiplier = 1.0D;
        }
        return getPrimaryDamage(guardian.getType(), getGuardianLevel(guardian))
                * (baseDamage / basePrimaryDamageAt260(guardian.getType())) * phaseMultiplier * telegraphMultiplier;
    }

    private static LivingEntity resolveGuardian(DamageSource source) {
        LivingEntity guardian = extractGuardian(source.getEntity());
        if (guardian != null) {
            return guardian;
        }

        guardian = extractGuardian(source.getDirectEntity());
        if (guardian != null) {
            return guardian;
        }

        Entity direct = source.getDirectEntity();
        if (direct instanceof Projectile projectile) {
            return extractGuardian(projectile.getOwner());
        }

        return null;
    }

    private static LivingEntity extractGuardian(Entity entity) {
        if (entity instanceof LivingEntity living && isRiftGuardian(living)) {
            return living;
        }
        return null;
    }

    public static double healthFactor(EntityType<?> type) {
        // Preserve archetypes without the old near-twofold health gap.
        return 0.9 + 0.3 * (baseHealthAt260(type) - 270_000) / 250_000;
    }

    public static double attackFactor(EntityType<?> type) {
        return basePrimaryDamageAt260(type) / 720.0;
    }

    private static double baseHealthAt260(EntityType<?> type) {
        if (type == EntityTypes.WARDEN) {
            return 520_000.0;
        }
        if (type == EntityTypes.WITHER) {
            return 450_000.0;
        }
        if (type == EntityTypes.ENDERMAN) {
            return 360_000.0;
        }
        if (type == EntityTypes.ZOMBIE) {
            return 330_000.0;
        }
        if (type == EntityTypes.WITCH) {
            return 320_000.0;
        }
        if (type == EntityTypes.EVOKER) {
            return 300_000.0;
        }
        if (type == EntityTypes.SKELETON) {
            return 270_000.0;
        }
        return 320_000.0;
    }

    private static double basePrimaryDamageAt260(EntityType<?> type) {
        if (type == EntityTypes.WARDEN) {
            return 850.0;
        }
        if (type == EntityTypes.ENDERMAN) {
            return 820.0;
        }
        if (type == EntityTypes.ZOMBIE) {
            return 780.0;
        }
        if (type == EntityTypes.WITHER) {
            return 760.0;
        }
        if (type == EntityTypes.EVOKER) {
            return 720.0;
        }
        if (type == EntityTypes.SKELETON) {
            return 700.0;
        }
        if (type == EntityTypes.WITCH) {
            return 620.0;
        }
        return 720.0;
    }

    private static double baseDamageAt260(LivingEntity guardian, DamageSource source) {
        EntityType<?> type = guardian.getType();
        if (type == EntityTypes.WARDEN && source.is(DamageTypes.SONIC_BOOM)) {
            return 650.0;
        }
        if (type == EntityTypes.WITHER && source.is(DamageTypeTags.IS_EXPLOSION)) {
            return 900.0;
        }
        if (type == EntityTypes.ZOMBIE && source.is(DamageTypeTags.IS_EXPLOSION)) {
            return 900.0;
        }
        if (type == EntityTypes.EVOKER) {
            return 720.0;
        }
        if (type == EntityTypes.WITCH) {
            return 620.0;
        }
        return basePrimaryDamageAt260(type);
    }

    private static double getPhaseDamageMultiplier(LivingEntity guardian) {
        int phase = guardian.getPersistentData().getIntOr(PHASE_TAG, 0);
        if (phase >= 3) {
            return 1.10;
        }
        if (phase >= 2) {
            return 1.05;
        }
        return 1.0;
    }
}
