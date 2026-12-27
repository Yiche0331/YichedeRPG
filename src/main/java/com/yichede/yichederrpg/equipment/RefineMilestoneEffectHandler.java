package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.equipment.EquipmentType;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.List;

@SuppressWarnings("nullness")
public class RefineMilestoneEffectHandler {

    private static final ThreadLocal<Integer> NESTING = ThreadLocal.withInitial(() -> 0);

    // NBT keys
    private static final String TAG_SWORD_COMBO = "yichederrpg:ref_sword_combo";
    private static final String TAG_SWORD_COMBO_TIME = "yichederrpg:ref_sword_combo_time";
    private static final String TAG_SWORD_COMBO_CD = "yichederrpg:ref_sword_combo_cd";

    private static final String TAG_BLEED_REMAIN = "yichederrpg:ref_bleed_remain";
    private static final String TAG_BLEED_NEXT = "yichederrpg:ref_bleed_next";
    private static final String TAG_BLEED_DMG = "yichederrpg:ref_bleed_dmg";

    private static final String TAG_ARMORBREAK_UNTIL = "yichederrpg:ref_armorbreak_until";
    private static final String TAG_AXE_AMP_UNTIL = "yichederrpg:ref_axe_amp_until";
    private static final String TAG_AXE_HITCOUNT = "yichederrpg:ref_axe_hitcount";
    private static final String TAG_AXE_STAGGER_CD = "yichederrpg:ref_axe_stagger_cd";
    private static final String TAG_AXE_CRUSH_CD = "yichederrpg:ref_axe_crush_cd";

    private static final String TAG_MARK_UNTIL = "yichederrpg:ref_mark_until";
    private static final String TAG_RANGED_CHAIN_CD = "yichederrpg:ref_ranged_chain_cd";

    private static final String TAG_TRIDENT_CHAIN_CD = "yichederrpg:ref_trident_chain_cd";
    private static final String TAG_TRIDENT_PACT_UNTIL = "yichederrpg:ref_trident_pact_until";
    private static final String TAG_TRIDENT_PACT_CD = "yichederrpg:ref_trident_pact_cd";

    private final EquipmentAPIImpl equipmentAPI;

    public RefineMilestoneEffectHandler(EquipmentAPIImpl equipmentAPI) {
        this.equipmentAPI = equipmentAPI;
    }

