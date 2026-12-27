package com.yichede.yichederrpg.registry;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, YiCheDeRPG.MOD_ID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_SPARK =
            PARTICLE_TYPES.register("rpg_spark", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_ICE_SHARD =
            PARTICLE_TYPES.register("rpg_ice_shard", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_VOID_MOTE =
            PARTICLE_TYPES.register("rpg_void_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_EMBER =
            PARTICLE_TYPES.register("rpg_ember", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_SMOKE_WISP =
            PARTICLE_TYPES.register("rpg_smoke_wisp", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_SNOW_WISP =
            PARTICLE_TYPES.register("rpg_snow_wisp", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_LIGHTNING_SPARK =
            PARTICLE_TYPES.register("rpg_lightning_spark", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_EARTH_CHIP =
            PARTICLE_TYPES.register("rpg_earth_chip", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_HEAL_MOTE =
            PARTICLE_TYPES.register("rpg_heal_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_POISON_MOTE =
            PARTICLE_TYPES.register("rpg_poison_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_ARCANE_MOTE =
            PARTICLE_TYPES.register("rpg_arcane_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_WATER_DROP =
            PARTICLE_TYPES.register("rpg_water_drop", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_STEAM_WISP =
            PARTICLE_TYPES.register("rpg_steam_wisp", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_BLOOD_MOTE =
            PARTICLE_TYPES.register("rpg_blood_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_HOLY_MOTE =
            PARTICLE_TYPES.register("rpg_holy_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_WIND_SLIVER =
            PARTICLE_TYPES.register("rpg_wind_sliver", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_METAL_SPARK =
            PARTICLE_TYPES.register("rpg_metal_spark", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_LEAF_MOTE =
            PARTICLE_TYPES.register("rpg_leaf_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_RUNE_GLYPH =
            PARTICLE_TYPES.register("rpg_rune_glyph", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_SHOCKWAVE_RING =
            PARTICLE_TYPES.register("rpg_shockwave_ring", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_SAND_DUST =
            PARTICLE_TYPES.register("rpg_sand_dust", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_ASH_FLAKE =
            PARTICLE_TYPES.register("rpg_ash_flake", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_STAR_MOTE =
            PARTICLE_TYPES.register("rpg_star_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_MOON_MOTE =
            PARTICLE_TYPES.register("rpg_moon_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_SUN_FLARE =
            PARTICLE_TYPES.register("rpg_sun_flare", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_SPIRIT_MOTE =
            PARTICLE_TYPES.register("rpg_spirit_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_QI_STREAM =
            PARTICLE_TYPES.register("rpg_qi_stream", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_SWORD_GLINT =
            PARTICLE_TYPES.register("rpg_sword_glint", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_BULLET_SPARK =
            PARTICLE_TYPES.register("rpg_bullet_spark", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_LAVA_SPARK =
            PARTICLE_TYPES.register("rpg_lava_spark", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_FROST_MIST =
            PARTICLE_TYPES.register("rpg_frost_mist", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_SHADOW_WISP =
            PARTICLE_TYPES.register("rpg_shadow_wisp", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_CRYSTAL_SHARD =
            PARTICLE_TYPES.register("rpg_crystal_shard", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_PETAL_MOTE =
            PARTICLE_TYPES.register("rpg_petal_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_BARRIER_SHARD =
            PARTICLE_TYPES.register("rpg_barrier_shard", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_CURSE_MOTE =
            PARTICLE_TYPES.register("rpg_curse_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_GOLDEN_SPARK =
            PARTICLE_TYPES.register("rpg_golden_spark", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_SPATIAL_RIFT =
            PARTICLE_TYPES.register("rpg_spatial_rift", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_IMPACT_DUST =
            PARTICLE_TYPES.register("rpg_impact_dust", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_BUBBLE_MOTE =
            PARTICLE_TYPES.register("rpg_bubble_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_MANA_SPARK =
            PARTICLE_TYPES.register("rpg_mana_spark", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_SONIC_RING =
            PARTICLE_TYPES.register("rpg_sonic_ring", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_KNIFE_FLASH =
            PARTICLE_TYPES.register("rpg_knife_flash", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_ARROW_TRAIL =
            PARTICLE_TYPES.register("rpg_arrow_trail", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_GUARD_SPARK =
            PARTICLE_TYPES.register("rpg_guard_spark", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_HEAVY_SLASH =
            PARTICLE_TYPES.register("rpg_heavy_slash", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_LIGHT_SLASH =
            PARTICLE_TYPES.register("rpg_light_slash", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_TOTEM_GLOW =
            PARTICLE_TYPES.register("rpg_totem_glow", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_LUCK_STAR =
            PARTICLE_TYPES.register("rpg_luck_star", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_SPIRIT_VEIN =
            PARTICLE_TYPES.register("rpg_spirit_vein", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_ALCHEMY_BUBBLE =
            PARTICLE_TYPES.register("rpg_alchemy_bubble", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_TALISMAN_GLYPH =
            PARTICLE_TYPES.register("rpg_talisman_glyph", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_PORTAL_SHARD =
            PARTICLE_TYPES.register("rpg_portal_shard", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_CHAIN_LINK =
            PARTICLE_TYPES.register("rpg_chain_link", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_SOUL_FLAME =
            PARTICLE_TYPES.register("rpg_soul_flame", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_SPORE_MOTE =
            PARTICLE_TYPES.register("rpg_spore_mote", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_BONE_SHARD =
            PARTICLE_TYPES.register("rpg_bone_shard", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_WEB_THREAD =
            PARTICLE_TYPES.register("rpg_web_thread", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_DRAGON_FLAME =
            PARTICLE_TYPES.register("rpg_dragon_flame", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_DRAGON_SCALE =
            PARTICLE_TYPES.register("rpg_dragon_scale", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_METEOR_TRAIL =
            PARTICLE_TYPES.register("rpg_meteor_trail", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_THUNDER_ARC =
            PARTICLE_TYPES.register("rpg_thunder_arc", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_ROCK_FRAGMENT =
            PARTICLE_TYPES.register("rpg_rock_fragment", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RPG_BLOOD_DROP =
            PARTICLE_TYPES.register("rpg_blood_drop", () -> new SimpleParticleType(false));

    private ModParticles() {
    }
}
