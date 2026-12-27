package com.yichede.yichederrpg.registry;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.entity.BandageProjectileEntity;
import com.yichede.yichederrpg.entity.AncientCaveLordEntity;
import com.yichede.yichederrpg.entity.BindingTrapEntity;
import com.yichede.yichederrpg.entity.BlizzardEffectEntity;
import com.yichede.yichederrpg.entity.FiveDomainGuardianEntity;
import com.yichede.yichederrpg.entity.FiveDomainPortalEntity;
import com.yichede.yichederrpg.entity.FrostBoltEntity;
import com.yichede.yichederrpg.entity.HubRaidBossEntity;
import com.yichede.yichederrpg.entity.HubRaidGuardEntity;
import com.yichede.yichederrpg.entity.MagicFireballEntity;
import com.yichede.yichederrpg.entity.ManaBoltEntity;
import com.yichede.yichederrpg.entity.MeteorEntity;
import com.yichede.yichederrpg.entity.MummyCaptainEntity;
import com.yichede.yichederrpg.entity.MummyEntity;
import com.yichede.yichederrpg.entity.NestCoreEntity;
import com.yichede.yichederrpg.entity.NestEliteEntity;
import com.yichede.yichederrpg.entity.NestRiftEntity;
import com.yichede.yichederrpg.entity.PesticideArrowEntity;
import com.yichede.yichederrpg.entity.RiftWeaponEffectEntity;
import com.yichede.yichederrpg.entity.WarriorSkillEffectEntity;
import com.yichede.yichederrpg.entity.WorldBossAvatarEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.neoforged.neoforge.registries.DeferredHolder;

