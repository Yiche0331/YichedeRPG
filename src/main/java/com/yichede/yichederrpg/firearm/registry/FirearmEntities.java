package com.yichede.yichederrpg.firearm.registry;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.firearm.entity.FirearmBulletEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.neoforged.neoforge.registries.DeferredHolder;

public final class FirearmEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, YiCheDeRPG.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<FirearmBulletEntity>> FIREARM_BULLET = ENTITY_TYPES.register("firearm_bullet",
            () -> EntityType.Builder.<FirearmBulletEntity>of(FirearmBulletEntity::new, MobCategory.MISC)
                    .sized(0.18F, 0.18F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "firearm_bullet"))));

    private FirearmEntities() {
    }
}
