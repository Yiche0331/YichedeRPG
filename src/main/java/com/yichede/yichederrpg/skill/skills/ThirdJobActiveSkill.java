package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillCastContext;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellAnimationScheduler;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellControlHelper;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.StaffSpellWindup;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public class ThirdJobActiveSkill extends ActiveSkill {
    private static final int MAX_LEVEL = 10;
    private static final int GRAVITY_WELL_DURATION_TICKS = 40;
    private static final int GRAVITY_WELL_PULL_INTERVAL_TICKS = 2;
    private static final int GRAVITY_WELL_DAMAGE_INTERVAL_TICKS = 10;
    private static final int GRAVITY_WELL_DAMAGE_PULSES = 4;
    private static final int SHADOW_LOTUS_BLOOM_TICKS = 14;

    private final Profile profile;

    private ThirdJobActiveSkill(Profile profile) {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, profile.id),
                Component.translatable("skill.yichederrpg." + profile.id),
                profile.rarity,
                MAX_LEVEL,
                profile.baseCooldown,
                profile.baseManaCost,
                profile.castRange
        );
        this.profile = profile;
    }

    public static List<ThirdJobActiveSkill> createAll() {
        List<ThirdJobActiveSkill> skills = new ArrayList<>();
        for (Profile profile : Profile.values()) {
            skills.add(new ThirdJobActiveSkill(profile));
        }
        return skills;
    }

    @Override
    public int getManaCost(int level) {
        return profile.baseManaCost <= 0 ? 0 : profile.baseManaCost + level * profile.manaPerLevel;
    }

    @Override
    public int getStaminaCost(int level) {
        return profile.baseStaminaCost <= 0 ? 0 : profile.baseStaminaCost + level * profile.staminaPerLevel;
    }

    @Override
    public int getCooldown(int level) {
        int reductionPerLevel = Math.max(1, (profile.baseCooldown - profile.minCooldown) / MAX_LEVEL);
        return Math.max(profile.minCooldown, profile.baseCooldown - level * reductionPerLevel);
    }

    @Override
    public Component getDescription(int level) {
        if (profile.style == Style.BUFF) {
            return Component.translatable(
                    "skill_desc.yichederrpg." + profile.id,
                    format(profile.duration(level) / 20.0D),
                    format(profile.radius(level)),
                    profile.descriptionFourth(level),
                    format(getCooldown(level) / 20.0D)
            );
        }
        return Component.translatable(
                "skill_desc.yichederrpg." + profile.id,
                profile.descriptionFirst(level),
                format(profile.attackScale(level)),
                format(profile.radius(level)),
                profile.descriptionFourth(level),
                format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return switch (profile.job) {
            case WARRIOR -> WarriorSkillHelper.hasUsableMeleeWeapon(player);
            case ASSASSIN -> AssassinSkillHelper.hasUsableDagger(player);
            case HUNTER -> HunterSkillHelper.hasUsableRangedWeapon(player);
            case MAGE -> true;
        };
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        var context = SkillCastContext.create(player, level);
        if (context.isEmpty()) {
            return SkillCastResult.success();
        }

        SkillCastContext ctx = context.get();
        return switch (profile.style) {
            case LINE -> castLine(ctx, level);
            case SELF_AREA -> castSelfArea(ctx, level);
            case TARGET -> castTarget(ctx, level);
            case TARGET_AREA -> castTargetArea(ctx, level);
            case CHAIN -> castChain(ctx, level);
            case CONE -> castCone(ctx, level);
            case BUFF -> castBuff(ctx, level);
        };
    }

    private SkillCastResult castLine(SkillCastContext ctx, int level) {
        Player caster = ctx.caster();
        ServerLevel serverLevel = ctx.level();
        int runeLevel = SkillRuneHooks.variantLevel(caster, getStringId());
        boolean arcaneLance = profile == Profile.ARCANE_LANCE;
        boolean aimWithPitch = arcaneLance || profile == Profile.GALE_PIERCER;
        StaffSpellWindup.WindupPose windupPose = arcaneLance
                ? StaffSpellWindup.currentReleasePose().orElseGet(() -> StaffSpellWindup.magicCirclePose(caster))
                : null;
        Vec3 direction = aimWithPitch ? aimedLook(caster, arcaneLance ? windupPose.direction() : null) : horizontalLook(caster);
        double length = profile.radius(level);
        double width = profile.width(level);
        Vec3 start = arcaneLance
                ? windupPose.center()
                : aimWithPitch
                ? caster.getEyePosition().add(direction.scale(0.45D)).subtract(0.0D, 0.12D, 0.0D)
                : caster.position().add(0.0D, 0.75D, 0.0D);
        Vec3 end = start.add(direction.scale(length));
        float damage = damage(ctx, level);

        Set<Integer> primaryHitIds = new HashSet<>();
        for (LivingEntity target : lineTargets(serverLevel, caster, start, direction, length, width,
                profile.maxTargets(level), aimWithPitch)) {
            primaryHitIds.add(target.getId());
            applyDamage(serverLevel, caster, target, damage);
            if (!SpellControlHelper.isControlImmune(target)) {
                RpgDamageBridge.push(target, direction.x * profile.knockback, profile.launch, direction.z * profile.knockback);
                target.syncVelocity = true;
            }
        }

        SkillVisualEffects.playLine(serverLevel, profile.effectType, start, end, Math.max(0.8D, width + 0.4D));
        castLineRuneVariant(ctx, level, runeLevel, start, direction, length, width, damage, aimWithPitch, primaryHitIds);
        playSound(serverLevel, caster, profile.primarySound, 0.85F, profile.soundPitch);
        return SkillCastResult.success();
    }

    private SkillCastResult castSelfArea(SkillCastContext ctx, int level) {
        Player caster = ctx.caster();
        ServerLevel serverLevel = ctx.level();
        Vec3 center = caster.position().add(0.0D, 0.45D, 0.0D);
        double radius = profile.radius(level);
        float damage = damage(ctx, level);
        int runeLevel = SkillRuneHooks.variantLevel(caster, getStringId());

        for (LivingEntity target : SpellArea.livingTargets(serverLevel, caster, center, radius, 2.4D, profile.maxTargets(level))) {
            applyDamage(serverLevel, caster, target, damage);
            pushFromCenter(target, center, profile.knockback, profile.launch);
        }

        int visualDuration = profile == Profile.SHADOW_LOTUS ? SHADOW_LOTUS_BLOOM_TICKS : 0;
        SkillVisualEffects.play(serverLevel, profile.effectType, center, radius, profile.effectScale, visualDuration);
        if (profile == Profile.RADIANT_SWORD_DOMAIN && runeLevel > 0) {
            double haloRadius = radius + runeLevel * 0.25D;
            for (LivingEntity target : SpellArea.livingTargets(serverLevel, caster, center, haloRadius, 2.6D,
                    profile.maxTargets(level) + runeLevel * 2)) {
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.GLOWING,
                        42 + runeLevel * 8, 0, false, true, true), caster);
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                        32 + runeLevel * 6, 0, false, true, true), caster);
            }
            SkillVisualEffects.play(serverLevel, profile.secondaryEffectType, center, haloRadius, 0.95F, 0);
        }
        playSound(serverLevel, caster, profile.primarySound, 0.95F, profile.soundPitch);
        return SkillCastResult.success();
    }

    private SkillCastResult castTarget(SkillCastContext ctx, int level) {
        Player caster = ctx.caster();
        ServerLevel serverLevel = ctx.level();
        SpellTargeting.SpellHit hit = ctx.lookHit(castRange);
        LivingEntity target = hit.target();
        if (target == null || !target.isAlive()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NO_TARGET);
        }

        int runeLevel = SkillRuneHooks.variantLevel(caster, getStringId());
        float damage = damage(ctx, level);
        if (profile == Profile.NIGHTFALL_EXECUTION && target.getHealth() / target.getMaxHealth() <= 0.35F) {
            damage *= 1.45F + level * 0.03F;
        }
        applyDamage(serverLevel, caster, target, damage);
        if (profile == Profile.TITAN_BREAKER && !SpellControlHelper.isControlImmune(target)) {
            Vec3 direction = horizontalLook(caster);
            RpgDamageBridge.push(target, direction.x * 0.65D, 0.28D, direction.z * 0.65D);
            target.syncVelocity = true;
            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, 42 + level * 3, 2, false, true, true), caster);
        }
        if (runeLevel > 0) {
            castTargetRuneVariant(serverLevel, caster, target, level, runeLevel, damage);
        }

        Vec3 start = caster.getEyePosition().add(caster.getViewVector(1.0F).scale(0.45D));
        Vec3 end = target.getEyePosition().subtract(0.0D, target.getBbHeight() * 0.2D, 0.0D);
        SkillVisualEffects.playLine(serverLevel, profile.effectType, start, end, Math.max(0.9D, target.getBbWidth() + 0.35D));
        SkillVisualEffects.play(serverLevel, profile.secondaryEffectType, end, Math.max(0.9D, target.getBbWidth() + 0.55D), profile.effectScale, 0);
        playSound(serverLevel, caster, profile.primarySound, 0.85F, profile.soundPitch);
        return SkillCastResult.success();
    }

    private void castTargetRuneVariant(ServerLevel serverLevel, Player caster, LivingEntity target,
                                       int level, int runeLevel, float damage) {
        if (profile == Profile.TITAN_BREAKER) {
            double radius = 1.85D + runeLevel * 0.25D;
            for (LivingEntity nearby : SpellArea.livingTargets(serverLevel, caster, target.position(), radius, 2.2D, 5 + runeLevel)) {
                if (nearby == target) {
                    continue;
                }
                applyDamage(serverLevel, caster, nearby, damage * (0.20F + runeLevel * 0.04F));
                RpgDamageBridge.addEffect(nearby, new MobEffectInstance(MobEffects.SLOWNESS,
                        26 + runeLevel * 6, 1, false, true, true), caster);
            }
            SkillVisualEffects.play(serverLevel, profile.secondaryEffectType, target.position(), radius, 0.9F, 0);
        } else if (profile == Profile.NIGHTFALL_EXECUTION) {
            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                    46 + runeLevel * 8, 1, false, true, true), caster);
            if (target.getHealth() / Math.max(1.0F, target.getMaxHealth()) <= 0.35F) {
                SkillVisualEffects.play(serverLevel, profile.secondaryEffectType,
                        target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D),
                        Math.max(0.9D, target.getBbWidth() + 0.4D), 1.0F, 0);
            }
        }
    }

    private SkillCastResult castTargetArea(SkillCastContext ctx, int level) {
        Player caster = ctx.caster();
        ServerLevel serverLevel = ctx.level();
        SpellTargeting.SpellHit hit = ctx.lookHit(castRange);
        Vec3 center = hit.target() == null ? hit.location() : hit.target().position().add(0.0D, hit.target().getBbHeight() * 0.45D, 0.0D);
        double radius = profile.radius(level);
        float damage = damage(ctx, level);
        int runeLevel = SkillRuneHooks.variantLevel(caster, getStringId());

        if (profile == Profile.GRAVITY_WELL) {
            return castGravityWell(ctx, level, center, radius, damage, runeLevel);
        }

        for (LivingEntity target : SpellArea.livingTargets(serverLevel, caster, center, radius, 4.2D, profile.maxTargets(level))) {
            applyDamage(serverLevel, caster, target, damage);
            if (profile == Profile.SHADOW_LOTUS) {
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS, 45 + level * 4, 0, false, true, true), caster);
            }
        }

        SkillVisualEffects.play(serverLevel, profile.effectType, center, radius, profile.effectScale, 0);
        castTargetAreaRuneVariant(ctx, level, runeLevel, center, radius, damage);
        playSound(serverLevel, caster, profile.primarySound, 0.9F, profile.soundPitch);
        return SkillCastResult.success();
    }

    private SkillCastResult castGravityWell(SkillCastContext ctx, int level, Vec3 center,
                                            double radius, float totalDamage, int runeLevel) {
        ServerLevel serverLevel = ctx.level();
        Player caster = ctx.caster();
        ResourceKey<Level> dimension = serverLevel.dimension();
        UUID casterId = caster.getUUID();
        int maxTargets = profile.maxTargets(level);
        float damagePerPulse = totalDamage / GRAVITY_WELL_DAMAGE_PULSES;

        SkillVisualEffects.play(serverLevel, profile.effectType, center, radius, profile.effectScale,
                GRAVITY_WELL_DURATION_TICKS);
        playSound(serverLevel, caster, profile.primarySound, 0.9F, profile.soundPitch);

        for (int delay = 0; delay < GRAVITY_WELL_DURATION_TICKS; delay += GRAVITY_WELL_PULL_INTERVAL_TICKS) {
            int elapsed = delay;
            SpellAnimationScheduler.schedule(serverLevel.getServer(), delay, server -> {
                ServerLevel levelRef = server.getLevel(dimension);
                Player casterRef = server.getPlayerList().getPlayer(casterId);
                if (levelRef == null || casterRef == null) {
                    return;
                }

                boolean damagePulse = elapsed % GRAVITY_WELL_DAMAGE_INTERVAL_TICKS == 0;
                for (LivingEntity target : SpellArea.livingTargets(levelRef, casterRef, center, radius, 4.2D, maxTargets)) {
                    if (damagePulse) {
                        applyDamage(levelRef, casterRef, target, damagePerPulse);
                    }
                    if (SpellControlHelper.isControlImmune(target)) {
                        continue;
                    }

                    Vec3 pull = gravityWellPull(center, target, level);
                    RpgDamageBridge.push(target, pull.x, pull.y, pull.z);
                    target.syncVelocity = true;
                    RpgDamageBridge.addEffect(target,
                            new MobEffectInstance(MobEffects.SLOWNESS, 8, 2, false, true, true),
                            casterRef);
                }
            });
        }

        if (runeLevel > 0) {
            SpellAnimationScheduler.schedule(serverLevel.getServer(), GRAVITY_WELL_DURATION_TICKS, server -> {
                ServerLevel levelRef = server.getLevel(dimension);
                Player casterRef = server.getPlayerList().getPlayer(casterId);
                if (levelRef == null || casterRef == null) {
                    return;
                }

                double collapseRadius = Math.max(1.25D, radius * 0.72D);
                float collapseDamage = totalDamage * (0.18F + runeLevel * 0.04F);
                for (LivingEntity target : SpellArea.livingTargets(levelRef, casterRef, center, collapseRadius, 4.2D, maxTargets)) {
                    applyDamage(levelRef, casterRef, target, collapseDamage);
                    if (!SpellControlHelper.isControlImmune(target)) {
                        Vec3 pull = gravityWellPull(center, target, level + runeLevel * 2);
                        RpgDamageBridge.push(target, pull.x * 1.6D, Math.min(0.08D, pull.y + 0.04D), pull.z * 1.6D);
                        target.syncVelocity = true;
                        RpgDamageBridge.addEffect(target,
                                new MobEffectInstance(MobEffects.SLOWNESS, 24 + runeLevel * 6, 3, false, true, true),
                                casterRef);
                    }
                }
                SkillVisualEffects.play(levelRef, profile.secondaryEffectType, center, collapseRadius, 1.25F, 0);
                levelRef.playSound(null, center.x, center.y, center.z,
                        SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 0.65F, 0.55F);
            });
        }

        return SkillCastResult.success();
    }

    private static Vec3 gravityWellPull(Vec3 center, LivingEntity target, int level) {
        Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.35D, 0.0D);
        Vec3 pull = center.add(0.0D, 0.35D, 0.0D).subtract(targetCenter);
        double strength = 0.035D + level * 0.0013D;
        Vec3 scaled = pull.scale(strength);
        double y = Math.max(-0.065D, Math.min(0.035D, scaled.y));
        return new Vec3(scaled.x, y, scaled.z);
    }

    private SkillCastResult castChain(SkillCastContext ctx, int level) {
        Player caster = ctx.caster();
        ServerLevel serverLevel = ctx.level();
        SpellTargeting.SpellHit hit = ctx.lookHit(castRange);
        LivingEntity current = hit.target();
        if (current == null || !current.isAlive()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NO_TARGET);
        }

        Set<Integer> hitIds = new HashSet<>();
        List<LivingEntity> hitTargets = new ArrayList<>();
        Vec3 previous = caster.getEyePosition();
        float damage = damage(ctx, level);
        int runeLevel = SkillRuneHooks.variantLevel(caster, getStringId());
        int jumps = profile.maxTargets(level);
        for (int i = 0; i < jumps && current != null; i++) {
            hitIds.add(current.getId());
            hitTargets.add(current);
            Vec3 currentCenter = current.getEyePosition().subtract(0.0D, current.getBbHeight() * 0.18D, 0.0D);
            SkillVisualEffects.playLine(serverLevel, profile.effectType, previous, currentCenter, 0.9D);
            applyDamage(serverLevel, caster, current, damage * (float) Math.pow(0.84D, i));
            previous = currentCenter;
            current = nearestUnhit(serverLevel, caster, current.position(), profile.radius(level), hitIds);
        }

        castChainRuneVariant(serverLevel, caster, runeLevel, hitTargets, damage);
        playSound(serverLevel, caster, profile.primarySound, 0.85F, profile.soundPitch);
        return SkillCastResult.success();
    }

    private SkillCastResult castCone(SkillCastContext ctx, int level) {
        Player caster = ctx.caster();
        ServerLevel serverLevel = ctx.level();
        boolean aimWithPitch = profile == Profile.STORM_ARROW_VOLLEY;
        Vec3 direction = aimWithPitch ? aimedLook(caster, null) : horizontalLook(caster);
        Vec3 origin = aimWithPitch
                ? caster.getEyePosition().add(direction.scale(0.45D)).subtract(0.0D, 0.12D, 0.0D)
                : caster.position().add(0.0D, 0.65D, 0.0D);
        float damage = damage(ctx, level);
        int runeLevel = SkillRuneHooks.variantLevel(caster, getStringId());

        for (LivingEntity target : coneTargets(serverLevel, caster, origin, direction,
                profile.radius(level), profile.width(level), profile.maxTargets(level), aimWithPitch)) {
            applyDamage(serverLevel, caster, target, damage);
        }

        Vec3 end = origin.add(direction.scale(profile.radius(level)));
        SkillVisualEffects.playLine(serverLevel, profile.effectType, origin, end, profile.width(level));
        SkillVisualEffects.play(serverLevel, profile.secondaryEffectType, end, Math.max(1.4D, profile.width(level) * 0.5D), profile.effectScale, 0);
        castConeRuneVariant(serverLevel, caster, level, runeLevel, origin, direction, damage);
        playSound(serverLevel, caster, profile.primarySound, 0.82F, profile.soundPitch);
        return SkillCastResult.success();
    }

    private void castLineRuneVariant(SkillCastContext ctx, int level, int runeLevel, Vec3 start, Vec3 direction,
                                     double length, double width, float damage, boolean threeDimensional,
                                     Set<Integer> excludedIds) {
        if (runeLevel <= 0) {
            return;
        }
        ServerLevel serverLevel = ctx.level();
        Player caster = ctx.caster();
        if (profile == Profile.HEAVEN_SPLITTER) {
            Vec3 side = sideVector(direction);
            double splitLength = length * (0.62D + runeLevel * 0.04D);
            double splitWidth = Math.max(0.35D, width * 0.72D);
            Vec3 splitStart = start.add(direction.scale(length * 0.36D));
            for (int sign : new int[]{-1, 1}) {
                Vec3 splitDirection = spreadDirection(direction, side, sign, Math.toRadians(18.0D + runeLevel * 2.0D));
                Vec3 splitEnd = splitStart.add(splitDirection.scale(splitLength));
                SkillVisualEffects.playLine(serverLevel, profile.secondaryEffectType, splitStart, splitEnd, splitWidth + 0.25D);
                for (LivingEntity target : lineTargets(serverLevel, caster, splitStart, splitDirection, splitLength,
                        splitWidth, Math.max(3, profile.maxTargets(level) / 2), threeDimensional)) {
                    if (excludedIds.add(target.getId())) {
                        applyDamage(serverLevel, caster, target, damage * (0.24F + runeLevel * 0.045F));
                    }
                }
            }
            return;
        }
        if (profile == Profile.ARCANE_LANCE) {
            Vec3 side = sideVector(direction);
            double branchAngle = Math.toRadians(10.0D + runeLevel * 2.5D);
            double branchStartForward = Math.min(0.72D, length * 0.08D);
            double branchOffset = 0.16D + runeLevel * 0.035D;
            double branchLength = length * (0.78D + runeLevel * 0.04D);
            for (int sign : new int[]{-1, 1}) {
                Vec3 branchDirection = spreadDirection(direction, side, sign, branchAngle);
                Vec3 branchStart = start.add(direction.scale(branchStartForward)).add(side.scale(sign * branchOffset));
                Vec3 branchEnd = branchStart.add(branchDirection.scale(branchLength));
                SkillVisualEffects.playLine(serverLevel, profile.secondaryEffectType, start, branchStart, Math.max(0.52D, width * 0.8D));
                SkillVisualEffects.playLine(serverLevel, profile.effectType, branchStart, branchEnd, Math.max(0.74D, width + 0.18D));
                SkillVisualEffects.play(serverLevel, profile.hitEffectType, branchEnd, Math.max(0.8D, width + 0.45D), 0.72F, 0);
                for (LivingEntity target : lineTargets(serverLevel, caster, branchStart, branchDirection, branchLength,
                        Math.max(0.30D, width * 0.76D), Math.max(2, profile.maxTargets(level) / 2), threeDimensional)) {
                    if (excludedIds.add(target.getId())) {
                        applyDamage(serverLevel, caster, target, damage * (0.30F + runeLevel * 0.05F));
                    }
                }
            }
            return;
        }

        if (profile == Profile.GALE_PIERCER) {
            Vec3 cycloneCenter = start.add(direction.scale(length));
            double cycloneRadius = 1.10D + runeLevel * 0.22D;
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.GALE_PIERCER_CYCLONE,
                    cycloneCenter, cycloneRadius, 1.45F, 22 + runeLevel * 4);
            for (LivingEntity target : SpellArea.livingTargets(serverLevel, caster, cycloneCenter, cycloneRadius, 2.6D,
                    Math.max(4, profile.maxTargets(level) / 2))) {
                if (excludedIds.add(target.getId())) {
                    applyDamage(serverLevel, caster, target, damage * (0.22F + runeLevel * 0.04F));
                }
                if (!SpellControlHelper.isControlImmune(target)) {
                    RpgDamageBridge.push(target, direction.x * 0.22D, 0.06D, direction.z * 0.22D);
                    target.syncVelocity = true;
                    RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, 18 + runeLevel * 4, 1, false, true, true), caster);
                }
            }
        }
    }

    private void castTargetAreaRuneVariant(SkillCastContext ctx, int level, int runeLevel, Vec3 center,
                                           double radius, float damage) {
        if (runeLevel <= 0 || profile != Profile.SHADOW_LOTUS) {
            return;
        }
        ServerLevel serverLevel = ctx.level();
        ResourceKey<Level> dimension = serverLevel.dimension();
        UUID casterId = ctx.caster().getUUID();
        SpellAnimationScheduler.schedule(serverLevel.getServer(), SHADOW_LOTUS_BLOOM_TICKS, server -> {
            ServerLevel levelRef = server.getLevel(dimension);
            Player casterRef = server.getPlayerList().getPlayer(casterId);
            if (levelRef == null || casterRef == null) {
                return;
            }
            double echoRadius = radius * (0.68D + runeLevel * 0.04D);
            for (LivingEntity target : SpellArea.livingTargets(levelRef, casterRef, center, echoRadius, 4.2D,
                    Math.max(4, profile.maxTargets(level)))) {
                applyDamage(levelRef, casterRef, target, damage * (0.22F + runeLevel * 0.05F));
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS, 36 + runeLevel * 8, 1, false, true, true), casterRef);
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, 26 + runeLevel * 6, 1, false, true, true), casterRef);
            }
            SkillVisualEffects.play(levelRef, profile.secondaryEffectType, center, echoRadius, 1.0F, 0);
            levelRef.playSound(null, center.x, center.y, center.z,
                    SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.55F, 1.45F);
        });
    }

    private void castChainRuneVariant(ServerLevel serverLevel, Player caster, int runeLevel,
                                      List<LivingEntity> hitTargets, float damage) {
        if (runeLevel <= 0 || profile != Profile.VOID_CHAIN_SLASH || hitTargets.isEmpty()) {
            return;
        }
        ResourceKey<Level> dimension = serverLevel.dimension();
        UUID casterId = caster.getUUID();
        List<UUID> targetIds = hitTargets.stream().map(LivingEntity::getUUID).toList();
        SpellAnimationScheduler.schedule(serverLevel.getServer(), 4, server -> {
            ServerLevel levelRef = server.getLevel(dimension);
            Player casterRef = server.getPlayerList().getPlayer(casterId);
            if (levelRef == null || casterRef == null) {
                return;
            }
            Vec3 previous = casterRef.getEyePosition();
            for (UUID targetId : targetIds) {
                if (!(levelRef.getEntity(targetId) instanceof LivingEntity target) || !target.isAlive()) {
                    continue;
                }
                Vec3 center = target.getEyePosition().subtract(0.0D, target.getBbHeight() * 0.18D, 0.0D);
                SkillVisualEffects.playLine(levelRef, profile.secondaryEffectType, center, previous, 0.62D);
                applyDamage(levelRef, casterRef, target, damage * (0.16F + runeLevel * 0.04F));
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, 18 + runeLevel * 4, 1, false, true, true), casterRef);
                previous = center;
            }
        });
    }

    private void castConeRuneVariant(ServerLevel serverLevel, Player caster, int level, int runeLevel,
                                     Vec3 origin, Vec3 direction, float damage) {
        if (runeLevel <= 0 || profile != Profile.STORM_ARROW_VOLLEY) {
            return;
        }
        Vec3 rainCenter = origin.add(direction.scale(profile.radius(level) * 0.68D));
        double rainRadius = 1.45D + runeLevel * 0.22D;
        SkillVisualEffects.play(serverLevel, profile.secondaryEffectType, rainCenter, rainRadius, 1.08F, 10 + runeLevel * 2);
        for (LivingEntity target : SpellArea.livingTargets(serverLevel, caster, rainCenter, rainRadius, 3.4D,
                Math.max(5, profile.maxTargets(level) / 2))) {
            applyDamage(serverLevel, caster, target, damage * (0.18F + runeLevel * 0.04F));
            if (!SpellControlHelper.isControlImmune(target)) {
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, 22 + runeLevel * 4, 1, false, true, true), caster);
            }
        }
    }

    private SkillCastResult castBuff(SkillCastContext ctx, int level) {
        Player caster = ctx.caster();
        ServerLevel serverLevel = ctx.level();
        int duration = profile.duration(level);
        int runeLevel = SkillRuneHooks.variantLevel(caster, getStringId());

        switch (profile) {
            case GUARDIAN_OATH -> {
                RpgDamageBridge.addEffect(caster, new MobEffectInstance(MobEffects.RESISTANCE, duration, 1, false, true, true));
                RpgDamageBridge.addEffect(caster, new MobEffectInstance(MobEffects.ABSORPTION, duration, 1 + level / 5, false, true, true));
                if (runeLevel > 0) {
                    for (ServerPlayer ally : SpellArea.playersNear(serverLevel, caster.position(),
                            3.0D + runeLevel, 2.8D, 5 + runeLevel)) {
                        if (ally == caster) {
                            continue;
                        }
                        RpgDamageBridge.addEffect(ally, new MobEffectInstance(MobEffects.RESISTANCE,
                                Math.max(60, duration / 2), 0, false, true, true));
                        RpgDamageBridge.addEffect(ally, new MobEffectInstance(MobEffects.ABSORPTION,
                                Math.max(60, duration / 2), 0, false, true, true));
                        SkillVisualEffects.play(serverLevel, profile.secondaryEffectType, ally.position().add(0.0D, 1.0D, 0.0D),
                                0.85D, 0.72F, 0);
                    }
                }
            }
            case FALCON_FOCUS -> {
                RpgDamageBridge.addEffect(caster, new MobEffectInstance(MobEffects.SPEED, duration, 1, false, true, true));
                RpgDamageBridge.addEffect(caster, new MobEffectInstance(MobEffects.NIGHT_VISION, duration, 0, false, false, true));
                RpgDamageBridge.addEffect(caster, new MobEffectInstance(MobEffects.HASTE, duration, 0, false, true, true));
                if (runeLevel > 0) {
                    Vec3 center = caster.position().add(horizontalLook(caster).scale(4.0D + runeLevel));
                    for (LivingEntity target : SpellArea.livingTargets(serverLevel, caster, center,
                            3.0D + runeLevel * 0.35D, 3.0D, 6 + runeLevel)) {
                        RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.GLOWING,
                                Math.max(60, duration / 2), 0, false, true, true), caster);
                        SkillVisualEffects.play(serverLevel, profile.secondaryEffectType,
                                target.position().add(0.0D, target.getBbHeight() * 0.65D, 0.0D),
                                Math.max(0.8D, target.getBbWidth()), 0.72F, 0);
                    }
                }
            }
            case MANA_BARRIER -> {
                RpgDamageBridge.addEffect(caster, new MobEffectInstance(MobEffects.RESISTANCE, duration, 0, false, true, true));
                RpgDamageBridge.addEffect(caster, new MobEffectInstance(MobEffects.ABSORPTION, duration, 1 + level / 4, false, true, true));
                RpgDamageBridge.addEffect(caster, new MobEffectInstance(MobEffects.REGENERATION, Math.max(60, duration / 3), 0, false, true, true));
                if (runeLevel > 0) {
                    double radius = 2.4D + runeLevel * 0.35D;
                    for (LivingEntity target : SpellArea.livingTargets(serverLevel, caster, caster.position(), radius, 2.6D, 8 + runeLevel)) {
                        RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS,
                                44 + runeLevel * 8, 1, false, true, true), caster);
                    }
                    SkillVisualEffects.play(serverLevel, profile.secondaryEffectType,
                            caster.position().add(0.0D, 1.0D, 0.0D), radius, 0.9F, 0);
                }
            }
            default -> {
            }
        }

        Vec3 center = caster.position().add(0.0D, 1.0D, 0.0D);
        SkillVisualEffects.play(serverLevel, profile.effectType, center, profile.radius(level), profile.effectScale, duration);
        playSound(serverLevel, caster, profile.primarySound, 0.75F, profile.soundPitch);
        return SkillCastResult.success();
    }

    private float damage(SkillCastContext ctx, int level) {
        return profile.damageType == DamageType.MAGIC
                ? ctx.magicDamage(profile.flatDamage(level), profile.attackScale(level))
                : ctx.physicalDamage(profile.flatDamage(level), profile.attackScale(level));
    }

    private void applyDamage(ServerLevel level, Player caster, LivingEntity target, float damage) {
        boolean hurt = profile.damageType == DamageType.MAGIC
                ? SpellDamage.magic(level, caster, target, damage, 3)
                : SpellDamage.physical(level, caster, target, damage, 3);
        if (hurt) {
            Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.52D, 0.0D);
            SkillVisualEffects.play(level, profile.hitEffectType, center, Math.max(0.75D, target.getBbWidth() + 0.25D), 0.86F, 0);
        }
    }

    private static List<LivingEntity> lineTargets(ServerLevel level, Player caster, Vec3 start, Vec3 direction,
                                                  double length, double width, int maxTargets, boolean threeDimensional) {
        Vec3 end = start.add(direction.scale(length));
        double searchPadding = width + 0.75D;
        AABB area = threeDimensional
                ? new AABB(start, end).inflate(searchPadding)
                : new AABB(start, end).inflate(searchPadding, 1.65D, searchPadding);
        List<LivingEntity> targets = new ArrayList<>();
        for (LivingEntity target : SpellArea.livingTargetsInBox(level, caster, area, 96)) {
            Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.45D, 0.0D);
            Vec3 toTarget = targetCenter.subtract(start);
            double forward = toTarget.dot(direction);
            if (forward < 0.0D || forward > length + target.getBbWidth()) {
                continue;
            }
            Vec3 closest = start.add(direction.scale(forward));
            double allowed = width + target.getBbWidth() * 0.5D;
            if (threeDimensional) {
                AABB hitBox = target.getBoundingBox().inflate(width + 0.12D);
                if (!hitBox.contains(start) && hitBox.clip(start, end).isEmpty()) {
                    double projected = Math.max(0.0D, Math.min(length, forward));
                    Vec3 projectedClosest = start.add(direction.scale(projected));
                    double verticalAllowance = Math.max(allowed, width + target.getBbHeight() * 0.42D);
                    if (targetCenter.distanceToSqr(projectedClosest) > verticalAllowance * verticalAllowance) {
                        continue;
                    }
                }
                targets.add(target);
                continue;
            }
            if (horizontalDistanceSqr(targetCenter, closest) > allowed * allowed) {
                continue;
            }
            targets.add(target);
        }
        targets.sort(Comparator.comparingDouble(target -> target.distanceToSqr(caster)));
        return limit(targets, maxTargets);
    }

    private static List<LivingEntity> coneTargets(ServerLevel level, Player caster, Vec3 origin, Vec3 direction,
                                                  double length, double halfAngleDegrees, int maxTargets,
                                                  boolean threeDimensional) {
        AABB area = threeDimensional
                ? new AABB(origin, origin.add(direction.scale(length))).inflate(length * 0.55D)
                : new AABB(origin, origin.add(direction.scale(length))).inflate(length * 0.55D, 2.0D, length * 0.55D);
        List<LivingEntity> targets = new ArrayList<>();
        double minCos = Math.cos(Math.toRadians(halfAngleDegrees));

        for (LivingEntity target : SpellArea.livingTargetsInBox(level, caster, area, 96)) {
            Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.45D, 0.0D);
            Vec3 toTarget = targetCenter.subtract(origin);
            Vec3 aimOffset = threeDimensional ? toTarget : new Vec3(toTarget.x, 0.0D, toTarget.z);
            double distance = aimOffset.length();
            if (distance < 0.15D || distance > length + target.getBbWidth()) {
                continue;
            }
            if (aimOffset.normalize().dot(direction) < minCos) {
                continue;
            }
            targets.add(target);
        }

        targets.sort(Comparator.comparingDouble(target -> target.distanceToSqr(caster)));
        return limit(targets, maxTargets);
    }

    private static LivingEntity nearestUnhit(ServerLevel level, Player caster, Vec3 center,
                                             double radius, Set<Integer> hitIds) {
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity target : SpellArea.livingTargets(level, caster, center, radius, 3.2D, 48)) {
            if (hitIds.contains(target.getId())) {
                continue;
            }
            double distance = target.distanceToSqr(center);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = target;
            }
        }
        return best;
    }

    private static Vec3 horizontalLook(Player player) {
        Vec3 look = player.getViewVector(1.0F);
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        return horizontal.lengthSqr() < 0.001D ? new Vec3(0.0D, 0.0D, 1.0D) : horizontal.normalize();
    }

    private static Vec3 aimedLook(Player player, Vec3 preferredDirection) {
        Vec3 look = preferredDirection == null || preferredDirection.lengthSqr() < 0.001D
                ? player.getViewVector(1.0F)
                : preferredDirection;
        return look.lengthSqr() < 0.001D ? horizontalLook(player) : look.normalize();
    }

    private static Vec3 sideVector(Vec3 direction) {
        Vec3 side = new Vec3(-direction.z, 0.0D, direction.x);
        return side.lengthSqr() < 0.001D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
    }

    private static Vec3 spreadDirection(Vec3 forward, Vec3 side, int sign, double angleRadians) {
        Vec3 spread = forward.normalize().scale(Math.cos(angleRadians))
                .add(side.normalize().scale(sign * Math.sin(angleRadians)));
        return spread.lengthSqr() < 0.001D ? forward.normalize() : spread.normalize();
    }

    private static void pushFromCenter(LivingEntity target, Vec3 center, double strength, double launch) {
        if (strength <= 0.0D || SpellControlHelper.isControlImmune(target)) {
            return;
        }
        Vec3 offset = target.position().subtract(center);
        Vec3 horizontal = new Vec3(offset.x, 0.0D, offset.z);
        if (horizontal.lengthSqr() < 0.001D) {
            return;
        }
        Vec3 direction = horizontal.normalize();
        RpgDamageBridge.push(target, direction.x * strength, launch, direction.z * strength);
        target.syncVelocity = true;
    }

    private static double horizontalDistanceSqr(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return dx * dx + dz * dz;
    }

    private static List<LivingEntity> limit(List<LivingEntity> targets, int maxTargets) {
        if (targets.size() <= maxTargets) {
            return targets;
        }
        return new ArrayList<>(targets.subList(0, maxTargets));
    }

    private static void playSound(ServerLevel level, Player caster, net.minecraft.sounds.SoundEvent sound,
                                  float volume, float pitch) {
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private enum Job {
        WARRIOR,
        ASSASSIN,
        HUNTER,
        MAGE
    }

    private enum DamageType {
        PHYSICAL,
        MAGIC
    }

    private enum Style {
        LINE,
        SELF_AREA,
        TARGET,
        TARGET_AREA,
        CHAIN,
        CONE,
        BUFF
    }

    private enum Profile {
        HEAVEN_SPLITTER("heaven_splitter", Job.WARRIOR, DamageType.PHYSICAL, Style.LINE,
                Rarity.LEGENDARY, 270, 175, 0, 0, 54, 5, 20.0F,
                38, 12, 1.00D, 0.045D, 8.2D, 0.36D, 1.2D, 0.0D, 8, 0,
                SkillVisualEffects.HEAVEN_SPLITTER, SkillVisualEffects.GENERIC_SWEEP_HIT, SkillVisualEffects.GENERIC_SWEEP_HIT,
                1.28F, SoundEvents.PLAYER_ATTACK_SWEEP, 0.68F),
        GUARDIAN_OATH("guardian_oath", Job.WARRIOR, DamageType.PHYSICAL, Style.BUFF,
                Rarity.EPIC, 340, 280, 0, 0, 46, 4, 0.0F,
                0, 0, 0.0D, 0.0D, 2.4D, 0.05D, 1.6D, 90.0D, 0, 6,
                SkillVisualEffects.GUARDIAN_OATH, SkillVisualEffects.GENERIC_GUARD_SELF, SkillVisualEffects.GENERIC_GUARD_SELF,
                1.05F, SoundEvents.SHIELD_BLOCK.value(), 0.84F),
        RADIANT_SWORD_DOMAIN("radiant_sword_domain", Job.WARRIOR, DamageType.PHYSICAL, Style.SELF_AREA,
                Rarity.LEGENDARY, 360, 230, 0, 0, 58, 5, 0.0F,
                26, 8, 0.54D, 0.024D, 3.4D, 0.14D, 0.42D, 0.12D, 18, 0,
                SkillVisualEffects.RADIANT_SWORD_DOMAIN, SkillVisualEffects.GENERIC_SWEEP_HIT, SkillVisualEffects.GENERIC_HOLY_HIT,
                1.18F, SoundEvents.ENCHANTMENT_TABLE_USE, 0.70F),
        TITAN_BREAKER("titan_breaker", Job.WARRIOR, DamageType.PHYSICAL, Style.TARGET,
                Rarity.EPIC, 230, 155, 0, 0, 50, 4, 18.0F,
                48, 13, 1.00D, 0.045D, 1.2D, 0.0D, 0.7D, 0.24D, 1, 0,
                SkillVisualEffects.TITAN_BREAKER, SkillVisualEffects.EARTH_BURST, SkillVisualEffects.GROUND_CLEAVE_IMPACT,
                1.22F, SoundEvents.ANVIL_LAND, 0.66F),

        VOID_CHAIN_SLASH("void_chain_slash", Job.ASSASSIN, DamageType.PHYSICAL, Style.CHAIN,
                Rarity.LEGENDARY, 230, 145, 0, 0, 34, 4, 23.0F,
                18, 7, 0.58D, 0.026D, 5.4D, 0.13D, 0.0D, 0.0D, 3, 0,
                SkillVisualEffects.VOID_CHAIN_SLASH, SkillVisualEffects.GENERIC_SOUL_HIT, SkillVisualEffects.SHADOW_STEP,
                1.0F, SoundEvents.ENDERMAN_TELEPORT, 1.55F),
        SHADOW_LOTUS("shadow_lotus", Job.ASSASSIN, DamageType.PHYSICAL, Style.TARGET_AREA,
                Rarity.EPIC, 190, 115, 0, 0, 32, 3, 22.0F,
                20, 6, 0.44D, 0.020D, 2.9D, 0.11D, 0.0D, 0.0D, 10, 0,
                SkillVisualEffects.SHADOW_LOTUS, SkillVisualEffects.GENERIC_SOUL_HIT, SkillVisualEffects.ASSASSIN_MARK,
                1.05F, SoundEvents.PLAYER_ATTACK_SWEEP, 1.72F),
        NIGHTFALL_EXECUTION("nightfall_execution", Job.ASSASSIN, DamageType.PHYSICAL, Style.TARGET,
                Rarity.LEGENDARY, 280, 165, 0, 0, 48, 5, 18.0F,
                42, 13, 1.05D, 0.050D, 1.0D, 0.0D, 0.0D, 0.0D, 1, 0,
                SkillVisualEffects.NIGHTFALL_EXECUTION, SkillVisualEffects.GENERIC_SOUL_HIT, SkillVisualEffects.SHADOW_STEP,
                1.18F, SoundEvents.WITHER_HURT, 1.35F),

        GALE_PIERCER("gale_piercer", Job.HUNTER, DamageType.PHYSICAL, Style.LINE,
                Rarity.EPIC, 190, 120, 0, 0, 34, 4, 32.0F,
                26, 9, 0.64D, 0.022D, 20.0D, 0.52D, 0.72D, 0.05D, 12, 0,
                SkillVisualEffects.GALE_PIERCER, SkillVisualEffects.GENERIC_CRIT_HIT, SkillVisualEffects.GALE_PIERCER_CYCLONE,
                1.06F, SoundEvents.ARROW_SHOOT, 1.65F),
        STORM_ARROW_VOLLEY("storm_arrow_volley", Job.HUNTER, DamageType.PHYSICAL, Style.CONE,
                Rarity.LEGENDARY, 260, 160, 0, 0, 42, 4, 25.0F,
                20, 6, 0.38D, 0.020D, 18.0D, 0.34D, 22.0D, 0.0D, 16, 0,
                SkillVisualEffects.STORM_ARROW_VOLLEY, SkillVisualEffects.GENERIC_CRIT_HIT, SkillVisualEffects.HUNTER_CHARGED_SHOT_HIT,
                1.14F, SoundEvents.CROSSBOW_SHOOT, 1.35F),
        FALCON_FOCUS("falcon_focus", Job.HUNTER, DamageType.PHYSICAL, Style.BUFF,
                Rarity.EPIC, 320, 240, 0, 0, 36, 3, 0.0F,
                0, 0, 0.0D, 0.0D, 2.0D, 0.05D, 0.0D, 120.0D, 0, 6,
                SkillVisualEffects.FALCON_FOCUS, SkillVisualEffects.GENERIC_ENCHANT_HIT, SkillVisualEffects.TRACKING_SHOT_LOCK,
                1.02F, SoundEvents.PHANTOM_FLAP, 1.68F),

        ARCANE_LANCE("arcane_lance", Job.MAGE, DamageType.MAGIC, Style.LINE,
                Rarity.EPIC, 210, 130, 42, 5, 0, 0, 32.0F,
                32, 10, 0.70D, 0.025D, 24.0D, 0.46D, 0.0D, 0.0D, 10, 0,
                SkillVisualEffects.ARCANE_LANCE, SkillVisualEffects.MANA_BOLT_HIT, SkillVisualEffects.MANA_BOLT_TRAIL,
                1.10F, SoundEvents.ENCHANTMENT_TABLE_USE, 1.35F),
        GRAVITY_WELL("gravity_well", Job.MAGE, DamageType.MAGIC, Style.TARGET_AREA,
                Rarity.LEGENDARY, 310, 205, 58, 5, 0, 0, 32.0F,
                8, 3, 0.17D, 0.007D, 3.6D, 0.15D, 0.0D, 0.0D, 18, 0,
                SkillVisualEffects.GRAVITY_WELL, SkillVisualEffects.GENERIC_SOUL_HIT, SkillVisualEffects.MANA_BOLT_HIT,
                1.28F, SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.62F),
        MANA_BARRIER("mana_barrier", Job.MAGE, DamageType.MAGIC, Style.BUFF,
                Rarity.EPIC, 350, 300, 58, 5, 0, 0, 0.0F,
                0, 0, 0.0D, 0.0D, 2.2D, 0.06D, 0.0D, 90.0D, 0, 6,
                SkillVisualEffects.MANA_BARRIER, SkillVisualEffects.GENERIC_GUARD_SELF, SkillVisualEffects.MANA_BOLT_HIT,
                1.08F, SoundEvents.AMETHYST_BLOCK_CHIME, 1.48F);

        private final String id;
        private final Job job;
        private final DamageType damageType;
        private final Style style;
        private final Rarity rarity;
        private final int baseCooldown;
        private final int minCooldown;
        private final int baseManaCost;
        private final int manaPerLevel;
        private final int baseStaminaCost;
        private final int staminaPerLevel;
        private final float castRange;
        private final int flatBase;
        private final int flatPerLevel;
        private final double scaleBase;
        private final double scalePerLevel;
        private final double radiusBase;
        private final double radiusPerLevel;
        private final double widthOrKnockback;
        private final double launchOrDurationBase;
        private final int maxTargetsBase;
        private final int durationPerLevel;
        private final int effectType;
        private final int hitEffectType;
        private final int secondaryEffectType;
        private final float effectScale;
        private final net.minecraft.sounds.SoundEvent primarySound;
        private final float soundPitch;
        private final double knockback;
        private final double launch;

        Profile(String id, Job job, DamageType damageType, Style style, Rarity rarity,
                int baseCooldown, int minCooldown, int baseManaCost, int manaPerLevel,
                int baseStaminaCost, int staminaPerLevel, float castRange,
                int flatBase, int flatPerLevel, double scaleBase, double scalePerLevel,
                double radiusBase, double radiusPerLevel, double widthOrKnockback, double launchOrDurationBase,
                int maxTargetsBase, int durationPerLevel,
                int effectType, int hitEffectType, int secondaryEffectType, float effectScale,
                net.minecraft.sounds.SoundEvent primarySound, float soundPitch) {
            this.id = id;
            this.job = job;
            this.damageType = damageType;
            this.style = style;
            this.rarity = rarity;
            this.baseCooldown = baseCooldown;
            this.minCooldown = minCooldown;
            this.baseManaCost = baseManaCost;
            this.manaPerLevel = manaPerLevel;
            this.baseStaminaCost = baseStaminaCost;
            this.staminaPerLevel = staminaPerLevel;
            this.castRange = castRange;
            this.flatBase = flatBase;
            this.flatPerLevel = flatPerLevel;
            this.scaleBase = scaleBase;
            this.scalePerLevel = scalePerLevel;
            this.radiusBase = radiusBase;
            this.radiusPerLevel = radiusPerLevel;
            this.widthOrKnockback = widthOrKnockback;
            this.launchOrDurationBase = launchOrDurationBase;
            this.maxTargetsBase = maxTargetsBase;
            this.durationPerLevel = durationPerLevel;
            this.effectType = effectType;
            this.hitEffectType = hitEffectType;
            this.secondaryEffectType = secondaryEffectType;
            this.effectScale = effectScale;
            this.primarySound = primarySound;
            this.soundPitch = soundPitch;
            this.knockback = style == Style.SELF_AREA || style == Style.TARGET ? widthOrKnockback : 0.0D;
            this.launch = style == Style.SELF_AREA || style == Style.TARGET ? launchOrDurationBase : 0.0D;
        }

        private int flatDamage(int level) {
            return flatBase + level * flatPerLevel;
        }

        private double attackScale(int level) {
            return scaleBase + level * scalePerLevel;
        }

        private double radius(int level) {
            return radiusBase + level * radiusPerLevel;
        }

        private double width(int level) {
            return widthOrKnockback;
        }

        private int maxTargets(int level) {
            if (this == VOID_CHAIN_SLASH) {
                return maxTargetsBase + level / 3;
            }
            return Math.max(1, maxTargetsBase);
        }

        private int duration(int level) {
            return (int) Math.round(launchOrDurationBase + level * durationPerLevel);
        }

        private Object descriptionFirst(int level) {
            return style == Style.BUFF ? format(duration(level) / 20.0D) : flatDamage(level);
        }

        private Object descriptionFourth(int level) {
            return switch (style) {
                case LINE, CONE -> format(width(level));
                case BUFF -> switch (this) {
                    case GUARDIAN_OATH -> Component.translatable("skill_effect.yichederrpg.guardian_oath");
                    case FALCON_FOCUS -> Component.translatable("skill_effect.yichederrpg.falcon_focus");
                    case MANA_BARRIER -> Component.translatable("skill_effect.yichederrpg.mana_barrier");
                    default -> "";
                };
                default -> maxTargets(level);
            };
        }
    }
}
