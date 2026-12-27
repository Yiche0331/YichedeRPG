package com.yichede.yichederrpg.firearm.skill;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.SpellAnimationScheduler;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class FormationBreakerGrenadeSkill extends SpiritGunnerActiveSkill {
    public static final String ID = "formation_breaker_grenade";

    public FormationBreakerGrenadeSkill() {
        super(ID, Rarity.RARE, 10, 145, 26.0F);
    }

    @Override
    public int getStaminaCost(int level) {
        return 32 + level * 3;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(82, 150 - level * 6);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable("skill_desc.yichederrpg." + ID,
                flatDamage(level),
                SpiritGunnerSkillHelper.format(attackScale(level)),
                SpiritGunnerSkillHelper.format(radius(level)),
                armorBreakSeconds(level),
                SpiritGunnerSkillHelper.format(getCooldown(level) / 20.0D));
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        Vec3 center = SpiritGunnerSkillHelper.lookCenter(player, castRange);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        double radius = radius(level) + runeLevel * 0.15D;
        float damage = SpiritGunnerSkillHelper.physicalDamage(player, flatDamage(level), attackScale(level));
        for (LivingEntity target : SpiritGunnerSkillHelper.areaTargets(serverLevel, player, center, radius, 3.0D, 24)) {
            double distance = target.distanceToSqr(center);
            float falloff = (float) Math.max(0.55D, 1.0D - Math.sqrt(distance) / radius * 0.35D);
            SpiritGunnerSkillHelper.damage(serverLevel, player, target, damage * falloff);
            SpiritGunnerSkillHelper.applyArmorBreak(target, armorBreakSeconds(level) * 20, Math.min(3, level / 3));
        }

        SpiritGunnerSkillHelper.playGrenadeBlast(serverLevel, SpiritGunnerSkillHelper.muzzle(player), center, radius);
        if (runeLevel > 0) {
            SpellAnimationScheduler.schedule(serverLevel.getServer(), 7, server -> {
                if (!player.isAlive() || !(player.level() instanceof ServerLevel currentLevel)) {
                    return;
                }
                double echoRadius = Math.max(1.6D, radius * 0.62D);
                for (LivingEntity target : SpiritGunnerSkillHelper.areaTargets(currentLevel, player, center, echoRadius, 3.0D, 12 + runeLevel)) {
                    SpiritGunnerSkillHelper.damage(currentLevel, player, target, damage * (0.22F + runeLevel * 0.04F));
                    SpiritGunnerSkillHelper.applyArmorBreak(target, (armorBreakSeconds(level) * 10) + runeLevel * 8, Math.min(3, 1 + runeLevel / 2));
                }
                SpiritGunnerSkillHelper.playGrenadeBlast(currentLevel, SpiritGunnerSkillHelper.muzzle(player), center, echoRadius);
            });
        }
        serverLevel.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85F, 1.08F);
        SpiritGunnerSkillHelper.playFirearmShot(serverLevel, player, 0.75F, 0.92F);
        return SkillCastResult.success();
    }

    private static double radius(int level) {
        return 3.15D + level * 0.15D;
    }

    private static int armorBreakSeconds(int level) {
        return 4 + level / 2;
    }

    private static int flatDamage(int level) {
        return 14 + level * 6;
    }

    private static double attackScale(int level) {
        return 0.42D + level * 0.025D;
    }
}
