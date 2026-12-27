package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.entity.WarriorSkillEffectEntity;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellControlHelper;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.core.particles.ParticleTypes;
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

public class ExecuteSlashSkill extends ActiveSkill {
    public ExecuteSlashSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "execute_slash"),
                Component.translatable("skill.yichederrpg.execute_slash"),
                Rarity.EPIC,
                10,
                320,
                0,
                4.8F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 38 + level * 4;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(150, 320 - level * 10);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.execute_slash",
                flatDamage(level),
                WarriorSkillHelper.format(attackScale(level)),
                WarriorSkillHelper.format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return WarriorSkillHelper.hasUsableMeleeWeapon(player);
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

        double multiplier = executeMultiplier(target, SpellControlHelper.isControlImmune(target));
        float damage = WarriorSkillHelper.physicalDamage(player, flatDamage(level), attackScale(level));
        WarriorSkillHelper.damage(serverLevel, player, target, (float) (damage * multiplier));
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        if (runeLevel > 0) {
            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                    45 + runeLevel * 8, 1, false, true, true), player);
            if (target.getHealth() / Math.max(1.0F, target.getMaxHealth()) <= 0.35F) {
                for (LivingEntity nearby : SpellArea.livingTargets(serverLevel, player, target.position(),
                        2.0D + runeLevel * 0.25D, 2.0D, 5 + runeLevel)) {
                    if (nearby != target) {
                        RpgDamageBridge.addEffect(nearby, new MobEffectInstance(MobEffects.SLOWNESS,
                                30 + runeLevel * 6, 1, false, true, true), player);
                        SkillVisualEffects.play(serverLevel, SkillVisualEffects.EXECUTE_SLASH_FINISHER,
                                nearby.position().add(0.0D, nearby.getBbHeight() * 0.5D, 0.0D),
                                nearby.getBbWidth(), 0.72F, 0);
                    }
                }
            }
        }

        Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.58D, 0.0D);
        WarriorSkillHelper.spawnEffect(serverLevel, center, WarriorSkillEffectEntity.EXECUTE_SLASH,
                WarriorSkillHelper.horizontalLook(player), 1.18F, 22);
        WarriorSkillHelper.drawSlashArc(serverLevel, player.position().add(0.0D, 0.85D, 0.0D),
                WarriorSkillHelper.horizontalLook(player), 1.75D, ParticleTypes.SWEEP_ATTACK, 13);
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.EXECUTE_SLASH_FINISHER, center,
                target.getBbWidth(), Math.max(1.0F, target.getBbHeight()), 0);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 0.65F);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.WITHER_HURT, SoundSource.PLAYERS, 0.35F, 1.65F);
        return SkillCastResult.success();
    }

    private static double executeMultiplier(LivingEntity target, boolean controlImmune) {
        double healthRatio = target.getMaxHealth() <= 0.0F ? 1.0D : target.getHealth() / target.getMaxHealth();
        double bonus = 0.0D;
        if (healthRatio < 0.15D) {
            bonus = 0.80D;
        } else if (healthRatio < 0.35D) {
            bonus = 0.40D;
        }
        if (controlImmune) {
            bonus *= 0.5D;
        }
        return 1.0D + bonus;
    }

    private static int flatDamage(int level) {
        return 16 + level * 9;
    }

    private static double attackScale(int level) {
        return 0.70D + level * 0.05D;
    }
}
