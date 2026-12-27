package com.yichede.yichederrpg.firearm.skill;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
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

public class PointBlankBlastSkill extends SpiritGunnerActiveSkill {
    public static final String ID = "point_blank_blast";

    public PointBlankBlastSkill() {
        super(ID, Rarity.UNCOMMON, 10, 105, 0.0F);
    }

    @Override
    public int getStaminaCost(int level) {
        return 20 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(58, 108 - level * 5);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable("skill_desc.yichederrpg." + ID,
                flatDamage(level),
                SpiritGunnerSkillHelper.format(attackScale(level)),
                SpiritGunnerSkillHelper.format(radius(level)),
                SpiritGunnerSkillHelper.format(getCooldown(level) / 20.0D));
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        Vec3 center = player.position().add(0.0D, 0.6D, 0.0D);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        double radius = radius(level) + runeLevel * 0.18D;
        float damage = SpiritGunnerSkillHelper.physicalDamage(player, flatDamage(level), attackScale(level));
        for (LivingEntity target : SpiritGunnerSkillHelper.areaTargets(serverLevel, player, center, radius, 2.2D, 24)) {
            SpiritGunnerSkillHelper.damage(serverLevel, player, target, damage);
            Vec3 knock = target.position().subtract(player.position());
            Vec3 horizontal = new Vec3(knock.x, 0.0D, knock.z);
            if (horizontal.lengthSqr() > 0.001D) {
                Vec3 push = horizontal.normalize().scale(0.62D + level * 0.025D + runeLevel * 0.05D);
                RpgDamageBridge.push(target, push.x, 0.22D + runeLevel * 0.025D, push.z);
                target.syncVelocity = true;
            }
            if (runeLevel > 0) {
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS,
                        38 + runeLevel * 8, 1, false, true, true), player);
            }
        }

        if (runeLevel > 0) {
            Vec3 recoil = SpiritGunnerSkillHelper.horizontalLook(player).scale(-0.36D - runeLevel * 0.05D);
            player.setDeltaMovement(player.getDeltaMovement().add(recoil.x, 0.08D, recoil.z));
            player.syncVelocity = true;
            RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.RESISTANCE,
                    44 + runeLevel * 8, 0, false, true, true));
        }
        SpiritGunnerSkillHelper.playPointBlankBlast(serverLevel, center, radius);
        SpiritGunnerSkillHelper.playFirearmShot(serverLevel, player, 1.0F, 0.72F);
        serverLevel.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.58F, 1.35F);
        return SkillCastResult.success();
    }

    private static double radius(int level) {
        return 2.9D + level * 0.12D;
    }

    private static int flatDamage(int level) {
        return 12 + level * 5;
    }

    private static double attackScale(int level) {
        return 0.30D + level * 0.022D;
    }
}
