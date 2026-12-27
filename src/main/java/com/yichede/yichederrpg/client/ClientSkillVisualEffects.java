package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.client.effect.ClientRpgEffects;
import com.yichede.yichederrpg.client.effect.PlayerSkillEffectRenderer;
import com.yichede.yichederrpg.client.particle.ClientParticleBudget;
import com.yichede.yichederrpg.effect.SkillEffectChoreography;
import com.yichede.yichederrpg.effect.RpgEffectManager;
import com.yichede.yichederrpg.entity.RiftWeaponEffectEntity;
import com.yichede.yichederrpg.network.packet.SkillVisualEffectPacket;
import com.yichede.yichederrpg.registry.ModParticles;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class ClientSkillVisualEffects {
    private static final List<ActiveEffect> ACTIVE = new ArrayList<>();
    private static ClientLevel world;

    private static void world(ClientLevel level) {
        if (world != level) { world = level; ACTIVE.clear(); }
        PlayerSkillEffectRenderer.world(level);
        ClientParticleBudget.world(level);
    }
    private static final DustParticleOptions MONSTER_WARNING =
            new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 1.0F, 0.08F, 0.03F) & 0xFFFFFF, 1.45F);
    private static final DustParticleOptions MONSTER_WARNING_EDGE =
            new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 1.0F, 0.26F, 0.04F) & 0xFFFFFF, 1.75F);
    private static final DustParticleOptions VOID_WARNING =
            new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.50F, 0.05F, 0.95F) & 0xFFFFFF, 1.35F);
    private static final DustParticleOptions STORM_WARNING =
            new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.20F, 0.75F, 1.0F) & 0xFFFFFF, 1.35F);
    private static final DustParticleOptions FROST_WARNING =
            new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.58F, 0.92F, 1.0F) & 0xFFFFFF, 1.35F);
    private static final DustParticleOptions GRAVITY_PURPLE =
            new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.58F, 0.14F, 0.96F) & 0xFFFFFF, 1.28F);
    private static final DustParticleOptions GRAVITY_CORE =
            new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.90F, 0.46F, 1.0F) & 0xFFFFFF, 1.62F);
    private static final DustParticleOptions SHADOW_LOTUS_PETAL =
            new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.58F, 0.06F, 0.86F) & 0xFFFFFF, 1.24F);
    private static final DustParticleOptions SHADOW_LOTUS_EDGE =
            new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.92F, 0.26F, 1.0F) & 0xFFFFFF, 1.05F);
    private static final DustParticleOptions SHADOW_LOTUS_CORE =
            new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.22F, 0.02F, 0.38F) & 0xFFFFFF, 1.48F);

    private ClientSkillVisualEffects() {
    }

    public static void handle(SkillVisualEffectPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        world(level);
        if (level == null || !SkillEffectChoreography.valid(packet)) {
            return;
        }

        if (packet.effectType() == SkillVisualEffects.FROZEN_BREAK) {
            removePersistentNear(SkillVisualEffects.FROZEN_SHELL, pos(packet), 1.25D);
            ClientRpgEffects.removeNear(level, RpgEffectManager.ICE_SHELL, pos(packet), 1.25D);
        }

        if (packet.effectType() == SkillVisualEffects.RIFT_WEAPON_SIGNATURE) {
            renderRiftWeaponSignature(level, packet);
            return;
        }

        if (PlayerSkillEffectRenderer.receive(level, packet)) return;

        if (renderCustomRpgParticleLayer(level, packet)) {
            return;
        }

        if (isPersistent(packet.effectType()) && packet.durationTicks() > 0) {
            renderPersistent(level, packet, 0);
            if (ACTIVE.size() >= SkillEffectChoreography.MAX_ACTIVE) ACTIVE.removeFirst();
            ACTIVE.add(new ActiveEffect(packet));
            return;
        }

        renderImmediate(level, packet);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        world(level);
        PlayerSkillEffectRenderer.tick(level);
        if (level == null || ACTIVE.isEmpty()) {
            ACTIVE.clear();
            return;
        }

        Iterator<ActiveEffect> iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            ActiveEffect effect = iterator.next();
            if (effect.age++ >= effect.packet.durationTicks()) {
                iterator.remove();
                continue;
            }
            renderPersistent(level, effect.packet, effect.age);
        }
    }

    private static boolean isPersistent(int effectType) {
        return effectType == SkillVisualEffects.BLIZZARD_FIELD
                || effectType == SkillVisualEffects.TORNADO_FIELD
                || effectType == SkillVisualEffects.THUNDER_FIELD
                || effectType == SkillVisualEffects.FROZEN_SHELL
                || effectType == SkillVisualEffects.MONSTER_BRUTE_AURA
                || effectType == SkillVisualEffects.MONSTER_VOID_AURA
                || effectType == SkillVisualEffects.MONSTER_STORM_AURA
                || effectType == SkillVisualEffects.MONSTER_FROST_AURA
                || effectType == SkillVisualEffects.MONSTER_BRUTE_WARNING
                || effectType == SkillVisualEffects.MONSTER_VOID_WARNING
                || effectType == SkillVisualEffects.MONSTER_STORM_WARNING
                || effectType == SkillVisualEffects.MONSTER_FROST_WARNING
                || effectType == SkillVisualEffects.GRAVITY_WELL
                || effectType == SkillVisualEffects.SHADOW_LOTUS
                || effectType == SkillVisualEffects.STAFF_MAGIC_CIRCLE
                || effectType == SkillVisualEffects.GALE_PIERCER_CYCLONE;
    }

    private static void removePersistentNear(int effectType, Vec3 pos, double radius) {
        double radiusSqr = radius * radius;
        ACTIVE.removeIf(effect -> effect.packet.effectType() == effectType && pos(effect.packet).distanceToSqr(pos) <= radiusSqr);
    }

    private static boolean renderCustomRpgParticleLayer(ClientLevel level, SkillVisualEffectPacket packet) {
        Vec3 pos = pos(packet);
        Vec3 target = target(packet);
        double radius = Math.max(0.6D, packet.radius());
        float scale = Math.max(1.0F, packet.scale());
        long seed = level.getRandom().nextLong();

        RpgLayer layer = rpgLayer(packet.effectType(), radius, scale, packet.durationTicks());
        if (layer == null) {
            return false;
        }
        ClientRpgEffects.playLocal(level, layer.effectId(), pos, target, layer.radius(), layer.scale(),
                layer.durationTicks(), seed);
        return true;
    }

    private static RpgLayer rpgLayer(int effectType, double radius, float scale, int durationTicks) {
        return switch (effectType) {
            case SkillVisualEffects.FIREBALL_CAST -> layer(RpgEffectManager.FIREBALL_CAST, radius, scale, 0);
            case SkillVisualEffects.FIREBALL_FIZZLE -> layer(RpgEffectManager.FIREBALL_FIZZLE, radius, scale, 0);
            case SkillVisualEffects.FIREBALL_EXPLODE -> layer(RpgEffectManager.FIREBALL_EXPLODE, radius, scale, 0);
            case SkillVisualEffects.FROST_CAST -> layer(RpgEffectManager.FROST_PROJECTILE, radius, scale, 0);
            case SkillVisualEffects.FROST_FIZZLE,
                 SkillVisualEffects.FROST_HIT,
                 SkillVisualEffects.FROZEN_BURST,
                 SkillVisualEffects.FROZEN_BREAK,
                 SkillVisualEffects.FROZEN_IMMUNE,
                 SkillVisualEffects.MONSTER_FROST_IMPACT ->
                    layer(RpgEffectManager.ICE_BURST, Math.max(1.0D, radius), scale, 0);
            case SkillVisualEffects.METEOR_CAST -> layer(RpgEffectManager.METEOR_CAST, radius, scale, 0);
            case SkillVisualEffects.METEOR_WARNING -> layer(RpgEffectManager.FIREBALL_CAST, radius, scale, 0);
            case SkillVisualEffects.METEOR_ENTRY -> layer(RpgEffectManager.METEOR_ENTRY, radius, scale, 0);
            case SkillVisualEffects.METEOR_RIFT -> layer(RpgEffectManager.RIFT_BEAM, 0.65D, 8.0F, 30);
            case SkillVisualEffects.METEOR_STEAM -> layer(RpgEffectManager.METEOR_STEAM, radius, scale, 0);
            case SkillVisualEffects.METEOR_IMPACT -> layer(RpgEffectManager.METEOR_IMPACT, radius, 1.0F, 0);
            case SkillVisualEffects.METEOR_IMPACT_DAMPENED -> layer(RpgEffectManager.METEOR_IMPACT, radius, 0.25F, 0);
            case SkillVisualEffects.BLIZZARD_CAST -> layer(RpgEffectManager.BLIZZARD_CAST, radius, scale, 0);
            case SkillVisualEffects.BLIZZARD_WARNING -> layer(RpgEffectManager.ICE_BURST, radius, scale, 0);
            case SkillVisualEffects.BLIZZARD_FIELD -> layer(RpgEffectManager.BLIZZARD_FIELD, radius, scale, durationTicks);
            case SkillVisualEffects.BLIZZARD_CHILL -> layer(RpgEffectManager.BLIZZARD_CHILL, radius, scale, 0);
            case SkillVisualEffects.TORNADO_SPAWN,
                 SkillVisualEffects.TORNADO_IMMUNE,
                 SkillVisualEffects.HUNTER_RETREAT_ROLL,
                 SkillVisualEffects.JUMP_SLASH_IMPACT,
                 SkillVisualEffects.WHIRLWIND_SLASH_RING,
                 SkillVisualEffects.FLIGHT_FLOW ->
                    layer(RpgEffectManager.WIND_SWIRL, radius, scale, 0);
            case SkillVisualEffects.CHARGE_TRAIL,
                 SkillVisualEffects.JUMP_SLASH_LEAP,
                 SkillVisualEffects.GALE_PIERCER ->
                    layer(RpgEffectManager.WIND_LINE, radius, scale, 0);
            case SkillVisualEffects.TORNADO_FIELD -> layer(RpgEffectManager.WIND_SWIRL, radius, scale, durationTicks);
            case SkillVisualEffects.LIGHTNING_CAST,
                 SkillVisualEffects.LIGHTNING_ARC,
                 SkillVisualEffects.THUNDER_CAST,
                 SkillVisualEffects.THUNDER_CHAIN_ARC,
                 SkillVisualEffects.HUNTER_CHARGED_SHOT_TRAIL,
                 SkillVisualEffects.OVERCHARGED_SHOT_RELEASE ->
                    layer(RpgEffectManager.LIGHTNING_LINE, radius, scale, 0);
            case SkillVisualEffects.LIGHTNING_WARNING,
                 SkillVisualEffects.THUNDER_WARNING ->
                    layer(RpgEffectManager.LIGHTNING_BURST, Math.max(1.0D, radius), scale, 0);
            case SkillVisualEffects.LIGHTNING_STRIKE,
                 SkillVisualEffects.THUNDER_HIT,
                 SkillVisualEffects.THUNDER_CHAIN_HIT,
                 SkillVisualEffects.HUNTER_CHARGED_SHOT_CHARGE,
                 SkillVisualEffects.HUNTER_CHARGED_SHOT_HIT,
                 SkillVisualEffects.MONSTER_STORM_IMPACT,
                 SkillVisualEffects.ALCHEMY_TRIBULATION_STRIKE ->
                    layer(RpgEffectManager.LIGHTNING_BURST, radius, scale, 0);
            case SkillVisualEffects.THUNDER_FIELD -> layer(RpgEffectManager.LIGHTNING_FIELD, radius, scale, durationTicks);
            case SkillVisualEffects.NOVICE_GROUND_STOMP,
                 SkillVisualEffects.NOVICE_STONE_THROW_HIT,
                 SkillVisualEffects.SUNDER_HIT,
                 SkillVisualEffects.MIGHTY_STRIKE_IMPACT,
                 SkillVisualEffects.MONSTER_BRUTE_IMPACT ->
                    layer(RpgEffectManager.EARTH_RUPTURE, radius, scale, 0);
            case SkillVisualEffects.WARRIOR_LINE,
                 SkillVisualEffects.GROUND_CLEAVE_IMPACT,
                 SkillVisualEffects.TITAN_BREAKER ->
                    layer(RpgEffectManager.EARTH_LINE, radius, scale, 0);
            case SkillVisualEffects.FROZEN_SHELL,
                 SkillVisualEffects.MONSTER_FROST_AURA,
                 SkillVisualEffects.MONSTER_FROST_WARNING,
                 SkillVisualEffects.FROST_AURA ->
                    layer(RpgEffectManager.ICE_SHELL, radius, scale, durationTicks);
            case SkillVisualEffects.GENERIC_SWEEP_HIT,
                 SkillVisualEffects.BLADE_STORM_HIT,
                 SkillVisualEffects.NOVICE_COURAGE_SLASH,
                 SkillVisualEffects.SWORD_FLIGHT_CAST,
                 SkillVisualEffects.SONIC_HIT,
                 SkillVisualEffects.GENERIC_CRIT_HIT,
                 SkillVisualEffects.GENERIC_DAMAGE_HIT,
                 SkillVisualEffects.HUNTER_ARROW_RAIN,
                 SkillVisualEffects.ARMOR_BREAK,
                 SkillVisualEffects.BATTLE_CRY,
                 SkillVisualEffects.BERSERK_SURGE,
                 SkillVisualEffects.COMBO_MASTER_STACK,
                 SkillVisualEffects.PIERCING_SHOT_TRIGGER,
                 SkillVisualEffects.RADIANT_SWORD_DOMAIN,
                 SkillVisualEffects.BLEEDING_CUT_WOUND,
                 SkillVisualEffects.EXECUTE_SLASH_FINISHER ->
                    layer(RpgEffectManager.SLASH_LIGHT, Math.max(0.75D, radius), scale, 0);
            case SkillVisualEffects.HEAVEN_SPLITTER ->
                    layer(RpgEffectManager.SLASH_LINE, Math.max(0.75D, radius), scale, 0);
            case SkillVisualEffects.GENERIC_SMOKE_HIT,
                 SkillVisualEffects.GENERIC_CLOUD_SELF,
                 SkillVisualEffects.SMOKE_BOMB,
                 SkillVisualEffects.MUMMY_CAPTAIN_BANDAGE_THROW,
                 SkillVisualEffects.MUMMY_CAPTAIN_BANDAGE_HIT,
                 SkillVisualEffects.ALCHEMY_TRIBULATION_FAIL ->
                    layer(RpgEffectManager.SMOKE_CLOUD, radius, scale, 0);
            case SkillVisualEffects.EXPLOSIVE_IMPACT,
                 SkillVisualEffects.MONSTER_ENRAGE,
                 SkillVisualEffects.SPIRIT_GUNNER_GRENADE_BLAST,
                 SkillVisualEffects.SPIRIT_GUNNER_POINT_BLANK_BLAST,
                 SkillVisualEffects.BERSERKER_SOUL_SURGE ->
                    layer(RpgEffectManager.FIREBALL_EXPLODE, radius, scale, 0);
            case SkillVisualEffects.GENERIC_SOUL_HIT,
                 SkillVisualEffects.MONSTER_DEATH,
                 SkillVisualEffects.EXECUTION_MARK ->
                    layer(RpgEffectManager.SOUL_BURST, radius, scale, 0);
            case SkillVisualEffects.GENERIC_HEAL,
                 SkillVisualEffects.GENERIC_TOTEM_SELF,
                 SkillVisualEffects.ALCHEMY_TRIBULATION_SUCCESS,
                 SkillVisualEffects.GENERIC_HOLY_HIT,
                 SkillVisualEffects.HEALTH_REGEN_TICK,
                 SkillVisualEffects.HEAL_PULSE ->
                    layer(RpgEffectManager.HEAL_BLOOM, radius, scale, 0);
            case SkillVisualEffects.GENERIC_GUARD_SELF,
                 SkillVisualEffects.THORNS_REFLECT,
                 SkillVisualEffects.GUARDIAN_OATH,
                 SkillVisualEffects.MANA_BARRIER,
                 SkillVisualEffects.IRONWALL_STANCE_AURA ->
                    layer(RpgEffectManager.GUARD_AURA, radius, scale, 50);
            case SkillVisualEffects.MANA_SHIELD_ABSORB ->
                    layer(RpgEffectManager.GUARD_AURA, radius, scale, 18);
            case SkillVisualEffects.ASSASSIN_MARK,
                 SkillVisualEffects.SHADOW_STEP,
                 SkillVisualEffects.MONSTER_VOID_IMPACT,
                 SkillVisualEffects.MONSTER_SPAWN,
                 SkillVisualEffects.NIGHTFALL_EXECUTION ->
                    layer(RpgEffectManager.SHADOW_BURST, radius, scale, 0);
            case SkillVisualEffects.MUMMY_POISON_HIT,
                 SkillVisualEffects.POISON_TOUCH_VENOM ->
                    layer(RpgEffectManager.POISON_BURST, radius, scale, 0);
            case SkillVisualEffects.MANA_DRAIN,
                 SkillVisualEffects.MANA_BOLT_HIT,
                  SkillVisualEffects.TRACKING_SHOT_LOCK,
                  SkillVisualEffects.GENERIC_ENCHANT_HIT,
                  SkillVisualEffects.BATTLE_FOCUS_STACK,
                  SkillVisualEffects.SPIRIT_ROUND_EMPOWER ->
                    layer(RpgEffectManager.MANA_BURST, radius, scale, 0);
            case SkillVisualEffects.MANA_BOLT_TRAIL,
                 SkillVisualEffects.TRACKING_SHOT_TRAIL,
                 SkillVisualEffects.NOVICE_STONE_THROW_TRAIL,
                 SkillVisualEffects.SPIRIT_GUNNER_BULLET_TRAIL,
                 SkillVisualEffects.SPIRIT_GUNNER_RICOCHET_TRAIL,
                 SkillVisualEffects.PRECISION_SHOT_TRIGGER,
                 SkillVisualEffects.LIFE_STEAL_DRAIN ->
                    layer(RpgEffectManager.MANA_TRAIL, radius, scale, 0);
            case SkillVisualEffects.SPIRIT_GUNNER_MUZZLE_FAN ->
                    layer(RpgEffectManager.SPIRIT_BULLET_LINE, radius, scale, 0);
            case SkillVisualEffects.SPIRIT_GUNNER_FALLING_ROUND ->
                    layer(RpgEffectManager.SPIRIT_FALLING_ROUND, radius, scale, 0);
            case SkillVisualEffects.ALCHEMY_TRIBULATION_WARNING,
                 SkillVisualEffects.ALCHEMY_TRIBULATION_SCATTER,
                 SkillVisualEffects.ALCHEMY_FURNACE_DAMAGE,
                 SkillVisualEffects.HUNTER_BINDING_TRAP,
                 SkillVisualEffects.SPIRIT_GUNNER_STARTRAIL_FIELD,
                 SkillVisualEffects.SPIRIT_GUNNER_BULLET_HIT,
                 SkillVisualEffects.SPIRIT_GUNNER_JUDGMENT_ARRAY,
                 SkillVisualEffects.STEADY_GRIP_STABILIZE,
                 SkillVisualEffects.OVERCHARGED_SHOT_READY ->
                    layer(RpgEffectManager.ARCANE_BURST, radius, scale, 0);
            case SkillVisualEffects.FALCON_FOCUS ->
                    layer(RpgEffectManager.WIND_SWIRL, radius, scale, 0);
            case SkillVisualEffects.STORM_ARROW_VOLLEY ->
                    layer(RpgEffectManager.LIGHTNING_LINE, radius, scale, 0);
            case SkillVisualEffects.MONSTER_BRUTE_AURA,
                 SkillVisualEffects.MONSTER_BRUTE_WARNING ->
                    layer(RpgEffectManager.EARTH_RUPTURE, radius, scale, durationTicks);
            case SkillVisualEffects.MONSTER_VOID_AURA,
                 SkillVisualEffects.MONSTER_VOID_WARNING ->
                    layer(RpgEffectManager.SHADOW_BURST, radius, scale, durationTicks);
            case SkillVisualEffects.MONSTER_STORM_AURA,
                 SkillVisualEffects.MONSTER_STORM_WARNING ->
                    layer(RpgEffectManager.LIGHTNING_FIELD, radius, scale, durationTicks);
            case SkillVisualEffects.DUNGEON_EVENT_MARKER -> layer(RpgEffectManager.RIFT_BEAM, 0.9D, 18.0F, 90);
            case SkillVisualEffects.ELEMENT_WINGS_WIND_CAST -> layer(RpgEffectManager.ELEMENT_WINGS_WIND, radius, scale, 0);
            case SkillVisualEffects.ELEMENT_WINGS_SPIRIT_CAST -> layer(RpgEffectManager.ELEMENT_WINGS_SPIRIT, radius, scale, 0);
            case SkillVisualEffects.ELEMENT_WINGS_SHADOW_CAST -> layer(RpgEffectManager.ELEMENT_WINGS_SHADOW, radius, scale, 0);
            default -> null;
        };
    }

    private static RpgLayer layer(String effectId, double radius, float scale, int durationTicks) {
        return new RpgLayer(effectId, radius, scale, durationTicks);
    }

    private static void renderImmediate(ClientLevel level, SkillVisualEffectPacket packet) {
        Vec3 pos = pos(packet);
        Vec3 target = target(packet);
        double radius = packet.radius();
        switch (packet.effectType()) {
            case SkillVisualEffects.FIREBALL_CAST -> {
                burst(level, ParticleTypes.FLAME, pos, 5, 0.18D, 0.22D, 0.18D, 0.025D);
                burst(level, ParticleTypes.SMOKE, target, 2, 0.10D, 0.10D, 0.10D, 0.006D);
            }
            case SkillVisualEffects.FIREBALL_FIZZLE -> {
                burst(level, ParticleTypes.SMOKE, pos, 4, 0.12D, 0.12D, 0.12D, 0.012D);
                burst(level, ParticleTypes.BUBBLE, pos, 6, 0.16D, 0.16D, 0.16D, 0.025D);
            }
            case SkillVisualEffects.FIREBALL_EXPLODE -> {
                burst(level, ParticleTypes.EXPLOSION, pos, 1, 0.18D, 0.18D, 0.18D, 0.0D);
                burst(level, ParticleTypes.FLAME, pos, 8, radius * 0.22D, radius * 0.14D, radius * 0.22D, 0.045D);
                burst(level, ParticleTypes.LAVA, pos, 2, radius * 0.14D, 0.12D, radius * 0.14D, 0.0D);
            }
            case SkillVisualEffects.FROST_CAST -> {
                burst(level, ParticleTypes.SNOWFLAKE, pos, 26, 0.32D, 0.42D, 0.32D, 0.05D);
                burst(level, ParticleTypes.CLOUD, target, 8, 0.12D, 0.12D, 0.12D, 0.01D);
            }
            case SkillVisualEffects.FROST_FIZZLE -> {
                burst(level, ParticleTypes.BUBBLE, pos, 22, 0.18D, 0.18D, 0.18D, 0.04D);
                burst(level, ParticleTypes.SNOWFLAKE, pos, 10, 0.16D, 0.16D, 0.16D, 0.02D);
            }
            case SkillVisualEffects.FROST_HIT -> {
                burst(level, block(Blocks.PACKED_ICE), pos, 18, 0.35D, 0.25D, 0.35D, 0.04D);
                burst(level, ParticleTypes.SNOWFLAKE, pos, 22, 0.45D, 0.30D, 0.45D, 0.05D);
            }
            case SkillVisualEffects.METEOR_CAST -> {
                burst(level, ParticleTypes.FLAME, pos, 7, 0.22D, 0.30D, 0.22D, 0.045D);
                burst(level, ParticleTypes.LAVA, pos, 1, 0.16D, 0.20D, 0.16D, 0.0D);
                renderMeteorWarning(level, target, radius);
            }
            case SkillVisualEffects.METEOR_WARNING -> renderMeteorWarning(level, pos, radius);
            case SkillVisualEffects.METEOR_ENTRY -> renderMeteorEntry(level, pos, target, radius);
            case SkillVisualEffects.METEOR_RIFT -> {
                burst(level, ParticleTypes.PORTAL, pos, 10, 0.30D, 0.12D, 0.30D, 0.08D);
                burst(level, ParticleTypes.FLAME, pos.add(0.0D, -0.15D, 0.0D), 4, 0.24D, 0.08D, 0.24D, 0.025D);
            }
            case SkillVisualEffects.METEOR_STEAM -> {
                burst(level, ParticleTypes.CLOUD, pos, 8, radius * 0.14D, 0.35D, radius * 0.14D, 0.035D);
                burst(level, ParticleTypes.SMOKE, pos, 5, radius * 0.12D, 0.28D, radius * 0.12D, 0.025D);
            }
            case SkillVisualEffects.METEOR_IMPACT, SkillVisualEffects.METEOR_IMPACT_DAMPENED ->
                    renderMeteorImpact(level, pos, radius, packet.effectType() == SkillVisualEffects.METEOR_IMPACT);
            case SkillVisualEffects.BLIZZARD_CAST -> {
                burst(level, ParticleTypes.SNOWFLAKE, pos, 7, 0.22D, 0.30D, 0.22D, 0.04D);
                burst(level, ParticleTypes.END_ROD, pos.add(0.0D, 0.1D, 0.0D), 2, 0.14D, 0.16D, 0.14D, 0.008D);
            }
            case SkillVisualEffects.BLIZZARD_WARNING -> renderBlizzardWarning(level, pos, radius);
            case SkillVisualEffects.BLIZZARD_CHILL ->
                    burst(level, ParticleTypes.SNOWFLAKE, pos, 3, radius * 0.30D, packet.scale() * 0.18D, radius * 0.30D, 0.025D);
            case SkillVisualEffects.TORNADO_SPAWN -> {
                burst(level, ParticleTypes.CLOUD, pos.add(0.0D, 0.4D, 0.0D), 48, 1.2D, 0.25D, 1.2D, 0.08D);
                burst(level, ParticleTypes.SWEEP_ATTACK, pos.add(0.0D, 0.9D, 0.0D), 8, 1.1D, 0.35D, 1.1D, 0.0D);
            }
            case SkillVisualEffects.TORNADO_IMMUNE ->
                    burst(level, ParticleTypes.CLOUD, pos, 5, radius * 0.45D, packet.scale() * 0.18D, radius * 0.45D, 0.03D);
            case SkillVisualEffects.LIGHTNING_CAST -> {
                burst(level, ParticleTypes.ELECTRIC_SPARK, pos, 36, 0.38D, 0.55D, 0.38D, 0.10D);
                burst(level, ParticleTypes.END_ROD, pos.add(0.0D, 0.2D, 0.0D), 10, 0.25D, 0.35D, 0.25D, 0.02D);
                line(level, ParticleTypes.ELECTRIC_SPARK, pos, target, 0.35D, 2, 0.05D, 0.02D);
            }
            case SkillVisualEffects.LIGHTNING_WARNING -> renderLightningWarning(level, pos);
            case SkillVisualEffects.LIGHTNING_STRIKE -> {
                burst(level, ParticleTypes.ELECTRIC_SPARK, pos, 70, 0.75D, 0.65D, 0.75D, 0.18D);
                burst(level, ParticleTypes.END_ROD, pos.add(0.0D, 0.2D, 0.0D), 18, 0.35D, 0.35D, 0.35D, 0.04D);
            }
            case SkillVisualEffects.LIGHTNING_ARC ->
                    line(level, ParticleTypes.ELECTRIC_SPARK, pos, target, 0.35D, 2, 0.05D, 0.02D);
            case SkillVisualEffects.THUNDER_CAST -> {
                burst(level, ParticleTypes.ELECTRIC_SPARK, pos, 42, 0.35D, 0.50D, 0.35D, 0.12D);
                line(level, ParticleTypes.ELECTRIC_SPARK, pos, target, 0.32D, 2, 0.035D, 0.02D);
            }
            case SkillVisualEffects.THUNDER_WARNING -> renderThunderWarning(level, pos, radius);
            case SkillVisualEffects.THUNDER_HIT ->
                    burst(level, ParticleTypes.ELECTRIC_SPARK, pos, 16, radius * 0.45D, packet.scale() * 0.25D, radius * 0.45D, 0.10D);
            case SkillVisualEffects.EARTH_WARNING -> renderEarthWarning(level, pos, radius);
            case SkillVisualEffects.EARTH_BURST -> renderEarthBurst(level, pos, radius);
            case SkillVisualEffects.EARTH_IMMUNE ->
                    burst(level, block(Blocks.STONE), pos, 12, radius * 0.45D, 0.18D, radius * 0.45D, 0.04D);
            case SkillVisualEffects.FROZEN_BURST -> {
                burst(level, block(Blocks.BLUE_ICE), pos, 36, radius * 0.55D, packet.scale() * 0.42D, radius * 0.55D, 0.08D);
                burst(level, ParticleTypes.SNOWFLAKE, pos, 42, radius * 0.75D, packet.scale() * 0.45D, radius * 0.75D, 0.06D);
            }
            case SkillVisualEffects.FROZEN_BREAK -> {
                burst(level, block(Blocks.ICE), pos, 24, radius * 0.55D, packet.scale() * 0.35D, radius * 0.55D, 0.07D);
                burst(level, ParticleTypes.SNOWFLAKE, pos, 18, radius * 0.45D, packet.scale() * 0.25D, radius * 0.45D, 0.04D);
            }
            case SkillVisualEffects.FROZEN_IMMUNE -> {
                burst(level, block(Blocks.PACKED_ICE), pos, 18, radius * 0.45D, packet.scale() * 0.28D, radius * 0.45D, 0.04D);
                burst(level, ParticleTypes.SNOWFLAKE, pos, 16, radius * 0.55D, packet.scale() * 0.30D, radius * 0.55D, 0.03D);
            }
            case SkillVisualEffects.GENERIC_CRIT_HIT -> {
                burst(level, ParticleTypes.CRIT, pos, (int) (18 + packet.scale() * 4), radius * 0.35D, packet.scale() * 0.18D, radius * 0.35D, 0.09D);
                burst(level, ParticleTypes.DAMAGE_INDICATOR, pos.add(0.0D, 0.15D, 0.0D), 8, radius * 0.20D, 0.12D, radius * 0.20D, 0.02D);
            }
            case SkillVisualEffects.GENERIC_SWEEP_HIT -> {
                burst(level, ParticleTypes.SWEEP_ATTACK, pos, 2, radius * 0.25D, 0.12D, radius * 0.25D, 0.0D);
                burst(level, ParticleTypes.CRIT, pos, (int) (10 + packet.scale()), radius * 0.35D, packet.scale() * 0.16D, radius * 0.35D, 0.08D);
            }
            case SkillVisualEffects.GENERIC_DAMAGE_HIT ->
                    burst(level, ParticleTypes.DAMAGE_INDICATOR, pos, (int) (8 + packet.scale()), radius * 0.35D, packet.scale() * 0.20D, radius * 0.35D, 0.04D);
            case SkillVisualEffects.GENERIC_SMOKE_HIT ->
                    burst(level, ParticleTypes.SMOKE, pos, (int) (10 + packet.scale()), radius * 0.35D, packet.scale() * 0.16D, radius * 0.35D, 0.04D);
            case SkillVisualEffects.GENERIC_ENCHANT_HIT ->
                    burst(level, ParticleTypes.ENCHANT, pos, (int) (8 + packet.scale() * 2), radius * 0.30D, 0.12D, radius * 0.30D, 0.10D);
            case SkillVisualEffects.GENERIC_FIRE_HIT -> {
                int emberCount = Math.min(14, (int) (6 + packet.scale()));
                burst(level, ModParticles.RPG_EMBER.get(), pos, emberCount, radius * 0.28D, 0.20D, radius * 0.28D, 0.045D);
                burst(level, ParticleTypes.FLAME, pos.add(0.0D, 0.08D, 0.0D), 4, radius * 0.18D, 0.10D, radius * 0.18D, 0.025D);
            }
            case SkillVisualEffects.GENERIC_SOUL_HIT -> {
                burst(level, ParticleTypes.SOUL, pos, (int) (16 + packet.scale()), radius * 0.45D, packet.scale() * 0.24D, radius * 0.45D, 0.06D);
                burst(level, ParticleTypes.CRIT, pos.add(0.0D, 0.05D, 0.0D), 12, radius * 0.30D, 0.12D, radius * 0.30D, 0.08D);
            }
            case SkillVisualEffects.MIGHTY_STRIKE_IMPACT ->
                    renderMightyStrikeImpact(level, pos, target, radius, packet.scale());
            case SkillVisualEffects.HUNTER_ARROW_RAIN -> {
                burst(level, ParticleTypes.CRIT, pos, 34, radius * 0.55D, packet.scale() * 0.22D, radius * 0.55D, 0.12D);
                burst(level, ParticleTypes.END_ROD, pos.add(0.0D, 0.15D, 0.0D), 10, radius * 0.28D, 0.18D, radius * 0.28D, 0.03D);
            }
            case SkillVisualEffects.HUNTER_CHARGED_SHOT_TRAIL -> {
                line(level, ParticleTypes.ELECTRIC_SPARK, pos, target, 0.24D, 2, 0.03D, 0.015D);
                line(level, ParticleTypes.CRIT, pos, target, 0.50D, 1, 0.025D, 0.0D);
            }
            case SkillVisualEffects.HUNTER_CHARGED_SHOT_CHARGE -> {
                burst(level, ParticleTypes.ELECTRIC_SPARK, pos, 20, radius * 0.22D, packet.scale() * 0.18D, radius * 0.22D, 0.08D);
                burst(level, ParticleTypes.END_ROD, pos.add(0.0D, 0.05D, 0.0D), 12, radius * 0.16D, 0.14D, radius * 0.16D, 0.04D);
            }
            case SkillVisualEffects.HUNTER_CHARGED_SHOT_HIT -> {
                burst(level, ParticleTypes.ELECTRIC_SPARK, pos, 28, radius * 0.38D, packet.scale() * 0.18D, radius * 0.38D, 0.12D);
                burst(level, ParticleTypes.CRIT, pos.add(0.0D, 0.1D, 0.0D), 18, radius * 0.28D, 0.14D, radius * 0.28D, 0.08D);
            }
            case SkillVisualEffects.HUNTER_BINDING_TRAP -> {
                burst(level, ParticleTypes.ENCHANT, pos, 42, radius * 0.72D, 0.08D, radius * 0.72D, 0.13D);
                burst(level, ParticleTypes.SNOWFLAKE, pos.add(0.0D, 0.15D, 0.0D), 24, radius * 0.45D, 0.18D, radius * 0.45D, 0.04D);
            }
            case SkillVisualEffects.HUNTER_RETREAT_ROLL -> {
                burst(level, ParticleTypes.CLOUD, pos, 22, 0.55D, 0.34D, 0.55D, 0.10D);
                burst(level, ParticleTypes.POOF, pos.add(0.0D, -0.05D, 0.0D), 10, 0.28D, 0.16D, 0.28D, 0.04D);
            }
            case SkillVisualEffects.NOVICE_COURAGE_SLASH ->
                    renderNoviceCourageSlash(level, pos, target, radius, packet.scale());
            case SkillVisualEffects.STARBURST_STREAM_SLASH ->
                    renderStarburstStreamSlash(level, pos, target, radius, packet.scale(), false);
            case SkillVisualEffects.STARBURST_STREAM_FINISHER ->
                    renderStarburstStreamSlash(level, pos, target, radius, packet.scale(), true);
            case SkillVisualEffects.STARBURST_STREAM_STEP -> {
                burst(level, ParticleTypes.REVERSE_PORTAL, pos, 8, 0.18D, 0.32D, 0.18D, 0.04D);
                line(level, ModParticles.RPG_QI_STREAM.get(), pos, target, 0.24D, 1, 0.025D, 0.018D);
                burst(level, ParticleTypes.PORTAL, target, 9, 0.20D, 0.34D, 0.20D, 0.04D);
            }
            case SkillVisualEffects.NOVICE_GROUND_STOMP -> renderNoviceGroundStomp(level, pos, radius);
            case SkillVisualEffects.NOVICE_STONE_THROW_TRAIL -> {
                line(level, block(Blocks.STONE), pos, target, 0.28D, 2, 0.04D, 0.02D);
                line(level, ParticleTypes.CRIT, pos.add(0.0D, 0.02D, 0.0D), target.add(0.0D, 0.02D, 0.0D), 0.36D, 1, 0.035D, 0.0D);
            }
            case SkillVisualEffects.NOVICE_STONE_THROW_HIT -> {
                burst(level, block(Blocks.STONE), pos, 24, radius * 0.34D, 0.18D, radius * 0.34D, 0.10D);
                burst(level, ParticleTypes.CRIT, pos.add(0.0D, 0.08D, 0.0D), 14, radius * 0.28D, 0.12D, radius * 0.28D, 0.08D);
                burst(level, ParticleTypes.POOF, pos.add(0.0D, 0.02D, 0.0D), 8, radius * 0.24D, 0.08D, radius * 0.24D, 0.03D);
            }
            case SkillVisualEffects.GENERIC_HEAL ->
                    burst(level, ParticleTypes.HAPPY_VILLAGER, pos, 15, 0.50D, 0.50D, 0.50D, 0.10D);
            case SkillVisualEffects.GENERIC_CLOUD_SELF ->
                    burst(level, ParticleTypes.CLOUD, pos, (int) (15 + packet.scale()), 0.50D, 0.50D, 0.50D, 0.10D);
            case SkillVisualEffects.GENERIC_GUARD_SELF -> {
                burst(level, ParticleTypes.ENCHANTED_HIT, pos, (int) (24 + packet.scale() * 2), 0.45D, 0.65D, 0.45D, 0.04D);
                burst(level, ParticleTypes.CRIT, pos.add(0.0D, -0.2D, 0.0D), 16, 0.35D, 0.45D, 0.35D, 0.02D);
            }
            case SkillVisualEffects.GENERIC_TOTEM_SELF -> {
                burst(level, ParticleTypes.POOF, pos, 10, 0.20D, 0.20D, 0.20D, 0.10D);
                burst(level, ParticleTypes.HAPPY_VILLAGER, pos.add(0.0D, 0.2D, 0.0D), 8, 0.35D, 0.35D, 0.35D, 0.06D);
            }
            case SkillVisualEffects.ASSASSIN_MARK -> {
                burst(level, ParticleTypes.ENCHANT, pos, 38, radius * 0.45D, packet.scale() * 0.25D, radius * 0.45D, 0.16D);
                burst(level, ParticleTypes.CRIT, pos.add(0.0D, 0.12D, 0.0D), 14, radius * 0.25D, 0.12D, radius * 0.25D, 0.08D);
            }
            case SkillVisualEffects.SHADOW_STEP -> {
                burst(level, ParticleTypes.PORTAL, pos, 34, 0.35D, 0.45D, 0.35D, 0.08D);
                burst(level, ParticleTypes.SMOKE, target, 22, radius * 0.35D, packet.scale() * 0.18D, radius * 0.35D, 0.03D);
                burst(level, ParticleTypes.SWEEP_ATTACK, target.add(0.0D, 0.10D, 0.0D), 2, radius * 0.25D, 0.12D, radius * 0.25D, 0.0D);
            }
            case SkillVisualEffects.SMOKE_BOMB -> {
                burst(level, ParticleTypes.LARGE_SMOKE, pos.add(0.0D, 0.75D, 0.0D), (int) (90 + packet.scale() * 8), radius * 0.28D, 0.55D, radius * 0.28D, 0.06D);
                burst(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.add(0.0D, 0.35D, 0.0D), 26, radius * 0.20D, 0.20D, radius * 0.20D, 0.015D);
            }
            case SkillVisualEffects.BATTLE_CRY -> {
                burst(level, ParticleTypes.CRIT, pos, (int) (50 + packet.scale() * 4), radius * 0.18D, 0.65D, radius * 0.18D, 0.08D);
                burst(level, ParticleTypes.END_ROD, pos.add(0.0D, 0.1D, 0.0D), 16, radius * 0.10D, 0.45D, radius * 0.10D, 0.025D);
            }
            case SkillVisualEffects.SWORD_FLIGHT_CAST -> {
                burst(level, ParticleTypes.END_ROD, pos.add(0.0D, 0.08D, 0.0D), 36, radius * 0.32D, 0.20D, radius * 0.32D, 0.06D);
                burst(level, ParticleTypes.ENCHANT, pos.add(0.0D, 0.18D, 0.0D), 42, radius * 0.55D, 0.34D, radius * 0.55D, 0.12D);
                burst(level, ParticleTypes.SWEEP_ATTACK, pos.add(0.0D, 0.15D, 0.0D), 3, radius * 0.25D, 0.06D, radius * 0.25D, 0.0D);
            }
            case SkillVisualEffects.ELEMENT_WINGS_WIND_CAST ->
                    renderElementWingCast(level, pos, ModParticles.RPG_WIND_SLIVER.get(), ModParticles.RPG_QI_STREAM.get());
            case SkillVisualEffects.ELEMENT_WINGS_SPIRIT_CAST ->
                    renderElementWingCast(level, pos, ModParticles.RPG_SPIRIT_MOTE.get(), ModParticles.RPG_SPIRIT_VEIN.get());
            case SkillVisualEffects.ELEMENT_WINGS_SHADOW_CAST ->
                    renderElementWingCast(level, pos, ModParticles.RPG_SHADOW_WISP.get(), ModParticles.RPG_SPATIAL_RIFT.get());
            case SkillVisualEffects.ELEMENT_WINGS_THUNDER_CAST -> {
            }
            case SkillVisualEffects.GALE_PIERCER_CYCLONE ->
                    renderGalePiercerCyclone(level, pos, radius, 0, Math.max(1, packet.durationTicks()));
            case SkillVisualEffects.STAFF_MAGIC_CIRCLE ->
                    renderStaffMagicCircle(level, pos, target, radius, packet.scale(), 0);
            case SkillVisualEffects.ARCANE_LANCE -> renderArcaneLance(level, pos, target, radius, packet.scale());
            case SkillVisualEffects.WARRIOR_LINE -> renderWarriorLine(level, pos, target, radius);
            case SkillVisualEffects.GROUND_CLEAVE_IMPACT -> renderGroundCleaveImpact(level, pos, target);
            case SkillVisualEffects.SUNDER_HIT -> {
                burst(level, block(Blocks.ANVIL), pos, (int) (18 + packet.scale()), radius * 0.35D, packet.scale() * 0.16D, radius * 0.35D, 0.05D);
                burst(level, ParticleTypes.SMOKE, pos.add(0.0D, 0.05D, 0.0D), 12, radius * 0.28D, 0.12D, radius * 0.28D, 0.03D);
            }
            case SkillVisualEffects.SONIC_TRAIL -> {
                renderSonicBladeTrail(level, pos, target, packet.scale());
                if (packet.scale() > 0.5F) {
                    Vec3 mid = pos.lerp(target, 0.5D);
                    burst(level, ParticleTypes.SONIC_BOOM, mid, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
            case SkillVisualEffects.SONIC_HIT -> {
                if (packet.scale() > 0.5F) {
                    burst(level, ParticleTypes.SONIC_BOOM, pos, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
                burst(level, ParticleTypes.SWEEP_ATTACK, pos, 1, radius * 0.16D, 0.08D, radius * 0.16D, 0.0D);
                burst(level, ParticleTypes.CRIT, pos, 5, radius * 0.28D, packet.scale() * 0.15D, radius * 0.28D, 0.14D);
            }
            case SkillVisualEffects.EXPLOSIVE_IMPACT -> {
                burst(level, ParticleTypes.EXPLOSION, pos, (int) (3 + packet.scale()), 0.50D, 0.50D, 0.50D, 0.0D);
                burst(level, ParticleTypes.FLAME, pos, (int) (15 + packet.scale() * 5), 1.0D, 0.50D, 1.0D, 0.05D);
            }
            case SkillVisualEffects.THUNDER_CHAIN_HIT -> {
                burst(level, ParticleTypes.ELECTRIC_SPARK, pos, (int) (36 + packet.scale() * 4), 0.45D, 0.55D, 0.45D, 0.16D);
                burst(level, ParticleTypes.END_ROD, pos, (int) (10 + packet.scale() * 2), 0.30D, 0.35D, 0.30D, 0.02D);
                burst(level, ParticleTypes.ELECTRIC_SPARK, pos, 8, 0.08D, 0.08D, 0.08D, 0.0D);
            }
            case SkillVisualEffects.THUNDER_CHAIN_ARC -> {
                line(level, ParticleTypes.ELECTRIC_SPARK, pos, target, 0.2D, 2, 0.08D, 0.02D);
                line(level, ParticleTypes.END_ROD, pos, target, 0.2D, 1, 0.03D, 0.0D);
                burst(level, ParticleTypes.ELECTRIC_SPARK, pos.lerp(target, 0.5D), 6, 0.06D, 0.06D, 0.06D, 0.0D);
            }
            case SkillVisualEffects.FROST_AURA ->
                    burst(level, ParticleTypes.SNOWFLAKE, pos, 10, radius * 0.50D, 0.20D, radius * 0.50D, 0.05D);
            case SkillVisualEffects.MANA_DRAIN ->
                    burst(level, ParticleTypes.ENCHANT, pos, (int) (5 + packet.scale()), 0.30D, 0.30D, 0.30D, 0.10D);
            case SkillVisualEffects.ARMOR_BREAK ->
                    burst(level, ParticleTypes.SMOKE, pos, (int) (5 + packet.scale()), 0.30D, 0.30D, 0.30D, 0.05D);
            case SkillVisualEffects.BLADE_STORM_HIT ->
                    burst(level, ParticleTypes.DAMAGE_INDICATOR, pos, 5, 0.25D, 0.25D, 0.25D, 0.05D);
            case SkillVisualEffects.CHARGE_TRAIL -> {
                line(level, ParticleTypes.CLOUD, pos, target, 0.42D, 4, 0.18D, 0.03D);
                line(level, ParticleTypes.CRIT, pos.add(0.0D, 0.25D, 0.0D), target.add(0.0D, 0.25D, 0.0D), 0.42D, 2, 0.10D, 0.02D);
            }
            case SkillVisualEffects.MONSTER_BRUTE_IMPACT -> renderMonsterBruteImpact(level, pos, target, radius);
            case SkillVisualEffects.MONSTER_VOID_IMPACT -> renderMonsterVoidImpact(level, pos, radius);
            case SkillVisualEffects.MONSTER_STORM_IMPACT -> renderMonsterStormImpact(level, pos, radius);
            case SkillVisualEffects.MONSTER_FROST_IMPACT -> renderMonsterFrostImpact(level, pos, radius);
            case SkillVisualEffects.MONSTER_SPAWN -> renderMonsterSpawn(level, pos, packet.scale());
            case SkillVisualEffects.MONSTER_DEATH -> renderMonsterDeath(level, pos, packet.scale());
            case SkillVisualEffects.MONSTER_ENRAGE -> renderMonsterEnrage(level, pos, packet.scale());
            case SkillVisualEffects.MUMMY_POISON_HIT -> {
                burst(level, ParticleTypes.SPORE_BLOSSOM_AIR, pos, 28, 0.35D, 0.42D, 0.35D, 0.05D);
                burst(level, ParticleTypes.WITCH, pos.add(0.0D, 0.2D, 0.0D), 16, 0.24D, 0.32D, 0.24D, 0.04D);
            }
            case SkillVisualEffects.MUMMY_CAPTAIN_BANDAGE_THROW -> {
                line(level, ParticleTypes.POOF, pos, target, 0.24D, 2, 0.06D, 0.02D);
                line(level, ParticleTypes.CRIT, pos.add(0.0D, 0.04D, 0.0D), target.add(0.0D, 0.04D, 0.0D), 0.44D, 1, 0.03D, 0.01D);
            }
            case SkillVisualEffects.MUMMY_CAPTAIN_BANDAGE_HIT -> {
                burst(level, ParticleTypes.POOF, pos, 24, 0.34D, 0.30D, 0.34D, 0.06D);
                burst(level, ParticleTypes.CLOUD, pos.add(0.0D, 0.12D, 0.0D), 12, 0.28D, 0.22D, 0.28D, 0.02D);
            }
            case SkillVisualEffects.DUNGEON_EVENT_MARKER -> {
                burst(level, ParticleTypes.END_ROD, pos, 80, radius * 0.65D, 1.25D, radius * 0.65D, 0.05D);
                burst(level, ParticleTypes.GLOW, pos.add(0.0D, 0.35D, 0.0D), 70, radius * 0.55D, 1.0D, radius * 0.55D, 0.025D);
                line(level, ParticleTypes.END_ROD, pos, pos.add(0.0D, 9.0D, 0.0D), 0.45D, 2, 0.08D, 0.02D);
            }
            case SkillVisualEffects.VOID_CHAIN_SLASH -> renderVoidChainSlash(level, pos, target, radius);
            case SkillVisualEffects.SHADOW_LOTUS -> renderShadowLotus(level, pos, radius, packet.scale(), 1, 1);
            default -> {
            }
        }
    }

    private static void renderPersistent(ClientLevel level, SkillVisualEffectPacket packet, int age) {
        if ((age & 1) != 0) return;
        Vec3 pos = pos(packet);
        Vec3 target = target(packet);
        switch (packet.effectType()) {
            case SkillVisualEffects.BLIZZARD_FIELD -> renderBlizzardField(level, pos, packet.radius(), age, packet.scale());
            case SkillVisualEffects.TORNADO_FIELD -> renderTornadoField(level, pos, packet.radius(), age, packet.scale());
            case SkillVisualEffects.THUNDER_FIELD -> renderThunderField(level, pos, packet.radius(), age, packet.scale());
            case SkillVisualEffects.FROZEN_SHELL -> renderFrozenShell(level, pos, packet.radius(), packet.scale(), age);
            case SkillVisualEffects.MONSTER_BRUTE_AURA -> renderMonsterAura(level, pos, packet.radius(), age, 0);
            case SkillVisualEffects.MONSTER_VOID_AURA -> renderMonsterAura(level, pos, packet.radius(), age, 1);
            case SkillVisualEffects.MONSTER_STORM_AURA -> renderMonsterAura(level, pos, packet.radius(), age, 2);
            case SkillVisualEffects.MONSTER_FROST_AURA -> renderMonsterAura(level, pos, packet.radius(), age, 3);
            case SkillVisualEffects.MONSTER_BRUTE_WARNING ->
                    renderMonsterConeWarning(level, pos, target(packet), packet.radius(), age);
            case SkillVisualEffects.MONSTER_VOID_WARNING ->
                    renderMonsterCircleWarning(level, pos, packet.radius(), VOID_WARNING, age);
            case SkillVisualEffects.MONSTER_STORM_WARNING ->
                    renderMonsterCircleWarning(level, pos, packet.radius(), STORM_WARNING, age);
            case SkillVisualEffects.MONSTER_FROST_WARNING ->
                    renderMonsterRingWarning(level, pos, packet.radius(), FROST_WARNING, age);
            case SkillVisualEffects.GRAVITY_WELL ->
                    renderGravityWell(level, pos, packet.radius(), packet.scale(), age, packet.durationTicks());
            case SkillVisualEffects.SHADOW_LOTUS ->
                    renderShadowLotus(level, pos, packet.radius(), packet.scale(), age, packet.durationTicks());
            case SkillVisualEffects.STAFF_MAGIC_CIRCLE ->
                    renderStaffMagicCircle(level, pos, target, packet.radius(), packet.scale(), age);
            case SkillVisualEffects.GALE_PIERCER_CYCLONE ->
                    renderGalePiercerCyclone(level, pos, packet.radius(), age, packet.durationTicks());
            default -> {
            }
        }
    }

    private static void renderSonicBladeTrail(ClientLevel level, Vec3 start, Vec3 end, float emphasis) {
        Vec3 delta = end.subtract(start);
        double length = delta.length();
        if (length <= 0.12D) {
            return;
        }

        Vec3 forward = delta.normalize();
        Vec3 side = stableSide(forward);
        Vec3 up = stableUp(forward, side);
        line(level, ModParticles.RPG_KNIFE_FLASH.get(), start, end, 0.18D, 2, 0.012D, 0.012D);
        line(level, ModParticles.RPG_SONIC_RING.get(), start.add(up.scale(0.02D)), end.add(up.scale(0.02D)),
                0.42D, 1, 0.022D, 0.018D);

        for (double d = 0.34D; d < length; d += 0.62D) {
            double wave = 0.10D + Math.sin(d * 3.4D) * 0.035D;
            Vec3 center = start.add(forward.scale(d));
            add(level, ModParticles.RPG_SONIC_RING.get(), center.add(side.scale(wave)), 0.012D, 0.012D, 0.012D, 0.010D);
            add(level, ModParticles.RPG_SONIC_RING.get(), center.subtract(side.scale(wave)), 0.012D, 0.012D, 0.012D, 0.010D);
            if (((int) (d * 10.0D)) % 3 == 0) {
                add(level, ParticleTypes.CRIT, center.add(up.scale(0.06D)), 0.012D, 0.012D, 0.012D, 0.0D);
            }
        }

        double bladeLength = Math.min(0.58D, Math.max(0.34D, length * 0.12D));
        Vec3 tip = end.add(forward.scale(0.12D));
        Vec3 base = tip.subtract(forward.scale(bladeLength));
        Vec3 left = base.add(side.scale(0.18D)).subtract(up.scale(0.03D));
        Vec3 right = base.subtract(side.scale(0.18D)).add(up.scale(0.03D));
        line(level, ModParticles.RPG_KNIFE_FLASH.get(), left, tip, 0.10D, 2, 0.008D, 0.004D);
        line(level, ModParticles.RPG_KNIFE_FLASH.get(), right, tip, 0.10D, 2, 0.008D, 0.004D);
        line(level, ParticleTypes.CRIT, left, right, 0.10D, 1, 0.006D, 0.0D);
        if (emphasis > 0.5F) {
            burst(level, ModParticles.RPG_KNIFE_FLASH.get(), tip, 10, 0.05D, 0.05D, 0.05D, 0.025D);
        }
    }

    private static void renderVoidChainSlash(ClientLevel level, Vec3 start, Vec3 end, double radius) {
        Vec3 delta = end.subtract(start);
        double length = delta.length();
        if (length <= 0.12D) {
            return;
        }

        Vec3 forward = delta.normalize();
        Vec3 side = stableSide(forward);
        Vec3 up = stableUp(forward, side);
        double spread = Math.max(0.030D, radius * 0.045D);
        line(level, ModParticles.RPG_CHAIN_LINK.get(), start, end, 0.24D, 1, spread, 0.012D);
        line(level, ModParticles.RPG_SHADOW_WISP.get(), start.add(up.scale(0.06D)), end.add(up.scale(0.06D)),
                0.18D, 2, spread * 0.75D, 0.022D);
        line(level, ModParticles.RPG_VOID_MOTE.get(), start.subtract(side.scale(0.05D)), end.add(side.scale(0.05D)),
                0.34D, 1, spread * 0.55D, 0.018D);

        Vec3 slashTop = end.add(side.scale(-0.58D)).add(up.scale(0.42D)).subtract(forward.scale(0.10D));
        Vec3 slashBottom = end.add(side.scale(0.62D)).subtract(up.scale(0.26D)).add(forward.scale(0.12D));
        Vec3 slashTopB = end.add(side.scale(0.48D)).add(up.scale(0.34D)).subtract(forward.scale(0.04D));
        Vec3 slashBottomB = end.add(side.scale(-0.42D)).subtract(up.scale(0.20D)).add(forward.scale(0.10D));
        line(level, ModParticles.RPG_LIGHT_SLASH.get(), slashTop, slashBottom, 0.12D, 2, 0.016D, 0.012D);
        line(level, ModParticles.RPG_SHADOW_WISP.get(), slashTopB, slashBottomB, 0.14D, 1, 0.020D, 0.016D);
        burst(level, ParticleTypes.REVERSE_PORTAL, end, 16, radius * 0.16D, radius * 0.12D, radius * 0.16D, 0.045D);
    }

    private static void renderShadowLotus(ClientLevel level, Vec3 center, double radius,
                                          float scale, int age, int durationTicks) {
        double progress = durationTicks <= 1 ? 1.0D : Math.min(1.0D, age / (double) durationTicks);
        double bloom = 1.0D - Math.pow(1.0D - progress, 2.0D);
        double visualRadius = Math.max(1.35D, radius * (0.46D + bloom * 0.54D));
        double spin = age * 0.055D;
        Vec3 base = center.add(0.0D, 0.06D, 0.0D);

        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * 2.0D * i / 8.0D + spin;
            double petalLength = visualRadius * (0.82D + (i % 2) * 0.08D);
            double petalWidth = visualRadius * (0.20D + (i % 3) * 0.018D);
            renderShadowLotusPetal(level, base, angle, petalLength, petalWidth,
                    0.28D + bloom * 0.44D, SHADOW_LOTUS_PETAL, true);
        }

        for (int i = 0; i < 6; i++) {
            double angle = Math.PI * 2.0D * i / 6.0D + Math.PI / 6.0D - spin * 0.65D;
            renderShadowLotusPetal(level, base.add(0.0D, 0.08D, 0.0D), angle,
                    visualRadius * 0.52D, visualRadius * 0.16D, 0.38D + bloom * 0.32D,
                    ModParticles.RPG_SHADOW_WISP.get(), false);
        }

        int ringPoints = Math.max(24, (int) Math.ceil(visualRadius * 18.0D));
        for (int i = 0; i < ringPoints; i++) {
            double angle = Math.PI * 2.0D * i / ringPoints - spin * 1.4D;
            double ring = visualRadius * (0.24D + (i % 2) * 0.06D);
            Vec3 pos = base.add(Math.cos(angle) * ring, 0.10D + (i % 3) * 0.035D, Math.sin(angle) * ring);
            add(level, i % 4 == 0 ? SHADOW_LOTUS_CORE : ModParticles.RPG_VOID_MOTE.get(),
                    pos, 0.012D, 0.012D, 0.012D, 0.006D);
        }

        burst(level, SHADOW_LOTUS_CORE, base.add(0.0D, 0.24D, 0.0D),
                Math.max(18, (int) (18 + scale * 4.0F)), visualRadius * 0.12D, 0.18D, visualRadius * 0.12D, 0.025D);
        burst(level, ParticleTypes.REVERSE_PORTAL, base.add(0.0D, 0.30D, 0.0D),
                12, visualRadius * 0.18D, 0.20D, visualRadius * 0.18D, 0.035D);
    }

    private static void renderShadowLotusPetal(ClientLevel level, Vec3 center, double angle,
                                               double length, double width, double lift,
                                               ParticleOptions fill, boolean outer) {
        Vec3 forward = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
        Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
        Vec3 inner = center.add(forward.scale(length * 0.10D));
        Vec3 tip = center.add(forward.scale(length)).add(0.0D, lift * 0.18D, 0.0D);
        Vec3 leftMid = center.add(forward.scale(length * 0.55D)).add(side.scale(width)).add(0.0D, lift, 0.0D);
        Vec3 rightMid = center.add(forward.scale(length * 0.55D)).subtract(side.scale(width)).add(0.0D, lift, 0.0D);

        line(level, SHADOW_LOTUS_EDGE, inner, leftMid, 0.20D, outer ? 2 : 1, 0.010D, 0.004D);
        line(level, SHADOW_LOTUS_EDGE, leftMid, tip, 0.20D, outer ? 2 : 1, 0.010D, 0.004D);
        line(level, SHADOW_LOTUS_EDGE, inner, rightMid, 0.20D, outer ? 2 : 1, 0.010D, 0.004D);
        line(level, SHADOW_LOTUS_EDGE, rightMid, tip, 0.20D, outer ? 2 : 1, 0.010D, 0.004D);
        line(level, fill, inner.add(0.0D, 0.04D, 0.0D), tip.subtract(new Vec3(0.0D, lift * 0.05D, 0.0D)),
                0.24D, 1, 0.014D, 0.006D);

        int ribs = outer ? 4 : 3;
        for (int i = 1; i <= ribs; i++) {
            double t = i / (double) (ribs + 1);
            double petalWidth = width * Math.sin(Math.PI * t);
            double distance = length * (0.14D + t * 0.72D);
            double y = lift * Math.sin(Math.PI * t) * 0.86D;
            Vec3 left = center.add(forward.scale(distance)).add(side.scale(petalWidth)).add(0.0D, y, 0.0D);
            Vec3 right = center.add(forward.scale(distance)).subtract(side.scale(petalWidth)).add(0.0D, y, 0.0D);
            line(level, fill, left, right, 0.24D, 1, 0.012D, 0.004D);
        }
    }

    private static void renderGravityWell(ClientLevel level, Vec3 center, double radius,
                                          float scale, int age, int durationTicks) {
        double visualRadius = Math.max(1.25D, radius);
        double life = durationTicks <= 0 ? 1.0D : Math.min(1.0D, age / (double) durationTicks);
        double collapse = Math.max(0.35D, 1.0D - life * 0.42D);
        double spin = age * 0.24D;

        for (int ring = 0; ring < 3; ring++) {
            double ringRadius = visualRadius * (0.82D - ring * 0.22D) * collapse;
            int points = Math.max(18, (int) Math.ceil(ringRadius * 18.0D));
            double y = 0.14D + ring * 0.14D + Math.sin(age * 0.18D + ring) * 0.035D;
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2.0D * i / points + spin * (1.0D + ring * 0.28D);
                Vec3 pos = center.add(Math.cos(angle) * ringRadius, y, Math.sin(angle) * ringRadius);
                add(level, i % 4 == 0 ? GRAVITY_CORE : GRAVITY_PURPLE,
                        pos, 0.012D, 0.012D, 0.012D, 0.0D);
                if (i % 5 == 0) {
                    add(level, ParticleTypes.REVERSE_PORTAL, pos.add(0.0D, 0.04D, 0.0D),
                            0.018D, 0.018D, 0.018D, 0.018D);
                }
            }
        }

        for (int arm = 0; arm < 5; arm++) {
            double baseAngle = Math.PI * 2.0D * arm / 5.0D - spin * 0.9D;
            for (int step = 0; step < 7; step++) {
                double t = step / 6.0D;
                double angle = baseAngle + t * 1.45D;
                double distance = visualRadius * (1.0D - t * 0.82D) * collapse;
                double y = 0.18D + t * (0.95D + scale * 0.06D);
                Vec3 pos = center.add(Math.cos(angle) * distance, y, Math.sin(angle) * distance);
                add(level, step % 2 == 0 ? ModParticles.RPG_VOID_MOTE.get() : ModParticles.RPG_SPATIAL_RIFT.get(),
                        pos, 0.020D, 0.028D, 0.020D, 0.018D);
            }
        }

        int columnPoints = age % 2 == 0 ? 10 : 6;
        for (int i = 0; i < columnPoints; i++) {
            double y = 0.22D + i * 0.18D;
            double angle = spin * 1.6D + i * 0.95D;
            double distance = visualRadius * 0.12D * (1.0D - i / (double) columnPoints);
            Vec3 pos = center.add(Math.cos(angle) * distance, y, Math.sin(angle) * distance);
            add(level, i % 3 == 0 ? GRAVITY_CORE : ParticleTypes.PORTAL,
                    pos, 0.026D, 0.030D, 0.026D, 0.020D);
        }

        if (age % 4 == 0) {
            burst(level, ParticleTypes.REVERSE_PORTAL, center.add(0.0D, 0.40D, 0.0D),
                    8, visualRadius * 0.18D, 0.18D, visualRadius * 0.18D, 0.035D);
            burst(level, ModParticles.RPG_ARCANE_MOTE.get(), center.add(0.0D, 0.72D, 0.0D),
                    6, visualRadius * 0.12D, 0.20D, visualRadius * 0.12D, 0.022D);
        }
    }

    private static void renderStaffMagicCircle(ClientLevel level, Vec3 center, Vec3 target,
                                               double radius, float scale, int age) {
        Vec3 forward = target.subtract(center);
        forward = new Vec3(forward.x, 0.0D, forward.z);
        if (forward.lengthSqr() < 0.001D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            forward = forward.normalize();
        }

        Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        double circleRadius = Math.max(0.50D, radius) * (0.92D + Math.sin(age * 0.42D) * 0.04D);
        double spin = age * 0.11D;
        int points = 48;

        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0D * i / points + spin;
            Vec3 ring = center
                    .add(side.scale(Math.cos(angle) * circleRadius))
                    .add(up.scale(Math.sin(angle) * circleRadius));
            if (i % 6 == 0) {
                add(level, ModParticles.RPG_RUNE_GLYPH.get(), ring,
                        0.012D, 0.012D, 0.012D, 0.0D);
            } else {
                add(level, i % 2 == 0 ? ModParticles.RPG_ARCANE_MOTE.get() : ModParticles.RPG_MANA_SPARK.get(), ring,
                        0.018D, 0.018D, 0.018D, 0.006D);
            }
        }

        double innerRadius = circleRadius * 0.58D;
        for (int i = 0; i < 3; i++) {
            double a = Math.PI * 2.0D * i / 3.0D - spin * 0.7D;
            double b = a + Math.PI * 2.0D / 3.0D;
            Vec3 from = center.add(side.scale(Math.cos(a) * innerRadius)).add(up.scale(Math.sin(a) * innerRadius));
            Vec3 to = center.add(side.scale(Math.cos(b) * innerRadius)).add(up.scale(Math.sin(b) * innerRadius));
            line(level, ModParticles.RPG_MANA_SPARK.get(), from, to, 0.16D, 1, 0.012D, 0.004D);
        }

        if (age % 2 == 0) {
            burst(level, ModParticles.RPG_STAR_MOTE.get(), center.add(forward.scale(0.03D)),
                    Math.max(3, (int) (3 + scale)), 0.10D, 0.10D, 0.10D, 0.018D);
        }
    }

    private static void renderArcaneLance(ClientLevel level, Vec3 start, Vec3 end, double radius, float scale) {
        Vec3 delta = end.subtract(start);
        double length = delta.length();
        if (length <= 0.1D) {
            return;
        }

        Vec3 forward = delta.normalize();
        Vec3 side = stableSide(forward);
        Vec3 up = stableUp(forward, side);
        double shaftRadius = Math.max(0.10D, Math.min(0.26D, radius * 0.08D));
        double headLength = Math.max(0.95D, Math.min(1.65D, length * 0.18D));
        Vec3 shaftStart = start.add(forward.scale(Math.min(0.42D, length * 0.12D)));
        Vec3 headBase = end.subtract(forward.scale(headLength));
        Vec3 tip = end.add(forward.scale(Math.min(0.46D, length * 0.08D)));

        renderArcaneLanceTail(level, start, forward, side, up, shaftRadius, scale);
        renderArcaneLanceShaft(level, shaftStart, headBase, forward, side, up, shaftRadius);
        renderArcaneLanceHead(level, headBase, tip, forward, side, up, shaftRadius, scale);
    }

    private static void renderArcaneLanceShaft(ClientLevel level, Vec3 start, Vec3 end,
                                               Vec3 forward, Vec3 side, Vec3 up, double radius) {
        if (end.subtract(start).lengthSqr() <= 0.04D) {
            return;
        }

        line(level, ParticleTypes.END_ROD, start, end, 0.12D, 1, 0.012D, 0.0D);
        line(level, ModParticles.RPG_MANA_SPARK.get(), start, end, 0.16D, 2, 0.018D, 0.010D);

        int ribs = 4;
        for (int i = 0; i < ribs; i++) {
            double angle = Math.PI * 2.0D * i / ribs + Math.PI * 0.25D;
            Vec3 offset = side.scale(Math.cos(angle) * radius).add(up.scale(Math.sin(angle) * radius));
            line(level, ModParticles.RPG_ARCANE_MOTE.get(), start.add(offset), end.add(offset.scale(0.70D)),
                    0.24D, 1, 0.016D, 0.004D);
        }

        double length = end.subtract(start).length();
        double spiralRadius = radius * 1.35D;
        for (double d = 0.0D; d <= length; d += 0.30D) {
            double angle = d * 3.6D;
            Vec3 center = start.add(forward.scale(d));
            Vec3 offset = side.scale(Math.cos(angle) * spiralRadius).add(up.scale(Math.sin(angle) * spiralRadius));
            add(level, ModParticles.RPG_RUNE_GLYPH.get(), center.add(offset), 0.010D, 0.010D, 0.010D, 0.0D);
            if (((int) (d * 10.0D)) % 6 == 0) {
                add(level, ModParticles.RPG_MANA_SPARK.get(), center.add(offset.scale(0.75D)),
                        0.012D, 0.012D, 0.012D, 0.006D);
            }
        }
    }

    private static void renderArcaneLanceHead(ClientLevel level, Vec3 base, Vec3 tip,
                                              Vec3 forward, Vec3 side, Vec3 up, double shaftRadius, float scale) {
        double headRadius = shaftRadius * 3.6D;
        int rings = 7;
        int points = 20;
        for (int ring = 0; ring <= rings; ring++) {
            double t = ring / (double) rings;
            Vec3 center = base.lerp(tip, t);
            double ringRadius = headRadius * Math.pow(1.0D - t, 0.82D);
            double twist = t * 1.55D;
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2.0D * i / points + twist;
                Vec3 offset = side.scale(Math.cos(angle) * ringRadius).add(up.scale(Math.sin(angle) * ringRadius));
                Vec3 point = center.add(offset);
                ParticleOptions particle = ring == 0 || i % 5 == 0
                        ? ParticleTypes.END_ROD
                        : (i % 2 == 0 ? ModParticles.RPG_ARCANE_MOTE.get() : ModParticles.RPG_MANA_SPARK.get());
                add(level, particle, point, 0.009D, 0.009D, 0.009D, 0.004D);

                if (ring < rings && i % 5 == 0) {
                    double nextT = (ring + 1) / (double) rings;
                    double nextRadius = headRadius * Math.pow(1.0D - nextT, 0.82D);
                    double nextAngle = angle + 0.24D;
                    Vec3 nextCenter = base.lerp(tip, nextT);
                    Vec3 nextOffset = side.scale(Math.cos(nextAngle) * nextRadius).add(up.scale(Math.sin(nextAngle) * nextRadius));
                    line(level, ModParticles.RPG_ARCANE_MOTE.get(), point, nextCenter.add(nextOffset),
                            0.13D, 1, 0.006D, 0.002D);
                }
            }
        }

        int ribs = 10;
        for (int i = 0; i < ribs; i++) {
            double angle = Math.PI * 2.0D * i / ribs;
            Vec3 basePoint = base.add(side.scale(Math.cos(angle) * headRadius)).add(up.scale(Math.sin(angle) * headRadius));
            Vec3 shoulder = base.lerp(tip, 0.42D)
                    .add(side.scale(Math.cos(angle + 0.26D) * headRadius * 0.58D))
                    .add(up.scale(Math.sin(angle + 0.26D) * headRadius * 0.58D));
            line(level, i % 2 == 0 ? ParticleTypes.END_ROD : ModParticles.RPG_STAR_MOTE.get(),
                    basePoint, shoulder, 0.12D, 1, 0.008D, 0.002D);
            line(level, ModParticles.RPG_MANA_SPARK.get(), shoulder, tip, 0.11D, 1, 0.007D, 0.002D);
        }

        double rimRadius = headRadius * 1.06D;
        for (int i = 0; i < 28; i++) {
            double angle = Math.PI * 2.0D * i / 28.0D;
            Vec3 rim = base.add(side.scale(Math.cos(angle) * rimRadius)).add(up.scale(Math.sin(angle) * rimRadius));
            add(level, i % 4 == 0 ? ModParticles.RPG_RUNE_GLYPH.get() : ParticleTypes.END_ROD,
                    rim, 0.010D, 0.010D, 0.010D, 0.004D);
        }

        line(level, ParticleTypes.END_ROD, base.add(forward.scale(0.05D)), tip, 0.10D, 1, 0.006D, 0.0D);
        burst(level, ParticleTypes.END_ROD, tip.add(forward.scale(0.04D)),
                Math.max(16, (int) (16 + scale * 2.0F)), 0.05D, 0.05D, 0.05D, 0.018D);
        burst(level, ModParticles.RPG_STAR_MOTE.get(), tip.add(forward.scale(0.08D)),
                14, 0.08D, 0.08D, 0.08D, 0.022D);
    }

    private static void renderArcaneLanceTail(ClientLevel level, Vec3 center, Vec3 forward,
                                              Vec3 side, Vec3 up, double shaftRadius, float scale) {
        double ringRadius = shaftRadius * 3.6D;
        int points = 22;
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0D * i / points;
            Vec3 ring = center
                    .add(side.scale(Math.cos(angle) * ringRadius))
                    .add(up.scale(Math.sin(angle) * ringRadius));
            add(level, i % 4 == 0 ? ModParticles.RPG_RUNE_GLYPH.get() : ModParticles.RPG_ARCANE_MOTE.get(),
                    ring, 0.014D, 0.014D, 0.014D, 0.006D);
            if (i % 2 == 0) {
                Vec3 inner = center.add(side.scale(Math.cos(angle) * shaftRadius)).add(up.scale(Math.sin(angle) * shaftRadius));
                line(level, ModParticles.RPG_MANA_SPARK.get(), ring, inner.add(forward.scale(0.18D)),
                        0.12D, 1, 0.010D, 0.004D);
            }
        }

        burst(level, ModParticles.RPG_MANA_SPARK.get(), center.subtract(forward.scale(0.06D)),
                Math.max(12, (int) (12 + scale * 1.5F)), 0.16D, 0.16D, 0.16D, 0.020D);
    }

    private static Vec3 stableSide(Vec3 forward) {
        Vec3 reference = Math.abs(forward.y) > 0.82D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 side = cross(reference, forward);
        return side.lengthSqr() < 0.001D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
    }

    private static Vec3 stableUp(Vec3 forward, Vec3 side) {
        Vec3 up = cross(forward, side);
        return up.lengthSqr() < 0.001D ? new Vec3(0.0D, 1.0D, 0.0D) : up.normalize();
    }

    private static Vec3 cross(Vec3 left, Vec3 right) {
        return new Vec3(
                left.y * right.z - left.z * right.y,
                left.z * right.x - left.x * right.z,
                left.x * right.y - left.y * right.x
        );
    }

    private static void renderMeteorWarning(ClientLevel level, Vec3 center, double radius) {
        for (int i = 0; i < 40; i++) {
            double angle = Math.PI * 2.0D * i / 40.0D;
            Vec3 pos = center.add(Math.cos(angle) * radius, 0.10D, Math.sin(angle) * radius);
            add(level, ParticleTypes.FLAME, pos, 0.02D, 0.02D, 0.02D, 0.0D);
            if (i % 4 == 0) {
                add(level, ParticleTypes.LAVA, pos.add(0.0D, 0.05D, 0.0D), 0.02D, 0.02D, 0.02D, 0.0D);
            }
        }
        burst(level, ParticleTypes.SMOKE, center.add(0.0D, 0.18D, 0.0D), 22, radius * 0.28D, 0.05D, radius * 0.28D, 0.02D);
    }

    private static void renderMeteorEntry(ClientLevel level, Vec3 start, Vec3 velocity, double skillLevel) {
        burst(level, ParticleTypes.FLAME, start, (int) (8 + skillLevel), 0.25D, 0.25D, 0.25D, 0.055D);
        burst(level, ParticleTypes.SMALL_FLAME, start, (int) (5 + skillLevel), 0.32D, 0.32D, 0.32D, 0.045D);
        burst(level, ParticleTypes.LAVA, start, 1, 0.16D, 0.16D, 0.16D, 0.0D);
        burst(level, ParticleTypes.LARGE_SMOKE, start, 2, 0.24D, 0.24D, 0.24D, 0.020D);

        Vec3 backward = velocity.lengthSqr() > 0.001D ? velocity.normalize().scale(-1.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        for (int i = 1; i <= 4; i++) {
            Vec3 pos = start.add(backward.scale(i * 0.55D));
            burst(level, ParticleTypes.FLAME, pos, 2, 0.14D, 0.14D, 0.14D, 0.032D);
            if (i % 2 == 0) {
                burst(level, ParticleTypes.SMOKE, pos, 1, 0.18D, 0.18D, 0.18D, 0.015D);
            }
        }
    }

    private static void renderMeteorImpact(ClientLevel level, Vec3 center, double radius, boolean fiery) {
        burst(level, ParticleTypes.EXPLOSION, center.add(0.0D, 0.2D, 0.0D), 2, 0.25D, 0.12D, 0.25D, 0.0D);
        burst(level, block(Blocks.MAGMA_BLOCK), center.add(0.0D, 0.2D, 0.0D), 16, radius * 0.28D, 0.22D, radius * 0.28D, 0.08D);
        burst(level, block(Blocks.BLACKSTONE), center.add(0.0D, 0.1D, 0.0D), 12, radius * 0.32D, 0.18D, radius * 0.32D, 0.06D);
        if (fiery) {
            burst(level, ParticleTypes.FLAME, center.add(0.0D, 0.35D, 0.0D), 22, radius * 0.32D, 0.36D, radius * 0.32D, 0.08D);
            burst(level, ParticleTypes.SMALL_FLAME, center.add(0.0D, 0.42D, 0.0D), 14, radius * 0.28D, 0.28D, radius * 0.28D, 0.065D);
            burst(level, ParticleTypes.LAVA, center.add(0.0D, 0.55D, 0.0D), 5, radius * 0.22D, 0.22D, radius * 0.22D, 0.0D);
            burst(level, ParticleTypes.LARGE_SMOKE, center.add(0.0D, 0.65D, 0.0D), 5, radius * 0.24D, 0.20D, radius * 0.24D, 0.030D);
        }
        for (int i = 0; i < 20; i++) {
            double angle = Math.PI * 2.0D * i / 20.0D;
            Vec3 pos = center.add(Math.cos(angle) * radius, 0.12D, Math.sin(angle) * radius);
            add(level, ParticleTypes.FLAME, pos, 0.02D, 0.02D, 0.02D, 0.0D);
        }
    }

    private static void renderBlizzardWarning(ClientLevel level, Vec3 center, double radius) {
        for (int i = 0; i < 32; i++) {
            double angle = Math.PI * 2.0D * i / 32.0D;
            Vec3 pos = center.add(Math.cos(angle) * radius, 0.15D, Math.sin(angle) * radius);
            burst(level, ParticleTypes.SNOWFLAKE, pos, 2, 0.04D, 0.03D, 0.04D, 0.025D);
            if (i % 4 == 0) {
                burst(level, block(Blocks.PACKED_ICE), pos.add(0.0D, -0.03D, 0.0D), 2, 0.05D, 0.02D, 0.05D, 0.015D);
            }
        }
        burst(level, ParticleTypes.CLOUD, center.add(0.0D, 0.22D, 0.0D), 28, radius * 0.28D, 0.08D, radius * 0.28D, 0.018D);
        burst(level, ParticleTypes.END_ROD, center.add(0.0D, 0.45D, 0.0D), 10, radius * 0.18D, 0.08D, radius * 0.18D, 0.01D);
    }

    private static void renderBlizzardField(ClientLevel level, Vec3 center, double radius, int age, double height) {
        if (age % 4 != 0) {
            return;
        }
        double spin = age * 0.14D;
        int points = Math.max(14, (int) Math.ceil(radius * 5.0D));
        for (int i = 0; i < points; i++) {
            double progress = i / (double) points;
            double angle = spin + Math.PI * 2.0D * progress;
            double distance = radius * (0.40D + 0.50D * ((i % 4) / 3.0D));
            Vec3 pos = center.add(Math.cos(angle) * distance, 0.18D, Math.sin(angle) * distance);
            add(level, ParticleTypes.SNOWFLAKE, pos, 0.025D, 0.025D, 0.025D, 0.010D);
            if (i % 6 == 0) {
                add(level, block(Blocks.PACKED_ICE), pos.add(0.0D, -0.10D, 0.0D), 0.015D, 0.008D, 0.015D, 0.006D);
            }
        }
        if (age % 12 == 0) {
            burst(level, ParticleTypes.CLOUD, center.add(0.0D, height * 0.65D, 0.0D), 5, radius * 0.26D, 0.34D, radius * 0.26D, 0.010D);
        }
    }

    private static void renderTornadoField(ClientLevel level, Vec3 center, double maxRadius, int age, double height) {
        double spin = age * 0.42D;
        int layers = 24;
        for (int i = 0; i < layers; i++) {
            double progress = i / (double) (layers - 1);
            double radius = 0.25D + maxRadius * 0.48D * progress;
            double angle = spin + i * 0.72D;
            Vec3 pos = center.add(Math.cos(angle) * radius, 0.15D + height * progress, Math.sin(angle) * radius);
            add(level, ParticleTypes.CLOUD, pos, 0.045D, 0.045D, 0.045D, 0.015D);
            if (i % 4 == 0) {
                add(level, ParticleTypes.SWEEP_ATTACK, pos, 0.02D, 0.02D, 0.02D, 0.0D);
            }
            if (i % 6 == 0) {
                burst(level, ParticleTypes.CRIT, pos, 2, 0.06D, 0.06D, 0.06D, 0.03D);
            }
        }
    }

    private static void renderLightningWarning(ClientLevel level, Vec3 pos) {
        for (int i = 0; i < 18; i++) {
            double angle = Math.PI * 2.0D * i / 18.0D;
            Vec3 point = pos.add(Math.cos(angle) * 1.15D, 0.08D, Math.sin(angle) * 1.15D);
            add(level, ParticleTypes.ELECTRIC_SPARK, point, 0.02D, 0.02D, 0.02D, 0.0D);
        }
        burst(level, ParticleTypes.END_ROD, pos.add(0.0D, 0.25D, 0.0D), 8, 0.35D, 0.05D, 0.35D, 0.01D);
    }

    private static void renderThunderWarning(ClientLevel level, Vec3 center, double radius) {
        for (int i = 0; i < 28; i++) {
            double angle = Math.PI * 2.0D * i / 28.0D;
            Vec3 pos = center.add(Math.cos(angle) * radius, 0.10D, Math.sin(angle) * radius);
            add(level, ParticleTypes.ELECTRIC_SPARK, pos, 0.02D, 0.02D, 0.02D, 0.0D);
        }
        burst(level, ParticleTypes.END_ROD, center.add(0.0D, 0.35D, 0.0D), 16, radius * 0.20D, 0.08D, radius * 0.20D, 0.02D);
    }

    private static void renderThunderField(ClientLevel level, Vec3 center, double radius, int age, double height) {
        double spin = age * 0.16D;
        for (int i = 0; i < 18; i++) {
            double angle = spin + Math.PI * 2.0D * i / 18.0D;
            double ring = radius * (0.45D + 0.45D * ((i % 3) / 2.0D));
            Vec3 pos = center.add(Math.cos(angle) * ring, 0.18D, Math.sin(angle) * ring);
            add(level, ParticleTypes.ELECTRIC_SPARK, pos, 0.02D, 0.04D, 0.02D, 0.02D);
        }
        if (age % 4 == 0) {
            burst(level, ParticleTypes.END_ROD, center.add(0.0D, height, 0.0D), 5, radius * 0.42D, 0.60D, radius * 0.42D, 0.03D);
        }
    }

    private static void renderEarthWarning(ClientLevel level, Vec3 center, double radius) {
        double outerRadius = Math.max(1.0D, radius);
        int outerPoints = Math.max(34, (int) Math.ceil(outerRadius * 18.0D));
        for (int ringIndex = 0; ringIndex < 2; ringIndex++) {
            double ringRadius = outerRadius * (1.0D - ringIndex * 0.28D);
            int points = Math.max(22, (int) Math.ceil(ringRadius * 16.0D));
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2.0D * i / points + ringIndex * 0.17D;
                Vec3 pos = center.add(Math.cos(angle) * ringRadius, 0.055D + ringIndex * 0.018D, Math.sin(angle) * ringRadius);
                add(level, i % 4 == 0 ? ModParticles.RPG_EARTH_CHIP.get() : block(Blocks.DIRT),
                        pos, 0.018D, 0.012D, 0.018D, 0.0D);
                if (i % 6 == 0) {
                    add(level, ParticleTypes.CRIT, pos.add(0.0D, 0.045D, 0.0D),
                            0.012D, 0.012D, 0.012D, 0.0D);
                }
            }
        }

        for (int ray = 0; ray < 8; ray++) {
            double angle = Math.PI * 2.0D * ray / 8.0D + (ray % 2) * 0.12D;
            renderEarthCrackRay(level, center, angle, outerRadius * 0.88D, 0.55D, false);
        }

        burst(level, ParticleTypes.CLOUD, center.add(0.0D, 0.06D, 0.0D),
                Math.max(18, outerPoints / 2), outerRadius * 0.24D, 0.025D, outerRadius * 0.24D, 0.018D);
    }

    private static void renderEarthBurst(ClientLevel level, Vec3 center, double radius) {
        double outerRadius = Math.max(1.0D, radius);
        burst(level, ParticleTypes.EXPLOSION, center.add(0.0D, 0.42D, 0.0D), 3, 0.20D, 0.08D, 0.20D, 0.0D);
        burst(level, block(Blocks.STONE), center.add(0.0D, 0.52D, 0.0D),
                112, outerRadius * 0.44D, 0.52D, outerRadius * 0.44D, 0.16D);
        burst(level, block(Blocks.DEEPSLATE), center.add(0.0D, 0.82D, 0.0D),
                72, outerRadius * 0.34D, 0.72D, outerRadius * 0.34D, 0.15D);
        burst(level, ModParticles.RPG_EARTH_CHIP.get(), center.add(0.0D, 0.70D, 0.0D),
                82, outerRadius * 0.48D, 0.66D, outerRadius * 0.48D, 0.13D);
        burst(level, ParticleTypes.CLOUD, center.add(0.0D, 0.16D, 0.0D),
                54, outerRadius * 0.56D, 0.08D, outerRadius * 0.56D, 0.09D);

        renderEarthSpikeColumn(level, center, outerRadius * 0.22D, 1.85D + outerRadius * 0.28D, 0.0D);

        int spikeCount = Math.max(10, (int) Math.ceil(outerRadius * 6.0D));
        for (int i = 0; i < spikeCount; i++) {
            double angle = Math.PI * 2.0D * i / spikeCount + (i % 2) * 0.16D;
            double distance = outerRadius * (0.34D + (i % 4) * 0.13D);
            double height = 0.82D + outerRadius * 0.22D + (i % 3) * 0.22D;
            Vec3 base = center.add(Math.cos(angle) * distance, 0.0D, Math.sin(angle) * distance);
            renderEarthSpikeColumn(level, base, outerRadius * (0.10D + (i % 2) * 0.018D), height, angle);
        }

        for (int ray = 0; ray < 12; ray++) {
            double angle = Math.PI * 2.0D * ray / 12.0D + (ray % 3) * 0.07D;
            renderEarthCrackRay(level, center, angle, outerRadius * (0.88D + (ray % 2) * 0.18D), 0.95D, true);
        }

        renderEarthDustWave(level, center, outerRadius);
    }

    private static void renderEarthCrackRay(ClientLevel level, Vec3 center, double angle,
                                            double length, double strength, boolean bursting) {
        int steps = Math.max(5, (int) Math.ceil(length * 3.4D));
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        for (int step = 1; step <= steps; step++) {
            double progress = step / (double) steps;
            double distance = length * progress;
            double lateral = Math.sin(progress * Math.PI * 3.0D + angle * 1.7D) * 0.08D * strength;
            Vec3 pos = center.add(cos * distance - sin * lateral, 0.052D, sin * distance + cos * lateral);
            burst(level, step % 2 == 0 ? block(Blocks.DEEPSLATE) : block(Blocks.STONE),
                    pos, bursting ? 3 : 1, 0.045D * strength, 0.018D, 0.045D * strength, bursting ? 0.014D : 0.004D);
            if (bursting && step % 2 == 0) {
                add(level, ModParticles.RPG_EARTH_CHIP.get(), pos.add(0.0D, 0.08D, 0.0D),
                        0.045D, 0.035D, 0.045D, 0.024D);
            } else if (!bursting && step % 3 == 0) {
                add(level, ParticleTypes.CRIT, pos.add(0.0D, 0.04D, 0.0D), 0.018D, 0.010D, 0.018D, 0.0D);
            }
        }
    }

    private static void renderEarthSpikeColumn(ClientLevel level, Vec3 base, double baseRadius,
                                               double height, double angleOffset) {
        int layers = Math.max(5, (int) Math.ceil(height * 4.0D));
        for (int layer = 0; layer <= layers; layer++) {
            double t = layer / (double) layers;
            double layerRadius = Math.max(0.018D, baseRadius * (1.0D - t * 0.78D));
            Vec3 center = base.add(0.0D, 0.12D + height * t, 0.0D);
            int points = Math.max(5, (int) Math.ceil(layerRadius * 32.0D));
            for (int i = 0; i < points; i++) {
                double angle = angleOffset + Math.PI * 2.0D * i / points + t * 0.9D;
                Vec3 pos = center.add(Math.cos(angle) * layerRadius, 0.0D, Math.sin(angle) * layerRadius);
                add(level, layer % 2 == 0 ? block(Blocks.POINTED_DRIPSTONE) : block(Blocks.DEEPSLATE),
                        pos, 0.018D, 0.028D, 0.018D, 0.014D);
            }
            if (layer % 2 == 0) {
                add(level, ParticleTypes.CRIT, center, layerRadius, 0.035D, layerRadius, 0.006D);
            }
        }
    }

    private static void renderEarthDustWave(ClientLevel level, Vec3 center, double radius) {
        for (int ring = 0; ring < 3; ring++) {
            double ringRadius = radius * (0.42D + ring * 0.26D);
            int points = Math.max(18, (int) Math.ceil(ringRadius * 14.0D));
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2.0D * i / points + ring * 0.11D;
                Vec3 pos = center.add(Math.cos(angle) * ringRadius, 0.12D + ring * 0.03D, Math.sin(angle) * ringRadius);
                add(level, ring == 2 ? ParticleTypes.POOF : ParticleTypes.CLOUD,
                        pos, 0.055D, 0.025D, 0.055D, 0.034D);
                if (i % 4 == 0) {
                    add(level, ModParticles.RPG_EARTH_CHIP.get(), pos.add(0.0D, 0.08D, 0.0D),
                            0.050D, 0.040D, 0.050D, 0.020D);
                }
            }
        }
    }

    private static void renderGalePiercerCyclone(ClientLevel level, Vec3 center, double radius, int age, int durationTicks) {
        RandomSource random = level.getRandom();
        double visualRadius = Math.max(1.05D, radius);
        double height = Math.max(1.45D, visualRadius * 1.20D);
        double spin = age * 0.62D;
        int layers = 24;
        for (int i = 0; i < layers; i++) {
            double progress = i / (double) (layers - 1);
            double rise = Math.sin(progress * Math.PI);
            double ring = visualRadius * (0.18D + 0.56D * rise);
            double angle = spin + progress * Math.PI * 5.6D;
            Vec3 pos = center.add(Math.cos(angle) * ring, 0.12D + height * progress, Math.sin(angle) * ring);
            double swirlSpeed = 0.034D + progress * 0.020D;
            ParticleOptions particle = i % 4 == 0 ? ModParticles.RPG_QI_STREAM.get() : ModParticles.RPG_WIND_SLIVER.get();
            ClientParticleBudget.add(level, particle, pos,
                    -Math.sin(angle) * swirlSpeed,
                    0.012D + progress * 0.014D,
                    Math.cos(angle) * swirlSpeed);
        }

        int ringPoints = 18;
        double baseY = 0.18D + Math.min(0.35D, age / (double) Math.max(1, durationTicks) * 0.35D);
        for (int i = 0; i < ringPoints; i++) {
            double angle = spin * -0.75D + Math.PI * 2.0D * i / ringPoints;
            double ring = visualRadius * (0.62D + (i % 3) * 0.05D);
            Vec3 pos = center.add(Math.cos(angle) * ring, baseY, Math.sin(angle) * ring);
            ClientParticleBudget.add(level, ModParticles.RPG_WIND_SLIVER.get(), pos,
                    -Math.sin(angle) * 0.030D,
                    0.006D,
                    Math.cos(angle) * 0.030D);
        }

        for (int i = 0; i < 10; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double ring = random.nextDouble() * visualRadius * 0.36D;
            Vec3 pos = center.add(Math.cos(angle) * ring, 0.34D + random.nextDouble() * height * 0.45D, Math.sin(angle) * ring);
            ClientParticleBudget.add(level, ModParticles.RPG_QI_STREAM.get(), pos,
                    Math.cos(angle + Math.PI) * 0.026D,
                    0.018D,
                    Math.sin(angle + Math.PI) * 0.026D);
        }
    }

    private static void renderWarriorLine(ClientLevel level, Vec3 start, Vec3 end, double radius) {
        Vec3 direction = end.subtract(start);
        double length = direction.length();
        if (length <= 0.1D) {
            return;
        }
        Vec3 normal = direction.normalize();
        int points = Math.max(6, (int) Math.ceil(length * 2.6D));
        for (int i = 0; i < points; i++) {
            double progress = points <= 1 ? 0.0D : i / (double) (points - 1);
            Vec3 pos = start.add(normal.scale(length * progress));
            burst(level, block(Blocks.DEEPSLATE), pos.add(0.0D, 0.08D, 0.0D), 3, 0.08D, 0.03D, 0.08D, 0.02D);
            if (i % 2 == 0) {
                add(level, ParticleTypes.CRIT, pos.add(0.0D, 0.18D, 0.0D), 0.04D, 0.02D, 0.04D, 0.0D);
            }
        }
    }

    private static void renderGroundCleaveImpact(ClientLevel level, Vec3 start, Vec3 end) {
        Vec3 direction = end.subtract(start);
        double length = direction.length();
        if (length <= 0.1D) {
            return;
        }
        Vec3 normal = direction.normalize();
        for (int i = 0; i < 6; i++) {
            Vec3 pos = start.add(normal.scale(length * (i + 1) / 7.0D));
            burst(level, ParticleTypes.EXPLOSION, pos.add(0.0D, 0.18D, 0.0D), 1, 0.12D, 0.02D, 0.12D, 0.0D);
            burst(level, ParticleTypes.CLOUD, pos.add(0.0D, 0.28D, 0.0D), 12, 0.35D, 0.08D, 0.35D, 0.04D);
        }
    }

    private static void renderMightyStrikeImpact(ClientLevel level, Vec3 base, Vec3 directionPacket,
                                                 double radius, double height) {
        Vec3 direction = new Vec3(directionPacket.x, 0.0D, directionPacket.z);
        if (direction.lengthSqr() < 0.001D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            direction = direction.normalize();
        }
        Vec3 side = new Vec3(-direction.z, 0.0D, direction.x);
        double visualHeight = Math.max(1.0D, height);
        double visualRadius = Math.max(0.85D, radius);

        Vec3 slashTop = base.add(side.scale(-visualRadius * 0.70D))
                .subtract(direction.scale(0.22D))
                .add(0.0D, visualHeight * 0.86D, 0.0D);
        Vec3 slashBottom = base.add(side.scale(visualRadius * 0.72D))
                .add(direction.scale(0.20D))
                .add(0.0D, visualHeight * 0.24D, 0.0D);
        line(level, ParticleTypes.CRIT, slashTop, slashBottom, 0.16D, 2, 0.045D, 0.05D);
        line(level, ParticleTypes.ENCHANTED_HIT, slashTop.add(direction.scale(0.08D)),
                slashBottom.add(direction.scale(0.08D)), 0.20D, 1, 0.035D, 0.03D);

        Vec3 impact = base.add(0.0D, 0.12D, 0.0D);
        burst(level, block(Blocks.DEEPSLATE), impact, 32, visualRadius * 0.42D, 0.10D, visualRadius * 0.42D, 0.08D);
        burst(level, ParticleTypes.CLOUD, impact.add(0.0D, 0.18D, 0.0D), 22, visualRadius * 0.42D, 0.12D, visualRadius * 0.42D, 0.04D);
        burst(level, ParticleTypes.POOF, impact.add(0.0D, 0.25D, 0.0D), 12, visualRadius * 0.32D, 0.16D, visualRadius * 0.32D, 0.04D);

        for (int i = 0; i < 24; i++) {
            double angle = Math.PI * 2.0D * i / 24.0D;
            double ringRadius = visualRadius * (0.65D + (i % 3) * 0.12D);
            Vec3 ring = base.add(Math.cos(angle) * ringRadius, 0.08D, Math.sin(angle) * ringRadius);
            add(level, ParticleTypes.CRIT, ring, 0.015D, 0.015D, 0.015D, 0.01D);
            if (i % 3 == 0) {
                add(level, block(Blocks.STONE), ring.add(0.0D, -0.04D, 0.0D), 0.02D, 0.01D, 0.02D, 0.015D);
            }
        }
    }

    private static void renderStarburstStreamSlash(ClientLevel level, Vec3 center, Vec3 directionPacket,
                                                   double radius, double hitIndex, boolean finisher) {
        Vec3 forward = new Vec3(directionPacket.x, 0.0D, directionPacket.z);
        if (forward.lengthSqr() < 0.001D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            forward = forward.normalize();
        }
        Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
        double reach = Math.max(0.95D, radius * (finisher ? 1.25D : 0.92D));
        int phase = Math.max(1, (int) Math.round(hitIndex));
        boolean reverse = (phase & 1) == 0;
        double low = reverse ? -0.55D : 0.52D;
        double high = reverse ? 0.62D : -0.58D;
        Vec3 a = center.add(side.scale(-reach)).add(forward.scale(-0.18D)).add(0.0D, low, 0.0D);
        Vec3 b = center.add(side.scale(reach)).add(forward.scale(0.18D)).add(0.0D, high, 0.0D);

        line(level, reverse ? ModParticles.RPG_SPATIAL_RIFT.get() : ModParticles.RPG_QI_STREAM.get(),
                a, b, 0.12D, 2, 0.025D, 0.025D);
        line(level, ParticleTypes.ELECTRIC_SPARK, a, b, 0.16D, 1, 0.02D, 0.015D);
        burst(level, ParticleTypes.CRIT, center, finisher ? 30 : 7,
                reach * 0.34D, finisher ? 0.58D : 0.22D, reach * 0.34D, finisher ? 0.12D : 0.04D);

        if (finisher) {
            Vec3 c = center.add(side.scale(-reach)).add(forward.scale(0.18D)).add(0.0D, 0.62D, 0.0D);
            Vec3 d = center.add(side.scale(reach)).add(forward.scale(-0.18D)).add(0.0D, -0.58D, 0.0D);
            line(level, ModParticles.RPG_QI_STREAM.get(), c, d, 0.10D, 3, 0.035D, 0.035D);
            line(level, ParticleTypes.END_ROD, c, d, 0.15D, 1, 0.025D, 0.02D);
            burst(level, ParticleTypes.END_ROD, center, 18, 0.16D, 0.16D, 0.16D, 0.08D);
            burst(level, ModParticles.RPG_SPIRIT_MOTE.get(), center, 34,
                    reach * 0.48D, 0.72D, reach * 0.48D, 0.10D);
        }
    }

    private static void renderNoviceCourageSlash(ClientLevel level, Vec3 base, Vec3 directionPacket,
                                                 double radius, double height) {
        Vec3 direction = new Vec3(directionPacket.x, 0.0D, directionPacket.z);
        if (direction.lengthSqr() < 0.001D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            direction = direction.normalize();
        }
        Vec3 side = new Vec3(-direction.z, 0.0D, direction.x);
        double visualHeight = Math.max(0.85D, height);
        double visualRadius = Math.max(0.75D, radius);
        Vec3 slashA = base.add(side.scale(-visualRadius * 0.55D)).add(0.0D, visualHeight * 0.78D, 0.0D);
        Vec3 slashB = base.add(side.scale(visualRadius * 0.60D)).add(direction.scale(0.18D)).add(0.0D, visualHeight * 0.30D, 0.0D);
        line(level, ParticleTypes.SWEEP_ATTACK, slashA, slashB, 0.32D, 1, 0.02D, 0.0D);
        line(level, ParticleTypes.CRIT, slashA, slashB, 0.18D, 2, 0.035D, 0.045D);
        burst(level, ParticleTypes.POOF, base.add(0.0D, 0.18D, 0.0D), 12, visualRadius * 0.30D, 0.12D, visualRadius * 0.30D, 0.04D);
    }

    private static void renderNoviceGroundStomp(ClientLevel level, Vec3 center, double radius) {
        burst(level, block(Blocks.DIRT), center.add(0.0D, 0.12D, 0.0D), 44, radius * 0.42D, 0.12D, radius * 0.42D, 0.12D);
        burst(level, block(Blocks.STONE), center.add(0.0D, 0.18D, 0.0D), 28, radius * 0.32D, 0.18D, radius * 0.32D, 0.10D);
        burst(level, ParticleTypes.CLOUD, center.add(0.0D, 0.20D, 0.0D), 20, radius * 0.34D, 0.10D, radius * 0.34D, 0.04D);
        int steps = Math.max(16, (int) Math.ceil(radius * 10.0D));
        for (int i = 0; i < steps; i++) {
            double angle = Math.PI * 2.0D * i / steps;
            Vec3 pos = center.add(Math.cos(angle) * radius, 0.08D, Math.sin(angle) * radius);
            add(level, block(Blocks.DEEPSLATE), pos, 0.02D, 0.01D, 0.02D, 0.02D);
            if (i % 3 == 0) {
                add(level, ParticleTypes.CRIT, pos.add(0.0D, 0.10D, 0.0D), 0.02D, 0.02D, 0.02D, 0.0D);
            }
        }
    }

    private static void renderFrozenShell(ClientLevel level, Vec3 center, double width, double height, int age) {
        if (age % 4 != 0) {
            return;
        }
        double shellWidth = Math.max(0.55D, width * 0.72D);
        double minY = center.y - height * 0.50D + 0.12D;
        double maxY = center.y + height * 0.50D + 0.10D;
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2.0D * i / 12.0D;
            double x = center.x + Math.cos(angle) * shellWidth;
            double z = center.z + Math.sin(angle) * shellWidth;
            double y = minY + (maxY - minY) * (i % 4) / 3.0D;
            Vec3 pos = new Vec3(x, y, z);
            add(level, ParticleTypes.SNOWFLAKE, pos, 0.015D, 0.015D, 0.015D, 0.0D);
            if (i % 3 == 0) {
                add(level, block(Blocks.PACKED_ICE), pos, 0.01D, 0.01D, 0.01D, 0.0D);
            }
        }
    }

    private static void renderMonsterAura(ClientLevel level, Vec3 center, double radius, int age, int variant) {
        if (age % 2 != 0) {
            return;
        }
        ParticleOptions main = switch (variant) {
            case 1 -> ParticleTypes.REVERSE_PORTAL;
            case 2 -> ParticleTypes.ELECTRIC_SPARK;
            case 3 -> ParticleTypes.SNOWFLAKE;
            default -> ParticleTypes.CRIT;
        };
        ParticleOptions accent = switch (variant) {
            case 1 -> ParticleTypes.SOUL;
            case 2 -> ParticleTypes.END_ROD;
            case 3 -> block(Blocks.PACKED_ICE);
            default -> ParticleTypes.DAMAGE_INDICATOR;
        };
        double spin = age * (variant == 2 ? 0.36D : 0.18D);
        double ring = Math.max(0.75D, radius * 0.62D);
        for (int i = 0; i < 10; i++) {
            double angle = spin + Math.PI * 2.0D * i / 10.0D;
            Vec3 pos = center.add(Math.cos(angle) * ring, 0.18D + (i % 3) * 0.34D, Math.sin(angle) * ring);
            add(level, main, pos, 0.035D, 0.045D, 0.035D, variant == 2 ? 0.025D : 0.012D);
            if (i % 3 == 0) {
                add(level, accent, pos.add(0.0D, 0.08D, 0.0D), 0.025D, 0.025D, 0.025D, 0.006D);
            }
        }
    }

    private static void renderMonsterConeWarning(ClientLevel level, Vec3 origin, Vec3 directionPacket, double range, int age) {
        Vec3 direction = new Vec3(directionPacket.x, 0.0D, directionPacket.z);
        if (direction.lengthSqr() < 0.001D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            direction = direction.normalize();
        }
        double halfAngle = Math.toRadians(42.0D);
        double baseAngle = Math.atan2(direction.z, direction.x);
        double pulse = 0.16D + (age % 12) * 0.012D;
        for (double r = 1.0D; r <= range; r += 0.85D) {
            int steps = Math.max(5, (int) Math.ceil(r * 3.2D));
            for (int i = 0; i <= steps; i++) {
                double t = -halfAngle + halfAngle * 2.0D * i / steps;
                Vec3 pos = origin.add(Math.cos(baseAngle + t) * r, pulse, Math.sin(baseAngle + t) * r);
                add(level, i == 0 || i == steps ? MONSTER_WARNING_EDGE : MONSTER_WARNING,
                        pos, 0.01D, 0.01D, 0.01D, 0.0D);
            }
        }
    }

    private static void renderMonsterCircleWarning(ClientLevel level, Vec3 center, double radius,
                                                   ParticleOptions fill, int age) {
        double y = 0.12D + (age % 10) * 0.01D;
        for (double r = radius; r >= Math.max(0.75D, radius * 0.35D); r -= 0.80D) {
            int steps = Math.max(22, (int) Math.ceil(r * 12.0D));
            for (int i = 0; i < steps; i++) {
                double angle = Math.PI * 2.0D * i / steps;
                Vec3 pos = center.add(Math.cos(angle) * r, y, Math.sin(angle) * r);
                add(level, r >= radius - 0.1D ? MONSTER_WARNING_EDGE : fill,
                        pos, 0.01D, 0.01D, 0.01D, 0.0D);
            }
        }
    }

    private static void renderMonsterRingWarning(ClientLevel level, Vec3 center, double radius,
                                                 ParticleOptions fill, int age) {
        double y = 0.12D + (age % 12) * 0.008D;
        for (double r = radius - 0.8D; r <= radius; r += 0.35D) {
            int steps = Math.max(30, (int) Math.ceil(r * 14.0D));
            for (int i = 0; i < steps; i++) {
                double angle = Math.PI * 2.0D * i / steps;
                Vec3 pos = center.add(Math.cos(angle) * r, y, Math.sin(angle) * r);
                add(level, r >= radius - 0.1D ? MONSTER_WARNING_EDGE : fill,
                        pos, 0.01D, 0.01D, 0.01D, 0.0D);
            }
        }
    }

    private static void renderMonsterBruteImpact(ClientLevel level, Vec3 origin, Vec3 directionPacket, double range) {
        Vec3 direction = new Vec3(directionPacket.x, 0.0D, directionPacket.z);
        if (direction.lengthSqr() < 0.001D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            direction = direction.normalize();
        }
        Vec3 end = origin.add(direction.scale(range));
        burst(level, ParticleTypes.SONIC_BOOM, origin.add(0.0D, 0.95D, 0.0D), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        line(level, block(Blocks.DEEPSLATE), origin.add(0.0D, 0.16D, 0.0D), end.add(0.0D, 0.16D, 0.0D), 0.45D, 5, 0.11D, 0.04D);
        line(level, ParticleTypes.CRIT, origin.add(0.0D, 0.50D, 0.0D), end.add(0.0D, 0.65D, 0.0D), 0.38D, 3, 0.10D, 0.06D);
    }

    private static void renderMonsterVoidImpact(ClientLevel level, Vec3 center, double radius) {
        burst(level, ParticleTypes.REVERSE_PORTAL, center.add(0.0D, 0.9D, 0.0D), 90, radius * 0.45D, 0.95D, radius * 0.45D, 0.14D);
        burst(level, ParticleTypes.SOUL, center.add(0.0D, 0.55D, 0.0D), 34, radius * 0.35D, 0.50D, radius * 0.35D, 0.045D);
        burst(level, ParticleTypes.ENCHANT, center.add(0.0D, 0.75D, 0.0D), 28, radius * 0.35D, 0.42D, radius * 0.35D, 0.12D);
    }

    private static void renderMonsterStormImpact(ClientLevel level, Vec3 center, double radius) {
        Vec3 top = center.add(0.0D, 5.8D, 0.0D);
        line(level, ParticleTypes.ELECTRIC_SPARK, top, center.add(0.0D, 0.15D, 0.0D), 0.28D, 4, 0.08D, 0.08D);
        burst(level, ParticleTypes.END_ROD, center.add(0.0D, 0.35D, 0.0D), 22, radius * 0.35D, 0.30D, radius * 0.35D, 0.03D);
        burst(level, ParticleTypes.ELECTRIC_SPARK, center.add(0.0D, 0.85D, 0.0D), 80, radius * 0.45D, 0.70D, radius * 0.45D, 0.20D);
    }

    private static void renderMonsterFrostImpact(ClientLevel level, Vec3 center, double radius) {
        burst(level, block(Blocks.BLUE_ICE), center.add(0.0D, 0.20D, 0.0D), 70, radius * 0.55D, 0.25D, radius * 0.55D, 0.10D);
        burst(level, ParticleTypes.SNOWFLAKE, center.add(0.0D, 0.75D, 0.0D), 110, radius * 0.62D, 0.70D, radius * 0.62D, 0.09D);
        burst(level, ParticleTypes.CLOUD, center.add(0.0D, 0.40D, 0.0D), 28, radius * 0.42D, 0.22D, radius * 0.42D, 0.025D);
    }

    private static void renderMonsterSpawn(ClientLevel level, Vec3 center, double scale) {
        burst(level, ParticleTypes.PORTAL, center.add(0.0D, 1.0D, 0.0D), (int) (45 + scale * 12), 0.85D, 1.0D, 0.85D, 0.10D);
        burst(level, ParticleTypes.POOF, center.add(0.0D, 0.45D, 0.0D), 24, 0.65D, 0.35D, 0.65D, 0.05D);
    }

    private static void renderMonsterDeath(ClientLevel level, Vec3 center, double scale) {
        burst(level, ParticleTypes.EXPLOSION, center.add(0.0D, 0.80D, 0.0D), 2, 0.25D, 0.25D, 0.25D, 0.0D);
        burst(level, ParticleTypes.SOUL, center.add(0.0D, 0.95D, 0.0D), (int) (34 + scale * 8), 0.75D, 0.85D, 0.75D, 0.08D);
        burst(level, ParticleTypes.SMOKE, center.add(0.0D, 0.50D, 0.0D), 28, 0.65D, 0.45D, 0.65D, 0.05D);
    }

    private static void renderMonsterEnrage(ClientLevel level, Vec3 center, double scale) {
        burst(level, ParticleTypes.FLAME, center.add(0.0D, 0.95D, 0.0D), (int) (55 + scale * 12), 0.65D, 0.75D, 0.65D, 0.12D);
        burst(level, ParticleTypes.CRIT, center.add(0.0D, 1.1D, 0.0D), 26, 0.42D, 0.58D, 0.42D, 0.08D);
        burst(level, ParticleTypes.DAMAGE_INDICATOR, center.add(0.0D, 1.0D, 0.0D), 18, 0.40D, 0.36D, 0.40D, 0.03D);
    }

    private static void renderElementWingCast(ClientLevel level, Vec3 center, ParticleOptions main, ParticleOptions accent) {
        Vec3 chest = center.add(0.0D, 0.24D, 0.0D);
        burst(level, main, chest, 78, 0.92D, 0.58D, 0.92D, 0.12D);
        burst(level, accent, chest.add(0.0D, 0.10D, 0.0D), 54, 0.64D, 0.46D, 0.64D, 0.10D);
        for (int side : new int[]{-1, 1}) {
            Vec3 root = chest.add(side * 0.18D, 0.05D, 0.0D);
            Vec3 upper = chest.add(side * 1.42D, 0.98D, -0.22D);
            Vec3 middle = chest.add(side * 1.86D, 0.24D, -0.38D);
            Vec3 lower = chest.add(side * 1.28D, -0.62D, -0.22D);
            line(level, accent, root, upper, 0.14D, 3, 0.025D, 0.024D);
            line(level, main, root, middle, 0.14D, 3, 0.030D, 0.022D);
            line(level, main, root, lower, 0.15D, 3, 0.030D, 0.022D);
            line(level, accent, upper, middle, 0.16D, 2, 0.024D, 0.018D);
            line(level, accent, middle, lower, 0.16D, 2, 0.024D, 0.018D);
            for (int i = 0; i < 7; i++) {
                double t = (i + 1.0D) / 8.0D;
                Vec3 featherRoot = root.lerp(middle, t).add(0.0D, 0.16D - t * 0.28D, 0.0D);
                Vec3 featherTip = upper.lerp(lower, t).add(side * (0.16D + t * 0.26D), 0.0D, -0.08D);
                line(level, main, featherRoot, featherTip, 0.18D, 2, 0.026D, 0.018D);
            }
        }
    }

    private static void line(ClientLevel level, ParticleOptions particle, Vec3 from, Vec3 to,
                             double stepSize, int count, double spread, double speed) {
        Vec3 direction = to.subtract(from);
        double length = direction.length();
        if (length <= 0.1D) {
            return;
        }
        int steps = Math.max(2, Math.min(192, (int) Math.ceil(length / Math.max(.1, stepSize)) + 1));
        for (int i = 0; i < steps; i++) {
            Vec3 pos = from.lerp(to, i / (double) (steps - 1));
            burst(level, particle, pos, count, spread, spread, spread, speed);
        }
    }

    private static void renderRiftWeaponSignature(ClientLevel level, SkillVisualEffectPacket packet) {
        int effectType = packet.durationTicks();
        Vec3 center = pos(packet);
        double radius = Math.max(0.72D, Math.min(3.2D, packet.radius() * Math.max(0.65F, packet.scale())));
        ParticleOptions primary = riftWeaponPrimary(effectType);
        ParticleOptions accent = riftWeaponAccent(effectType);
        double angle = effectType * 2.399963229728653D;

        switch (effectType) {
            case RiftWeaponEffectEntity.RIFT_JUDICATOR,
                 RiftWeaponEffectEntity.SHADOWSTEP,
                 RiftWeaponEffectEntity.VENOMFANG,
                 RiftWeaponEffectEntity.BLOODTRACE_MARK,
                 RiftWeaponEffectEntity.NIGHTCROW_COUNTER,
                 RiftWeaponEffectEntity.SOULBREAKER,
                 RiftWeaponEffectEntity.PHANTOM_FANG ->
                    renderRiftWeaponSlash(level, center, radius, angle, primary, accent, false);
            case RiftWeaponEffectEntity.BLOODTRACE_BURST,
                 RiftWeaponEffectEntity.NIGHTCROW_EVADE ->
                    renderRiftWeaponSlash(level, center, radius * 1.12D, angle, primary, accent, true);
            case RiftWeaponEffectEntity.VOID_FAULT,
                 RiftWeaponEffectEntity.ABYSS_ECHO,
                 RiftWeaponEffectEntity.GATEBREAKER ->
                    renderRiftWeaponImpact(level, center, radius, angle, primary, accent);
            case RiftWeaponEffectEntity.TEMPEST,
                 RiftWeaponEffectEntity.VOID_DRAW,
                 RiftWeaponEffectEntity.MIASMA_VINE ->
                    renderRiftWeaponVortex(level, center, radius, angle, primary, accent);
            case RiftWeaponEffectEntity.THUNDERCALL,
                 RiftWeaponEffectEntity.THUNDERFEATHER ->
                    renderRiftWeaponLance(level, center, radius, angle, primary, accent);
            default -> renderRiftWeaponStar(level, center, radius, angle, primary, accent);
        }
        burst(level, accent, center, 8, radius * 0.32D, radius * 0.28D, radius * 0.32D, 0.12D);
    }

    private static ParticleOptions riftWeaponPrimary(int effectType) {
        return switch (effectType) {
            case RiftWeaponEffectEntity.RIFT_JUDICATOR -> ModParticles.RPG_SWORD_GLINT.get();
            case RiftWeaponEffectEntity.VOID_FAULT, RiftWeaponEffectEntity.VOID_DRAW -> ModParticles.RPG_VOID_MOTE.get();
            case RiftWeaponEffectEntity.STARFALL, RiftWeaponEffectEntity.ASTRAL -> ModParticles.RPG_STAR_MOTE.get();
            case RiftWeaponEffectEntity.JUDGMENT -> ModParticles.RPG_RUNE_GLYPH.get();
            case RiftWeaponEffectEntity.ABYSS_ECHO -> ModParticles.RPG_SONIC_RING.get();
            case RiftWeaponEffectEntity.GATEBREAKER -> ModParticles.RPG_ROCK_FRAGMENT.get();
            case RiftWeaponEffectEntity.SHADOWSTEP, RiftWeaponEffectEntity.NIGHTCROW_EVADE,
                 RiftWeaponEffectEntity.NIGHTCROW_COUNTER, RiftWeaponEffectEntity.PHANTOM_FANG -> ModParticles.RPG_SHADOW_WISP.get();
            case RiftWeaponEffectEntity.VENOMFANG, RiftWeaponEffectEntity.MIASMA_VINE -> ModParticles.RPG_POISON_MOTE.get();
            case RiftWeaponEffectEntity.BLOODTRACE_MARK, RiftWeaponEffectEntity.BLOODTRACE_BURST,
                 RiftWeaponEffectEntity.BLOODTHORN -> ModParticles.RPG_BLOOD_DROP.get();
            case RiftWeaponEffectEntity.SOULBREAKER -> ModParticles.RPG_SOUL_FLAME.get();
            case RiftWeaponEffectEntity.APPRENTICE -> ModParticles.RPG_MANA_SPARK.get();
            case RiftWeaponEffectEntity.PYROCORE -> ModParticles.RPG_EMBER.get();
            case RiftWeaponEffectEntity.THUNDERCALL, RiftWeaponEffectEntity.THUNDERFEATHER -> ModParticles.RPG_THUNDER_ARC.get();
            case RiftWeaponEffectEntity.FROSTSTAR, RiftWeaponEffectEntity.FROSTMOON -> ModParticles.RPG_ICE_SHARD.get();
            case RiftWeaponEffectEntity.TEMPEST -> ModParticles.RPG_WIND_SLIVER.get();
            case RiftWeaponEffectEntity.DAWNSTAR -> ModParticles.RPG_SUN_FLARE.get();
            default -> ModParticles.RPG_SPARK.get();
        };
    }

    private static ParticleOptions riftWeaponAccent(int effectType) {
        return switch (effectType) {
            case RiftWeaponEffectEntity.RIFT_JUDICATOR, RiftWeaponEffectEntity.JUDGMENT,
                 RiftWeaponEffectEntity.GATEBREAKER, RiftWeaponEffectEntity.DAWNSTAR -> ModParticles.RPG_GOLDEN_SPARK.get();
            case RiftWeaponEffectEntity.VOID_FAULT, RiftWeaponEffectEntity.ABYSS_ECHO,
                 RiftWeaponEffectEntity.SHADOWSTEP, RiftWeaponEffectEntity.NIGHTCROW_EVADE,
                 RiftWeaponEffectEntity.NIGHTCROW_COUNTER, RiftWeaponEffectEntity.PHANTOM_FANG,
                 RiftWeaponEffectEntity.VOID_DRAW -> ModParticles.RPG_SPATIAL_RIFT.get();
            case RiftWeaponEffectEntity.STARFALL, RiftWeaponEffectEntity.ASTRAL -> ModParticles.RPG_MANA_SPARK.get();
            case RiftWeaponEffectEntity.VENOMFANG, RiftWeaponEffectEntity.MIASMA_VINE -> ModParticles.RPG_SPORE_MOTE.get();
            case RiftWeaponEffectEntity.BLOODTRACE_MARK, RiftWeaponEffectEntity.BLOODTRACE_BURST,
                 RiftWeaponEffectEntity.BLOODTHORN -> ModParticles.RPG_KNIFE_FLASH.get();
            case RiftWeaponEffectEntity.SOULBREAKER -> ModParticles.RPG_CURSE_MOTE.get();
            case RiftWeaponEffectEntity.APPRENTICE -> ModParticles.RPG_RUNE_GLYPH.get();
            case RiftWeaponEffectEntity.PYROCORE -> ModParticles.RPG_LAVA_SPARK.get();
            case RiftWeaponEffectEntity.THUNDERCALL, RiftWeaponEffectEntity.THUNDERFEATHER -> ModParticles.RPG_LIGHTNING_SPARK.get();
            case RiftWeaponEffectEntity.FROSTSTAR, RiftWeaponEffectEntity.FROSTMOON -> ModParticles.RPG_FROST_MIST.get();
            case RiftWeaponEffectEntity.TEMPEST -> ModParticles.RPG_QI_STREAM.get();
            default -> ModParticles.RPG_STAR_MOTE.get();
        };
    }

    private static void renderRiftWeaponSlash(ClientLevel level, Vec3 center, double radius, double angle,
                                              ParticleOptions primary, ParticleOptions accent, boolean cross) {
        Vec3 direction = new Vec3(Math.cos(angle), 0.42D, Math.sin(angle)).normalize().scale(radius);
        line(level, primary, center.subtract(direction), center.add(direction), 0.13D, 1, 0.025D, 0.04D);
        Vec3 edge = new Vec3(-direction.z, 0.0D, direction.x).normalize().scale(0.14D);
        line(level, accent, center.subtract(direction).add(edge), center.add(direction).add(edge),
                0.18D, 1, 0.02D, 0.03D);
        if (cross) {
            Vec3 second = new Vec3(-direction.z, 0.52D * radius, direction.x).normalize().scale(radius * 0.92D);
            line(level, accent, center.subtract(second), center.add(second), 0.13D, 1, 0.025D, 0.04D);
        }
    }

    private static void renderRiftWeaponImpact(ClientLevel level, Vec3 center, double radius, double angle,
                                               ParticleOptions primary, ParticleOptions accent) {
        for (int i = 0; i < 28; i++) {
            double theta = angle + Math.PI * 2.0D * i / 28.0D;
            Vec3 point = center.add(Math.cos(theta) * radius, -0.38D, Math.sin(theta) * radius);
            add(level, i % 4 == 0 ? accent : primary, point, 0.02D, 0.03D, 0.02D, 0.04D);
        }
        for (int i = 0; i < 8; i++) {
            double theta = angle + Math.PI * 2.0D * i / 8.0D;
            line(level, accent, center.add(0.0D, -0.35D, 0.0D),
                    center.add(Math.cos(theta) * radius * 1.15D, 0.05D, Math.sin(theta) * radius * 1.15D),
                    0.24D, 1, 0.03D, 0.05D);
        }
    }

    private static void renderRiftWeaponStar(ClientLevel level, Vec3 center, double radius, double angle,
                                             ParticleOptions primary, ParticleOptions accent) {
        Vec3[] points = new Vec3[5];
        for (int i = 0; i < points.length; i++) {
            double theta = angle + Math.PI * 2.0D * i / points.length;
            points[i] = center.add(Math.cos(theta) * radius, Math.sin(theta) * radius, 0.0D);
        }
        for (int i = 0; i < points.length; i++) {
            line(level, i % 2 == 0 ? primary : accent, points[i], points[(i + 2) % points.length],
                    0.18D, 1, 0.02D, 0.03D);
        }
    }

    private static void renderRiftWeaponVortex(ClientLevel level, Vec3 center, double radius, double angle,
                                               ParticleOptions primary, ParticleOptions accent) {
        for (int i = 0; i < 36; i++) {
            double progress = i / 35.0D;
            double theta = angle + progress * Math.PI * 4.5D;
            double localRadius = radius * (1.0D - progress * 0.42D);
            Vec3 point = center.add(Math.cos(theta) * localRadius,
                    (progress - 0.5D) * radius * 1.5D, Math.sin(theta) * localRadius);
            add(level, i % 5 == 0 ? accent : primary, point, 0.025D, 0.025D, 0.025D, 0.05D);
        }
    }

    private static void renderRiftWeaponLance(ClientLevel level, Vec3 center, double radius, double angle,
                                              ParticleOptions primary, ParticleOptions accent) {
        Vec3 axis = new Vec3(Math.cos(angle), 0.24D, Math.sin(angle)).normalize().scale(radius * 1.35D);
        line(level, primary, center.subtract(axis), center.add(axis), 0.12D, 1, 0.02D, 0.05D);
        for (int side : new int[]{-1, 1}) {
            Vec3 branch = new Vec3(-axis.z * side, radius * 0.55D, axis.x * side).normalize().scale(radius * 0.72D);
            line(level, accent, center, center.add(branch), 0.14D, 1, 0.02D, 0.05D);
        }
    }

    private static void burst(ClientLevel level, ParticleOptions particle, Vec3 pos, int count,
                              double xSpread, double ySpread, double zSpread, double speed) {
        for (int i = 0; i < count; i++) {
            add(level, particle, pos, xSpread, ySpread, zSpread, speed);
        }
    }

    private static void add(ClientLevel level, ParticleOptions particle, Vec3 pos,
                            double xSpread, double ySpread, double zSpread, double speed) {
        RandomSource random = level.getRandom();
        double vx = randomCentered(random, xSpread);
        double vy = randomCentered(random, ySpread);
        double vz = randomCentered(random, zSpread);
        ClientParticleBudget.add(level, particle,
                pos.add(randomCentered(random, xSpread), randomCentered(random, ySpread), randomCentered(random, zSpread)),
                vx * speed,
                vy * speed,
                vz * speed
        );
    }

    private static double randomCentered(RandomSource random, double scale) {
        return (random.nextDouble() - 0.5D) * scale;
    }

    private static BlockParticleOption block(net.minecraft.world.level.block.Block block) {
        return new BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState());
    }

    private static Vec3 pos(SkillVisualEffectPacket packet) {
        return new Vec3(packet.x(), packet.y(), packet.z());
    }

    private static Vec3 target(SkillVisualEffectPacket packet) {
        return new Vec3(packet.targetX(), packet.targetY(), packet.targetZ());
    }

    private record RpgLayer(String effectId, double radius, float scale, int durationTicks) {
    }

    private static final class ActiveEffect {
        private final SkillVisualEffectPacket packet;
        private int age;

        private ActiveEffect(SkillVisualEffectPacket packet) {
            this.packet = packet;
        }
    }
}
