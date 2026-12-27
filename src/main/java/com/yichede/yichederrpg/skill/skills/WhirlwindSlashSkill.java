package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.entity.WarriorSkillEffectEntity;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SpellAnimationScheduler;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellControlHelper;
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

public class WhirlwindSlashSkill extends ActiveSkill {
    private static final int PULSES = 4;

    public WhirlwindSlashSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "whirlwind_slash"),
                Component.translatable("skill.yichederrpg.whirlwind_slash"),
                Rarity.EPIC,
                10,
                380,
                0,
                0.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 45 + level * 4;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(190, 380 - level * 10);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.whirlwind_slash",
                PULSES,
                flatDamage(level),
                WarriorSkillHelper.format(attackScale(level)),
                WarriorSkillHelper.format(radius(level)),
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

        RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SLOWNESS, 45, 1, false, false, true));
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        WarriorSkillHelper.spawnEffect(serverLevel, player.position().add(0.0D, 0.05D, 0.0D),
                WarriorSkillEffectEntity.WHIRLWIND_SLASH, WarriorSkillHelper.horizontalLook(player),
                Math.max(0.9F, (float) (radius(level) / 3.0D)), 50);
        for (int pulse = 0; pulse < PULSES; pulse++) {
            int delay = pulse * 10;
            SpellAnimationScheduler.schedule(serverLevel.getServer(), delay, server -> {
                if (!player.isAlive() || !(player.level() instanceof ServerLevel currentLevel)) {
                    return;
                }
                pulse(currentLevel, player, level, runeLevel);
            });
        }
        return SkillCastResult.success();
    }

    private static void pulse(ServerLevel level, Player player, int skillLevel, int runeLevel) {
        double radius = radius(skillLevel) + Math.max(0, runeLevel) * 0.18D;
        float damage = WarriorSkillHelper.physicalDamage(player, flatDamage(skillLevel), attackScale(skillLevel));

        for (LivingEntity target : SpellArea.livingTargets(level, player, player.position(), radius, 1.35D)) {
            WarriorSkillHelper.damage(level, player, target, damage);
            if (runeLevel > 0 && !SpellControlHelper.isControlImmune(target)) {
                Vec3 pull = player.position().subtract(target.position());
                Vec3 horizontal = new Vec3(pull.x, 0.0D, pull.z);
                if (horizontal.lengthSqr() > 0.001D) {
                    Vec3 movement = horizontal.normalize().scale(0.10D + runeLevel * 0.02D);
                    RpgDamageBridge.push(target, movement.x, 0.05D, movement.z);
                    target.syncVelocity = true;
                }
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                        20 + runeLevel * 4, 0, false, true, true), player);
            }
        }

        Vec3 center = player.position().add(0.0D, 0.75D, 0.0D);
        SkillVisualEffects.play(level, SkillVisualEffects.WHIRLWIND_SLASH_RING, center, radius, 22.0F, 0);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.85F, 0.75F + skillLevel * 0.03F);
    }

    private static int flatDamage(int level) {
        return 8 + level * 4;
    }

    private static double attackScale(int level) {
        return 0.28D + level * 0.025D;
    }

    private static double radius(int level) {
        return 2.6D + level * 0.12D;
    }
}
