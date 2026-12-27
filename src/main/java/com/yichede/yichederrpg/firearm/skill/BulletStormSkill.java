package com.yichede.yichederrpg.firearm.skill;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.skill.SpellAnimationScheduler;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class BulletStormSkill extends SpiritGunnerActiveSkill {
    public static final String ID = "bullet_storm";

    public BulletStormSkill() {
        super(ID, Rarity.EPIC, 10, 205, 15.0F);
    }

    @Override
    public int getStaminaCost(int level) {
        return 42 + level * 4;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(125, 210 - level * 8);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable("skill_desc.yichederrpg." + ID,
                pulses(level),
                flatDamage(level),
                SpiritGunnerSkillHelper.format(attackScale(level)),
                SpiritGunnerSkillHelper.format(length(level)),
                SpiritGunnerSkillHelper.format(getCooldown(level) / 20.0D));
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        int pulseCount = pulses(level) + runeLevel;
        RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SLOWNESS,
                pulseCount * 4 + 10, 0, false, false, true));
        for (int pulse = 0; pulse < pulseCount; pulse++) {
            int pulseIndex = pulse;
            SpellAnimationScheduler.schedule(serverLevel.getServer(), pulse * 4, server -> {
                if (player.isAlive() && player.level() instanceof ServerLevel currentLevel) {
                    firePulse(currentLevel, player, level, runeLevel, pulseIndex);
                }
            });
        }
        if (runeLevel > 0) {
            SpellAnimationScheduler.schedule(serverLevel.getServer(), pulseCount * 4 + 2, server -> {
                if (player.isAlive() && player.level() instanceof ServerLevel currentLevel) {
                    finishStorm(currentLevel, player, level, runeLevel);
                }
            });
        }
        return SkillCastResult.success();
    }

    private static void firePulse(ServerLevel level, Player player, int skillLevel, int runeLevel, int pulseIndex) {
        float damage = SpiritGunnerSkillHelper.physicalDamage(player, flatDamage(skillLevel), attackScale(skillLevel));
        double range = length(skillLevel) + runeLevel * 0.25D;
        for (LivingEntity target : SpiritGunnerSkillHelper.aimedConeTargets(level, player, range, 21.0D + runeLevel, 12 + runeLevel * 2)) {
            SpiritGunnerSkillHelper.damage(level, player, target, damage);
        }

        SpiritGunnerSkillHelper.drawAimedMuzzleFan(level, player, 4 + Math.min(3, runeLevel), range, 15.0D + runeLevel);
        SpiritGunnerSkillHelper.playFirearmShot(level, player, 0.56F, 1.02F + pulseIndex * 0.015F);
        if (pulseIndex % 3 == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.COPPER.hitSound().orElseThrow().value(), SoundSource.PLAYERS, 0.28F, 1.75F);
        }
    }

    private static void finishStorm(ServerLevel level, Player player, int skillLevel, int runeLevel) {
        double range = length(skillLevel) + runeLevel * 0.6D;
        float damage = SpiritGunnerSkillHelper.physicalDamage(player, flatDamage(skillLevel),
                attackScale(skillLevel)) * (0.42F + runeLevel * 0.08F);
        Vec3 muzzle = SpiritGunnerSkillHelper.muzzle(player);
        Vec3 end = muzzle.add(SpiritGunnerSkillHelper.aimedLook(player).scale(range));
        for (LivingEntity target : SpiritGunnerSkillHelper.aimedConeTargets(level, player, range, 12.0D, 8 + runeLevel)) {
            SpiritGunnerSkillHelper.damage(level, player, target, damage);
            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                    46 + runeLevel * 8, 0, false, true, true), player);
        }
        SpiritGunnerSkillHelper.drawBulletTrail(level, muzzle, end);
        SpiritGunnerSkillHelper.drawAimedMuzzleFan(level, player, 2 + runeLevel, range, 6.0D);
        SpiritGunnerSkillHelper.playFirearmShot(level, player, 0.9F, 0.82F);
    }

    private static int pulses(int level) {
        return 8 + level / 2;
    }

    private static double length(int level) {
        return 10.5D + level * 0.35D;
    }

    private static int flatDamage(int level) {
        return 5 + level * 2;
    }

    private static double attackScale(int level) {
        return 0.13D + level * 0.01D;
    }
}
