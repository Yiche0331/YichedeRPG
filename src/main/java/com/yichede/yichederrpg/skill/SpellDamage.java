package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.blockentity.SpiritTalismanAltarBlockEntity;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.skilltree.SkillTreeRuntimeContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class SpellDamage {

    private SpellDamage() {
    }

    public static boolean magic(ServerLevel level, Player caster, LivingEntity target, float damage) {
        return magic(level, caster, target, damage, 4);
    }

    public static boolean magic(ServerLevel level, Player caster, LivingEntity target, float damage, int maxInvulnerableTicks) {
        if (SpiritTalismanAltarBlockEntity.isImprintTarget(target)) {
            target.setInvulnerableTime(0);
            return true;
        }
        boolean hurt = RpgDamageBridge.hurt(target, RpgDamageBridge.magic(level, caster),
                Math.max(1.0F, SkillTreeRuntimeContext.adjustDamage(caster, damage)));
        target.setInvulnerableTime(Math.min(target.getInvulnerableTime(), Math.max(0, maxInvulnerableTicks)));
        return hurt;
    }

    public static boolean physical(ServerLevel level, Player caster, LivingEntity target, float damage) {
        return physical(level, caster, target, damage, 4);
    }

    public static boolean physical(ServerLevel level, Player caster, LivingEntity target, float damage, int maxInvulnerableTicks) {
        if (SpiritTalismanAltarBlockEntity.isImprintTarget(target)) {
            target.setInvulnerableTime(0);
            return true;
        }
        boolean hurt = RpgDamageBridge.hurt(target, RpgDamageBridge.playerAttack(caster),
                Math.max(1.0F, SkillTreeRuntimeContext.adjustDamage(caster, damage)));
        target.setInvulnerableTime(Math.min(target.getInvulnerableTime(), Math.max(0, maxInvulnerableTicks)));
        return hurt;
    }

    public static boolean physicalBonus(ServerLevel level, Player caster, LivingEntity target, float damage, int maxInvulnerableTicks) {
        if (SpiritTalismanAltarBlockEntity.isImprintTarget(target)) {
            target.setInvulnerableTime(0);
            return true;
        }
        int previousInvulnerableTime = target.getInvulnerableTime();
        target.setInvulnerableTime(0);
        boolean hurt = RpgDamageBridge.hurt(target, RpgDamageBridge.playerAttack(caster),
                Math.max(1.0F, SkillTreeRuntimeContext.adjustDamage(caster, damage)));
        if (hurt) {
            target.setInvulnerableTime(Math.min(target.getInvulnerableTime(), Math.max(0, maxInvulnerableTicks)));
        } else {
            target.setInvulnerableTime(previousInvulnerableTime);
        }
        return hurt;
    }

    public static boolean fire(ServerLevel level, Player caster, LivingEntity target, float damage) {
        return fire(level, caster, target, damage, 4);
    }

    public static boolean fire(ServerLevel level, Player caster, LivingEntity target, float damage, int maxInvulnerableTicks) {
        if (SpiritTalismanAltarBlockEntity.isImprintTarget(target)) {
            target.setInvulnerableTime(0);
            return true;
        }
        boolean hurt = RpgDamageBridge.hurt(target, RpgDamageBridge.onFire(target),
                Math.max(1.0F, SkillTreeRuntimeContext.adjustDamage(caster, damage)));
        target.setInvulnerableTime(Math.min(target.getInvulnerableTime(), Math.max(0, maxInvulnerableTicks)));
        return hurt;
    }

    public static boolean lightning(ServerLevel level, Player caster, LivingEntity target, float damage) {
        return lightning(level, caster, target, damage, 4);
    }

    public static boolean lightning(ServerLevel level, Player caster, LivingEntity target, float damage, int maxInvulnerableTicks) {
        if (SpiritTalismanAltarBlockEntity.isImprintTarget(target)) {
            target.setInvulnerableTime(0);
            return true;
        }
        boolean hurt = RpgDamageBridge.hurt(target, RpgDamageBridge.lightning(level),
                Math.max(1.0F, SkillTreeRuntimeContext.adjustDamage(caster, damage)));
        target.setInvulnerableTime(Math.min(target.getInvulnerableTime(), Math.max(0, maxInvulnerableTicks)));
        return hurt;
    }

    public static boolean thorns(Player caster, LivingEntity target, float damage) {
        if (SpiritTalismanAltarBlockEntity.isImprintTarget(target)) {
            target.setInvulnerableTime(0);
            return true;
        }
        boolean hurt = RpgDamageBridge.hurt(target, RpgDamageBridge.thorns(caster),
                Math.max(1.0F, SkillTreeRuntimeContext.adjustDamage(caster, damage)));
        target.setInvulnerableTime(Math.min(target.getInvulnerableTime(), 4));
        return hurt;
    }
}
