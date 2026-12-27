package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SpellEntityHelper {

    private SpellEntityHelper() {
    }

    public static boolean isEndCrystal(Entity entity) {
        return entity instanceof EndCrystal;
    }

    public static boolean hurtEndCrystal(ServerLevel level, Player caster, Entity entity, float damage) {
        if (!(entity instanceof EndCrystal crystal) || !crystal.isAlive()) {
            return false;
        }
        return RpgDamageBridge.hurt(crystal, RpgDamageBridge.magic(level, caster), Math.max(1.0F, damage));
    }

    public static int hurtEndCrystals(ServerLevel level, Player caster, Vec3 center, double radius, float damage) {
        int hit = 0;
        AABB area = new AABB(center, center).inflate(radius);
        for (EndCrystal crystal : level.getEntitiesOfClass(EndCrystal.class, area, Entity::isAlive)) {
            if (crystal.distanceToSqr(center) > radius * radius) {
                continue;
            }
            if (hurtEndCrystal(level, caster, crystal, damage)) {
                hit++;
            }
        }
        return hit;
    }
}
