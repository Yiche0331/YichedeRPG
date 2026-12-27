package com.yichede.yichederrpg.skill.rune;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class SkillRuneVariantEffects {
    private SkillRuneVariantEffects() {
    }

    public static int variantLevel(Player player, String skillId) {
        return SkillRuneHooks.variantLevel(player, skillId);
    }

    public static void afterPassiveTick(Player player, String skillId, int skillLevel) {
        int runeLevel = variantLevel(player, skillId);
        if (runeLevel <= 0 || !(player.level() instanceof ServerLevel level)) {
            return;
        }

        switch (skillId) {
            case "yichederrpg:health_regen" -> {
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.ABSORPTION,
                        45 + runeLevel * 10, 0, false, false, true));
                SkillVisualEffects.play(level, SkillVisualEffects.HEALTH_REGEN_TICK,
                        center(player), 0.9D + runeLevel * 0.08D, 0.65F, 0);
            }
            case "yichederrpg:frost_aura" -> {
                double radius = 2.0D + skillLevel * 0.28D + runeLevel * 0.35D;
                for (LivingEntity target : SpellArea.livingTargets(level, player, player.position(), radius, radius, 10 + runeLevel * 3)) {
                    RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                            34 + runeLevel * 5, 0, false, true, true), player);
                    SkillVisualEffects.play(level, SkillVisualEffects.BLIZZARD_CHILL,
                            center(target), Math.max(0.65D, target.getBbWidth()), 0.72F, 0);
                }
            }
            case "yichederrpg:berserker_soul" -> {
                if (player.getHealth() < player.getMaxHealth() * 0.55F) {
                    RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.STRENGTH,
                            42 + runeLevel * 8, 0, false, true, true));
                }
            }
            case "yichederrpg:sword_flight" -> SkillVisualEffects.play(level, SkillVisualEffects.FLIGHT_FLOW,
                    player.position().add(0.0D, 0.35D, 0.0D), 0.9D + runeLevel * 0.12D, 0.72F, 0);
            default -> {
            }
        }
    }

    public static void afterPassiveTrigger(Player player, String skillId, int skillLevel, PassiveTriggerContext context) {
        int runeLevel = variantLevel(player, skillId);
        if (runeLevel <= 0 || !(player.level() instanceof ServerLevel level)) {
            return;
        }

        LivingEntity target = context == null ? null : context.target();
        switch (skillId) {
            case "yichederrpg:life_steal" -> {
                if (target != null) {
                    RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                            36 + runeLevel * 8, 0, false, true, true), player);
                    SkillVisualEffects.play(level, SkillVisualEffects.LIFE_STEAL_DRAIN,
                            center(target), center(player), 0.9D, 0.78F + runeLevel * 0.05F, 0);
                }
            }
            case "yichederrpg:thorns" -> {
                if (target != null) {
                    RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS,
                            32 + runeLevel * 8, 1, false, true, true), player);
                    SkillVisualEffects.play(level, SkillVisualEffects.THORNS_REFLECT,
                            center(player), center(target), 0.95D, 0.82F, 0);
                }
            }
            case "yichederrpg:holy_counter" -> {
                RpgDamageBridge.heal(player, Math.max(1.0F, skillLevel * 0.35F + runeLevel));
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.RESISTANCE,
                        34 + runeLevel * 6, 0, false, true, true));
                SkillVisualEffects.play(level, SkillVisualEffects.GENERIC_HOLY_HIT,
                        center(player), 1.35D + runeLevel * 0.15D, 1.0F, 0);
            }
            case "yichederrpg:heal" -> {
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.ABSORPTION,
                        90 + runeLevel * 20, Math.min(1, runeLevel - 1), false, true, true));
                for (ServerPlayer ally : SpellArea.playersNear(level, player.position(), 3.0D + runeLevel, 2.5D, 5)) {
                    if (ally == player) {
                        continue;
                    }
                    RpgDamageBridge.heal(ally, Math.max(1.0F, skillLevel * 0.45F));
                    SkillVisualEffects.play(level, SkillVisualEffects.HEAL_PULSE, center(ally), 0.85D, 0.72F, 0);
                }
            }
            case "yichederrpg:poison_touch" -> spreadStatus(level, player, target, MobEffects.POISON, 38 + runeLevel * 10, 0,
                    SkillVisualEffects.POISON_TOUCH_VENOM);
            case "yichederrpg:combo_master" -> {
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SPEED,
                        38 + runeLevel * 6, 0, false, true, true));
                if (target != null) {
                    SkillVisualEffects.play(level, SkillVisualEffects.COMBO_MASTER_STACK,
                            center(player), center(target), 0.9D, 0.82F, 0);
                }
            }
            case "yichederrpg:indomitable_will" -> {
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.RESISTANCE,
                        70 + runeLevel * 12, Math.min(3, runeLevel), false, true, true));
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.REGENERATION,
                        90 + runeLevel * 12, 1, false, true, true));
            }
            case "yichederrpg:blade_storm" -> {
                if (target != null) {
                    RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.MINING_FATIGUE,
                            34 + runeLevel * 6, 0, false, true, true), player);
                    SkillVisualEffects.play(level, SkillVisualEffects.BLADE_STORM_HIT,
                            center(target), Math.max(0.9D, target.getBbWidth() + 0.3D), 0.82F, 0);
                }
            }
            case "yichederrpg:berserk" -> {
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SPEED,
                        32 + runeLevel * 8, 0, false, true, true));
                SkillVisualEffects.play(level, SkillVisualEffects.BERSERK_SURGE,
                        center(player), target == null ? center(player) : center(target), 0.9D, 0.82F, 0);
            }
            case "yichederrpg:battle_focus" -> {
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.HASTE,
                        40 + runeLevel * 8, 0, false, true, true));
                SkillVisualEffects.play(level, SkillVisualEffects.BATTLE_FOCUS_STACK,
                        center(player), target == null ? center(player) : center(target), 0.85D, 0.78F, 0);
            }
            case "yichederrpg:mana_shield" -> {
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.RESISTANCE,
                        24 + runeLevel * 5, 0, false, true, true));
                if (target != null) {
                    RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS,
                            22 + runeLevel * 4, 0, false, true, true), player);
                    SkillVisualEffects.play(level, SkillVisualEffects.MANA_SHIELD_ABSORB,
                            center(player), center(target), 0.95D, 0.82F, 0);
                }
            }
            case "yichederrpg:dual_wield_combo" -> {
                if (target != null) {
                    RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS,
                            26 + runeLevel * 5, 0, false, true, true), player);
                    SkillVisualEffects.play(level, SkillVisualEffects.GENERIC_SWEEP_HIT,
                            center(target), Math.max(0.8D, target.getBbWidth() + 0.3D), 1.2F, 0);
                }
            }
            case "yichederrpg:backstab_mastery" -> {
                if (target != null) {
                    RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.BLINDNESS,
                            28 + runeLevel * 4, 0, false, true, true), player);
                }
            }
            case "yichederrpg:bleeding_cut" -> spreadStatus(level, player, target, MobEffects.WITHER,
                    34 + runeLevel * 8, 0, SkillVisualEffects.BLEEDING_CUT_WOUND);
            case "yichederrpg:execution" -> {
                if (target != null) {
                    RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                            44 + runeLevel * 8, 1, false, true, true), player);
                    SkillVisualEffects.play(level, SkillVisualEffects.EXECUTION_MARK,
                            center(target), Math.max(0.9D, target.getBbWidth() + 0.25D), 1.0F, 0);
                }
            }
            case "yichederrpg:critical_strike" -> {
                if (target != null) {
                    RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.GLOWING,
                            42 + runeLevel * 6, 0, false, true, true), player);
                }
            }
            case "yichederrpg:mana_drain" -> {
                RPGSystemAPI.getResourceAPI().ifPresent(api ->
                        api.restoreStamina(player, 1.5D + runeLevel));
                if (target != null) {
                    SkillVisualEffects.play(level, SkillVisualEffects.MANA_DRAIN,
                            center(target), center(player), 0.8D, 0.72F, 0);
                }
            }
            case "yichederrpg:thunder_strike" -> {
                if (target != null) {
                    RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS,
                            28 + runeLevel * 5, 0, false, true, true), player);
                    SkillVisualEffects.play(level, SkillVisualEffects.THUNDER_CHAIN_ARC,
                            center(target), center(player), 0.9D, 0.82F, 0);
                }
            }
            case "yichederrpg:armor_break" -> spreadStatus(level, player, target, MobEffects.MINING_FATIGUE,
                    45 + runeLevel * 8, 1, SkillVisualEffects.ARMOR_BREAK);
            case "yichederrpg:evasion" -> {
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SPEED,
                        38 + runeLevel * 8, 1, false, true, true));
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.INVISIBILITY,
                        18 + runeLevel * 4, 0, false, false, true));
            }
            case "yichederrpg:iron_will" -> RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.ABSORPTION,
                    56 + runeLevel * 10, 0, false, true, true));
            case "yichederrpg:flame_enchant" -> spreadStatus(level, player, target, MobEffects.WEAKNESS,
                    24 + runeLevel * 5, 0, SkillVisualEffects.GENERIC_FIRE_HIT);
            case "yichederrpg:steady_aim" -> {
                if (target != null) {
                    RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.GLOWING,
                            60 + runeLevel * 8, 0, false, true, true), player);
                }
            }
            case "yichederrpg:explosive_impact" -> {
                if (target != null) {
                    RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS,
                            34 + runeLevel * 6, 1, false, true, true), player);
                }
            }
            default -> {
            }
        }
    }

    public static void afterProjectileDamageModifier(Player player, String skillId, int skillLevel, LivingEntity target) {
        int runeLevel = variantLevel(player, skillId);
        if (runeLevel <= 0 || target == null || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        switch (skillId) {
            case "yichederrpg:precision_shot" -> {
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.GLOWING,
                        44 + runeLevel * 8, 0, false, true, true), player);
                SkillVisualEffects.play(level, SkillVisualEffects.PRECISION_SHOT_TRIGGER,
                        center(player), center(target), 0.82D, 0.82F, 0);
            }
            case "yichederrpg:piercing_shot" -> {
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.MINING_FATIGUE,
                        42 + runeLevel * 8, 0, false, true, true), player);
                SkillVisualEffects.play(level, SkillVisualEffects.PIERCING_SHOT_TRIGGER,
                        center(target), 0.75D, 0.85F, 0);
            }
            case "yichederrpg:marksman" -> SkillVisualEffects.play(level, SkillVisualEffects.TRACKING_SHOT_LOCK,
                    center(target), Math.max(0.9D, target.getBbWidth() + 0.35D), 0.92F, 18 + runeLevel * 4);
            default -> {
            }
        }
    }

    private static void spreadStatus(ServerLevel level, Player player, LivingEntity target,
                                     net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect,
                                     int durationTicks, int amplifier, int visualEffect) {
        if (target == null) {
            return;
        }
        Vec3 center = target.position();
        for (LivingEntity nearby : SpellArea.livingTargets(level, player, center, 2.15D, 2.0D, 8)) {
            RpgDamageBridge.addEffect(nearby, new MobEffectInstance(effect, durationTicks, amplifier, false, true, true), player);
            SkillVisualEffects.play(level, visualEffect,
                    nearby.position().add(0.0D, nearby.getBbHeight() * 0.55D, 0.0D),
                    Math.max(0.65D, nearby.getBbWidth()), 0.72F, 0);
        }
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.AMETHYST_CLUSTER.hitSound().orElseThrow().value(), SoundSource.PLAYERS, 0.28F, 1.65F);
    }

    private static Vec3 center(LivingEntity entity) {
        return entity.position().add(0.0D, entity.getBbHeight() * 0.55D, 0.0D);
    }
}
