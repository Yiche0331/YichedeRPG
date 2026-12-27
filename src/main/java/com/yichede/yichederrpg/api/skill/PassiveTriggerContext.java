package com.yichede.yichederrpg.api.skill;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public record PassiveTriggerContext(
    Skill.PassiveTriggerType triggerType,
    @Nullable LivingEntity target,
    @Nullable DamageSource damageSource,
    float damage,
    boolean isCritical
) {
    
    public static PassiveTriggerContext onHurt(LivingEntity attacker, DamageSource source, float damage) {
        return new PassiveTriggerContext(Skill.PassiveTriggerType.ON_HURT, attacker, source, damage, false);
    }
    
    public static PassiveTriggerContext onAttack(LivingEntity target, float damage, boolean isCritical) {
        return new PassiveTriggerContext(Skill.PassiveTriggerType.ON_ATTACK, target, null, damage, isCritical);
    }
    
    public static PassiveTriggerContext onKill(LivingEntity target) {
        return new PassiveTriggerContext(Skill.PassiveTriggerType.ON_KILL, target, null, 0, false);
    }
    
    public static PassiveTriggerContext onEvasion(LivingEntity attacker, float avoidedDamage) {
        return new PassiveTriggerContext(Skill.PassiveTriggerType.ON_EVASION, attacker, null, avoidedDamage, false);
    }
    
    public static PassiveTriggerContext onBlock(LivingEntity attacker, float blockedDamage) {
        return new PassiveTriggerContext(Skill.PassiveTriggerType.ON_BLOCK, attacker, null, blockedDamage, false);
    }
    
    public static PassiveTriggerContext onCritical(LivingEntity target, float damage) {
        return new PassiveTriggerContext(Skill.PassiveTriggerType.ON_CRITICAL, target, null, damage, true);
    }

    public static PassiveTriggerContext onProjectileHit(LivingEntity target, DamageSource source, float damage) {
        return new PassiveTriggerContext(Skill.PassiveTriggerType.ON_PROJECTILE_HIT, target, source, damage, false);
    }
}

