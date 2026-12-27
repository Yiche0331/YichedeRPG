package com.yichede.yichederrpg.client.effect;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.effect.RpgEffectManager;
import com.yichede.yichederrpg.network.packet.RpgEffectPacket;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class ClientRpgEffects {
    private static final int MAX_ACTIVE_EFFECTS = 64;
    private static final List<ActiveEffect> ACTIVE = new ArrayList<>();
    private static ClientLevel world;

    private static void world(ClientLevel level) {
        if (world != level) { world = level; ACTIVE.clear(); }
        BossEffectRenderer.world(level);
        BindingChainEffectRenderer.world(level);
        BreakthroughEffectRenderer.world(level);
        com.yichede.yichederrpg.client.particle.ClientParticleBudget.world(level);
    }

    private ClientRpgEffects() {
    }

    public static void handle(RpgEffectPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        play(level, packet);
    }

    public static void removeNear(ClientLevel level, String id, Vec3 pos, double radius) {
        world(level);
        ACTIVE.removeIf(effect -> id.equals(effect.packet.effectId())
                && pos(effect.packet).distanceToSqr(pos) <= radius * radius);
    }

    public static void playLocal(ClientLevel level, String effectId, Vec3 pos, Vec3 target,
                                 double radius, float scale, int durationTicks, long seed) {
        if (level == null || effectId == null || pos == null || target == null) {
            return;
        }
        play(level, new RpgEffectPacket(
                effectId,
                pos.x,
                pos.y,
                pos.z,
                target.x,
                target.y,
                target.z,
                (float) radius,
                scale,
                durationTicks,
                seed
        ));
    }

    private static void play(ClientLevel level, RpgEffectPacket packet) {
        world(level);
        if (!com.yichede.yichederrpg.effect.EffectPolicy.valid(packet)
                || !packet.dimension().isEmpty() && !packet.dimension().equals(level.dimension().identifier().toString())
                || packet.endsAt() > 0 && packet.endsAt() <= level.getGameTime()) return;
        if (BossEffectRenderer.accepts(packet.effectId())) { BossEffectRenderer.receive(level, packet); return; }
        if (com.yichede.yichederrpg.effect.BreakthroughVisuals.ID.equals(packet.effectId())) {
            BreakthroughEffectRenderer.receive(level, packet);
            return;
        }
        // Cull individual samples, not only the emitter: a distant beam may end beside the camera.
        if (packet.durationTicks() > 0 && isPersistentEffect(packet.effectId())) {
            renderPersistent(level, packet, 0, RandomSource.create(packet.seed()));
            if (ACTIVE.size() >= MAX_ACTIVE_EFFECTS) {
                ACTIVE.remove(0);
            }
            ACTIVE.add(new ActiveEffect(packet));
            return;
        }

        renderImmediate(level, packet, RandomSource.create(packet.seed()));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        world(level);
        BossEffectRenderer.tick(level);
        BreakthroughEffectRenderer.tick(level);
        if (level == null) return;

        Iterator<ActiveEffect> iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            ActiveEffect effect = iterator.next();
            if (effect.age++ >= effect.packet.durationTicks()
                    || effect.packet.endsAt() > 0 && level.getGameTime() >= effect.packet.endsAt()) {
                iterator.remove();
                continue;
            }
            renderPersistent(level, effect.packet, effect.age, RandomSource.create(effect.packet.seed() + effect.age));
        }
    }

    private static void renderImmediate(ClientLevel level, RpgEffectPacket packet, RandomSource random) {
        Vec3 pos = pos(packet);
        Vec3 target = target(packet);
        // Wings are template-only. Other effects already have their own complete choreography;
        // adding the old overlay first doubled emission and could exhaust the budget before the main cue.
        if (packet.effectId().startsWith("element_wings_")) {
            RpgEffectTemplates.renderImmediateOverlay(level, packet, pos, target, random);
            return;
        }
        switch (packet.effectId()) {
            case RpgEffectManager.SLASH_LIGHT -> renderSlashLight(level, pos, target, packet.radius(), random);
            case RpgEffectManager.SLASH_LINE -> renderSlashLine(level, pos, target, packet.radius(), packet.scale(), random);
            case RpgEffectManager.ICE_BURST -> renderIceBurst(level, pos, packet.radius(), packet.scale(), random);
            case RpgEffectManager.RIFT_BEAM -> renderRiftBeam(level, pos, packet.radius(), packet.scale(), 0, random);
            case RpgEffectManager.FIREBALL_CAST -> renderFireballCast(level, pos, target, packet.radius(), random);
            case RpgEffectManager.FIREBALL_FIZZLE -> renderFireballFizzle(level, pos, packet.radius(), random);
            case RpgEffectManager.FIREBALL_EXPLODE -> renderFireballExplode(level, pos, target, packet.radius(), random);
            case RpgEffectManager.METEOR_CAST -> renderMeteorCast(level, pos, target, packet.radius(), random);
            case RpgEffectManager.METEOR_ENTRY -> renderMeteorEntry(level, pos, target, packet.radius(), random);
            case RpgEffectManager.METEOR_STEAM -> renderMeteorSteam(level, pos, packet.radius(), random);
            case RpgEffectManager.METEOR_IMPACT -> renderMeteorImpact(level, pos, packet.radius(), packet.scale(), random);
            case RpgEffectManager.BLIZZARD_CAST -> renderBlizzardCast(level, pos, target, random);
            case RpgEffectManager.BLIZZARD_CHILL -> renderBlizzardChill(level, pos, packet.radius(), packet.scale(), random);
            case RpgEffectManager.FIRE_PROJECTILE -> renderFireProjectile(level, pos, target, random);
            case RpgEffectManager.FROST_PROJECTILE -> renderFrostProjectile(level, pos, target, random);
            case RpgEffectManager.LIGHTNING_BURST -> renderLightningBurst(level, pos, packet.radius(), packet.scale(), random);
            case RpgEffectManager.LIGHTNING_LINE -> renderLightningLine(level, pos, target, packet.radius(), random);
            case RpgEffectManager.EARTH_RUPTURE -> renderEarthRupture(level, pos, packet.radius(), packet.scale(), random);
            case RpgEffectManager.EARTH_LINE -> renderEarthLine(level, pos, target, packet.radius(), packet.scale(), random);
            case RpgEffectManager.SMOKE_CLOUD -> renderSmokeCloud(level, pos, packet.radius(), packet.scale(), random);
            case RpgEffectManager.HEAL_BLOOM -> renderHealBloom(level, pos, packet.radius(), packet.scale(), random);
            case RpgEffectManager.GUARD_AURA -> renderGuardAura(level, pos, packet.radius(), packet.scale(), 0, random);
            case RpgEffectManager.SOUL_BURST -> renderSoulBurst(level, pos, packet.radius(), packet.scale(), random);
            case RpgEffectManager.SHADOW_BURST -> renderShadowBurst(level, pos, target, packet.radius(), packet.scale(), random);
            case RpgEffectManager.WIND_SWIRL -> renderWindSwirl(level, pos, packet.radius(), packet.scale(), 0, random);
            case RpgEffectManager.WIND_LINE -> renderWindLine(level, pos, target, packet.radius(), packet.scale(), random);
            case RpgEffectManager.POISON_BURST -> renderPoisonBurst(level, pos, packet.radius(), packet.scale(), random);
            case RpgEffectManager.MANA_TRAIL -> renderManaTrail(level, pos, target, packet.radius(), random);
            case RpgEffectManager.SPIRIT_BULLET_LINE -> renderSpiritBulletLine(level, pos, target, packet.radius(), packet.scale(), random);
            case RpgEffectManager.SPIRIT_FALLING_ROUND -> renderSpiritFallingRound(level, pos, target, packet.radius(), packet.scale(), random);
            case RpgEffectManager.MANA_BURST -> renderManaBurst(level, pos, packet.radius(), packet.scale(), random);
            case RpgEffectManager.ARCANE_BURST -> renderArcaneBurst(level, pos, packet.radius(), packet.scale(), random);
            case RpgEffectManager.ICE_SHELL -> renderIceShell(level, pos, packet.radius(), packet.scale(), 0, random);
            case RpgEffectManager.BINDING_CAGE_BURST ->
                    renderBindingCageWithChains(level, pos, packet.radius(), packet.scale(), true, random);
            case RpgEffectManager.BINDING_CAGE_SUSTAIN ->
                    renderBindingCageWithChains(level, pos, packet.radius(), packet.scale(), false, random);
            case RpgEffectManager.BINDING_CAGE_BREAK -> {
                BindingChainEffectRenderer.show(level, pos, packet.radius(), packet.scale(), BindingChainEffectRenderer.Mode.BREAK);
                    renderBindingCageBreak(level, pos, packet.radius(), packet.scale(), random);
            }
            case RpgEffectManager.RED_CARPET_CIRCLE,
                 RpgEffectManager.RED_CARPET_LINE,
                 RpgEffectManager.RED_CARPET_CONE,
                 RpgEffectManager.RED_CARPET_RING,
                 RpgEffectManager.RED_CARPET_CROSS -> renderRedCarpetWarning(level, packet, pos, target, 0, random);
            case RpgEffectManager.RED_CARPET_CIRCLE_IMPACT -> renderRedCarpetCircleImpact(level, pos, packet.radius(), random);
            case RpgEffectManager.RED_CARPET_LINE_IMPACT -> renderRedCarpetLineImpact(level, pos, target, packet.radius(), random);
            case RpgEffectManager.RED_CARPET_CONE_IMPACT -> renderRedCarpetConeImpact(level, pos, target, packet.radius(), random);
            case RpgEffectManager.RED_CARPET_RING_IMPACT -> renderRedCarpetRingImpact(level, pos, packet.scale(), packet.radius(), random);
            case RpgEffectManager.RED_CARPET_CROSS_IMPACT -> renderRedCarpetCrossImpact(level, pos, target, packet.radius(), random);
            default -> {
            }
        }
    }

    private static void renderPersistent(ClientLevel level, RpgEffectPacket packet, int age, RandomSource random) {
        Vec3 pos = pos(packet);
        Vec3 target = target(packet);
        // Ten visual updates/second; particle lifetimes interpolate the gaps. Never gates boss geometry.
        if ((age & 1) != 0) return;
        if (RpgEffectManager.RIFT_BEAM.equals(packet.effectId())) {
            renderRiftBeam(level, pos, packet.radius(), packet.scale(), age, random);
        } else if (RpgEffectManager.BLIZZARD_FIELD.equals(packet.effectId())) {
            renderBlizzardField(level, pos, packet.radius(), packet.scale(), age, random);
        } else if (RpgEffectManager.WIND_SWIRL.equals(packet.effectId())) {
            renderWindSwirl(level, pos, packet.radius(), packet.scale(), age, random);
        } else if (RpgEffectManager.LIGHTNING_FIELD.equals(packet.effectId())) {
            renderLightningField(level, pos, packet.radius(), packet.scale(), age, random);
        } else if (RpgEffectManager.GUARD_AURA.equals(packet.effectId())) {
            renderGuardAura(level, pos, packet.radius(), packet.scale(), age, random);
        } else if (RpgEffectManager.ICE_SHELL.equals(packet.effectId())) {
            renderIceShell(level, pos, packet.radius(), packet.scale(), age, random);
        } else if (isRedCarpetWarning(packet.effectId())) {
            renderRedCarpetWarning(level, packet, pos, target, age, random);
        }
    }

    private static boolean isPersistentEffect(String effectId) {
        return RpgEffectManager.RIFT_BEAM.equals(effectId)
                || RpgEffectManager.BLIZZARD_FIELD.equals(effectId)
                || RpgEffectManager.WIND_SWIRL.equals(effectId)
                || RpgEffectManager.LIGHTNING_FIELD.equals(effectId)
                || RpgEffectManager.GUARD_AURA.equals(effectId)
                || RpgEffectManager.ICE_SHELL.equals(effectId)
                || isRedCarpetWarning(effectId);
    }

    private static boolean isRedCarpetWarning(String effectId) {
        return RpgEffectManager.RED_CARPET_CIRCLE.equals(effectId)
                || RpgEffectManager.RED_CARPET_LINE.equals(effectId)
                || RpgEffectManager.RED_CARPET_CONE.equals(effectId)
                || RpgEffectManager.RED_CARPET_RING.equals(effectId)
                || RpgEffectManager.RED_CARPET_CROSS.equals(effectId);
    }

    private static void renderSlashLight(ClientLevel level, Vec3 pos, Vec3 target, double radius, RandomSource random) {
        Vec3 forward = direction(pos, target);
        Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
        if (side.lengthSqr() < 0.001D) {
            side = new Vec3(1.0D, 0.0D, 0.0D);
        }
        side = side.normalize();

        int steps = 36;
        double arcRadius = Math.max(0.65D, radius);
        Vec3 center = pos.add(0.0D, 0.85D, 0.0D);
        for (int i = 0; i < steps; i++) {
            double t = i / (double) (steps - 1);
            double angle = Mth.lerp(t, -1.18D, 1.18D);
            Vec3 offset = forward.scale(Math.cos(angle) * arcRadius)
                    .add(side.scale(Math.sin(angle) * arcRadius))
                    .add(0.0D, Math.sin(t * Math.PI) * 0.48D, 0.0D);
            Vec3 particlePos = center.add(offset);
            Vec3 velocity = offset.normalize().scale(0.035D + random.nextDouble() * 0.02D);
            add(level, i % 3 == 0 ? ModParticles.RPG_HEAVY_SLASH.get() : ModParticles.RPG_LIGHT_SLASH.get(), particlePos,
                    velocity.x, velocity.y * 0.25D, velocity.z);
            if (i % 2 == 0) {
                add(level, ModParticles.RPG_SPARK.get(), particlePos.subtract(forward.scale(0.12D)),
                        velocity.x * 0.55D, velocity.y * 0.10D, velocity.z * 0.55D);
            }
        }
        renderTrail(level, ModParticles.RPG_LIGHT_SLASH.get(),
                center.subtract(side.scale(arcRadius * 0.72D)).subtract(forward.scale(0.24D)),
                center.add(side.scale(arcRadius * 0.72D)).add(forward.scale(0.24D)),
                0.18D, 1, 0.035D, 0.025D, random);
    }

    private static void renderSlashLine(ClientLevel level, Vec3 from, Vec3 to, double radius, float scale, RandomSource random) {
        if (!hasLineTarget(from, to)) {
            renderSlashLight(level, from, to, radius, random);
            return;
        }

        Vec3 forward = direction(from, to);
        Vec3 side = sideVector(forward);
        Vec3 start = from.add(0.0D, 0.18D, 0.0D);
        Vec3 end = to.add(0.0D, 0.18D, 0.0D);
        double width = Math.max(0.28D, Math.min(1.35D, radius * 0.22D + scale * 0.08D));
        int sparks = Math.clamp((int) Math.ceil(start.distanceTo(end) * 3.4D), 18, 86);

        renderTrail(level, ModParticles.RPG_HEAVY_SLASH.get(), start.add(side.scale(width * 0.35D)),
                end.subtract(side.scale(width * 0.25D)), 0.18D, 2, width * 0.12D, 0.048D, random);
        renderTrail(level, ModParticles.RPG_LIGHT_SLASH.get(), start.subtract(side.scale(width * 0.45D)),
                end.add(side.scale(width * 0.34D)), 0.22D, 2, width * 0.16D, 0.040D, random);
        renderTrail(level, ModParticles.RPG_SPARK.get(), start, end, 0.32D, 1, width * 0.10D, 0.030D, random);

        for (int i = 0; i < sparks; i++) {
            double t = i / (double) Math.max(1, sparks - 1);
            double sway = Math.sin(t * Math.PI * 2.0D) * width * 0.34D + randomCentered(random, width * 0.16D);
            Vec3 center = start.lerp(end, t)
                    .add(side.scale(sway))
                    .add(0.0D, Math.sin(t * Math.PI) * 0.38D + randomCentered(random, 0.08D), 0.0D);
            Vec3 velocity = forward.scale(0.018D + random.nextDouble() * 0.026D)
                    .add(side.scale(randomCentered(random, 0.018D)));
            add(level, i % 3 == 0 ? ModParticles.RPG_HEAVY_SLASH.get() : ModParticles.RPG_LIGHT_SLASH.get(),
                    center, velocity.x, randomCentered(random, 0.020D), velocity.z);
        }
    }

    private static void renderIceBurst(ClientLevel level, Vec3 pos, double radius, float scale, RandomSource random) {
        int count = (int) (48 + Math.max(0.0F, scale) * 10);
        double spread = Math.max(0.55D, radius * 0.48D);
        Vec3 center = pos.add(0.0D, 0.65D, 0.0D);
        ring(level, ModParticles.RPG_FROST_MIST.get(), center, spread * 1.35D, Math.max(24, (int) (radius * 12.0D)), 0.04D, random);
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = random.nextDouble() * spread;
            Vec3 particlePos = center.add(Math.cos(angle) * distance, random.nextDouble() * 0.75D, Math.sin(angle) * distance);
            double speed = 0.035D + random.nextDouble() * 0.075D;
            add(level, i % 4 == 0 ? ModParticles.RPG_CRYSTAL_SHARD.get() : ModParticles.RPG_ICE_SHARD.get(), particlePos,
                    Math.cos(angle) * speed,
                    0.025D + random.nextDouble() * 0.075D,
                    Math.sin(angle) * speed);
        }
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2.0D * i / 12.0D;
            Vec3 tip = center.add(Math.cos(angle) * spread * 1.18D, 0.25D + random.nextDouble() * 0.45D, Math.sin(angle) * spread * 1.18D);
            renderTrail(level, ModParticles.RPG_ICE_SHARD.get(), center, tip, 0.18D, 1, 0.025D, 0.035D, random);
        }
    }

    private static void renderRiftBeam(ClientLevel level, Vec3 pos, double radius, float scale, int age, RandomSource random) {
        double height = Math.max(8.0D, scale <= 0.0F ? 14.0D : scale);
        double width = Math.max(0.35D, radius);
        double phase = age * 0.22D;

        int spinePoints = 30;
        for (int i = 0; i < spinePoints; i++) {
            double y = (i / (double) (spinePoints - 1)) * height;
            double angle = phase + i * 1.75D + random.nextDouble() * 0.35D;
            double localWidth = width * (0.55D + random.nextDouble() * 0.55D);
            Vec3 particlePos = pos.add(Math.cos(angle) * localWidth, y, Math.sin(angle) * localWidth);
            add(level, i % 4 == 0 ? ModParticles.RPG_SPATIAL_RIFT.get() : ModParticles.RPG_VOID_MOTE.get(), particlePos,
                    -Math.cos(angle) * 0.015D,
                    0.015D + random.nextDouble() * 0.025D,
                    -Math.sin(angle) * 0.015D);
            if (i % 5 == 0) {
                add(level, ModParticles.RPG_PORTAL_SHARD.get(), pos.add(randomCentered(random, width * 0.22D), y, randomCentered(random, width * 0.22D)),
                        randomCentered(random, 0.016D), 0.028D, randomCentered(random, 0.016D));
            }
        }

        ring(level, ModParticles.RPG_VOID_MOTE.get(), pos.add(0.0D, 0.35D, 0.0D), width * 1.7D, 24, 0.022D, random);
        if (age % 2 == 0) {
            ring(level, ModParticles.RPG_SPARK.get(), pos.add(0.0D, height * 0.58D, 0.0D), width * 1.15D, 14, 0.04D, random);
        }
    }

    private static void renderFireballCast(ClientLevel level, Vec3 pos, Vec3 target, double radius, RandomSource random) {
        Vec3 forward = direction(pos, target);
        Vec3 side = sideVector(forward);
        Vec3 center = pos.add(0.0D, 0.05D, 0.0D);
        double chargeRadius = 0.34D + Math.min(0.30D, radius * 0.08D);

        for (int i = 0; i < 58; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double height = random.nextDouble() * 0.65D - 0.22D;
            Vec3 offset = side.scale(Math.cos(angle) * chargeRadius)
                    .add(forward.scale(Math.sin(angle) * chargeRadius * 0.55D))
                    .add(0.0D, height, 0.0D);
            Vec3 particlePos = center.add(offset);
            Vec3 velocity = offset.normalize().scale(0.025D + random.nextDouble() * 0.025D).add(forward.scale(0.018D));
            add(level, ModParticles.RPG_EMBER.get(), particlePos, velocity.x, velocity.y + 0.012D, velocity.z);
        }

        renderTrail(level, ModParticles.RPG_EMBER.get(), pos, target, 0.16D, 2, 0.055D, 0.032D, random);
        renderTrail(level, ModParticles.RPG_DRAGON_FLAME.get(), pos.add(forward.scale(0.12D)), target, 0.30D, 1, 0.025D, 0.022D, random);
        for (int i = 0; i < 16; i++) {
            Vec3 particlePos = center.add(randomCentered(random, 0.22D), randomCentered(random, 0.16D), randomCentered(random, 0.22D));
            add(level, ModParticles.RPG_SMOKE_WISP.get(), particlePos, 0.0D, 0.018D + random.nextDouble() * 0.015D, 0.0D);
        }
    }

    private static void renderFireballFizzle(ClientLevel level, Vec3 pos, double radius, RandomSource random) {
        for (int i = 0; i < 34; i++) {
            Vec3 particlePos = pos.add(randomCentered(random, radius * 0.18D), randomCentered(random, radius * 0.14D), randomCentered(random, radius * 0.18D));
            add(level, ModParticles.RPG_SMOKE_WISP.get(), particlePos,
                    randomCentered(random, 0.035D),
                    0.020D + random.nextDouble() * 0.035D,
                    randomCentered(random, 0.035D));
        }
    }

    private static void renderFireballExplode(ClientLevel level, Vec3 pos, Vec3 source, double radius, RandomSource random) {
        double spread = Math.max(0.85D, radius * 0.55D);
        int emberCount = Math.clamp((int) (90 + radius * 28), 100, 190);
        ring(level, ModParticles.RPG_SHOCKWAVE_RING.get(), pos.add(0.0D, 0.12D, 0.0D), Math.max(0.9D, radius * 0.9D), 44, 0.08D, random);
        for (int i = 0; i < emberCount; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = spread * (0.25D + random.nextDouble() * 0.95D);
            double y = random.nextDouble() * spread * 0.55D;
            Vec3 particlePos = pos.add(Math.cos(angle) * distance, y, Math.sin(angle) * distance);
            double speed = 0.045D + random.nextDouble() * 0.14D;
            add(level, ModParticles.RPG_EMBER.get(), particlePos,
                    Math.cos(angle) * speed,
                    0.035D + random.nextDouble() * 0.10D,
                    Math.sin(angle) * speed);
        }
        for (int i = 0; i < 28; i++) {
            Vec3 particlePos = pos.add(randomCentered(random, spread * 0.85D), random.nextDouble() * 0.65D, randomCentered(random, spread * 0.85D));
            add(level, ModParticles.RPG_SMOKE_WISP.get(), particlePos,
                    randomCentered(random, 0.035D),
                0.035D + random.nextDouble() * 0.045D,
                randomCentered(random, 0.035D));
        }
        verticalColumn(level, ModParticles.RPG_DRAGON_FLAME.get(), pos, Math.max(0.75D, radius * 0.30D), 1.6D, 26, 0.045D, random);
        renderTrail(level, ModParticles.RPG_EMBER.get(), source, pos, 0.32D, 1, 0.04D, 0.022D, random);
    }

    private static void renderMeteorCast(ClientLevel level, Vec3 pos, Vec3 target, double radius, RandomSource random) {
        renderTrail(level, ModParticles.RPG_EMBER.get(), pos, target, 0.22D, 3, 0.06D, 0.036D, random);
        renderTrail(level, ModParticles.RPG_METEOR_TRAIL.get(), pos, target, 0.34D, 2, 0.05D, 0.024D, random);
        renderTrail(level, ModParticles.RPG_SMOKE_WISP.get(), pos, target, 0.48D, 2, 0.10D, 0.014D, random);

        int ringPoints = Math.max(48, (int) Math.ceil(radius * 18.0D));
        for (int i = 0; i < ringPoints; i++) {
            double angle = Math.PI * 2.0D * i / ringPoints;
            Vec3 particlePos = target.add(Math.cos(angle) * radius, 0.08D, Math.sin(angle) * radius);
            add(level, i % 5 == 0 ? ModParticles.RPG_LAVA_SPARK.get() : ModParticles.RPG_EMBER.get(), particlePos, 0.0D, 0.018D, 0.0D);
        }
        ring(level, ModParticles.RPG_SMOKE_WISP.get(), target.add(0.0D, 0.28D, 0.0D), radius * 0.62D, 24, 0.02D, random);
    }

    private static void renderMeteorEntry(ClientLevel level, Vec3 start, Vec3 velocity, double skillLevel, RandomSource random) {
        Vec3 backward = velocity.lengthSqr() > 0.001D ? velocity.normalize().scale(-1.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        int points = Math.clamp((int) (16 + skillLevel * 3), 18, 42);
        for (int step = 0; step < points; step++) {
            Vec3 trailCenter = start.add(backward.scale(step * 0.42D));
            double spread = 0.18D + step * 0.022D;
            int embers = step < 5 ? 14 : 7;
            for (int i = 0; i < embers; i++) {
                Vec3 particlePos = trailCenter.add(randomCentered(random, spread), randomCentered(random, spread), randomCentered(random, spread));
                add(level, i % 5 == 0 ? ModParticles.RPG_METEOR_TRAIL.get() : ModParticles.RPG_EMBER.get(), particlePos,
                        backward.x * 0.025D + randomCentered(random, 0.025D),
                        backward.y * 0.015D + randomCentered(random, 0.025D),
                        backward.z * 0.025D + randomCentered(random, 0.025D));
            }
            if (step % 2 == 0) {
                add(level, ModParticles.RPG_SMOKE_WISP.get(), trailCenter,
                        backward.x * 0.018D,
                        backward.y * 0.010D + 0.025D,
                        backward.z * 0.018D);
            }
        }
    }

    private static void renderMeteorSteam(ClientLevel level, Vec3 pos, double radius, RandomSource random) {
        int count = Math.clamp((int) (45 + radius * 12), 48, 120);
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = random.nextDouble() * Math.max(0.8D, radius * 0.38D);
            Vec3 particlePos = pos.add(Math.cos(angle) * distance, random.nextDouble() * 0.9D, Math.sin(angle) * distance);
            add(level, ModParticles.RPG_SMOKE_WISP.get(), particlePos,
                    Math.cos(angle) * 0.025D,
                    0.045D + random.nextDouble() * 0.055D,
                    Math.sin(angle) * 0.025D);
        }
    }

    private static void renderMeteorImpact(ClientLevel level, Vec3 center, double radius, float scale, RandomSource random) {
        boolean fiery = scale >= 0.5F;
        double spread = Math.max(1.25D, radius * 0.65D);
        int embers = fiery ? Math.clamp((int) (150 + radius * 36), 160, 280) : 54;
        ring(level, ModParticles.RPG_SHOCKWAVE_RING.get(), center.add(0.0D, 0.12D, 0.0D), Math.max(radius, 1.4D), 64, 0.10D, random);
        ring(level, ModParticles.RPG_ROCK_FRAGMENT.get(), center.add(0.0D, 0.04D, 0.0D), Math.max(radius * 0.55D, 0.8D), 36, 0.07D, random);
        for (int i = 0; i < embers; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = spread * random.nextDouble();
            Vec3 particlePos = center.add(Math.cos(angle) * distance, 0.18D + random.nextDouble() * 0.75D, Math.sin(angle) * distance);
            double speed = 0.055D + random.nextDouble() * 0.16D;
            add(level, i % 6 == 0 ? ModParticles.RPG_LAVA_SPARK.get() : ModParticles.RPG_EMBER.get(), particlePos,
                    Math.cos(angle) * speed,
                    0.06D + random.nextDouble() * 0.12D,
                    Math.sin(angle) * speed);
        }

        int smoke = Math.clamp((int) (38 + radius * 12), 42, 115);
        for (int i = 0; i < smoke; i++) {
            Vec3 particlePos = center.add(randomCentered(random, spread), random.nextDouble() * 1.05D, randomCentered(random, spread));
            add(level, ModParticles.RPG_SMOKE_WISP.get(), particlePos,
                    randomCentered(random, 0.045D),
                    0.035D + random.nextDouble() * 0.070D,
                    randomCentered(random, 0.045D));
        }

        int ringPoints = Math.max(60, (int) Math.ceil(radius * 18.0D));
        for (int i = 0; i < ringPoints; i++) {
            double angle = Math.PI * 2.0D * i / ringPoints;
            Vec3 particlePos = center.add(Math.cos(angle) * radius, 0.10D, Math.sin(angle) * radius);
            add(level, fiery ? ModParticles.RPG_EMBER.get() : ModParticles.RPG_SMOKE_WISP.get(),
                    particlePos, Math.cos(angle) * 0.045D, 0.018D, Math.sin(angle) * 0.045D);
        }
        verticalColumn(level, fiery ? ModParticles.RPG_DRAGON_FLAME.get() : ModParticles.RPG_SMOKE_WISP.get(),
                center, Math.max(0.7D, radius * 0.24D), fiery ? 2.2D : 1.4D, fiery ? 34 : 18, 0.060D, random);
    }

    private static void renderBlizzardCast(ClientLevel level, Vec3 pos, Vec3 target, RandomSource random) {
        Vec3 forward = direction(pos, target);
        Vec3 side = sideVector(forward);
        for (int i = 0; i < 44; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = 0.18D + random.nextDouble() * 0.62D;
            Vec3 offset = side.scale(Math.cos(angle) * distance)
                    .add(forward.scale(Math.sin(angle) * distance * 0.65D))
                    .add(0.0D, random.nextDouble() * 0.85D - 0.18D, 0.0D);
            Vec3 particlePos = pos.add(offset);
            Vec3 swirl = side.scale(-Math.sin(angle) * 0.045D).add(forward.scale(Math.cos(angle) * 0.030D));
            add(level, i % 4 == 0 ? ModParticles.RPG_FROST_MIST.get() : ModParticles.RPG_SNOW_WISP.get(), particlePos,
                    swirl.x,
                    0.025D + random.nextDouble() * 0.030D,
                    swirl.z);
        }
        renderTrail(level, ModParticles.RPG_SNOW_WISP.get(), pos, target, 0.24D, 2, 0.085D, 0.040D, random);
        renderTrail(level, ModParticles.RPG_FROST_MIST.get(), pos, target, 0.42D, 1, 0.16D, 0.014D, random);
        renderTrail(level, ModParticles.RPG_ICE_SHARD.get(), pos, target, 0.58D, 1, 0.10D, 0.028D, random);
    }

    private static void renderBlizzardField(ClientLevel level, Vec3 center, double radius, float height, int age, RandomSource random) {
        double fieldHeight = Math.max(4.8D, height);
        double windAngle = age * 0.095D;
        Vec3 wind = new Vec3(Math.cos(windAngle), 0.0D, Math.sin(windAngle));
        Vec3 cross = sideVector(wind);
        int snowfall = Math.clamp((int) (10 + radius * 2.0D), 12, 24);
        for (int i = 0; i < snowfall; i++) {
            double along = randomCentered(random, radius * 1.18D);
            double lateral = randomCentered(random, radius * 1.55D);
            double y = 0.85D + random.nextDouble() * fieldHeight;
            Vec3 particlePos = center.add(wind.scale(along)).add(cross.scale(lateral)).add(0.0D, y, 0.0D);
            boolean shard = i % 11 == 0;
            add(level, shard ? ModParticles.RPG_ICE_SHARD.get() : i % 4 == 0 ? ModParticles.RPG_FROST_MIST.get() : ModParticles.RPG_SNOW_WISP.get(), particlePos,
                    wind.x * (0.095D + random.nextDouble() * 0.055D) + cross.x * randomCentered(random, 0.018D),
                    -0.075D - random.nextDouble() * 0.060D,
                    wind.z * (0.095D + random.nextDouble() * 0.055D) + cross.z * randomCentered(random, 0.018D));
        }

        int streaks = 3;
        for (int i = 0; i < streaks; i++) {
            double along = randomCentered(random, radius * 0.92D);
            double lateral = randomCentered(random, radius * 1.15D);
            double startY = fieldHeight * (0.35D + random.nextDouble() * 0.58D);
            Vec3 start = center.add(wind.scale(along)).add(cross.scale(lateral)).add(0.0D, startY, 0.0D);
            for (int step = 0; step < 5; step++) {
                Vec3 particlePos = start.add(wind.scale(step * 0.42D)).add(0.0D, -step * 0.16D, 0.0D);
                add(level, step % 2 == 0 ? ModParticles.RPG_SNOW_WISP.get() : ModParticles.RPG_FROST_MIST.get(), particlePos,
                        wind.x * 0.075D,
                        -0.030D,
                        wind.z * 0.075D);
            }
        }

        if (age % 2 == 0) {
            int wallPoints = Math.clamp((int) Math.ceil(radius * 4.0D), 16, 40);
            double spin = age * 0.18D;
            for (int i = 0; i < wallPoints; i++) {
                double progress = i / (double) wallPoints;
                double angle = spin + Math.PI * 2.0D * progress;
                double y = 0.35D + fieldHeight * ((i % 7) / 6.0D);
                double ringRadius = radius * (0.82D + 0.12D * Math.sin(age * 0.10D + i));
                Vec3 particlePos = center.add(Math.cos(angle) * ringRadius, y, Math.sin(angle) * ringRadius);
                add(level, i % 5 == 0 ? ModParticles.RPG_FROST_MIST.get() : ModParticles.RPG_SNOW_WISP.get(), particlePos,
                        -Math.sin(angle) * 0.050D + wind.x * 0.035D,
                        -0.018D,
                        Math.cos(angle) * 0.050D + wind.z * 0.035D);
            }
        }
        if (age % 4 == 0) {
            int groundPoints = Math.clamp((int) Math.ceil(radius * 3.0D), 12, 32);
            for (int i = 0; i < groundPoints; i++) {
                double angle = Math.PI * 2.0D * i / groundPoints + age * 0.06D;
                double distance = radius * (0.20D + 0.75D * random.nextDouble());
                Vec3 particlePos = center.add(Math.cos(angle) * distance, 0.12D, Math.sin(angle) * distance);
                add(level, ModParticles.RPG_FROST_MIST.get(), particlePos,
                        wind.x * 0.030D + randomCentered(random, 0.012D),
                        0.010D,
                        wind.z * 0.030D + randomCentered(random, 0.012D));
            }
        }
        if (age % 8 == 0) {
            ring(level, ModParticles.RPG_ICE_SHARD.get(), center.add(0.0D, fieldHeight * 0.72D, 0.0D), radius * 0.74D, 24, 0.020D, random);
        }
    }

    private static void renderBlizzardChill(ClientLevel level, Vec3 pos, double radius, float scale, RandomSource random) {
        int count = Math.clamp((int) (22 + scale * 4), 24, 44);
        double spread = Math.max(0.45D, radius * 0.55D);
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            Vec3 particlePos = pos.add(Math.cos(angle) * random.nextDouble() * spread,
                    randomCentered(random, scale * 0.22D),
                    Math.sin(angle) * random.nextDouble() * spread);
            add(level, i % 4 == 0 ? ModParticles.RPG_ICE_SHARD.get() : ModParticles.RPG_SNOW_WISP.get(), particlePos,
                    Math.cos(angle) * 0.026D,
                    0.012D + random.nextDouble() * 0.026D,
                    Math.sin(angle) * 0.026D);
        }
        ring(level, ModParticles.RPG_FROST_MIST.get(), pos, spread * 0.86D, 18, 0.014D, random);
    }

    private static void renderFireProjectile(ClientLevel level, Vec3 pos, Vec3 velocity, RandomSource random) {
        Vec3 backward = velocity.lengthSqr() > 0.001D ? velocity.normalize().scale(-1.0D) : new Vec3(0.0D, 0.0D, -1.0D);
        for (int i = 0; i < 18; i++) {
            double spread = 0.06D + i * 0.018D;
            Vec3 particlePos = pos.add(backward.scale(i * 0.08D))
                    .add(randomCentered(random, spread), randomCentered(random, spread), randomCentered(random, spread));
            add(level, i < 8 ? ModParticles.RPG_EMBER.get() : i % 4 == 0 ? ModParticles.RPG_DRAGON_FLAME.get() : ModParticles.RPG_SMOKE_WISP.get(), particlePos,
                    backward.x * 0.020D + randomCentered(random, 0.012D),
                    backward.y * 0.012D + randomCentered(random, 0.012D),
                    backward.z * 0.020D + randomCentered(random, 0.012D));
        }
    }

    private static void renderFrostProjectile(ClientLevel level, Vec3 pos, Vec3 velocity, RandomSource random) {
        Vec3 backward = velocity.lengthSqr() > 0.001D ? velocity.normalize().scale(-1.0D) : new Vec3(0.0D, 0.0D, -1.0D);
        for (int i = 0; i < 17; i++) {
            double spread = 0.045D + i * 0.014D;
            Vec3 particlePos = pos.add(backward.scale(i * 0.075D))
                    .add(randomCentered(random, spread), randomCentered(random, spread), randomCentered(random, spread));
            add(level, i % 4 == 0 ? ModParticles.RPG_ICE_SHARD.get() : i % 5 == 0 ? ModParticles.RPG_FROST_MIST.get() : ModParticles.RPG_SNOW_WISP.get(), particlePos,
                    backward.x * 0.016D + randomCentered(random, 0.010D),
                    backward.y * 0.010D + randomCentered(random, 0.010D),
                    backward.z * 0.016D + randomCentered(random, 0.010D));
        }
    }

    private static void renderLightningBurst(ClientLevel level, Vec3 pos, double radius, float scale, RandomSource random) {
        double spread = Math.max(0.45D, radius * 0.45D);
        int count = Math.clamp((int) (54 + scale * 11), 60, 150);
        ring(level, ModParticles.RPG_THUNDER_ARC.get(), pos.add(0.0D, 0.16D, 0.0D), Math.max(0.65D, radius * 0.55D), 24, 0.05D, random);
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = spread * (0.25D + random.nextDouble());
            Vec3 particlePos = pos.add(Math.cos(angle) * distance, randomCentered(random, spread * 0.35D) + 0.35D, Math.sin(angle) * distance);
            add(level, ModParticles.RPG_LIGHTNING_SPARK.get(), particlePos,
                    Math.cos(angle) * 0.065D,
                0.035D + random.nextDouble() * 0.055D,
                Math.sin(angle) * 0.065D);
        }
        renderTrail(level, ModParticles.RPG_LIGHTNING_SPARK.get(), pos.add(0.0D, Math.max(2.2D, radius * 1.25D), 0.0D),
                pos.add(0.0D, 0.12D, 0.0D), 0.16D, 4, 0.090D, 0.040D, random);
        renderTrail(level, ModParticles.RPG_THUNDER_ARC.get(), pos.add(randomCentered(random, 0.35D), Math.max(1.8D, radius), randomCentered(random, 0.35D)),
                pos.add(randomCentered(random, 0.20D), 0.12D, randomCentered(random, 0.20D)), 0.22D, 2, 0.045D, 0.030D, random);
    }

    private static void renderLightningLine(ClientLevel level, Vec3 from, Vec3 to, double radius, RandomSource random) {
        double spread = Math.max(0.025D, radius * 0.05D);
        renderTrail(level, ModParticles.RPG_LIGHTNING_SPARK.get(), from, to, 0.14D, 4, spread * 1.35D, 0.052D, random);
        renderTrail(level, ModParticles.RPG_THUNDER_ARC.get(), from, to, 0.28D, 2, spread, 0.032D, random);
        renderTrail(level, ModParticles.RPG_ARCANE_MOTE.get(), from, to, 0.42D, 1, spread * 0.75D, 0.018D, random);
    }

    private static void renderLightningField(ClientLevel level, Vec3 center, double radius, float height, int age, RandomSource random) {
        double spin = age * 0.24D;
        double fieldHeight = Math.max(1.2D, height);
        int points = Math.clamp((int) Math.ceil(radius * 5.0D), 16, 40);
        for (int i = 0; i < points; i++) {
            double angle = spin + Math.PI * 2.0D * i / points;
            double ring = radius * (0.35D + 0.55D * ((i % 4) / 3.0D));
            Vec3 particlePos = center.add(Math.cos(angle) * ring, 0.2D + random.nextDouble() * fieldHeight, Math.sin(angle) * ring);
            add(level, ModParticles.RPG_LIGHTNING_SPARK.get(), particlePos,
                    -Math.sin(angle) * 0.035D,
                0.020D,
                Math.cos(angle) * 0.035D);
        }
        if (age % 4 == 0) {
            for (int i = 0; i < 2; i++) {
                Vec3 from = center.add(randomCentered(random, radius * 0.45D), fieldHeight + 0.8D + random.nextDouble() * 0.8D, randomCentered(random, radius * 0.45D));
                Vec3 to = center.add(randomCentered(random, radius * 0.65D), 0.18D, randomCentered(random, radius * 0.65D));
                renderTrail(level, ModParticles.RPG_THUNDER_ARC.get(), from, to, 0.20D, 2, 0.045D, 0.026D, random);
            }
        }
    }

    private static void renderEarthRupture(ClientLevel level, Vec3 center, double radius, float scale, RandomSource random) {
        double spread = Math.max(0.55D, radius * 0.55D);
        int count = Math.clamp((int) (70 + scale * 9 + radius * 10), 78, 190);
        ring(level, ModParticles.RPG_IMPACT_DUST.get(), center.add(0.0D, 0.05D, 0.0D), Math.max(0.9D, radius * 0.72D), 42, 0.045D, random);
        for (int spoke = 0; spoke < 8; spoke++) {
            double angle = Math.PI * 2.0D * spoke / 8.0D + randomCentered(random, 0.10D);
            Vec3 end = center.add(Math.cos(angle) * spread * 1.25D, 0.08D, Math.sin(angle) * spread * 1.25D);
            renderTrail(level, ModParticles.RPG_ROCK_FRAGMENT.get(), center.add(0.0D, 0.08D, 0.0D), end, 0.22D, 1, 0.030D, 0.035D, random);
        }
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = spread * random.nextDouble();
            Vec3 particlePos = center.add(Math.cos(angle) * distance, 0.10D + random.nextDouble() * 0.62D, Math.sin(angle) * distance);
            add(level, i % 5 == 0 ? ModParticles.RPG_ROCK_FRAGMENT.get() : ModParticles.RPG_EARTH_CHIP.get(), particlePos,
                    Math.cos(angle) * (0.025D + random.nextDouble() * 0.060D),
                    0.035D + random.nextDouble() * 0.085D,
                    Math.sin(angle) * (0.025D + random.nextDouble() * 0.060D));
        }
    }

    private static void renderEarthLine(ClientLevel level, Vec3 from, Vec3 to, double radius, float scale, RandomSource random) {
        if (!hasLineTarget(from, to)) {
            renderEarthRupture(level, from, radius, scale, random);
            return;
        }

        Vec3 flatTarget = new Vec3(to.x, from.y, to.z);
        Vec3 forward = redCarpetForward(from, flatTarget);
        Vec3 side = sideVector(forward);
        double length = redCarpetLength(from, flatTarget, Math.max(3.0D, radius));
        double width = Math.max(0.18D, Math.min(0.70D, radius * 0.07D + 0.18D));
        int points = Math.clamp((int) Math.ceil(length * 4.8D), 18, 96);
        Vec3 start = from.add(0.0D, 0.08D, 0.0D);
        Vec3 end = start.add(forward.scale(length));

        renderTrail(level, ModParticles.RPG_ROCK_FRAGMENT.get(), start, end, 0.28D, 1, width * 0.55D, 0.048D, random);
        renderTrail(level, ModParticles.RPG_EARTH_CHIP.get(), start.subtract(side.scale(width * 0.9D)),
                end.add(side.scale(width * 0.65D)), 0.34D, 1, width * 0.45D, 0.034D, random);

        for (int i = 0; i < points; i++) {
            double t = i / (double) Math.max(1, points - 1);
            double d = length * t;
            double jag = Math.sin(t * Math.PI * 7.0D) * width * 0.42D + randomCentered(random, width * 0.45D);
            Vec3 base = start.add(forward.scale(d)).add(side.scale(jag));
            add(level, i % 4 == 0 ? ModParticles.RPG_ROCK_FRAGMENT.get() : ModParticles.RPG_EARTH_CHIP.get(),
                    base.add(0.0D, random.nextDouble() * 0.22D, 0.0D),
                    side.x * randomCentered(random, 0.030D),
                    0.030D + random.nextDouble() * 0.052D,
                    side.z * randomCentered(random, 0.030D));
            if (i % 6 == 0) {
                Vec3 crackEnd = base.add(side.scale(random.nextBoolean() ? width * 1.8D : -width * 1.8D));
                renderTrail(level, ModParticles.RPG_IMPACT_DUST.get(), base, crackEnd,
                        0.18D, 1, 0.018D, 0.020D, random);
            }
        }

        ring(level, ModParticles.RPG_SHOCKWAVE_RING.get(), end.add(0.0D, 0.08D, 0.0D),
                Math.max(0.45D, width * 1.5D), 22, 0.055D, random);
    }

    private static void renderSmokeCloud(ClientLevel level, Vec3 center, double radius, float scale, RandomSource random) {
        double spread = Math.max(0.45D, radius * 0.45D);
        int count = Math.clamp((int) (48 + scale * 10 + radius * 9), 52, 170);
        for (int i = 0; i < count; i++) {
            Vec3 particlePos = center.add(randomCentered(random, spread), random.nextDouble() * Math.max(0.7D, scale * 0.24D), randomCentered(random, spread));
            add(level, ModParticles.RPG_SMOKE_WISP.get(), particlePos,
                    randomCentered(random, 0.030D),
                    0.020D + random.nextDouble() * 0.035D,
                    randomCentered(random, 0.030D));
        }
    }

    private static void renderHealBloom(ClientLevel level, Vec3 center, double radius, float scale, RandomSource random) {
        double spread = Math.max(0.45D, radius * 0.38D);
        int count = Math.clamp((int) (36 + scale * 7), 38, 105);
        ring(level, ModParticles.RPG_HEAL_MOTE.get(), center.add(0.0D, 0.12D, 0.0D), Math.max(0.55D, radius * 0.58D), 28, 0.025D, random);
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = spread * (0.25D + random.nextDouble() * 0.85D);
            Vec3 particlePos = center.add(Math.cos(angle) * distance, random.nextDouble() * 0.85D, Math.sin(angle) * distance);
            add(level, ModParticles.RPG_HEAL_MOTE.get(), particlePos,
                    -Math.cos(angle) * 0.018D,
                    0.035D + random.nextDouble() * 0.035D,
                    -Math.sin(angle) * 0.018D);
        }
    }

    private static void renderGuardAura(ClientLevel level, Vec3 center, double radius, float scale, int age, RandomSource random) {
        double auraRadius = Math.max(0.65D, radius * 0.52D);
        double height = Math.max(1.0D, scale);
        double spin = age * 0.16D;
        int points = 34;
        for (int i = 0; i < points; i++) {
            double progress = i / (double) points;
            double angle = spin + progress * Math.PI * 2.0D;
            Vec3 particlePos = center.add(Math.cos(angle) * auraRadius, 0.18D + (i % 5) * height * 0.16D, Math.sin(angle) * auraRadius);
            add(level, ModParticles.RPG_ARCANE_MOTE.get(), particlePos,
                    -Math.sin(angle) * 0.025D,
                    0.018D,
                    Math.cos(angle) * 0.025D);
        }
        if (age % 4 == 0) {
            ring(level, ModParticles.RPG_BARRIER_SHARD.get(), center.add(0.0D, height * 0.52D, 0.0D), auraRadius, 20, 0.018D, random);
        }
    }

    private static void renderSoulBurst(ClientLevel level, Vec3 center, double radius, float scale, RandomSource random) {
        double spread = Math.max(0.55D, radius * 0.50D);
        int count = Math.clamp((int) (56 + scale * 10), 60, 150);
        ring(level, ModParticles.RPG_SOUL_FLAME.get(), center.add(0.0D, 0.18D, 0.0D), Math.max(0.65D, radius * 0.60D), 26, 0.035D, random);
        for (int i = 0; i < count; i++) {
            Vec3 particlePos = center.add(randomCentered(random, spread), random.nextDouble() * spread, randomCentered(random, spread));
            add(level, i % 3 == 0 ? ModParticles.RPG_ARCANE_MOTE.get() : ModParticles.RPG_VOID_MOTE.get(), particlePos,
                    randomCentered(random, 0.040D),
                    0.026D + random.nextDouble() * 0.050D,
                    randomCentered(random, 0.040D));
        }
    }

    private static void renderShadowBurst(ClientLevel level, Vec3 pos, Vec3 target, double radius, float scale, RandomSource random) {
        renderSmokeCloud(level, pos, radius, scale, random);
        if (target.distanceToSqr(Vec3.ZERO) > 0.001D && target.distanceToSqr(pos) > 0.25D) {
            renderSmokeCloud(level, target, radius * 0.75D, scale, random);
            renderTrail(level, ModParticles.RPG_VOID_MOTE.get(), pos, target, 0.38D, 1, 0.080D, 0.025D, random);
        } else {
            for (int i = 0; i < 18; i++) {
                Vec3 particlePos = pos.add(randomCentered(random, radius * 0.35D), random.nextDouble() * 0.70D, randomCentered(random, radius * 0.35D));
                add(level, ModParticles.RPG_VOID_MOTE.get(), particlePos,
                        randomCentered(random, 0.035D),
                        0.020D,
                        randomCentered(random, 0.035D));
            }
        }
    }

    private static void renderWindSwirl(ClientLevel level, Vec3 center, double radius, float height, int age, RandomSource random) {
        double fieldHeight = Math.max(1.2D, height);
        double spin = age * 0.34D;
        int layers = 42;
        for (int i = 0; i < layers; i++) {
            double progress = i / (double) (layers - 1);
            double angle = spin + progress * Math.PI * 4.0D;
            double ring = Math.max(0.25D, radius * 0.45D * progress);
            Vec3 particlePos = center.add(Math.cos(angle) * ring, 0.12D + fieldHeight * progress, Math.sin(angle) * ring);
            add(level, i % 5 == 0 ? ModParticles.RPG_WIND_SLIVER.get() : ModParticles.RPG_SMOKE_WISP.get(), particlePos,
                    -Math.sin(angle) * 0.040D,
                    0.018D + progress * 0.020D,
                    Math.cos(angle) * 0.040D);
            if (i % 5 == 0) {
                add(level, ModParticles.RPG_ARCANE_MOTE.get(), particlePos, 0.0D, 0.028D, 0.0D);
            }
        }
        if (age % 3 == 0) {
            ring(level, ModParticles.RPG_WIND_SLIVER.get(), center.add(0.0D, fieldHeight * 0.36D, 0.0D), Math.max(0.8D, radius * 0.68D), 28, 0.032D, random);
        }
    }

    private static void renderWindLine(ClientLevel level, Vec3 from, Vec3 to, double radius, float scale, RandomSource random) {
        if (!hasLineTarget(from, to)) {
            renderWindSwirl(level, from, radius, scale, 0, random);
            return;
        }

        Vec3 forward = direction(from, to);
        Vec3 side = sideVector(forward);
        Vec3 start = from.add(0.0D, 0.12D, 0.0D);
        Vec3 end = to.add(0.0D, 0.12D, 0.0D);
        double length = start.distanceTo(end);
        double width = Math.max(0.24D, Math.min(1.25D, radius * 0.08D + scale * 0.10D));
        int points = Math.clamp((int) Math.ceil(length * 5.0D), 24, 120);

        renderTrail(level, ModParticles.RPG_WIND_SLIVER.get(), start, end, 0.20D, 2, width * 0.14D, 0.044D, random);
        renderTrail(level, ModParticles.RPG_QI_STREAM.get(), start.subtract(side.scale(width * 0.42D)),
                end.add(side.scale(width * 0.42D)), 0.32D, 1, width * 0.18D, 0.028D, random);

        for (int i = 0; i < points; i++) {
            double t = i / (double) Math.max(1, points - 1);
            double angle = t * Math.PI * 6.0D + randomCentered(random, 0.22D);
            double localWidth = width * (0.38D + 0.28D * Math.sin(t * Math.PI));
            Vec3 spiral = side.scale(Math.cos(angle) * localWidth)
                    .add(0.0D, Math.sin(angle) * localWidth * 0.58D, 0.0D);
            Vec3 point = start.lerp(end, t).add(spiral);
            Vec3 velocity = forward.scale(0.026D + random.nextDouble() * 0.030D)
                    .add(side.scale(Math.cos(angle) * 0.018D))
                    .add(0.0D, Math.sin(angle) * 0.012D, 0.0D);
            add(level, i % 5 == 0 ? ModParticles.RPG_QI_STREAM.get() : ModParticles.RPG_WIND_SLIVER.get(),
                    point, velocity.x, velocity.y, velocity.z);
        }
    }

    private static void renderPoisonBurst(ClientLevel level, Vec3 center, double radius, float scale, RandomSource random) {
        double spread = Math.max(0.45D, radius * 0.45D);
        int count = Math.clamp((int) (46 + scale * 8), 50, 130);
        ring(level, ModParticles.RPG_SPORE_MOTE.get(), center.add(0.0D, 0.14D, 0.0D), Math.max(0.5D, radius * 0.55D), 24, 0.018D, random);
        for (int i = 0; i < count; i++) {
            Vec3 particlePos = center.add(randomCentered(random, spread), random.nextDouble() * spread, randomCentered(random, spread));
            add(level, ModParticles.RPG_POISON_MOTE.get(), particlePos,
                    randomCentered(random, 0.026D),
                    0.022D + random.nextDouble() * 0.025D,
                    randomCentered(random, 0.026D));
        }
    }

    private static void renderManaTrail(ClientLevel level, Vec3 from, Vec3 to, double radius, RandomSource random) {
        renderTrail(level, ModParticles.RPG_ARCANE_MOTE.get(), from, to, 0.20D, 3, Math.max(0.030D, radius * 0.05D), 0.026D, random);
        renderTrail(level, ModParticles.RPG_MANA_SPARK.get(), from, to, 0.34D, 2, Math.max(0.025D, radius * 0.035D), 0.018D, random);
        renderTrail(level, ModParticles.RPG_VOID_MOTE.get(), from, to, 0.54D, 1, Math.max(0.020D, radius * 0.025D), 0.012D, random);
    }

    private static void renderSpiritBulletLine(ClientLevel level, Vec3 from, Vec3 to, double radius, float scale, RandomSource random) {
        if (!hasLineTarget(from, to)) {
            renderManaTrail(level, from, to, radius, random);
            return;
        }

        Vec3 forward = direction(from, to);
        Vec3 side = sideVector(forward);
        Vec3 start = from.add(forward.scale(0.16D));
        Vec3 end = to;
        double trailSpread = Math.max(0.018D, radius * 0.026D);
        double kick = Math.max(0.18D, Math.min(0.48D, radius * 0.22D + scale * 0.035D));

        renderTrail(level, ModParticles.RPG_BULLET_SPARK.get(), start, end, 0.16D, 2, trailSpread, 0.030D, random);
        renderTrail(level, ModParticles.RPG_MANA_SPARK.get(), start.add(side.scale(kick * 0.22D)), end, 0.28D, 1, trailSpread * 0.75D, 0.020D, random);
        renderTrail(level, ModParticles.RPG_ARCANE_MOTE.get(), start.subtract(side.scale(kick * 0.18D)), end, 0.38D, 1, trailSpread * 0.55D, 0.014D, random);

        for (int i = 0; i < 7; i++) {
            Vec3 muzzle = start.add(side.scale(randomCentered(random, kick * 0.18D)))
                    .add(0.0D, randomCentered(random, kick * 0.14D), 0.0D);
            add(level, ModParticles.RPG_SONIC_RING.get(), muzzle,
                    -forward.x * (0.018D + random.nextDouble() * 0.010D),
                    randomCentered(random, 0.010D),
                    -forward.z * (0.018D + random.nextDouble() * 0.010D));
        }
        for (int i = 0; i < 9; i++) {
            Vec3 impact = end.add(randomCentered(random, kick * 0.24D), randomCentered(random, kick * 0.18D), randomCentered(random, kick * 0.24D));
            add(level, ModParticles.RPG_BULLET_SPARK.get(), impact,
                    forward.x * (0.012D + random.nextDouble() * 0.026D) + randomCentered(random, 0.018D),
                    0.010D + random.nextDouble() * 0.035D,
                    forward.z * (0.012D + random.nextDouble() * 0.026D) + randomCentered(random, 0.018D));
        }
    }

    private static void renderSpiritFallingRound(ClientLevel level, Vec3 from, Vec3 to, double radius, float scale, RandomSource random) {
        if (!hasLineTarget(from, to)) {
            renderArcaneBurst(level, from, radius, scale, random);
            return;
        }

        Vec3 forward = direction(from, to);
        Vec3 side = sideVector(forward);
        Vec3 end = to;
        double spread = Math.max(0.035D, radius * 0.038D);
        double impactRadius = Math.max(0.42D, radius * 0.36D);

        renderTrail(level, ModParticles.RPG_BULLET_SPARK.get(), from, end, 0.18D, 3, spread, 0.038D, random);
        renderTrail(level, ModParticles.RPG_MANA_SPARK.get(), from.add(side.scale(0.10D)), end, 0.32D, 1, spread * 0.8D, 0.024D, random);
        ring(level, ModParticles.RPG_SONIC_RING.get(), end.add(0.0D, 0.08D, 0.0D), impactRadius, 22, 0.034D, random);

        for (int i = 0; i < 28; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = random.nextDouble() * impactRadius;
            Vec3 pos = end.add(Math.cos(angle) * distance, random.nextDouble() * 0.34D, Math.sin(angle) * distance);
            add(level, i % 3 == 0 ? ModParticles.RPG_MANA_SPARK.get() : ModParticles.RPG_BULLET_SPARK.get(), pos,
                    Math.cos(angle) * (0.018D + random.nextDouble() * 0.045D),
                    0.020D + random.nextDouble() * 0.050D,
                    Math.sin(angle) * (0.018D + random.nextDouble() * 0.045D));
        }
    }

    private static void renderManaBurst(ClientLevel level, Vec3 center, double radius, float scale, RandomSource random) {
        double spread = Math.max(0.42D, radius * 0.42D);
        int count = Math.clamp((int) (46 + scale * 9), 50, 130);
        ring(level, ModParticles.RPG_MANA_SPARK.get(), center.add(0.0D, 0.16D, 0.0D), Math.max(0.55D, radius * 0.62D), 26, 0.026D, random);
        for (int i = 0; i < count; i++) {
            Vec3 particlePos = center.add(randomCentered(random, spread), random.nextDouble() * spread, randomCentered(random, spread));
            add(level, ModParticles.RPG_ARCANE_MOTE.get(), particlePos,
                    randomCentered(random, 0.036D),
                    0.026D + random.nextDouble() * 0.044D,
                    randomCentered(random, 0.036D));
        }
    }

    private static void renderArcaneBurst(ClientLevel level, Vec3 center, double radius, float scale, RandomSource random) {
        renderManaBurst(level, center, radius, scale, random);
        int ringPoints = Math.max(34, (int) Math.ceil(radius * 16.0D));
        double ringRadius = Math.max(0.55D, radius * 0.65D);
        for (int i = 0; i < ringPoints; i++) {
            double angle = Math.PI * 2.0D * i / ringPoints;
            Vec3 particlePos = center.add(Math.cos(angle) * ringRadius, 0.18D, Math.sin(angle) * ringRadius);
            add(level, ModParticles.RPG_SPARK.get(), particlePos,
                    -Math.sin(angle) * 0.028D,
                    0.018D,
                    Math.cos(angle) * 0.028D);
        }
        verticalColumn(level, ModParticles.RPG_RUNE_GLYPH.get(), center, Math.max(0.35D, radius * 0.20D), 1.35D, 12, 0.018D, random);
    }

    private static void renderIceShell(ClientLevel level, Vec3 center, double radius, float height, int age, RandomSource random) {
        double shellRadius = Math.max(0.55D, radius * 0.62D);
        double shellHeight = Math.max(1.0D, height);
        double spin = age * 0.10D;
        int points = 34;
        for (int i = 0; i < points; i++) {
            double angle = spin + Math.PI * 2.0D * i / points;
            double y = 0.10D + shellHeight * ((i % 5) / 4.0D);
            Vec3 particlePos = center.add(Math.cos(angle) * shellRadius, y, Math.sin(angle) * shellRadius);
            add(level, i % 4 == 0 ? ModParticles.RPG_ICE_SHARD.get() : ModParticles.RPG_SNOW_WISP.get(), particlePos,
                    -Math.sin(angle) * 0.018D,
                    0.012D,
                    Math.cos(angle) * 0.018D);
        }
        if (age % 3 == 0) {
            ring(level, ModParticles.RPG_CRYSTAL_SHARD.get(), center.add(0.0D, shellHeight * 0.48D, 0.0D), shellRadius * 0.9D, 18, 0.012D, random);
        }
    }

    private static void renderRedCarpetWarning(ClientLevel level, RpgEffectPacket packet, Vec3 pos, Vec3 target,
                                               int age, RandomSource random) {
        switch (packet.effectId()) {
            case RpgEffectManager.RED_CARPET_CIRCLE -> renderRedCarpetCircleWarning(level, pos, packet.radius(), age, random);
            case RpgEffectManager.RED_CARPET_LINE -> renderRedCarpetLineWarning(level, pos, target, packet.radius(), age, random);
            case RpgEffectManager.RED_CARPET_CONE -> renderRedCarpetConeWarning(level, pos, target, packet.radius(), age, random);
            case RpgEffectManager.RED_CARPET_RING -> renderRedCarpetRingWarning(level, pos, packet.scale(), packet.radius(), age, random);
            case RpgEffectManager.RED_CARPET_CROSS -> renderRedCarpetCrossWarning(level, pos, target, packet.radius(), age, random);
            default -> {
            }
        }
    }

    private static void renderRedCarpetCircleWarning(ClientLevel level, Vec3 center, double radius,
                                                     int age, RandomSource random) {
        double carpetRadius = Math.max(0.65D, radius);
        double pulse = redCarpetPulse(age);
        double y = center.y + 0.08D + pulse * 0.08D;
        for (double r = 0.65D; r <= carpetRadius + 0.05D; r += 0.72D) {
            boolean edge = r >= carpetRadius - 0.75D;
            int points = Math.max(22, Mth.ceil(r * 13.0D));
            for (int i = 0; i < points; i++) {
                if (!edge && (i + age) % 3 != 0) {
                    continue;
                }
                double angle = Math.PI * 2.0D * i / points;
                Vec3 particlePos = new Vec3(center.x + Math.cos(angle) * (r + pulse), y, center.z + Math.sin(angle) * (r + pulse));
                addRedCarpetParticle(level, particlePos, edge, random);
            }
        }
    }

    private static void renderRedCarpetLineWarning(ClientLevel level, Vec3 origin, Vec3 target, double width,
                                                   int age, RandomSource random) {
        renderRedCarpetLineArea(level, origin, target, width, age, random);
    }

    private static void renderRedCarpetConeWarning(ClientLevel level, Vec3 origin, Vec3 target, double angleDegrees,
                                                   int age, RandomSource random) {
        Vec3 forward = redCarpetForward(origin, target);
        Vec3 side = sideVector(forward);
        double length = redCarpetLength(origin, target, 10.0D);
        double halfAngle = Math.toRadians(Math.clamp((float) angleDegrees, 8.0F, 88.0F));
        double pulse = redCarpetPulse(age);
        double y = origin.y + 0.08D + pulse * 0.08D;

        for (double distance = 1.0D; distance <= length; distance += 0.78D) {
            double halfWidth = Math.tan(halfAngle) * distance + pulse;
            int samples = Math.clamp(Mth.ceil(halfWidth * 2.6D), 3, 22);
            for (int i = -samples; i <= samples; i++) {
                boolean edge = Math.abs(i) == samples || distance >= length - 0.85D;
                if (!edge && (i + (int) distance + age) % 2 != 0) {
                    continue;
                }
                double offset = samples == 0 ? 0.0D : halfWidth * i / samples;
                Vec3 particlePos = origin.add(forward.scale(distance)).add(side.scale(offset));
                addRedCarpetParticle(level, new Vec3(particlePos.x, y, particlePos.z), edge, random);
            }
        }
    }

    private static void renderRedCarpetRingWarning(ClientLevel level, Vec3 center, double innerRadius,
                                                   double outerRadius, int age, RandomSource random) {
        double inner = Math.max(0.25D, Math.min(innerRadius, outerRadius - 0.25D));
        double outer = Math.max(inner + 0.35D, outerRadius);
        double pulse = redCarpetPulse(age);
        double y = center.y + 0.08D + pulse * 0.08D;
        for (double r = inner; r <= outer + 0.05D; r += 0.68D) {
            boolean edge = r <= inner + 0.38D || r >= outer - 0.7D;
            int points = Math.max(24, Mth.ceil(r * 13.0D));
            for (int i = 0; i < points; i++) {
                if (!edge && (i + age) % 3 != 0) {
                    continue;
                }
                double angle = Math.PI * 2.0D * i / points;
                Vec3 particlePos = new Vec3(center.x + Math.cos(angle) * (r + pulse), y, center.z + Math.sin(angle) * (r + pulse));
                addRedCarpetParticle(level, particlePos, edge, random);
            }
        }
    }

    private static void renderRedCarpetCrossWarning(ClientLevel level, Vec3 center, Vec3 target, double width,
                                                    int age, RandomSource random) {
        Vec3 forward = redCarpetForward(center, target);
        Vec3 side = sideVector(forward);
        double length = redCarpetLength(center, target, 12.0D);
        renderRedCarpetLineArea(level, center.subtract(forward.scale(length * 0.5D)), center.add(forward.scale(length * 0.5D)), width, age, random);
        renderRedCarpetLineArea(level, center.subtract(side.scale(length * 0.5D)), center.add(side.scale(length * 0.5D)), width, age, random);
    }

    private static void renderRedCarpetLineArea(ClientLevel level, Vec3 origin, Vec3 target, double width,
                                                int age, RandomSource random) {
        Vec3 forward = redCarpetForward(origin, target);
        Vec3 side = sideVector(forward);
        double length = redCarpetLength(origin, target, Math.max(2.0D, width * 4.0D));
        double halfWidth = Math.max(0.25D, width * 0.5D) + redCarpetPulse(age);
        double y = origin.y + 0.08D + redCarpetPulse(age) * 0.08D;
        for (double d = 0.0D; d <= length; d += 0.72D) {
            for (double offset = -halfWidth; offset <= halfWidth + 0.01D; offset += 0.58D) {
                boolean edge = Math.abs(offset) >= halfWidth - 0.36D || d <= 0.35D || d >= length - 0.35D;
                if (!edge && ((int) (d * 10.0D) + (int) (offset * 10.0D) + age) % 3 != 0) {
                    continue;
                }
                Vec3 point = origin.add(forward.scale(d)).add(side.scale(offset));
                addRedCarpetParticle(level, new Vec3(point.x, y, point.z), edge, random);
            }
        }
    }

    private static void renderRedCarpetCircleImpact(ClientLevel level, Vec3 center, double radius, RandomSource random) {
        double impactRadius = Math.max(0.9D, radius);
        ring(level, ModParticles.RPG_SHOCKWAVE_RING.get(), center.add(0.0D, 0.16D, 0.0D), impactRadius, 48, 0.11D, random);
        verticalColumn(level, ModParticles.RPG_LAVA_SPARK.get(), center.add(0.0D, 0.10D, 0.0D), impactRadius * 0.25D, 1.2D, 28, 0.08D, random);
        for (int i = 0; i < Math.clamp((int) (42 + impactRadius * 12.0D), 48, 150); i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = impactRadius * Math.sqrt(random.nextDouble());
            Vec3 particlePos = center.add(Math.cos(angle) * distance, 0.18D + random.nextDouble() * 0.45D, Math.sin(angle) * distance);
            add(level, i % 3 == 0 ? ModParticles.RPG_BLOOD_MOTE.get() : ModParticles.RPG_EMBER.get(), particlePos,
                    Math.cos(angle) * 0.075D,
                    0.035D + random.nextDouble() * 0.08D,
                    Math.sin(angle) * 0.075D);
        }
    }

    private static void renderRedCarpetLineImpact(ClientLevel level, Vec3 origin, Vec3 target, double width, RandomSource random) {
        Vec3 forward = redCarpetForward(origin, target);
        double length = redCarpetLength(origin, target, 10.0D);
        Vec3 end = origin.add(forward.scale(length));
        renderTrail(level, ModParticles.RPG_LAVA_SPARK.get(), origin.add(0.0D, 0.18D, 0.0D), end.add(0.0D, 0.18D, 0.0D),
                0.18D, 3, Math.max(0.08D, width * 0.18D), 0.065D, random);
        renderTrail(level, ModParticles.RPG_IMPACT_DUST.get(), origin.add(0.0D, 0.08D, 0.0D), end.add(0.0D, 0.08D, 0.0D),
                0.26D, 2, Math.max(0.12D, width * 0.24D), 0.038D, random);
        ring(level, ModParticles.RPG_SHOCKWAVE_RING.get(), origin.add(forward.scale(length * 0.5D)).add(0.0D, 0.15D, 0.0D),
                Math.max(0.6D, width * 0.9D), 26, 0.08D, random);
    }

    private static void renderRedCarpetConeImpact(ClientLevel level, Vec3 origin, Vec3 target, double angleDegrees, RandomSource random) {
        Vec3 forward = redCarpetForward(origin, target);
        Vec3 side = sideVector(forward);
        double length = redCarpetLength(origin, target, 10.0D);
        double halfAngle = Math.toRadians(Math.clamp((float) angleDegrees, 8.0F, 88.0F));
        for (double distance = 1.0D; distance <= length; distance += 0.65D) {
            double halfWidth = Math.tan(halfAngle) * distance;
            int samples = Math.clamp(Mth.ceil(halfWidth * 1.9D), 2, 18);
            for (int i = -samples; i <= samples; i++) {
                double offset = samples == 0 ? 0.0D : halfWidth * i / samples;
                Vec3 point = origin.add(forward.scale(distance)).add(side.scale(offset)).add(0.0D, 0.18D, 0.0D);
                Vec3 velocity = forward.scale(0.045D + distance * 0.002D).add(side.scale(offset == 0.0D ? 0.0D : Math.signum(offset) * 0.018D));
                add(level, i % 3 == 0 ? ModParticles.RPG_SONIC_RING.get() : ModParticles.RPG_LAVA_SPARK.get(), point,
                        velocity.x, 0.032D + random.nextDouble() * 0.045D, velocity.z);
            }
        }
        ring(level, ModParticles.RPG_SHOCKWAVE_RING.get(), origin.add(0.0D, 0.18D, 0.0D), 1.0D, 24, 0.08D, random);
    }

    private static void renderRedCarpetRingImpact(ClientLevel level, Vec3 center, double innerRadius, double outerRadius, RandomSource random) {
        renderRedCarpetRingWarning(level, center, innerRadius, outerRadius, 0, random);
        ring(level, ModParticles.RPG_SHOCKWAVE_RING.get(), center.add(0.0D, 0.15D, 0.0D), Math.max(0.9D, outerRadius), 56, 0.09D, random);
        ring(level, ModParticles.RPG_LAVA_SPARK.get(), center.add(0.0D, 0.20D, 0.0D), Math.max(0.45D, innerRadius), 36, 0.075D, random);
    }

    private static void renderRedCarpetCrossImpact(ClientLevel level, Vec3 center, Vec3 target, double width, RandomSource random) {
        Vec3 forward = redCarpetForward(center, target);
        Vec3 side = sideVector(forward);
        double length = redCarpetLength(center, target, 12.0D);
        renderRedCarpetLineImpact(level, center.subtract(forward.scale(length * 0.5D)), center.add(forward.scale(length * 0.5D)), width, random);
        renderRedCarpetLineImpact(level, center.subtract(side.scale(length * 0.5D)), center.add(side.scale(length * 0.5D)), width, random);
    }

    private static void renderBindingCage(ClientLevel level, Vec3 base, double radius, float height,
                                          boolean burst, RandomSource random) {
        double cageRadius = Math.max(0.72D, radius);
        double cageHeight = Math.max(1.10D, height);
        double spin = level.getGameTime() * 0.075D + (burst ? randomCentered(random, 0.20D) : 0.0D);
        Vec3 bottom = base.add(0.0D, 0.12D, 0.0D);
        Vec3 top = base.add(0.0D, cageHeight + 0.18D, 0.0D);

        ring(level, ModParticles.RPG_RUNE_GLYPH.get(), bottom, cageRadius * 1.18D, burst ? 42 : 22, burst ? 0.040D : 0.012D, random);
        ring(level, ModParticles.RPG_CHAIN_LINK.get(), bottom.add(0.0D, 0.08D, 0.0D), cageRadius, burst ? 32 : 18, burst ? 0.028D : 0.008D, random);
        ring(level, ModParticles.RPG_WEB_THREAD.get(), top, cageRadius * 0.82D, burst ? 28 : 14, burst ? 0.030D : 0.008D, random);

        int strands = burst ? 10 : 7;
        for (int i = 0; i < strands; i++) {
            double angle = spin + Math.PI * 2.0D * i / strands;
            Vec3 lower = bindingPoint(base, cageRadius, 0.22D, angle);
            Vec3 upper = bindingPoint(base, cageRadius * 0.78D, cageHeight + 0.08D, angle + 0.16D);
            renderTrail(level, ModParticles.RPG_CHAIN_LINK.get(), lower, upper,
                    burst ? 0.20D : 0.26D, 1, burst ? 0.014D : 0.010D, burst ? 0.010D : 0.003D, random);
            if (burst || i % 2 == 0) {
                renderTrail(level, ModParticles.RPG_WEB_THREAD.get(), lower.add(0.0D, 0.04D, 0.0D), upper,
                        burst ? 0.16D : 0.22D, 1, burst ? 0.016D : 0.010D, burst ? 0.012D : 0.004D, random);
            }
        }

        int bands = burst ? 6 : 4;
        for (int i = 0; i < bands; i++) {
            double angle = spin + Math.PI * 2.0D * i / bands;
            Vec3 leftLow = bindingPoint(base, cageRadius * 0.96D, cageHeight * 0.24D, angle);
            Vec3 rightMid = bindingPoint(base, cageRadius * 0.90D, cageHeight * 0.58D, angle + Math.PI + 0.45D);
            Vec3 leftHigh = bindingPoint(base, cageRadius * 0.74D, cageHeight * 0.90D, angle + 0.58D);
            renderTrail(level, ModParticles.RPG_WEB_THREAD.get(), leftLow, rightMid,
                    burst ? 0.14D : 0.20D, 1, 0.012D, burst ? 0.012D : 0.004D, random);
            renderTrail(level, ModParticles.RPG_CHAIN_LINK.get(), rightMid, leftHigh,
                    burst ? 0.18D : 0.24D, 1, 0.010D, burst ? 0.010D : 0.003D, random);
            if (burst && i % 2 == 0) {
                renderTrail(level, ModParticles.RPG_BARRIER_SHARD.get(), base.add(0.0D, cageHeight * 0.50D, 0.0D), rightMid,
                        0.18D, 1, 0.010D, 0.018D, random);
            }
        }

        if (burst) {
            ring(level, ModParticles.RPG_SHOCKWAVE_RING.get(), bottom.add(0.0D, 0.05D, 0.0D), cageRadius * 1.28D, 46, 0.080D, random);
            verticalColumn(level, ModParticles.RPG_BARRIER_SHARD.get(), base.add(0.0D, 0.22D, 0.0D),
                    cageRadius * 0.34D, cageHeight * 0.78D, 22, 0.032D, random);
        } else {
            verticalColumn(level, ModParticles.RPG_WEB_THREAD.get(), base.add(0.0D, 0.30D, 0.0D),
                    cageRadius * 0.24D, cageHeight * 0.58D, 8, 0.008D, random);
        }
    }

    private static void renderBindingCageWithChains(ClientLevel level, Vec3 base, double radius, float height,
                                                    boolean burst, RandomSource random) {
        BindingChainEffectRenderer.show(level, base, radius, height,
                burst ? BindingChainEffectRenderer.Mode.BURST : BindingChainEffectRenderer.Mode.SUSTAIN);
        renderBindingCage(level, base, radius, height, burst, random);
    }

    private static void renderBindingCageBreak(ClientLevel level, Vec3 base, double radius, float height, RandomSource random) {
        double cageRadius = Math.max(0.72D, radius);
        double cageHeight = Math.max(1.10D, height);
        Vec3 center = base.add(0.0D, cageHeight * 0.48D, 0.0D);
        ring(level, ModParticles.RPG_WEB_THREAD.get(), center, cageRadius * 1.08D, 30, 0.060D, random);
        ring(level, ModParticles.RPG_CHAIN_LINK.get(), center.add(0.0D, 0.10D, 0.0D), cageRadius * 0.92D, 20, 0.050D, random);

        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2.0D * i / 12.0D + randomCentered(random, 0.18D);
            double y = 0.20D + random.nextDouble() * cageHeight * 0.85D;
            Vec3 particlePos = bindingPoint(base, cageRadius * (0.55D + random.nextDouble() * 0.45D), y, angle);
            add(level, i % 2 == 0 ? ModParticles.RPG_CHAIN_LINK.get() : ModParticles.RPG_WEB_THREAD.get(), particlePos,
                    Math.cos(angle) * (0.050D + random.nextDouble() * 0.035D),
                    0.018D + random.nextDouble() * 0.040D,
                    Math.sin(angle) * (0.050D + random.nextDouble() * 0.035D));
        }
    }

    private static Vec3 bindingPoint(Vec3 base, double radius, double yOffset, double angle) {
        return base.add(Math.cos(angle) * radius, yOffset, Math.sin(angle) * radius);
    }

    private static void addRedCarpetParticle(ClientLevel level, Vec3 pos, boolean edge, RandomSource random) {
        ParticleOptions particle = edge
                ? (random.nextBoolean() ? ModParticles.RPG_RUNE_GLYPH.get() : ModParticles.RPG_LAVA_SPARK.get())
                : (random.nextInt(4) == 0 ? ModParticles.RPG_BLOOD_MOTE.get() : ModParticles.RPG_EMBER.get());
        add(level, particle, pos,
                randomCentered(random, edge ? 0.008D : 0.012D),
                edge ? 0.010D + random.nextDouble() * 0.010D : 0.006D,
                randomCentered(random, edge ? 0.008D : 0.012D));
    }

    private static double redCarpetPulse(int age) {
        return Math.sin(age * 0.32D) * 0.10D;
    }

    private static Vec3 redCarpetForward(Vec3 origin, Vec3 target) {
        Vec3 delta = new Vec3(target.x - origin.x, 0.0D, target.z - origin.z);
        if (delta.lengthSqr() < 0.001D) {
            return new Vec3(0.0D, 0.0D, 1.0D);
        }
        return delta.normalize();
    }

    private static double redCarpetLength(Vec3 origin, Vec3 target, double fallback) {
        Vec3 delta = new Vec3(target.x - origin.x, 0.0D, target.z - origin.z);
        double length = delta.length();
        return length > 0.1D ? length : Math.max(0.1D, fallback);
    }

    private static Vec3 pos(RpgEffectPacket packet) {
        return new Vec3(packet.x(), packet.y(), packet.z());
    }

    private static Vec3 target(RpgEffectPacket packet) {
        return new Vec3(packet.targetX(), packet.targetY(), packet.targetZ());
    }

    private static Vec3 direction(Vec3 pos, Vec3 target) {
        Vec3 delta = target.subtract(pos);
        if (delta.lengthSqr() < 0.001D) {
            return new Vec3(0.0D, 0.0D, 1.0D);
        }
        return delta.normalize();
    }

    private static boolean hasLineTarget(Vec3 from, Vec3 to) {
        return to.distanceToSqr(Vec3.ZERO) > 0.001D && to.distanceToSqr(from) > 0.25D;
    }

    private static Vec3 sideVector(Vec3 forward) {
        Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
        if (side.lengthSqr() < 0.001D) {
            return new Vec3(1.0D, 0.0D, 0.0D);
        }
        return side.normalize();
    }

    private static void ring(ClientLevel level, ParticleOptions particle, Vec3 center, double radius,
                             int points, double speed, RandomSource random) {
        int count = Math.max(8, points);
        double ringRadius = Math.max(0.05D, radius);
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0D * i / count;
            Vec3 particlePos = center.add(Math.cos(angle) * ringRadius, randomCentered(random, 0.025D), Math.sin(angle) * ringRadius);
            add(level, particle, particlePos,
                    Math.cos(angle) * speed + randomCentered(random, speed * 0.25D),
                    Math.abs(speed) * 0.35D,
                    Math.sin(angle) * speed + randomCentered(random, speed * 0.25D));
        }
    }

    private static void verticalColumn(ClientLevel level, ParticleOptions particle, Vec3 center, double radius,
                                       double height, int points, double speed, RandomSource random) {
        int count = Math.max(4, points);
        double columnRadius = Math.max(0.05D, radius);
        double columnHeight = Math.max(0.1D, height);
        for (int i = 0; i < count; i++) {
            double progress = i / (double) Math.max(1, count - 1);
            double angle = progress * Math.PI * 4.0D + randomCentered(random, 0.20D);
            double localRadius = columnRadius * (0.35D + random.nextDouble() * 0.75D);
            Vec3 particlePos = center.add(Math.cos(angle) * localRadius, progress * columnHeight, Math.sin(angle) * localRadius);
            add(level, particle, particlePos,
                    -Math.sin(angle) * speed,
                    speed * (0.35D + random.nextDouble() * 0.65D),
                    Math.cos(angle) * speed);
        }
    }

    private static void renderTrail(ClientLevel level, ParticleOptions particle, Vec3 from, Vec3 to,
                                    double stepSize, int count, double spread, double speed, RandomSource random) {
        Vec3 direction = to.subtract(from);
        double length = direction.length();
        if (length <= 0.1D) {
            return;
        }
        int steps = Math.max(2, Math.min(192, (int) Math.ceil(length / Math.max(.1, stepSize)) + 1));
        for (int point = 0; point < steps; point++) {
            Vec3 center = from.lerp(to, point / (double) (steps - 1));
            for (int i = 0; i < count; i++) {
                Vec3 particlePos = center.add(randomCentered(random, spread), randomCentered(random, spread), randomCentered(random, spread));
                add(level, particle, particlePos,
                        randomCentered(random, speed),
                        randomCentered(random, speed),
                        randomCentered(random, speed));
            }
        }
    }

    private static double randomCentered(RandomSource random, double scale) {
        return (random.nextDouble() - 0.5D) * scale * 2.0D;
    }

    private static void add(ClientLevel level, ParticleOptions particle, Vec3 pos, double xd, double yd, double zd) {
        com.yichede.yichederrpg.client.particle.ClientParticleBudget.add(level, particle, pos, xd, yd, zd);
    }

    static void addParticle(ClientLevel level, ParticleOptions particle, Vec3 pos, double xd, double yd, double zd) {
        add(level, particle, pos, xd, yd, zd);
    }

    private static final class ActiveEffect {
        private final RpgEffectPacket packet;
        private int age;

        private ActiveEffect(RpgEffectPacket packet) {
            this.packet = packet;
        }
    }
}
