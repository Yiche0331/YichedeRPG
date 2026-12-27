package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.entity.WarriorSkillEffectEntity;
import com.yichede.yichederrpg.equipment.EquipmentSetHelper;
import com.yichede.yichederrpg.equipment.RiftGuardianWeaponHelper;
import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import com.yichede.yichederrpg.gm.RpgGmTestMode;
import com.yichede.yichederrpg.skill.SkillCastContext;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.SpellDamage;
import java.util.Locale;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class WarriorSkillHelper {
    private WarriorSkillHelper() {
    }

    static boolean hasUsableMeleeWeapon(Player player) {
        if (RpgGmTestMode.isEnabled(player)) {
            return true;
        }
        return isUsableMeleeWeapon(player, EquippedWeaponHelper.getPrimaryWeapon(player));
    }

    static boolean isUsableMeleeWeapon(Player player, ItemStack stack) {
        if (RpgGmTestMode.isEnabled(player)) {
            return true;
        }
        return !stack.isEmpty()
                && !ItemDurabilityHandler.isBroken(stack)
                && EquipmentSetHelper.canUse(player, stack)
                && (stack.is(ItemTags.SWORDS)
                        || stack.is(ItemTags.SPEARS)
                        || stack.is(ItemTags.AXES)
                        || stack.getItem() instanceof MaceItem
                        || stack.getItem() instanceof TridentItem
                        || RiftGuardianWeaponHelper.isAssassinDagger(stack));
    }

    static double physicalAttack(Player player) {
        return SkillCastContext.create(player, 1)
                .map(SkillCastContext::physicalAttack)
                .orElse(0.0D);
    }

    static float physicalDamage(Player player, int flatDamage, double attackScale) {
        return (float) Math.max(1.0D, flatDamage + physicalAttack(player) * attackScale);
    }

    static boolean damage(ServerLevel level, Player player, LivingEntity target, float damage) {
        return SpellDamage.physical(level, player, target, damage);
    }

    static Vec3 horizontalLook(Player player) {
        Vec3 look = player.getViewVector(1.0F);
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        if (horizontal.lengthSqr() < 0.0001D) {
            return new Vec3(0.0D, 0.0D, 1.0D);
        }
        return horizontal.normalize();
    }

    static AABB boxAround(Vec3 center, double radius, double height) {
        return new AABB(center, center).inflate(radius, height, radius);
    }

    static double horizontalDistance(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    static void drawSlashArc(ServerLevel level, Vec3 center, Vec3 direction, double radius,
                             ParticleOptions particle, int points) {
        SkillVisualEffects.play(level, SkillVisualEffects.GENERIC_SWEEP_HIT,
                center.add(direction.normalize().scale(radius)), Math.max(0.8D, radius), Math.max(1.0F, points / 3.0F), 0);
    }

    static void drawGroundLine(ServerLevel level, Vec3 start, Vec3 direction, double length, int points) {
        SkillVisualEffects.playLine(level, SkillVisualEffects.WARRIOR_LINE, start, start.add(direction.scale(length)), length);
    }

    static Vec3 targetCenter(SpellTargeting.SpellHit hit) {
        LivingEntity target = hit.target();
        if (target != null && target.isAlive()) {
            return target.position();
        }
        return hit.location();
    }

    static void spawnEffect(ServerLevel level, Vec3 pos, int effectType, Vec3 direction, float scale, int lifetimeTicks) {
        WarriorSkillEffectEntity effect = new WarriorSkillEffectEntity(
                level,
                pos,
                effectType,
                yawFromDirection(direction),
                scale,
                lifetimeTicks
        );
        level.addFreshEntity(effect);
    }

    static float yawFromDirection(Vec3 direction) {
        Vec3 horizontal = new Vec3(direction.x, 0.0D, direction.z);
        if (horizontal.lengthSqr() < 0.0001D) {
            return 0.0F;
        }
        horizontal = horizontal.normalize();
        return (float) (Math.toDegrees(Math.atan2(horizontal.z, horizontal.x)) - 90.0D);
    }

    static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
