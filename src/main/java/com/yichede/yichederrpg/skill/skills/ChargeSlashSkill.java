package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.entity.WarriorSkillEffectEntity;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellControlHelper;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ChargeSlashSkill extends ActiveSkill {
    public ChargeSlashSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "charge_slash"),
                Component.translatable("skill.yichederrpg.charge_slash"),
                Rarity.RARE,
                10,
                210,
                0,
                6.5F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 30 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(110, 210 - level * 7);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.charge_slash",
                flatDamage(level),
                WarriorSkillHelper.format(attackScale(level)),
                WarriorSkillHelper.format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return WarriorSkillHelper.hasUsableMeleeWeapon(player) && player.onGround();
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        Vec3 direction = WarriorSkillHelper.horizontalLook(player);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        double distance = distance(level) + Math.max(0, runeLevel) * 0.45D;
        Vec3 start = player.position().add(0.0D, 0.65D, 0.0D);
        Vec3 end = start.add(direction.scale(distance));
        double pathWidth = 1.15D + Math.max(0, runeLevel) * 0.12D;
        AABB pathBox = new AABB(start, end).inflate(pathWidth, 1.0D, pathWidth);
        float damage = WarriorSkillHelper.physicalDamage(player, flatDamage(level), attackScale(level));
        Set<Integer> hitIds = new HashSet<>();

        for (LivingEntity target : SpellArea.livingTargetsInBox(serverLevel, player, pathBox)) {
            Vec3 toTarget = target.position().subtract(player.position());
            double forward = toTarget.dot(direction);
            if (forward < 0.0D || forward > distance + 1.0D) {
                continue;
            }
            Vec3 closest = player.position().add(direction.scale(forward));
            if (WarriorSkillHelper.horizontalDistance(target.position(), closest) > 1.35D + target.getBbWidth() * 0.5D) {
                continue;
            }
            if (!hitIds.add(target.getId())) {
                continue;
            }

            WarriorSkillHelper.damage(serverLevel, player, target, damage);
            if (!SpellControlHelper.isControlImmune(target)) {
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, 22 + level * 2, 5, false, true, true));
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS, 30 + level * 2, 0, false, true, true));
            }
        }

        player.setDeltaMovement(direction.scale(1.35D).add(0.0D, 0.05D, 0.0D));
        player.syncVelocity = true;

        Vec3 effectPos = player.position().add(direction.scale(distance * 0.48D)).add(0.0D, 0.15D, 0.0D);
        WarriorSkillHelper.spawnEffect(serverLevel, effectPos, WarriorSkillEffectEntity.CHARGE_SLASH,
                direction, Math.max(0.9F, (float) (distance / 5.0D)), 22);
        SkillVisualEffects.playLine(serverLevel, SkillVisualEffects.CHARGE_TRAIL,
                player.position().add(0.0D, 0.38D, 0.0D),
                player.position().add(direction.scale(distance)).add(0.0D, 0.38D, 0.0D),
                distance);
        if (runeLevel > 0) {
            double burstRadius = 1.55D + runeLevel * 0.20D;
            for (LivingEntity target : SpellArea.livingTargets(serverLevel, player, end, burstRadius, 2.0D, 5 + runeLevel)) {
                WarriorSkillHelper.damage(serverLevel, player, target, damage * (0.22F + runeLevel * 0.04F));
                if (!SpellControlHelper.isControlImmune(target)) {
                    RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS,
                            24 + runeLevel * 5, 2, false, true, true));
                }
            }
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.GROUND_CLEAVE_IMPACT, end, burstRadius, 0.85F, 0);
        }
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.95F, 1.35F);
        return SkillCastResult.success();
    }

    private static int flatDamage(int level) {
        return 14 + level * 7;
    }

    private static double attackScale(int level) {
        return 0.75D + level * 0.06D;
    }

    private static double distance(int level) {
        return 4.8D + level * 0.12D;
    }
}
