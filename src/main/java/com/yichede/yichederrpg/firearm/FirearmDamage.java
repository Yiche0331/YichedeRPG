package com.yichede.yichederrpg.firearm;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;

public final class FirearmDamage {
    public static final ResourceKey<DamageType> BULLET = ResourceKey.create(Registries.DAMAGE_TYPE,
            Identifier.fromNamespaceAndPath("yichederrpg", "firearm"));
    private FirearmDamage() {}

    public static DamageSource source(Entity projectile, Entity owner) {
        return projectile.damageSources().source(BULLET, projectile, owner);
    }
}
