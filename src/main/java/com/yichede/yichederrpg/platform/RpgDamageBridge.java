package com.yichede.yichederrpg.platform;

import net.minecraft.core.Holder;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

public final class RpgDamageBridge {
    private RpgDamageBridge() {
    }

    public static boolean hurt(Entity target, DamageSource source, float amount) {
        if (target == null || source == null || amount <= 0.0F) {
            return false;
        }
        if (!(target.level() instanceof ServerLevel level)) {
            return false;
        }
        return target.hurtServer(level, source, amount);
    }

    public static DamageSource generic(Entity context) {
        return context.damageSources().generic();
    }

    public static DamageSource magic(Entity context) {
        return context.damageSources().magic();
    }

    public static DamageSource magic(Level level) {
        return level.damageSources().magic();
    }

    /** Keep the actual magic holder (including armor and mod hooks). Only this shot ignores
     * the prior hit cooldown; never clear the target's cooldown or change global magic tags. */
    public static DamageSource turretShot(ServerLevel level) {
        return new DamageSource(level.damageSources().magic().typeHolder()) {
            @Override
            public boolean is(TagKey<DamageType> tag) {
                return DamageTypeTags.BYPASSES_COOLDOWN.equals(tag) || super.is(tag);
            }
        };
    }

    public static DamageSource magic(Level level, Entity attacker) {
        return level.damageSources().source(DamageTypes.MAGIC, attacker);
    }

    public static DamageSource playerAttack(Player attacker) {
        return attacker.damageSources().playerAttack(attacker);
    }

    public static DamageSource mobAttack(LivingEntity attacker) {
        return attacker.damageSources().mobAttack(attacker);
    }

    public static DamageSource mobProjectile(Entity projectile, LivingEntity owner) {
        return projectile.damageSources().mobProjectile(projectile, owner);
    }

    public static DamageSource thrown(Entity projectile, Entity owner) {
        return projectile.damageSources().thrown(projectile, owner);
    }

    public static DamageSource indirectMagic(Entity context, Entity directEntity, Entity causingEntity) {
        return context.damageSources().indirectMagic(directEntity, causingEntity);
    }

    public static DamageSource onFire(Entity context) {
        return context.damageSources().onFire();
    }

    public static DamageSource onFire(Entity context, Entity causingEntity) {
        return new DamageSource(context.damageSources().onFire().typeHolder(), causingEntity);
    }

    public static DamageSource freeze(Entity context, Entity causingEntity) {
        return new DamageSource(context.damageSources().freeze().typeHolder(), causingEntity);
    }

    public static DamageSource lightning(Level level) {
        return level.damageSources().lightningBolt();
    }

    public static DamageSource fall(Level level) {
        return level.damageSources().fall();
    }

    public static DamageSource thorns(LivingEntity attacker) {
        return attacker.damageSources().thorns(attacker);
    }

    public static DamageSource fellOutOfWorld(Entity context) {
        return context.damageSources().fellOutOfWorld();
    }

    public static boolean causeFallDamage(Entity target, float fallDistance, float multiplier, DamageSource source) {
        if (target == null || source == null || fallDistance <= 0.0F) {
            return false;
        }
        return target.causeFallDamage(fallDistance, multiplier, source);
    }

    public static void broadcastDamageEvent(ServerLevel level, Entity target, DamageSource source) {
        if (level != null && target != null && source != null) {
            level.broadcastDamageEvent(target, source);
        }
    }

    public static boolean addEffect(LivingEntity target, MobEffectInstance effect) {
        if (target == null || effect == null) {
            return false;
        }
        return target.addEffect(effect);
    }

    public static boolean addEffect(LivingEntity target, MobEffectInstance effect, Entity source) {
        if (target == null || effect == null) {
            return false;
        }
        return target.addEffect(effect, source);
    }

    public static boolean removeEffect(LivingEntity target, Holder<MobEffect> effect) {
        return target != null && effect != null && target.removeEffect(effect);
    }

    public static void heal(LivingEntity target, float amount) {
        if (target != null && amount > 0.0F) {
            target.heal(amount);
        }
    }

    public static void heal(LivingEntity target, double amount) {
        heal(target, (float) amount);
    }

    public static void clearFire(Entity target) {
        if (target != null) {
            target.clearFire();
        }
    }

    public static void setRemainingFireTicks(Entity target, int ticks) {
        if (target != null) {
            target.setRemainingFireTicks(Math.max(0, ticks));
        }
    }

    public static void extendFireTicks(Entity target, int ticks) {
        if (target != null && ticks > target.getRemainingFireTicks()) {
            target.setRemainingFireTicks(ticks);
        }
    }

    public static void setFullyFrozen(LivingEntity target) {
        if (target != null) {
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze()));
        }
    }

    public static void ignite(Entity target, float seconds) {
        if (target != null && seconds > 0.0F) {
            target.igniteForSeconds(seconds);
        }
    }

    public static void knockback(LivingEntity target, double strength, double xRatio, double zRatio) {
        if (target != null && strength != 0.0D) {
            target.knockback(strength, xRatio, zRatio, target.damageSources().generic(), 0.0F);
        }
    }

    public static void push(Entity target, double x, double y, double z) {
        if (target != null && (x != 0.0D || y != 0.0D || z != 0.0D)) {
            target.push(x, y, z);
        }
    }
}
