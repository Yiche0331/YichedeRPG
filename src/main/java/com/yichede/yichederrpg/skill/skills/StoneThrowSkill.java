package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class StoneThrowSkill extends ActiveSkill {
    public StoneThrowSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "stone_throw"),
                Component.literal("投石重擊"),
                Rarity.COMMON,
                5,
                130,
                0,
                20.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 14 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(70, 130 - level * 9);
    }

    @Override
    public Component getDescription(int level) {
        return Component.literal("投出石塊攻擊遠方敵人，命中後波及附近敵人。");
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        SpellTargeting.SpellHit hit = SpellTargeting.findLookHit(player, castRange);
        LivingEntity target = hit.target();
        if (target == null || !target.isAlive()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NO_TARGET);
        }

        float damage = WarriorSkillHelper.physicalDamage(player, flatDamage(level), attackScale(level));
        WarriorSkillHelper.damage(serverLevel, player, target, damage);

        double splashRadius = 1.35D + level * 0.08D;
        float splashDamage = Math.max(1.0F, damage * 0.35F);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        for (LivingEntity nearby : SpellArea.livingTargets(serverLevel, player, target.position(), splashRadius, 1.0D, 8)) {
            if (nearby == target) {
                continue;
            }
            WarriorSkillHelper.damage(serverLevel, player, nearby, splashDamage);
        }
        if (runeLevel > 0) {
            applySandburst(serverLevel, player, target, damage, runeLevel);
        }

        Vec3 start = player.getEyePosition().add(player.getViewVector(1.0F).scale(0.45D));
        Vec3 end = target.getEyePosition().subtract(0.0D, target.getBbHeight() * 0.20D, 0.0D);
        SkillVisualEffects.playLine(serverLevel, SkillVisualEffects.NOVICE_STONE_THROW_TRAIL, start, end, 1.0D);
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.NOVICE_STONE_THROW_HIT, end,
                Math.max(0.75D, target.getBbWidth() + splashRadius * 0.25D), 1.25F, 0);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.8F, 0.8F);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.STONE.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 0.65F, 1.25F);
        return SkillCastResult.success();
    }

    private static void applySandburst(ServerLevel level, Player player, LivingEntity target,
                                       float impactDamage, int runeLevel) {
        Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.35D, 0.0D);
        double radius = 1.75D + runeLevel * 0.28D;
        int duration = 36 + runeLevel * 10;
        for (LivingEntity nearby : SpellArea.livingTargets(level, player, center, radius, 1.25D, 8 + runeLevel)) {
            if (nearby != target) {
                WarriorSkillHelper.damage(level, player, nearby, Math.max(1.0F, impactDamage * (0.16F + runeLevel * 0.03F)));
            }
            RpgDamageBridge.addEffect(nearby, new MobEffectInstance(MobEffects.SLOWNESS, duration, 0, false, true, true), player);
            RpgDamageBridge.addEffect(nearby, new MobEffectInstance(MobEffects.BLINDNESS, Math.max(20, duration / 2), 0, false, true, true), player);
        }
        SkillVisualEffects.play(level, SkillVisualEffects.NOVICE_STONE_THROW_HIT, center, radius, 1.05F + runeLevel * 0.10F, 10 + runeLevel * 4);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.SAND.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 0.82F, 0.74F);
    }

    private static int flatDamage(int level) {
        return 10 + level * 5;
    }

    private static double attackScale(int level) {
        return 0.42D + level * 0.04D;
    }
}
