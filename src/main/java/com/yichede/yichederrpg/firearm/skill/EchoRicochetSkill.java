package com.yichede.yichederrpg.firearm.skill;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.skill.SpellTargeting;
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

import java.util.Set;

public class EchoRicochetSkill extends SpiritGunnerActiveSkill {
    public static final String ID = "echo_ricochet";

    public EchoRicochetSkill() {
        super(ID, Rarity.EPIC, 10, 135, 28.0F);
    }

    @Override
    public int getStaminaCost(int level) {
        return 25 + level * 3;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(75, 140 - level * 6);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable("skill_desc.yichederrpg." + ID,
                bounces(level),
                flatDamage(level),
                SpiritGunnerSkillHelper.format(attackScale(level)),
                SpiritGunnerSkillHelper.format(bounceRadius(level)),
                SpiritGunnerSkillHelper.format(getCooldown(level) / 20.0D));
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        LivingEntity current = SpellTargeting.findLookHit(player, castRange).target();
        if (current == null || !current.isAlive()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NO_TARGET);
        }

        Set<Integer> hitIds = SpiritGunnerSkillHelper.newHitSet();
        Vec3 previous = SpiritGunnerSkillHelper.muzzle(player);
        LivingEntity firstTarget = current;
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        int maxBounces = bounces(level) + runeLevel;
        double searchRadius = bounceRadius(level) + runeLevel * 0.35D;
        float damage = SpiritGunnerSkillHelper.physicalDamage(player, flatDamage(level), attackScale(level));
        for (int bounce = 0; bounce < maxBounces && current != null; bounce++) {
            hitIds.add(current.getId());
            float multiplier = (float) Math.pow(0.86D, bounce);
            SpiritGunnerSkillHelper.damage(serverLevel, player, current, damage * multiplier);
            if (runeLevel > 0) {
                RpgDamageBridge.addEffect(current, new MobEffectInstance(MobEffects.GLOWING,
                        44 + runeLevel * 8, 0, false, true, true), player);
            }
            Vec3 impact = current.getEyePosition().subtract(0.0D, current.getBbHeight() * 0.18D, 0.0D);
            SpiritGunnerSkillHelper.drawRicochetTrail(serverLevel, previous, impact);
            previous = impact;
            current = SpiritGunnerSkillHelper.nearestUnhit(serverLevel, player, current.position(), searchRadius, hitIds);
        }

        if (runeLevel > 0 && firstTarget.isAlive()) {
            Vec3 firstCenter = firstTarget.getEyePosition().subtract(0.0D, firstTarget.getBbHeight() * 0.18D, 0.0D);
            SpiritGunnerSkillHelper.drawRicochetTrail(serverLevel, previous, firstCenter);
            SpiritGunnerSkillHelper.damage(serverLevel, player, firstTarget, damage * (0.26F + runeLevel * 0.04F));
            RpgDamageBridge.addEffect(firstTarget, new MobEffectInstance(MobEffects.WEAKNESS,
                    50 + runeLevel * 8, 0, false, true, true), player);
        }

        SpiritGunnerSkillHelper.playFirearmShot(serverLevel, player, 0.82F, 1.28F);
        serverLevel.playSound(null, previous.x, previous.y, previous.z,
                SoundEvents.AMETHYST_CLUSTER.hitSound().orElseThrow().value(), SoundSource.PLAYERS, 0.72F, 1.6F);
        return SkillCastResult.success();
    }

    private static int bounces(int level) {
        return 3 + level / 2;
    }

    private static double bounceRadius(int level) {
        return 5.5D + level * 0.18D;
    }

    private static int flatDamage(int level) {
        return 10 + level * 5;
    }

    private static double attackScale(int level) {
        return 0.36D + level * 0.025D;
    }
}
