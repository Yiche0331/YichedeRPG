package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public class WarriorSkillEffectHandler {
    private static final String ARMOR_BREAK_EXPIRE_TAG = "yichederrpg:warrior_armor_break_expire";
    private static final String ARMOR_BREAK_REDUCTION_TAG = "yichederrpg:warrior_armor_break_reduction";
    private static final String BATTLE_CRY_EXPIRE_TAG = "yichederrpg:warrior_battle_cry_expire";
    private static final String BATTLE_CRY_ATTACK_TAG = "yichederrpg:warrior_battle_cry_attack";
    private static final String BATTLE_CRY_REDUCTION_TAG = "yichederrpg:warrior_battle_cry_reduction";
    private static final String IRONWALL_EXPIRE_TAG = "yichederrpg:warrior_ironwall_expire";
    private static final String IRONWALL_REDUCTION_TAG = "yichederrpg:warrior_ironwall_reduction";

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return;
        }
        if (event.getSource().getEntity() instanceof Player attacker) {
            double attackBonus = getBattleCryAttackBonus(attacker);
            if (attackBonus > 0.0D) {
                event.setAmount((float) (event.getAmount() * (1.0D + attackBonus / 100.0D)));
            }
        }

        if (event.getEntity() instanceof Player defender) {
            double reduction = getPlayerDamageReduction(defender);
            if (reduction > 0.0D) {
                event.setAmount((float) (event.getAmount() * Math.max(0.05D, 1.0D - reduction / 100.0D)));
            }
        }
    }

    public static void applyArmorBreak(LivingEntity target, int durationTicks, double reductionPercent) {
        long expire = target.level().getGameTime() + Math.max(1, durationTicks);
        double current = getArmorBreakReduction(target);
        target.getPersistentData().putLong(ARMOR_BREAK_EXPIRE_TAG, expire);
        target.getPersistentData().putDouble(ARMOR_BREAK_REDUCTION_TAG, Math.max(current, reductionPercent));
    }

    public static double getArmorBreakReduction(LivingEntity target) {
        long now = target.level().getGameTime();
        long expire = target.getPersistentData().getLongOr(ARMOR_BREAK_EXPIRE_TAG, 0L);
        if (expire <= now) {
            target.getPersistentData().remove(ARMOR_BREAK_EXPIRE_TAG);
            target.getPersistentData().remove(ARMOR_BREAK_REDUCTION_TAG);
            return 0.0D;
        }
        return Math.max(0.0D, target.getPersistentData().getDoubleOr(ARMOR_BREAK_REDUCTION_TAG, 0.0D));
    }

    public static void applyBattleCry(Player player, int durationTicks, double attackPercent, double reductionPercent) {
        long expire = player.level().getGameTime() + Math.max(1, durationTicks);
        player.getPersistentData().putLong(BATTLE_CRY_EXPIRE_TAG, expire);
        player.getPersistentData().putDouble(BATTLE_CRY_ATTACK_TAG, Math.max(0.0D, attackPercent));
        player.getPersistentData().putDouble(BATTLE_CRY_REDUCTION_TAG, Math.max(0.0D, reductionPercent));
    }

    public static void applyIronwall(Player player, int durationTicks, double reductionPercent) {
        long expire = player.level().getGameTime() + Math.max(1, durationTicks);
        player.getPersistentData().putLong(IRONWALL_EXPIRE_TAG, expire);
        player.getPersistentData().putDouble(IRONWALL_REDUCTION_TAG, Math.max(0.0D, reductionPercent));
    }

    public static double getPlayerDamageReduction(Player player) {
        return getBattleCryReduction(player) + getIronwallReduction(player);
    }

    private static double getBattleCryAttackBonus(Player player) {
        long now = player.level().getGameTime();
        if (player.getPersistentData().getLongOr(BATTLE_CRY_EXPIRE_TAG, 0L) <= now) {
            clearBattleCry(player);
            return 0.0D;
        }
        return Math.max(0.0D, player.getPersistentData().getDoubleOr(BATTLE_CRY_ATTACK_TAG, 0.0D));
    }

    private static double getBattleCryReduction(Player player) {
        long now = player.level().getGameTime();
        if (player.getPersistentData().getLongOr(BATTLE_CRY_EXPIRE_TAG, 0L) <= now) {
            clearBattleCry(player);
            return 0.0D;
        }
        return Math.max(0.0D, player.getPersistentData().getDoubleOr(BATTLE_CRY_REDUCTION_TAG, 0.0D));
    }

    private static double getIronwallReduction(Player player) {
        long now = player.level().getGameTime();
        if (player.getPersistentData().getLongOr(IRONWALL_EXPIRE_TAG, 0L) <= now) {
            player.getPersistentData().remove(IRONWALL_EXPIRE_TAG);
            player.getPersistentData().remove(IRONWALL_REDUCTION_TAG);
            return 0.0D;
        }
        return Math.max(0.0D, player.getPersistentData().getDoubleOr(IRONWALL_REDUCTION_TAG, 0.0D));
    }

    private static void clearBattleCry(Player player) {
        player.getPersistentData().remove(BATTLE_CRY_EXPIRE_TAG);
        player.getPersistentData().remove(BATTLE_CRY_ATTACK_TAG);
        player.getPersistentData().remove(BATTLE_CRY_REDUCTION_TAG);
    }

    public static void renderBattleCryApplied(Player player) {
        if (player.level() instanceof ServerLevel level) {
            SkillVisualEffects.play(level, SkillVisualEffects.GENERIC_CRIT_HIT,
                    player.position().add(0.0D, 1.0D, 0.0D), 0.7D, 1.0F, 0);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.38F, 0.75F);
        }
    }
}