public class ModEntities {
    
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, YiCheDeRPG.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<MummyEntity>> MUMMY = ENTITY_TYPES.register("mummy",
            () -> EntityType.Builder.of(MummyEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(8)
                    .build(key("mummy")));

    public static final DeferredHolder<EntityType<?>, EntityType<MummyCaptainEntity>> MUMMY_CAPTAIN = ENTITY_TYPES.register("mummy_captain",
            () -> EntityType.Builder.of(MummyCaptainEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.05F)
                    .eyeHeight(1.72F)
                    .clientTrackingRange(8)
                    .build(key("mummy_captain")));

    public static final DeferredHolder<EntityType<?>, EntityType<BandageProjectileEntity>> BANDAGE_PROJECTILE = ENTITY_TYPES.register("bandage_projectile",
            () -> EntityType.Builder.<BandageProjectileEntity>of(BandageProjectileEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build(key("bandage_projectile")));

    public static final DeferredHolder<EntityType<?>, EntityType<PesticideArrowEntity>> PESTICIDE_PROJECTILE = ENTITY_TYPES.register("pesticide_projectile",
            () -> EntityType.Builder.<PesticideArrowEntity>of(PesticideArrowEntity::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build(key("pesticide_projectile")));

    public static final DeferredHolder<EntityType<?>, EntityType<MagicFireballEntity>> MAGIC_FIREBALL = ENTITY_TYPES.register("magic_fireball",
            () -> EntityType.Builder.<MagicFireballEntity>of(MagicFireballEntity::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F)
                    .clientTrackingRange(6)
                    .updateInterval(2)
                    .build(key("magic_fireball")));

    public static final DeferredHolder<EntityType<?>, EntityType<FrostBoltEntity>> FROST_BOLT = ENTITY_TYPES.register("frost_bolt",
            () -> EntityType.Builder.<FrostBoltEntity>of(FrostBoltEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(6)
                    .updateInterval(2)
                    .build(key("frost_bolt")));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaBoltEntity>> MANA_BOLT = ENTITY_TYPES.register("mana_bolt",
            () -> EntityType.Builder.<ManaBoltEntity>of(ManaBoltEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(key("mana_bolt")));

    public static final DeferredHolder<EntityType<?>, EntityType<BindingTrapEntity>> BINDING_TRAP = ENTITY_TYPES.register("binding_trap_entity",
            () -> EntityType.Builder.<BindingTrapEntity>of(BindingTrapEntity::new, MobCategory.MISC)
                    .sized(0.9F, 0.18F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build(key("binding_trap_entity")));

    public static final DeferredHolder<EntityType<?>, EntityType<MeteorEntity>> METEOR = ENTITY_TYPES.register("meteor",
            () -> EntityType.Builder.<MeteorEntity>of(MeteorEntity::new, MobCategory.MISC)
                    .sized(1.2F, 1.2F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(key("meteor")));

    public static final DeferredHolder<EntityType<?>, EntityType<BlizzardEffectEntity>> BLIZZARD_EFFECT = ENTITY_TYPES.register("blizzard_effect",
            () -> EntityType.Builder.<BlizzardEffectEntity>of(BlizzardEffectEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .build(key("blizzard_effect")));

    public static final DeferredHolder<EntityType<?>, EntityType<WarriorSkillEffectEntity>> WARRIOR_SKILL_EFFECT = ENTITY_TYPES.register("warrior_skill_effect",
            () -> EntityType.Builder.<WarriorSkillEffectEntity>of(WarriorSkillEffectEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .build(key("warrior_skill_effect")));

    public static final DeferredHolder<EntityType<?>, EntityType<RiftWeaponEffectEntity>> RIFT_WEAPON_EFFECT = ENTITY_TYPES.register("rift_weapon_effect",
            () -> EntityType.Builder.<RiftWeaponEffectEntity>of(RiftWeaponEffectEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .build(key("rift_weapon_effect")));

    public static final DeferredHolder<EntityType<?>, EntityType<NestRiftEntity>> NEST_RIFT = ENTITY_TYPES.register("nest_rift",
            () -> EntityType.Builder.<NestRiftEntity>of(NestRiftEntity::new, MobCategory.MISC)
                    .sized(1.4F, 2.7F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build(key("nest_rift")));

    public static final DeferredHolder<EntityType<?>, EntityType<FiveDomainPortalEntity>> FIVE_DOMAIN_PORTAL = ENTITY_TYPES.register("five_domain_portal",
            () -> EntityType.Builder.<FiveDomainPortalEntity>of(FiveDomainPortalEntity::new, MobCategory.MISC)
                    .sized(1.6F, 3.0F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build(key("five_domain_portal")));

    public static final DeferredHolder<EntityType<?>, EntityType<NestCoreEntity>> NEST_CORE = ENTITY_TYPES.register("nest_core",
            () -> EntityType.Builder.<NestCoreEntity>of(NestCoreEntity::new, MobCategory.MISC)
                    .sized(1.3F, 2.1F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build(key("nest_core")));

    // Keep the legacy id so existing worlds can still load elites saved before variant-specific ids existed.
    public static final DeferredHolder<EntityType<?>, EntityType<NestEliteEntity>> NEST_ELITE =
            registerNestElite("nest_elite", NestEliteEntity.BRUTE);
    public static final DeferredHolder<EntityType<?>, EntityType<NestEliteEntity>> NEST_ELITE_BRUTE =
            registerNestElite("nest_elite_brute", NestEliteEntity.BRUTE);
    public static final DeferredHolder<EntityType<?>, EntityType<NestEliteEntity>> NEST_ELITE_VOID_CASTER =
            registerNestElite("nest_elite_void_caster", NestEliteEntity.VOID_CASTER);
    public static final DeferredHolder<EntityType<?>, EntityType<NestEliteEntity>> NEST_ELITE_STORM_HUNTER =
            registerNestElite("nest_elite_storm_hunter", NestEliteEntity.STORM_HUNTER);
    public static final DeferredHolder<EntityType<?>, EntityType<NestEliteEntity>> NEST_ELITE_FROST_GOLEM =
            registerNestElite("nest_elite_frost_golem", NestEliteEntity.FROST_GOLEM);

    public static final DeferredHolder<EntityType<?>, EntityType<FiveDomainGuardianEntity>> FIVE_DOMAIN_GUARDIAN = ENTITY_TYPES.register("five_domain_guardian",
            () -> EntityType.Builder.<FiveDomainGuardianEntity>of(FiveDomainGuardianEntity::new, MobCategory.MONSTER)
                    .sized(1.45F, 3.05F)
                    .eyeHeight(2.48F)
                    .clientTrackingRange(16)
                    .build(key("five_domain_guardian")));

    public static final DeferredHolder<EntityType<?>, EntityType<HubRaidBossEntity>> HUB_RAID_BOSS = ENTITY_TYPES.register("hub_raid_boss",
            () -> EntityType.Builder.<HubRaidBossEntity>of(HubRaidBossEntity::new, MobCategory.MONSTER)
                    .sized(1.35F, 3.15F)
                    .eyeHeight(2.62F)
                    .clientTrackingRange(18)
                    .build(key("hub_raid_boss")));

    public static final DeferredHolder<EntityType<?>, EntityType<AncientCaveLordEntity>> ANCIENT_CAVE_LORD = ENTITY_TYPES.register("ancient_cave_lord",
            () -> EntityType.Builder.<AncientCaveLordEntity>of(AncientCaveLordEntity::new, MobCategory.MONSTER)
                    .sized(0.86F, 2.65F)
                    .eyeHeight(2.28F)
                    .clientTrackingRange(18)
                    .build(key("ancient_cave_lord")));

    public static final DeferredHolder<EntityType<?>, EntityType<WorldBossAvatarEntity>> WORLD_BOSS_AVATAR = ENTITY_TYPES.register("world_boss_avatar",
            () -> EntityType.Builder.<WorldBossAvatarEntity>of(WorldBossAvatarEntity::new, MobCategory.MONSTER)
                    .sized(1.08F, 3.25F)
                    .eyeHeight(2.72F)
                    .clientTrackingRange(20)
                    .build(key("world_boss_avatar")));

    public static final DeferredHolder<EntityType<?>, EntityType<HubRaidGuardEntity>> HUB_RAID_GUARD = ENTITY_TYPES.register("hub_raid_guard",
            () -> EntityType.Builder.<HubRaidGuardEntity>of(HubRaidGuardEntity::new, MobCategory.CREATURE)
                    .sized(0.62F, 1.95F)
                    .eyeHeight(1.68F)
                    .clientTrackingRange(14)
                    .build(key("hub_raid_guard")));

    private static DeferredHolder<EntityType<?>, EntityType<NestEliteEntity>> registerNestElite(String id, int variant) {
        return ENTITY_TYPES.register(id,
                () -> EntityType.Builder.<NestEliteEntity>of(
                                (type, level) -> new NestEliteEntity(type, level, variant),
                                MobCategory.MONSTER)
                        .sized(0.9F, 2.35F)
                        .eyeHeight(1.95F)
                        .clientTrackingRange(12)
                        .build(key(id)));
    }

    public static EntityType<NestEliteEntity> nestEliteType(int variant) {
        return switch (variant) {
            case NestEliteEntity.VOID_CASTER -> NEST_ELITE_VOID_CASTER.get();
            case NestEliteEntity.STORM_HUNTER -> NEST_ELITE_STORM_HUNTER.get();
            case NestEliteEntity.FROST_GOLEM -> NEST_ELITE_FROST_GOLEM.get();
            default -> NEST_ELITE_BRUTE.get();
        };
    }

    private static ResourceKey<EntityType<?>> key(String path) {
        return ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, path));
    }

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(MUMMY.get(), MummyEntity.createAttributes().build());
        event.put(MUMMY_CAPTAIN.get(), MummyCaptainEntity.createAttributes().build());
        event.put(NEST_ELITE.get(), NestEliteEntity.createAttributes().build());
        event.put(NEST_ELITE_BRUTE.get(), NestEliteEntity.createAttributes().build());
        event.put(NEST_ELITE_VOID_CASTER.get(), NestEliteEntity.createAttributes().build());
        event.put(NEST_ELITE_STORM_HUNTER.get(), NestEliteEntity.createAttributes().build());
        event.put(NEST_ELITE_FROST_GOLEM.get(), NestEliteEntity.createAttributes().build());
        event.put(FIVE_DOMAIN_GUARDIAN.get(), FiveDomainGuardianEntity.createAttributes().build());
        event.put(HUB_RAID_BOSS.get(), HubRaidBossEntity.createAttributes().build());
        event.put(ANCIENT_CAVE_LORD.get(), AncientCaveLordEntity.createAttributes().build());
        event.put(WORLD_BOSS_AVATAR.get(), WorldBossAvatarEntity.createAttributes().build());
        event.put(HUB_RAID_GUARD.get(), HubRaidGuardEntity.createAttributes().build());
    }
    
    // NPC 實體將在後續添加
    // public static final Supplier<EntityType<QuestNPC>> QUEST_NPC = ...
    // public static final Supplier<EntityType<BlacksmithNPC>> BLACKSMITH_NPC = ...
}

