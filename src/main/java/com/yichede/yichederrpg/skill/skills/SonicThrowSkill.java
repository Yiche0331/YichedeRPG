package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SpellAnimationScheduler;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.UUID;

public class SonicThrowSkill extends ActiveSkill {
    private static final double ATTACK_SCALE = 1.15D;
    private static final double BACKSTAB_BONUS = 1.25D;
    private static final int HIT_COUNT = 8;
    private static final int HIT_INTERVAL_TICKS = 2;

    public SonicThrowSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "sonic_throw"),
                Component.translatable("skill.yichederrpg.sonic_throw"),
                Rarity.RARE,
                10,
                100,
                0,
                26.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 16 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(45, 105 - level * 5);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.sonic_throw",
                HIT_COUNT,
                flatDamage(level),
                format(ATTACK_SCALE),
                (int) Math.round((BACKSTAB_BONUS - 1.0D) * 100.0D),
                format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return AssassinSkillHelper.hasUsableDagger(player);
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

        double multiplier = AssassinSkillHelper.isBackstab(player, target) ? BACKSTAB_BONUS : 1.0D;
        float totalDamage = (float) ((flatDamage(level) + AssassinSkillHelper.physicalAttack(player) * ATTACK_SCALE) * multiplier);
        float hitDamage = Math.max(1.0F, totalDamage / HIT_COUNT);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        ResourceKey<Level> dimension = serverLevel.dimension();
        UUID casterId = player.getUUID();
        UUID targetId = target.getUUID();

        for (int hitIndex = 0; hitIndex < HIT_COUNT; hitIndex++) {
            int scheduledHit = hitIndex;
            SpellAnimationScheduler.schedule(serverLevel.getServer(), scheduledHit * HIT_INTERVAL_TICKS, server -> {
                ServerLevel levelRef = server.getLevel(dimension);
                ServerPlayer caster = server.getPlayerList().getPlayer(casterId);
                if (levelRef == null || caster == null || caster.level() != levelRef || !caster.isAlive()) {
                    return;
                }
                Entity entity = levelRef.getEntity(targetId);
                if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
                    return;
                }
                if (caster.distanceToSqr(living) > (castRange + 4.0D) * (castRange + 4.0D)) {
                    return;
                }
                applySonicHit(levelRef, caster, living, hitDamage, level, scheduledHit);
            });
        }

        if (runeLevel > 0) {
            float returnDamage = totalDamage * (0.16F + runeLevel * 0.04F);
            SpellAnimationScheduler.schedule(serverLevel.getServer(), HIT_COUNT * HIT_INTERVAL_TICKS + 3, server -> {
                ServerLevel levelRef = server.getLevel(dimension);
                ServerPlayer caster = server.getPlayerList().getPlayer(casterId);
                if (levelRef == null || caster == null || caster.level() != levelRef || !caster.isAlive()) {
                    return;
                }
                Entity entity = levelRef.getEntity(targetId);
                if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
                    return;
                }
                if (caster.distanceToSqr(living) > (castRange + 4.0D) * (castRange + 4.0D)) {
                    return;
                }
                applyReturnBladeHit(levelRef, caster, living, returnDamage, runeLevel);
            });
        }

        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.65F, 1.8F);
        return SkillCastResult.success();
    }

    private static int flatDamage(int level) {
        return 24 + level * 14;
    }

    private static void applySonicHit(ServerLevel level, Player caster, LivingEntity target, float damage, int skillLevel, int hitIndex) {
        Vec3 view = caster.getViewVector(1.0F);
        Vec3 forward = view.lengthSqr() < 0.001D ? new Vec3(0.0D, 0.0D, 1.0D) : view.normalize();
        Vec3 side = sonicSide(forward);
        double sideOffset = (hitIndex % 2 == 0 ? -1.0D : 1.0D) * (0.10D + (hitIndex % 3) * 0.035D);
        double verticalOffset = ((hitIndex % 3) - 1) * 0.035D;
        Vec3 start = caster.getEyePosition()
                .add(forward.scale(0.52D))
                .add(side.scale(sideOffset))
                .add(0.0D, verticalOffset, 0.0D);
        Vec3 impact = target.getEyePosition()
                .subtract(0.0D, target.getBbHeight() * 0.18D, 0.0D)
                .add(side.scale(sideOffset * 0.35D))
                .add(0.0D, verticalOffset * 0.45D, 0.0D);
        drawTrail(level, start, impact, hitIndex);

        target.setInvulnerableTime(0);
        boolean hurt = SpellDamage.physical(level, caster, target, damage, 2);
        if (hurt && hitIndex == 0) {
            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, 34 + skillLevel * 3, 1, false, true, true));
        }

        if (hitIndex == 0 || hitIndex == HIT_COUNT - 1) {
            SkillVisualEffects.play(level, SkillVisualEffects.SONIC_HIT, impact,
                    target.getBbWidth(), 1.0F, 0);
        } else {
            SkillVisualEffects.play(level, SkillVisualEffects.SONIC_HIT, impact,
                    target.getBbWidth(), 0.0F, 0);
        }

        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.45F, 1.65F + hitIndex * 0.035F);
        if (hitIndex == HIT_COUNT - 1) {
            level.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.5F, 1.7F);
        }
    }

    private static void applyReturnBladeHit(ServerLevel level, Player caster, LivingEntity target, float damage, int runeLevel) {
        Vec3 targetCenter = target.getEyePosition().subtract(0.0D, target.getBbHeight() * 0.18D, 0.0D);
        Vec3 view = caster.getViewVector(1.0F);
        Vec3 forward = view.lengthSqr() < 0.001D ? new Vec3(0.0D, 0.0D, 1.0D) : view.normalize();
        Vec3 side = sonicSide(forward);
        Vec3 returnStart = targetCenter.add(side.scale(0.95D + runeLevel * 0.08D)).add(0.0D, 0.10D, 0.0D);
        Vec3 returnEnd = caster.getEyePosition().add(forward.scale(0.35D)).subtract(0.0D, 0.16D, 0.0D);
        SkillVisualEffects.play(level, SkillVisualEffects.SONIC_TRAIL, returnStart, returnEnd, 0.85D, 1.0F, 0);

        target.setInvulnerableTime(0);
        boolean hurt = SpellDamage.physical(level, caster, target, Math.max(1.0F, damage), 2);
        if (hurt) {
            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS, 28 + runeLevel * 5, 0, false, true, true));
            SkillVisualEffects.play(level, SkillVisualEffects.SONIC_HIT, targetCenter, target.getBbWidth() + 0.12D, 1.1F, 0);
        }

        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.55F, 1.85F);
    }

    private static void drawTrail(ServerLevel level, Vec3 start, Vec3 end, int hitIndex) {
        SkillVisualEffects.play(level, SkillVisualEffects.SONIC_TRAIL, start, end,
                1.0D, hitIndex == 0 || hitIndex == HIT_COUNT - 1 ? 1.0F : 0.0F, 0);
    }

    private static Vec3 sonicSide(Vec3 forward) {
        Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
        return side.lengthSqr() < 0.001D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