    @SubscribeEvent
    public void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (NESTING.get() > 0 || AxeCombatIdentityHandler.isApplyingCleave()) {
            return;
        }
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof Player attacker)) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target == null || target.isRemoved()) {
            return;
        }

        var weapon = EquippedWeaponHelper.getPrimaryWeapon(attacker);
        if (weapon.isEmpty() || !equipmentAPI.isRPGEquipment(weapon)) {
            return;
        }
        if (!EquipmentSetHelper.canUse(attacker, weapon)) {
            return;
        }

        int refineLevel = RpgItemDataBridge.getOrDefault(weapon, ModDataComponents.REFINE_LEVEL, 0);
        if (refineLevel < 10) {
            return;
        }

        EquipmentType type = equipmentAPI.getEquipmentType(weapon);
        long now = attacker.level().getGameTime();

        // Debuff amplifiers (apply to any hit while active)
        applyGlobalDamageAmplifiers(attacker, target, event.getHealthDamage(), now);

        switch (type) {
            case SWORD -> handleSword(attacker, target, event, refineLevel, now);
            case AXE, MACE -> handleAxe(attacker, target, event, refineLevel, now);
            case BOW, CROSSBOW -> handleRanged(attacker, target, event, refineLevel, now);
            case TRIDENT -> handleTrident(attacker, target, event, refineLevel, now);
            default -> {
            }
        }
    }

    private void applyGlobalDamageAmplifiers(Player attacker, LivingEntity target, float baseDamage, long now) {
        // ArmorBreak: +8% damage while active
        long armorBreakUntil = target.getPersistentData().getLongOr(TAG_ARMORBREAK_UNTIL, 0L);
        if (armorBreakUntil > now) {
            dealBonusDamage(attacker, target, baseDamage * 0.08f);
        }

        // Axe stagger amp vs bosses: +10% damage while active
        long axeAmpUntil = target.getPersistentData().getLongOr(TAG_AXE_AMP_UNTIL, 0L);
        if (axeAmpUntil > now) {
            dealBonusDamage(attacker, target, baseDamage * 0.10f);
        }

        // Ranged mark: +8% damage while active (only meaningful for ranged users, but safe)
        long markUntil = target.getPersistentData().getLongOr(TAG_MARK_UNTIL, 0L);
        if (markUntil > now) {
            dealBonusDamage(attacker, target, baseDamage * 0.08f);
        }
    }

    private void handleSword(Player attacker, LivingEntity target, LivingDamageEvent.Post event, int refineLevel, long now) {
        float damage = event.getHealthDamage();
        var random = attacker.getRandom();

        // +10: Bleed 25% chance, 4s, total 20% of hit damage (4 ticks)
        if (refineLevel >= 10 && random.nextDouble() < 0.25) {
            int remain = target.getPersistentData().getIntOr(TAG_BLEED_REMAIN, 0);
            if (remain <= 0) {
                target.getPersistentData().putInt(TAG_BLEED_REMAIN, 4);
                target.getPersistentData().putLong(TAG_BLEED_NEXT, now + 20);
                target.getPersistentData().putFloat(TAG_BLEED_DMG, damage * 0.20f / 4f);
            }
        }

        // +15: Duelist combo (5 stacks within 3s), proc +35% damage, ICD 6s
        if (refineLevel >= 15) {
            long last = attacker.getPersistentData().getLongOr(TAG_SWORD_COMBO_TIME, 0L);
            int combo = attacker.getPersistentData().getIntOr(TAG_SWORD_COMBO, 0);
            if (now - last > 60) {
                combo = 0;
            }
            combo++;
            attacker.getPersistentData().putInt(TAG_SWORD_COMBO, combo);
            attacker.getPersistentData().putLong(TAG_SWORD_COMBO_TIME, now);

            long cdUntil = attacker.getPersistentData().getLongOr(TAG_SWORD_COMBO_CD, 0L);
            if (combo >= 5 && cdUntil <= now) {
                attacker.getPersistentData().putInt(TAG_SWORD_COMBO, 0);
                attacker.getPersistentData().putLong(TAG_SWORD_COMBO_CD, now + 120);
                dealBonusDamage(attacker, target, damage * 0.35f);
            }
        }

        // +20: Execute vs elite/boss when <30% HP, +12% damage
        if (refineLevel >= 20 && isEliteOrBoss(target) && target.getMaxHealth() > 0) {
            float hpPct = target.getHealth() / target.getMaxHealth();
            if (hpPct > 0 && hpPct < 0.30f) {
                dealBonusDamage(attacker, target, damage * 0.12f);
            }
        }
    }

    private void handleAxe(Player attacker, LivingEntity target, LivingDamageEvent.Post event, int refineLevel, long now) {
        var random = attacker.getRandom();

        // +10: Armor Break (20% chance), 5s, damage taken +8%
        if (refineLevel >= 10 && random.nextDouble() < 0.20) {
            long until = target.getPersistentData().getLongOr(TAG_ARMORBREAK_UNTIL, 0L);
            if (until <= now) {
                target.getPersistentData().putLong(TAG_ARMORBREAK_UNTIL, now + 100);
            }
        }

        // +15: Stagger (every 3 hits), ICD 8s
        if (refineLevel >= 15) {
            int count = attacker.getPersistentData().getIntOr(TAG_AXE_HITCOUNT, 0) + 1;
            attacker.getPersistentData().putInt(TAG_AXE_HITCOUNT, count);

            long cdUntil = attacker.getPersistentData().getLongOr(TAG_AXE_STAGGER_CD, 0L);
            if (count % 3 == 0 && cdUntil <= now) {
                attacker.getPersistentData().putLong(TAG_AXE_STAGGER_CD, now + 160);
                if (isBoss(target)) {
                    target.getPersistentData().putLong(TAG_AXE_AMP_UNTIL, now + 60);
                } else {
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0));
                    // mild knockback away from attacker
                    double dx = target.getX() - attacker.getX();
                    double dz = target.getZ() - attacker.getZ();
                    target.knockback(0.35F, dx, dz, attacker.damageSources().playerAttack(attacker), event.getHealthDamage());
                }
            }
        }

        // +20: Crushing Blow (10% chance), ICD 10s, extra = 2.5% maxHP (capped)
        if (refineLevel >= 20) {
            long cdUntil = attacker.getPersistentData().getLongOr(TAG_AXE_CRUSH_CD, 0L);
            if (cdUntil <= now && random.nextDouble() < 0.10) {
                attacker.getPersistentData().putLong(TAG_AXE_CRUSH_CD, now + 200);
                float extra = (float) (target.getMaxHealth() * 0.025);
                float cap = (float) (attacker.experienceLevel * 1.5 + 30.0);
                if (extra > cap) {
                    extra = cap;
                }
                if (extra > 0) {
                    dealBonusDamage(attacker, target, extra);
                }
            }
        }
    }

    private void handleRanged(Player attacker, LivingEntity target, LivingDamageEvent.Post event, int refineLevel, long now) {
        // only treat as ranged hit when direct entity is arrow-like
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow)) {
            return;
        }
        float damage = event.getHealthDamage();
        var random = attacker.getRandom();

        // +10: Mark (6s) -> implemented as mark debuff that increases damage taken by +8%
        if (refineLevel >= 10) {
            long until = target.getPersistentData().getLongOr(TAG_MARK_UNTIL, 0L);
            if (until <= now) {
                target.getPersistentData().putLong(TAG_MARK_UNTIL, now + 120);
            }
        }

        // +15: "Pierce" as chain shot: 25% chance to hit an extra nearby target for 60% damage, ICD 1s
        if (refineLevel >= 15) {
            long cdUntil = attacker.getPersistentData().getLongOr(TAG_RANGED_CHAIN_CD, 0L);
            if (cdUntil <= now && random.nextDouble() < 0.25) {
                attacker.getPersistentData().putLong(TAG_RANGED_CHAIN_CD, now + 20);
                LivingEntity extra = findNearestExtraTarget(attacker, target, 6.0);
                if (extra != null) {
                    dealBonusDamage(attacker, extra, damage * 0.60f);
                }
            }
        }

        // +20: Slayer vs elite/boss +15% damage
        if (refineLevel >= 20 && isEliteOrBoss(target)) {
            dealBonusDamage(attacker, target, damage * 0.15f);
            // if looks like a crit (new damage significantly higher), heal a little as feedback
            float original = event.getOriginalDamage();
            if (original > 0 && damage > original * 1.15f) {
                attacker.heal(Math.max(1.0f, damage * 0.03f));
            }
        }
    }

    private void handleTrident(Player attacker, LivingEntity target, LivingDamageEvent.Post event, int refineLevel, long now) {
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow) && event.getSource().getDirectEntity() != null) {
            // trident melee/throw is not an arrow, allow both. no return.
        }
        float damage = event.getHealthDamage();
        var random = attacker.getRandom();

        // +10: slow 20% for 3s
        if (refineLevel >= 10 && random.nextDouble() < 0.20) {
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0));
        }

        // +15: chain spark 15% to hit extra nearby target for 35% damage, ICD 6s
        if (refineLevel >= 15) {
            long cdUntil = attacker.getPersistentData().getLongOr(TAG_TRIDENT_CHAIN_CD, 0L);
            if (cdUntil <= now && random.nextDouble() < 0.15) {
                attacker.getPersistentData().putLong(TAG_TRIDENT_CHAIN_CD, now + 120);
                LivingEntity extra = findNearestExtraTarget(attacker, target, 6.0);
                if (extra != null) {
                    dealBonusDamage(attacker, extra, damage * 0.35f);
                }
            }
        }

        // +20: Storm Pact vs elite/boss: 10% chance to gain +5% lifesteal for 5s, ICD 12s
        if (refineLevel >= 20) {
            long pactUntil = attacker.getPersistentData().getLongOr(TAG_TRIDENT_PACT_UNTIL, 0L);
            if (pactUntil > now) {
                attacker.heal(Math.max(0.0f, damage * 0.05f));
            }

            if (isEliteOrBoss(target) && random.nextDouble() < 0.10) {
                long cdUntil = attacker.getPersistentData().getLongOr(TAG_TRIDENT_PACT_CD, 0L);
                if (cdUntil <= now) {
                    attacker.getPersistentData().putLong(TAG_TRIDENT_PACT_CD, now + 240);
                    attacker.getPersistentData().putLong(TAG_TRIDENT_PACT_UNTIL, now + 100);
                }
            }
        }
    }

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Post event) {
        if (NESTING.get() > 0) {
            return;
        }
        if (!(event.getEntity() instanceof LivingEntity entity)) {
            return;
        }
        if (entity.level().isClientSide()) {
            return;
        }
        long now = entity.level().getGameTime();

        int remain = entity.getPersistentData().getIntOr(TAG_BLEED_REMAIN, 0);
        if (remain <= 0) {
            return;
        }
        long next = entity.getPersistentData().getLongOr(TAG_BLEED_NEXT, 0L);
        if (next <= 0 || now < next) {
            return;
        }
        float dmg = entity.getPersistentData().getFloatOr(TAG_BLEED_DMG, 0.0F);
        if (dmg <= 0) {
            entity.getPersistentData().putInt(TAG_BLEED_REMAIN, 0);
            return;
        }

        // tick once per second
        entity.getPersistentData().putLong(TAG_BLEED_NEXT, now + 20);
        entity.getPersistentData().putInt(TAG_BLEED_REMAIN, remain - 1);
        dealPeriodicDamage(entity, dmg);
    }

    private void dealBonusDamage(Player attacker, LivingEntity target, float amount) {
        if (amount <= 0 || target.isRemoved()) {
            return;
        }
        try {
            NESTING.set(NESTING.get() + 1);
            target.hurt(attacker.damageSources().playerAttack(attacker), amount);
        } finally {
            NESTING.set(Math.max(0, NESTING.get() - 1));
        }
    }

    private void dealPeriodicDamage(LivingEntity target, float amount) {
        if (amount <= 0 || target.isRemoved()) {
            return;
        }
        try {
            NESTING.set(NESTING.get() + 1);
            // Generic damage so it doesn't double-trigger attacker-based logic
            target.hurt(target.damageSources().generic(), amount);
        } finally {
            NESTING.set(Math.max(0, NESTING.get() - 1));
        }
    }

    private LivingEntity findNearestExtraTarget(Player attacker, LivingEntity primary, double radius) {
        if (!(attacker.level() instanceof ServerLevel level)) {
            return null;
        }
        AABB box = primary.getBoundingBox().inflate(radius);
        List<LivingEntity> list = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != null && e.isAlive() && e != attacker && e != primary);
        if (list.isEmpty()) {
            return null;
        }
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : list) {
            double d = e.distanceToSqr(primary);
            if (d < bestDist) {
                bestDist = d;
                best = e;
            }
        }
        return best;
    }

    private boolean isBoss(LivingEntity target) {
        return RPGSystemAPI.getMonsterAPI().map(api -> api.isBoss(target)).orElse(false);
    }

    private boolean isEliteOrBoss(LivingEntity target) {
        return RPGSystemAPI.getMonsterAPI().map(api -> {
            if (!api.isRPGMonster(target)) {
                return api.isBoss(target);
            }
            if (api.isBoss(target)) {
                return true;
            }
            Rarity rarity = api.getRarity(target);
            return rarity.ordinal() >= Rarity.RARE.ordinal();
        }).orElse(false);
    }
}




