package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Sends one compact visual event; the client builds each weapon signature from RPG particles. */
public final class RiftWeaponParticleEffects {
    private RiftWeaponParticleEffects() {
    }

    public static void play(LivingEntity target, int effectType, float scale) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 center = target.position().add(0.0D, Math.max(0.25D, target.getBbHeight() * 0.52D), 0.0D);
        double radius = Math.max(0.85D, target.getBbWidth() * 0.55D + 0.65D);
        SkillVisualEffects.play(level, SkillVisualEffects.RIFT_WEAPON_SIGNATURE, center, Vec3.ZERO,
                radius, Math.max(0.45F, scale), effectType);
    }
}
