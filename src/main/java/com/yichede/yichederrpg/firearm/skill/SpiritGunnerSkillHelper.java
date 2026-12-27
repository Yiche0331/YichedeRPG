package com.yichede.yichederrpg.firearm.skill;

import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.firearm.FirearmTrajectory;
import com.yichede.yichederrpg.firearm.item.FirearmItem;
import com.yichede.yichederrpg.firearm.registry.FirearmSounds;
import com.yichede.yichederrpg.gm.RpgGmTestMode;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.SpellTargeting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class SpiritGunnerSkillHelper {
    private SpiritGunnerSkillHelper() {
    }

    public static boolean hasUsableFirearm(Player player) {
        if (RpgGmTestMode.isEnabled(player)) {
            return true;
        }
        ItemStack stack = EquippedWeaponHelper.getPrimaryWeapon(player);
        return !stack.isEmpty() && stack.getItem() instanceof FirearmItem;
    }

    public static FirearmItem firearm(Player player) {
        ItemStack stack = EquippedWeaponHelper.getPrimaryWeapon(player);
        return stack.getItem() instanceof FirearmItem firearm ? firearm : null;
    }

    public static float physicalDamage(Player player, double flatDamage, double physicalAttackScale) {
        double physicalAttack = RPGSystemAPI.getAttributeAPI()
                .map(api -> api.getAttribute(player, AttributeTypes.PHYSICAL_ATTACK))
                .orElse(0.0D);
        return (float) Math.max(1.0D, flatDamage + physicalAttack * physicalAttackScale);
    }

    public static boolean damage(ServerLevel level, Player caster, LivingEntity target, float damage) {
        boolean hurt = SpellDamage.physical(level, caster, target, damage, 2);
        if (hurt) {
            Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
            SkillVisualEffects.play(level, SkillVisualEffects.SPIRIT_GUNNER_BULLET_HIT,
                    center, Math.max(0.7D, target.getBbWidth()), 0.82F, 0);
        }
        return hurt;
    }

    public static Vec3 muzzle(Player player) {
        return FirearmTrajectory.muzzle(player, EquippedWeaponHelper.getPrimaryWeapon(player));
    }

    public static Vec3 horizontalLook(Player player) {
        Vec3 look = player.getViewVector(1.0F);
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        return horizontal.lengthSqr() < 0.001D ? new Vec3(0.0D, 0.0D, 1.0D) : horizontal.normalize();
    }

    public static Vec3 aimedLook(Player player) {
        Vec3 look = player.getViewVector(1.0F);
        return look.lengthSqr() < 0.001D ? horizontalLook(player) : look.normalize();
    }

    public static Vec3 lookCenter(Player player, double range) {
        SpellTargeting.SpellHit hit = SpellTargeting.findLookHit(player, range);
        if (hit.entity() instanceof LivingEntity living) {
            return living.position().add(0.0D, living.getBbHeight() * 0.45D, 0.0D);
        }
        return hit.location();
    }

    public static List<LivingEntity> coneTargets(ServerLevel level, Player caster, double length,
                                                 double halfAngleDegrees, int maxTargets) {
        Vec3 origin = caster.position();
        Vec3 direction = horizontalLook(caster);
        AABB area = new AABB(origin, origin.add(direction.scale(length))).inflate(length * 0.55D, 2.0D, length * 0.55D);
        List<LivingEntity> targets = new ArrayList<>();
        double minCos = Math.cos(Math.toRadians(halfAngleDegrees));

        for (LivingEntity target : SpellArea.livingTargetsInBox(level, caster, area, 96)) {
            Vec3 toTarget = target.position().subtract(origin);
            Vec3 horizontal = new Vec3(toTarget.x, 0.0D, toTarget.z);
            double distance = horizontal.length();
            if (distance < 0.15D || distance > length + target.getBbWidth()) {
                continue;
            }
            double forward = horizontal.normalize().dot(direction);
            if (forward < minCos) {
                continue;
            }
            targets.add(target);
        }

        targets.sort(Comparator.comparingDouble(target -> target.distanceToSqr(caster)));
        return limit(targets, maxTargets);
    }

    public static List<LivingEntity> aimedConeTargets(ServerLevel level, Player caster, double length,
                                                      double halfAngleDegrees, int maxTargets) {
        Vec3 origin = muzzle(caster);
        Vec3 direction = aimedLook(caster);
        Vec3 end = origin.add(direction.scale(length));
        AABB area = new AABB(origin, end).inflate(length * 0.55D);
        List<LivingEntity> targets = new ArrayList<>();
        double minCos = Math.cos(Math.toRadians(halfAngleDegrees));

        for (LivingEntity target : SpellArea.livingTargetsInBox(level, caster, area, 96)) {
            Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.45D, 0.0D);
            Vec3 toTarget = targetCenter.subtract(origin);
            double distance = toTarget.length();
            if (distance < 0.15D || distance > length + target.getBbWidth()) {
                continue;
            }
            double forward = toTarget.normalize().dot(direction);
            if (forward < minCos) {
                continue;
            }
            targets.add(target);
        }

        targets.sort(Comparator.comparingDouble(target -> target.distanceToSqr(caster)));
        return limit(targets, maxTargets);
    }

    public static List<LivingEntity> lineTargets(ServerLevel level, Player caster, double length,
                                                 double width, int maxTargets) {
        Vec3 origin = caster.position().add(0.0D, 0.55D, 0.0D);
        Vec3 direction = horizontalLook(caster);
        Vec3 end = origin.add(direction.scale(length));
        AABB area = new AABB(origin, end).inflate(width + 0.75D, 1.35D, width + 0.75D);
        List<LivingEntity> targets = new ArrayList<>();

        for (LivingEntity target : SpellArea.livingTargetsInBox(level, caster, area, 96)) {
            Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.45D, 0.0D);
            Vec3 toTarget = targetCenter.subtract(origin);
            double forward = toTarget.dot(direction);
            if (forward < 0.0D || forward > length + target.getBbWidth()) {
                continue;
            }
            Vec3 closest = origin.add(direction.scale(forward));
            double allowed = width + target.getBbWidth() * 0.5D;
            if (horizontalDistanceSqr(targetCenter, closest) > allowed * allowed) {
                continue;
            }
            targets.add(target);
        }

        targets.sort(Comparator.comparingDouble(target -> projectedDistance(caster, target, direction)));
        return limit(targets, maxTargets);
    }

    public static List<LivingEntity> areaTargets(ServerLevel level, Player caster, Vec3 center,
                                                 double radius, double verticalRadius, int maxTargets) {
        List<LivingEntity> targets = SpellArea.livingTargets(level, caster, center, radius, verticalRadius, maxTargets);
        targets.sort(Comparator.comparingDouble(target -> target.distanceToSqr(center)));
        return targets;
    }

    public static LivingEntity nearestUnhit(ServerLevel level, Player caster, Vec3 center,
                                            double radius, Set<Integer> hitIds) {
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity target : SpellArea.livingTargets(level, caster, center, radius, 3.0D, 48)) {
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

    public static void drawBulletTrail(ServerLevel level, Vec3 from, Vec3 to) {
        SkillVisualEffects.playLine(level, SkillVisualEffects.SPIRIT_GUNNER_BULLET_TRAIL, from, to, 0.55D);
    }

    public static void drawRicochetTrail(ServerLevel level, Vec3 from, Vec3 to) {
        SkillVisualEffects.playLine(level, SkillVisualEffects.SPIRIT_GUNNER_RICOCHET_TRAIL, from, to, 0.65D);
    }

    public static void drawMuzzleFan(ServerLevel level, Player caster, int rays, double length, double spreadDegrees) {
        Vec3 origin = muzzle(caster);
        Vec3 forward = horizontalLook(caster);
        for (int i = 0; i < rays; i++) {
            double offset = rays <= 1 ? 0.0D : Mth.lerp((double) i / (rays - 1), -spreadDegrees, spreadDegrees);
            Vec3 rotated = rotateYaw(forward, Math.toRadians(offset));
            SkillVisualEffects.playLine(level, SkillVisualEffects.SPIRIT_GUNNER_MUZZLE_FAN,
                    origin, origin.add(rotated.scale(length)), 0.65D);
        }
    }

    public static void drawAimedMuzzleFan(ServerLevel level, Player caster, int rays, double length, double spreadDegrees) {
        Vec3 origin = muzzle(caster);
        Vec3 forward = aimedLook(caster);
        Vec3 right = aimedRight(caster, forward);
        for (int i = 0; i < rays; i++) {
            double offset = rays <= 1 ? 0.0D : Mth.lerp((double) i / (rays - 1), -spreadDegrees, spreadDegrees);
            Vec3 rotated = rotateAroundRightPlane(forward, right, Math.toRadians(offset));
            SkillVisualEffects.playLine(level, SkillVisualEffects.SPIRIT_GUNNER_MUZZLE_FAN,
                    origin, origin.add(rotated.scale(length)), 0.65D);
        }
    }

    public static void drawFallingRound(ServerLevel level, Vec3 center, double radius, int index) {
        double angle = index * 2.399963D;
        double distance = radius * (0.18D + (index % 5) * 0.18D);
        Vec3 impact = center.add(Math.cos(angle) * distance, 0.0D, Math.sin(angle) * distance);
        Vec3 start = impact.add((index % 2 == 0 ? 0.35D : -0.35D), 7.0D + (index % 3), (index % 3 - 1) * 0.35D);
        SkillVisualEffects.playLine(level, SkillVisualEffects.SPIRIT_GUNNER_FALLING_ROUND,
                start, impact.add(0.0D, 0.4D, 0.0D), Math.max(0.8D, radius * 0.22D));
    }

    public static void playStartrailField(ServerLevel level, Vec3 center, double radius) {
        SkillVisualEffects.play(level, SkillVisualEffects.SPIRIT_GUNNER_STARTRAIL_FIELD,
                center, radius, 0.88F, 0);
    }

    public static void playGrenadeBlast(ServerLevel level, Vec3 muzzle, Vec3 center, double radius) {
        drawBulletTrail(level, muzzle, center.add(0.0D, 0.35D, 0.0D));
        SkillVisualEffects.play(level, SkillVisualEffects.SPIRIT_GUNNER_GRENADE_BLAST,
                center.add(0.0D, 0.35D, 0.0D), radius, 1.12F, 0);
    }

    public static void playJudgmentArray(ServerLevel level, Vec3 center, double radius) {
        SkillVisualEffects.play(level, SkillVisualEffects.SPIRIT_GUNNER_JUDGMENT_ARRAY,
                center.add(0.0D, 0.55D, 0.0D), radius, 1.08F, 0);
    }

    public static void playPointBlankBlast(ServerLevel level, Vec3 center, double radius) {
        SkillVisualEffects.play(level, SkillVisualEffects.SPIRIT_GUNNER_POINT_BLANK_BLAST,
                center, radius, 1.0F, 0);
    }

    public static void playFirearmShot(ServerLevel level, Player caster, float volume, float pitch) {
        FirearmItem firearm = firearm(caster);
        boolean rifle = firearm != null && firearm.isAutomatic();
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                rifle ? FirearmSounds.SPIRIT_RIFLE_SHOT.get() : FirearmSounds.SPIRIT_PISTOL_SHOT.get(),
                SoundSource.PLAYERS, volume, pitch);
    }

    public static void playImpact(ServerLevel level, Vec3 center, float volume, float pitch) {
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.COPPER.hitSound().orElseThrow().value(), SoundSource.PLAYERS, volume, pitch);
    }

    public static void applyArmorBreak(LivingEntity target, int durationTicks, int amplifier) {
        RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.MINING_FATIGUE,
                durationTicks, Math.max(0, amplifier), false, false, true));
        RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                Math.max(30, durationTicks / 2), 0, false, false, true));
    }

    public static String format(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    public static Set<Integer> newHitSet() {
        return new HashSet<>();
    }

    private static Vec3 rotateYaw(Vec3 vec, double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return new Vec3(vec.x * cos - vec.z * sin, vec.y, vec.x * sin + vec.z * cos).normalize();
    }

    private static Vec3 aimedRight(Player player, Vec3 forward) {
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = forward.cross(up);
        if (right.lengthSqr() < 0.001D) {
            right = horizontalLook(player).cross(up);
        }
        return right.lengthSqr() < 0.001D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
    }

    private static Vec3 rotateAroundRightPlane(Vec3 forward, Vec3 right, double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return forward.scale(cos).add(right.scale(sin)).normalize();
    }

    private static double horizontalDistanceSqr(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return dx * dx + dz * dz;
    }

    private static double projectedDistance(Player caster, LivingEntity target, Vec3 direction) {
        Vec3 toTarget = target.position().subtract(caster.position());
        return toTarget.x * direction.x + toTarget.z * direction.z;
    }

    private static List<LivingEntity> limit(List<LivingEntity> targets, int maxTargets) {
        if (targets.size() <= maxTargets) {
            return targets;
        }
        return new ArrayList<>(targets.subList(0, maxTargets));
    }
}
