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

public class JudgmentGunArraySkill extends SpiritGunnerActiveSkill {
    public static final String ID = "judgment_gun_array";

    public JudgmentGunArraySkill() {
        super(ID, Rarity.LEGENDARY, 10, 320, 34.0F);
    }

    @Override
    public int getStaminaCost(int level) {
        return 62 + level * 5;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(210, 330 - level * 10);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable("skill_desc.yichederrpg." + ID,
                strikes(level),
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

        Vec3 center = SpiritGunnerSkillHelper.lookCenter(player, castRange);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        int strikeCount = strikes(level) + runeLevel;
        for (int strike = 0; strike < strikeCount; strike++) {
            int strikeIndex = strike;
            SpellAnimationScheduler.schedule(serverLevel.getServer(), strike * 3, server -> {
                if (player.isAlive() && player.level() instanceof ServerLevel currentLevel) {
                    strike(currentLevel, player, center, level, runeLevel, strikeIndex);
                }
            });
        }
        if (runeLevel > 0) {
            SpellAnimationScheduler.schedule(serverLevel.getServer(), strikeCount * 3 + 5, server -> {
                if (player.isAlive() && player.level() instanceof ServerLevel currentLevel) {
                    verdict(currentLevel, player, center, level, runeLevel);
                }
            });
        }

        serverLevel.playSound(null, center.x, center.y, center.z,
                SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.9F, 1.05F);
        return SkillCastResult.success();
    }

    private static void strike(ServerLevel level, Player player, Vec3 center, int skillLevel, int runeLevel, int strikeIndex) {
        double radius = radius(skillLevel) + runeLevel * 0.12D;
        float damage = SpiritGunnerSkillHelper.physicalDamage(player, flatDamage(skillLevel), attackScale(skillLevel));
        for (LivingEntity target : SpiritGunnerSkillHelper.areaTargets(level, player, center, radius, 6.0D, 6 + runeLevel)) {
            SpiritGunnerSkillHelper.damage(level, player, target, damage);
        }

        for (int i = 0; i < 3; i++) {
            SpiritGunnerSkillHelper.drawFallingRound(level, center, radius, strikeIndex * 3 + i);
        }
        SpiritGunnerSkillHelper.playJudgmentArray(level, center, radius);
        level.playSound(null, center.x, center.y, center.z,
                strikeIndex % 2 == 0 ? SoundEvents.CROSSBOW_HIT : SoundEvents.LIGHTNING_BOLT_IMPACT,
                SoundSource.PLAYERS, 0.38F, 1.2F + strikeIndex * 0.01F);
    }

    private static void verdict(ServerLevel level, Player player, Vec3 center, int skillLevel, int runeLevel) {
        double radius = radius(skillLevel) + 0.7D + runeLevel * 0.2D;
        float damage = SpiritGunnerSkillHelper.physicalDamage(player, flatDamage(skillLevel),
                attackScale(skillLevel)) * (0.65F + runeLevel * 0.08F);
        for (LivingEntity target : SpiritGunnerSkillHelper.areaTargets(level, player, center, radius, 6.0D, 18 + runeLevel * 2)) {
            SpiritGunnerSkillHelper.damage(level, player, target, damage);
            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.GLOWING,
                    70 + runeLevel * 10, 0, false, true, true), player);
            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                    46 + runeLevel * 8, 0, false, true, true), player);
        }
        SpiritGunnerSkillHelper.playJudgmentArray(level, center, radius);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.5F, 1.42F);
    }

    private static int strikes(int level) {
        return 8 + level;
    }

    private static double radius(int level) {
        return 4.2D + level * 0.18D;
    }

    private static int flatDamage(int level) {
        return 7 + level * 3;
    }

    private static double attackScale(int level) {
        return 0.14D + level * 0.012D;
    }
}
