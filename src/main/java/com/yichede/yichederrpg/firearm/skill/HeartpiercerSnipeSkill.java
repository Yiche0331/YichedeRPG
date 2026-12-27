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

import java.util.List;

public class HeartpiercerSnipeSkill extends SpiritGunnerActiveSkill {
    public static final String ID = "heartpiercer_snipe";

    public HeartpiercerSnipeSkill() {
        super(ID, Rarity.RARE, 10, 125, 38.0F);
    }

    @Override
    public int getStaminaCost(int level) {
        return 26 + level * 3;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(70, 130 - level * 5);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable("skill_desc.yichederrpg." + ID,
                flatDamage(level),
                SpiritGunnerSkillHelper.format(attackScale(level)),
                maxTargets(level),
                SpiritGunnerSkillHelper.format(length(level)),
                SpiritGunnerSkillHelper.format(getCooldown(level) / 20.0D));
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        List<LivingEntity> targets = SpiritGunnerSkillHelper.lineTargets(serverLevel, player,
                length(level) + runeLevel * 1.4D, 0.72D + runeLevel * 0.05D, maxTargets(level) + runeLevel);
        if (targets.isEmpty()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NO_TARGET);
        }

        float baseDamage = SpiritGunnerSkillHelper.physicalDamage(player, flatDamage(level), attackScale(level));
        for (int i = 0; i < targets.size(); i++) {
            float multiplier = i == 0 ? 1.45F : Math.max(0.62F, 0.95F - i * 0.08F);
            SpiritGunnerSkillHelper.damage(serverLevel, player, targets.get(i), baseDamage * multiplier);
            if (runeLevel > 0 && i == 0) {
                RpgDamageBridge.addEffect(targets.get(i), new MobEffectInstance(MobEffects.WEAKNESS,
                        46 + runeLevel * 8, 1, false, true, true), player);
            }
        }

        Vec3 start = SpiritGunnerSkillHelper.muzzle(player);
        Vec3 end = start.add(player.getViewVector(1.0F).normalize().scale(length(level) + runeLevel * 1.4D));
        SpiritGunnerSkillHelper.drawBulletTrail(serverLevel, start, end);
        SpiritGunnerSkillHelper.playFirearmShot(serverLevel, player, 1.05F, 0.82F);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.35F, 1.45F);
        return SkillCastResult.success();
    }

    private static int maxTargets(int level) {
        return 3 + level / 3;
    }

    private static double length(int level) {
        return 22.0D + level * 0.9D;
    }

    private static int flatDamage(int level) {
        return 20 + level * 8;
    }

    private static double attackScale(int level) {
        return 0.82D + level * 0.045D;
    }
}
