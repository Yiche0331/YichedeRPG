package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SpellAnimationScheduler;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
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

import java.util.UUID;

public class GroundStompSkill extends ActiveSkill {
    public GroundStompSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "ground_stomp"),
                Component.literal("裂地踏擊"),
                Rarity.UNCOMMON,
                5,
                170,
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
        return 18 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(105, 170 - level * 12);
    }

    @Override
    public Component getDescription(int level) {
        return Component.literal("震擊周圍敵人，造成物理傷害並短暫緩速。");
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        Vec3 center = player.position();
        double radius = radius(level);
        float damage = WarriorSkillHelper.physicalDamage(player, flatDamage(level), attackScale(level));
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        for (LivingEntity target : SpellArea.livingTargets(serverLevel, player, center, radius, 1.25D, 18)) {
            WarriorSkillHelper.damage(serverLevel, player, target, damage);
            if (SpellControlHelper.isControlImmune(target)) {
                continue;
            }

            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, 28 + level * 4, 0));
            Vec3 away = target.position().subtract(center);
            Vec3 horizontal = new Vec3(away.x, 0.0D, away.z);
            if (horizontal.lengthSqr() > 0.0001D) {
                Vec3 push = horizontal.normalize().scale(0.22D);
                RpgDamageBridge.push(target, push.x, 0.12D, push.z);
                target.syncVelocity = true;
            }
        }

        SkillVisualEffects.play(serverLevel, SkillVisualEffects.NOVICE_GROUND_STOMP,
                center.add(0.0D, 0.05D, 0.0D), radius, 1.0F + level * 0.08F, 0);
        if (runeLevel > 0) {
            scheduleEarthPulse(serverLevel, player, center, radius, damage, runeLevel);
        }
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.STONE.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 1.0F, 0.68F);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.28F, 1.45F);
        return SkillCastResult.success();
    }

    private static void scheduleEarthPulse(ServerLevel level, Player player, Vec3 center,
                                           double baseRadius, float damage, int runeLevel) {
        UUID casterId = player.getUUID();
        var dimension = level.dimension();
        SpellAnimationScheduler.schedule(level.getServer(), 6, server -> {
            ServerLevel levelRef = server.getLevel(dimension);
            Player caster = server.getPlayerList().getPlayer(casterId);
            if (levelRef == null || caster == null) {
                return;
            }
            double pulseRadius = baseRadius + 1.05D + runeLevel * 0.35D;
            double innerRadius = Math.max(0.0D, baseRadius * 0.72D);
            for (LivingEntity target : SpellArea.livingTargets(levelRef, caster, center, pulseRadius, 1.35D, 24)) {
                if (SpellArea.horizontalDistance(target.position(), center) < innerRadius) {
                    continue;
                }
                WarriorSkillHelper.damage(levelRef, caster, target, damage * (0.34F + runeLevel * 0.05F));
                Vec3 away = target.position().subtract(center);
                Vec3 horizontal = new Vec3(away.x, 0.0D, away.z);
                if (horizontal.lengthSqr() > 0.0001D) {
                    Vec3 push = horizontal.normalize().scale(0.16D + runeLevel * 0.03D);
                    RpgDamageBridge.push(target, push.x, 0.18D + runeLevel * 0.02D, push.z);
                    target.syncVelocity = true;
                }
            }
            SkillVisualEffects.play(levelRef, SkillVisualEffects.EARTH_BURST,
                    center.add(0.0D, 0.08D, 0.0D), pulseRadius, 0.9F + runeLevel * 0.08F, 0);
            levelRef.playSound(null, center.x, center.y, center.z,
                    SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 0.85F, 0.82F);
        });
    }

    private static int flatDamage(int level) {
        return 5 + level * 4;
    }

    private static double attackScale(int level) {
        return 0.32D + level * 0.03D;
    }

    private static double radius(int level) {
        return 2.25D + level * 0.10D;
    }
}
