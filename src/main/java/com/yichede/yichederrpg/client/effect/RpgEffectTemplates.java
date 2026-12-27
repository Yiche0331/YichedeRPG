package com.yichede.yichederrpg.client.effect;

import com.yichede.yichederrpg.effect.RpgEffectManager;
import com.yichede.yichederrpg.network.packet.RpgEffectPacket;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

final class RpgEffectTemplates {
    private static final double TWO_PI = Math.PI * 2.0D;

    private static final Map<String, EffectTemplate> TEMPLATES = Map.ofEntries(
            Map.entry(RpgEffectManager.SLASH_LIGHT, template(
                    List.of(
                            arc(ModParticles.RPG_HEAVY_SLASH, 44, 1.0D, 0.25D, 0.03D),
                            arc(ModParticles.RPG_LIGHT_SLASH, 36, 1.18D, 0.40D, 0.025D),
                            rays(Anchor.POS, ModParticles.RPG_SPARK, 10, 5, 0.75D, 0.45D, 0.05D, 0.55D)
                    )
            )),
            Map.entry(RpgEffectManager.ICE_BURST, template(
                    List.of(
                            disc(Anchor.POS, ModParticles.RPG_FROST_MIST, 54, 0.95D, 0.25D, 0.12D, 0.02D),
                            rays(Anchor.POS, ModParticles.RPG_ICE_SHARD, 14, 6, 0.75D, 0.65D, 0.045D, 0.50D),
                            column(Anchor.POS, ModParticles.RPG_SNOW_WISP, 28, 0.35D, 0.35D, 0.70D, 0.95D, 0.02D)
                    )
            )),
            Map.entry(RpgEffectManager.RIFT_BEAM, template(
                    List.of(
                            column(Anchor.POS, ModParticles.RPG_SPATIAL_RIFT, 36, 0.65D, 0.22D, 0.25D, 7.5D, 0.03D),
                            ring(Anchor.POS, ModParticles.RPG_PORTAL_SHARD, 26, 1.35D, 0.18D, 0.18D, 0.035D)
                    ),
                    List.of(
                            spiral(Anchor.POS, ModParticles.RPG_SPATIAL_RIFT, 38, 0.65D, 0.20D, 0.25D, 8.0D, 0.035D).every(1),
                            ring(Anchor.POS, ModParticles.RPG_VOID_MOTE, 20, 1.55D, 0.16D, 0.12D, 0.028D).every(3),
                            column(Anchor.POS, ModParticles.RPG_PORTAL_SHARD, 12, 0.24D, 0.08D, 0.25D, 7.0D, 0.035D).every(4)
                    )
            )),
            Map.entry(RpgEffectManager.FIREBALL_CAST, template(
                    List.of(
                            burst(Anchor.POS, ModParticles.RPG_EMBER, 62, 0.32D, 0.24D, 0.34D, 0.045D),
                            ring(Anchor.POS, ModParticles.RPG_DRAGON_FLAME, 28, 0.36D, 0.22D, 0.08D, 0.035D),
                            trail(ModParticles.RPG_EMBER, 2, 0.18D, 0.13D, 0.030D),
                            trail(ModParticles.RPG_SMOKE_WISP, 1, 0.34D, 0.20D, 0.014D)
                    )
            )),
            Map.entry(RpgEffectManager.FIREBALL_FIZZLE, template(
                    List.of(
                            burst(Anchor.POS, ModParticles.RPG_SMOKE_WISP, 44, 0.30D, 0.24D, 0.25D, 0.04D),
                            burst(Anchor.POS, ModParticles.RPG_EMBER, 18, 0.22D, 0.10D, 0.18D, 0.02D)
                    )
            )),
            Map.entry(RpgEffectManager.FIREBALL_EXPLODE, template(
                    List.of(
                            disc(Anchor.POS, ModParticles.RPG_SHOCKWAVE_RING, 88, 1.05D, 0.18D, 0.08D, 0.075D),
                            burst(Anchor.POS, ModParticles.RPG_DRAGON_FLAME, 92, 0.58D, 0.45D, 0.68D, 0.11D),
                            burst(Anchor.POS, ModParticles.RPG_LAVA_SPARK, 42, 0.70D, 0.35D, 0.50D, 0.12D),
                            column(Anchor.POS, ModParticles.RPG_SMOKE_WISP, 34, 0.42D, 0.28D, 0.20D, 1.75D, 0.04D)
                    )
            )),
            Map.entry(RpgEffectManager.METEOR_CAST, template(
                    List.of(
                            trail(ModParticles.RPG_METEOR_TRAIL, 3, 0.20D, 0.22D, 0.025D),
                            trail(ModParticles.RPG_EMBER, 2, 0.16D, 0.20D, 0.035D),
                            ring(Anchor.TARGET, ModParticles.RPG_LAVA_SPARK, 56, 0.92D, 0.18D, 0.10D, 0.035D),
                            disc(Anchor.TARGET, ModParticles.RPG_SMOKE_WISP, 42, 0.58D, 0.12D, 0.20D, 0.015D)
                    )
            )),
            Map.entry(RpgEffectManager.METEOR_ENTRY, template(
                    List.of(
                            comet(ModParticles.RPG_METEOR_TRAIL, 24, 3, 0.32D, 0.18D, 0.035D),
                            comet(ModParticles.RPG_SMOKE_WISP, 22, 2, 0.42D, 0.30D, 0.018D),
                            burst(Anchor.POS, ModParticles.RPG_EMBER, 28, 0.24D, 0.16D, 0.20D, 0.055D)
                    )
            )),
            Map.entry(RpgEffectManager.METEOR_STEAM, template(
                    List.of(
                            column(Anchor.POS, ModParticles.RPG_STEAM_WISP, 62, 0.48D, 0.30D, 0.18D, 1.65D, 0.050D),
                            burst(Anchor.POS, ModParticles.RPG_SMOKE_WISP, 34, 0.42D, 0.32D, 0.62D, 0.035D)
                    )
            )),
            Map.entry(RpgEffectManager.METEOR_IMPACT, template(
                    List.of(
                            disc(Anchor.POS, ModParticles.RPG_SHOCKWAVE_RING, 108, 1.05D, 0.25D, 0.08D, 0.10D),
                            rays(Anchor.POS, ModParticles.RPG_ROCK_FRAGMENT, 18, 7, 0.95D, 0.45D, 0.09D, 0.82D),
                            burst(Anchor.POS, ModParticles.RPG_LAVA_SPARK, 70, 0.72D, 0.42D, 0.75D, 0.12D),
                            column(Anchor.POS, ModParticles.RPG_DRAGON_FLAME, 36, 0.38D, 0.25D, 0.20D, 1.95D, 0.055D)
                    )
            )),
            Map.entry(RpgEffectManager.BLIZZARD_CAST, template(
                    List.of(
                            column(Anchor.POS, ModParticles.RPG_FROST_MIST, 34, 0.42D, 0.24D, 0.45D, 1.20D, 0.030D),
                            ring(Anchor.POS, ModParticles.RPG_SNOW_WISP, 36, 0.58D, 0.22D, 0.12D, 0.040D),
                            trail(ModParticles.RPG_SNOW_WISP, 3, 0.20D, 0.18D, 0.034D),
                            trail(ModParticles.RPG_ICE_SHARD, 1, 0.30D, 0.12D, 0.036D)
                    )
            )),
            Map.entry(RpgEffectManager.BLIZZARD_FIELD, template(
                    List.of(),
                    List.of(
                            spiral(Anchor.POS, ModParticles.RPG_SNOW_WISP, 64, 0.92D, 0.34D, 0.84D, 4.45D, 0.046D).every(1),
                            column(Anchor.POS, ModParticles.RPG_FROST_MIST, 52, 1.06D, 0.24D, 0.78D, 4.15D, 0.020D).every(1),
                            ring(Anchor.POS, ModParticles.RPG_ICE_SHARD, 40, 0.86D, 0.18D, 0.36D, 0.028D).every(2),
                            disc(Anchor.POS, ModParticles.RPG_FROST_MIST, 46, 0.74D, 0.22D, 0.12D, 0.014D).every(3)
                    )
            )),
            Map.entry(RpgEffectManager.BLIZZARD_CHILL, template(
                    List.of(
                            burst(Anchor.POS, ModParticles.RPG_SNOW_WISP, 34, 0.52D, 0.20D, 0.44D, 0.034D),
                            rays(Anchor.POS, ModParticles.RPG_ICE_SHARD, 8, 5, 0.48D, 0.32D, 0.036D, 0.42D),
                            ring(Anchor.POS, ModParticles.RPG_FROST_MIST, 22, 0.62D, 0.12D, 0.08D, 0.020D)
                    )
            )),
            Map.entry(RpgEffectManager.FIRE_PROJECTILE, template(
                    List.of(
                            comet(ModParticles.RPG_EMBER, 12, 3, 0.12D, 0.07D, 0.030D),
                            comet(ModParticles.RPG_DRAGON_FLAME, 8, 1, 0.18D, 0.10D, 0.018D)
                    )
            )),
            Map.entry(RpgEffectManager.FROST_PROJECTILE, template(
                    List.of(
                            comet(ModParticles.RPG_SNOW_WISP, 14, 3, 0.12D, 0.08D, 0.026D),
                            comet(ModParticles.RPG_FROST_MIST, 10, 2, 0.18D, 0.11D, 0.018D)
                    )
            )),
            Map.entry(RpgEffectManager.LIGHTNING_BURST, template(
                    List.of(
                            column(Anchor.POS, ModParticles.RPG_THUNDER_ARC, 46, 0.22D, 0.10D, 0.75D, 2.65D, 0.075D),
                            disc(Anchor.POS, ModParticles.RPG_LIGHTNING_SPARK, 62, 0.72D, 0.28D, 0.15D, 0.090D),
                            rays(Anchor.POS, ModParticles.RPG_THUNDER_ARC, 8, 6, 0.65D, 0.50D, 0.075D, 0.72D)
                    )
            )),
            Map.entry(RpgEffectManager.LIGHTNING_LINE, template(
                    List.of(
                            trail(ModParticles.RPG_THUNDER_ARC, 4, 0.16D, 0.10D, 0.055D),
                            trail(ModParticles.RPG_LIGHTNING_SPARK, 3, 0.12D, 0.12D, 0.070D)
                    )
            )),
            Map.entry(RpgEffectManager.LIGHTNING_FIELD, template(
                    List.of(),
                    List.of(
                            spiral(Anchor.POS, ModParticles.RPG_LIGHTNING_SPARK, 42, 0.92D, 0.20D, 0.80D, 1.15D, 0.050D).every(1),
                            column(Anchor.POS, ModParticles.RPG_THUNDER_ARC, 12, 0.28D, 0.12D, 0.85D, 1.95D, 0.055D).every(3),
                            ring(Anchor.POS, ModParticles.RPG_ARCANE_MOTE, 24, 0.82D, 0.16D, 0.28D, 0.028D).every(4)
                    )
            )),
            Map.entry(RpgEffectManager.EARTH_RUPTURE, template(
                    List.of(
                            disc(Anchor.POS, ModParticles.RPG_IMPACT_DUST, 74, 0.92D, 0.18D, 0.08D, 0.055D),
                            rays(Anchor.POS, ModParticles.RPG_ROCK_FRAGMENT, 14, 7, 0.92D, 0.30D, 0.070D, 0.55D),
                            burst(Anchor.POS, ModParticles.RPG_EARTH_CHIP, 54, 0.56D, 0.28D, 0.52D, 0.085D)
                    )
            )),
            Map.entry(RpgEffectManager.SMOKE_CLOUD, template(
                    List.of(
                            burst(Anchor.POS, ModParticles.RPG_SMOKE_WISP, 72, 0.65D, 0.22D, 0.85D, 0.035D),
                            column(Anchor.POS, ModParticles.RPG_ASH_FLAKE, 22, 0.42D, 0.16D, 0.35D, 1.05D, 0.020D)
                    )
            )),
            Map.entry(RpgEffectManager.HEAL_BLOOM, template(
                    List.of(
                            column(Anchor.POS, ModParticles.RPG_HEAL_MOTE, 44, 0.45D, 0.20D, 0.45D, 1.35D, 0.035D),
                            ring(Anchor.POS, ModParticles.RPG_HOLY_MOTE, 34, 0.70D, 0.20D, 0.30D, 0.028D),
                            burst(Anchor.POS, ModParticles.RPG_PETAL_MOTE, 24, 0.52D, 0.18D, 0.46D, 0.020D)
                    )
            )),
            Map.entry(RpgEffectManager.GUARD_AURA, template(
                    List.of(
                            ring(Anchor.POS, ModParticles.RPG_BARRIER_SHARD, 42, 0.75D, 0.18D, 0.70D, 0.020D),
                            column(Anchor.POS, ModParticles.RPG_GUARD_SPARK, 30, 0.55D, 0.15D, 0.75D, 1.0D, 0.022D)
                    ),
                    List.of(
                            ring(Anchor.POS, ModParticles.RPG_BARRIER_SHARD, 32, 0.72D, 0.18D, 0.62D, 0.016D).every(2),
                            spiral(Anchor.POS, ModParticles.RPG_GUARD_SPARK, 26, 0.62D, 0.16D, 0.70D, 0.95D, 0.018D).every(2)
                    )
            )),
            Map.entry(RpgEffectManager.SOUL_BURST, template(
                    List.of(
                            column(Anchor.POS, ModParticles.RPG_SOUL_FLAME, 46, 0.42D, 0.24D, 0.55D, 1.35D, 0.050D),
                            burst(Anchor.POS, ModParticles.RPG_SPIRIT_MOTE, 52, 0.58D, 0.24D, 0.66D, 0.055D),
                            ring(Anchor.POS, ModParticles.RPG_VOID_MOTE, 26, 0.72D, 0.20D, 0.18D, 0.035D)
                    )
            )),
            Map.entry(RpgEffectManager.SHADOW_BURST, template(
                    List.of(
                            burst(Anchor.POS, ModParticles.RPG_SHADOW_WISP, 64, 0.60D, 0.25D, 0.58D, 0.055D),
                            ring(Anchor.POS, ModParticles.RPG_VOID_MOTE, 34, 0.72D, 0.22D, 0.18D, 0.040D),
                            trail(ModParticles.RPG_CURSE_MOTE, 2, 0.20D, 0.14D, 0.026D)
                    )
            )),
            Map.entry(RpgEffectManager.WIND_SWIRL, template(
                    List.of(
                            spiral(Anchor.POS, ModParticles.RPG_WIND_SLIVER, 54, 0.72D, 0.22D, 0.85D, 1.05D, 0.050D),
                            ring(Anchor.POS, ModParticles.RPG_SMOKE_WISP, 36, 0.82D, 0.18D, 0.30D, 0.032D)
                    ),
                    List.of(
                            spiral(Anchor.POS, ModParticles.RPG_WIND_SLIVER, 48, 0.78D, 0.20D, 0.82D, 1.15D, 0.048D).every(1),
                            ring(Anchor.POS, ModParticles.RPG_ARCANE_MOTE, 20, 0.72D, 0.20D, 0.72D, 0.024D).every(3)
                    )
            )),
            Map.entry(RpgEffectManager.POISON_BURST, template(
                    List.of(
                            burst(Anchor.POS, ModParticles.RPG_POISON_MOTE, 56, 0.56D, 0.25D, 0.58D, 0.040D),
                            disc(Anchor.POS, ModParticles.RPG_SPORE_MOTE, 46, 0.74D, 0.18D, 0.12D, 0.028D),
                            column(Anchor.POS, ModParticles.RPG_LEAF_MOTE, 18, 0.38D, 0.18D, 0.45D, 0.85D, 0.018D)
                    )
            )),
            Map.entry(RpgEffectManager.MANA_TRAIL, template(
                    List.of(
                            trail(ModParticles.RPG_MANA_SPARK, 3, 0.16D, 0.11D, 0.035D),
                            trail(ModParticles.RPG_ARCANE_MOTE, 2, 0.24D, 0.15D, 0.022D)
                    )
            )),
            Map.entry(RpgEffectManager.MANA_BURST, template(
                    List.of(
                            burst(Anchor.POS, ModParticles.RPG_MANA_SPARK, 58, 0.52D, 0.20D, 0.58D, 0.055D),
                            ring(Anchor.POS, ModParticles.RPG_ARCANE_MOTE, 32, 0.68D, 0.18D, 0.22D, 0.030D),
                            column(Anchor.POS, ModParticles.RPG_QI_STREAM, 20, 0.35D, 0.14D, 0.42D, 0.95D, 0.026D)
                    )
            )),
            Map.entry(RpgEffectManager.ARCANE_BURST, template(
                    List.of(
                            disc(Anchor.POS, ModParticles.RPG_RUNE_GLYPH, 58, 0.68D, 0.18D, 0.14D, 0.026D),
                            column(Anchor.POS, ModParticles.RPG_ARCANE_MOTE, 42, 0.42D, 0.18D, 0.55D, 1.25D, 0.035D),
                            ring(Anchor.POS, ModParticles.RPG_STAR_MOTE, 28, 0.78D, 0.20D, 0.42D, 0.030D)
                    )
            )),
            Map.entry(RpgEffectManager.ICE_SHELL, template(
                    List.of(
                            column(Anchor.POS, ModParticles.RPG_ICE_SHARD, 34, 0.56D, 0.16D, 0.75D, 0.95D, 0.018D),
                            ring(Anchor.POS, ModParticles.RPG_CRYSTAL_SHARD, 28, 0.65D, 0.18D, 0.62D, 0.018D)
                    ),
                    List.of(
                            column(Anchor.POS, ModParticles.RPG_SNOW_WISP, 28, 0.56D, 0.16D, 0.75D, 0.95D, 0.016D).every(2),
                            ring(Anchor.POS, ModParticles.RPG_CRYSTAL_SHARD, 20, 0.65D, 0.18D, 0.65D, 0.016D).every(3)
                    )
            )),
            Map.entry(RpgEffectManager.ELEMENT_WINGS_WIND, template(
                    List.of(
                            wings(ModParticles.RPG_WIND_SLIVER, 1.05D, 0.25D, 0.88D, 0.30D, 0.032D),
                            wings(ModParticles.RPG_QI_STREAM, 0.88D, 0.18D, 0.78D, 0.24D, 0.024D),
                            burst(Anchor.POS, ModParticles.RPG_WIND_SLIVER, 46, 0.48D, 0.30D, 0.28D, 0.060D)
                    )
            )),
            Map.entry(RpgEffectManager.ELEMENT_WINGS_SPIRIT, template(
                    List.of(
                            wings(ModParticles.RPG_SPIRIT_MOTE, 1.0D, 0.22D, 0.92D, 0.30D, 0.030D),
                            wings(ModParticles.RPG_SPIRIT_VEIN, 0.84D, 0.18D, 0.80D, 0.24D, 0.022D),
                            ring(Anchor.POS, ModParticles.RPG_QI_STREAM, 42, 0.62D, 0.18D, 0.18D, 0.032D)
                    )
            )),
            Map.entry(RpgEffectManager.ELEMENT_WINGS_SHADOW, template(
                    List.of(
                            wings(ModParticles.RPG_SHADOW_WISP, 0.98D, 0.22D, 0.82D, 0.28D, 0.034D),
                            wings(ModParticles.RPG_SPATIAL_RIFT, 0.82D, 0.18D, 0.72D, 0.22D, 0.024D),
                            burst(Anchor.POS, ModParticles.RPG_VOID_MOTE, 48, 0.46D, 0.28D, 0.24D, 0.052D)
                    )
            )),
            Map.entry(RpgEffectManager.ELEMENT_WINGS_THUNDER, template(
                    List.of(
                            ring(Anchor.POS, ModParticles.RPG_MANA_SPARK, 18, 0.42D, 0.10D, 0.08D, 0.018D),
                            burst(Anchor.POS, ModParticles.RPG_SPARK, 12, 0.34D, 0.10D, 0.34D, 0.014D)
                    )
            ))
    );

    private RpgEffectTemplates() {
    }

    static void renderImmediateOverlay(ClientLevel level, RpgEffectPacket packet, Vec3 pos, Vec3 target,
                                       RandomSource random) {
        EffectTemplate template = TEMPLATES.get(packet.effectId());
        if (template != null) {
            template.renderImmediate(level, packet, pos, target, random);
        }
    }

    static void renderPersistentOverlay(ClientLevel level, RpgEffectPacket packet, Vec3 pos, Vec3 target,
                                        int age, RandomSource random) {
        EffectTemplate template = TEMPLATES.get(packet.effectId());
        if (template != null) {
            template.renderPersistent(level, packet, pos, target, age, random);
        }
    }

    private static EffectTemplate template(List<Layer> immediate) {
        return new EffectTemplate(immediate, List.of());
    }

    private static EffectTemplate template(List<Layer> immediate, List<Layer> persistent) {
        return new EffectTemplate(immediate, persistent);
    }

    private static Layer burst(Anchor anchor, Supplier<? extends ParticleOptions> particle, int count,
                               double radiusMul, double radiusAdd, double ySpread, double speed) {
        return new Layer(Shape.BURST, anchor, particle, count, radiusMul, radiusAdd, 0.0D, ySpread,
                0.0D, speed, 0.0D, 1, 1, 0.0D);
    }

    private static Layer ring(Anchor anchor, Supplier<? extends ParticleOptions> particle, int count,
                              double radiusMul, double radiusAdd, double yOffset, double speed) {
        return new Layer(Shape.RING, anchor, particle, count, radiusMul, radiusAdd, 0.0D, 0.08D,
                0.025D, speed, yOffset, 1, 1, 0.0D);
    }

    private static Layer disc(Anchor anchor, Supplier<? extends ParticleOptions> particle, int count,
                              double radiusMul, double radiusAdd, double yOffset, double speed) {
        return new Layer(Shape.DISC, anchor, particle, count, radiusMul, radiusAdd, 0.0D, 0.08D,
                0.020D, speed, yOffset, 3, 1, 0.0D);
    }

    private static Layer column(Anchor anchor, Supplier<? extends ParticleOptions> particle, int count,
                                double radiusMul, double radiusAdd, double heightMul, double heightAdd,
                                double speed) {
        return new Layer(Shape.COLUMN, anchor, particle, count, radiusMul, radiusAdd, heightMul, heightAdd,
                0.025D, speed, 0.08D, 1, 1, 0.0D);
    }

    private static Layer spiral(Anchor anchor, Supplier<? extends ParticleOptions> particle, int count,
                                double radiusMul, double radiusAdd, double heightMul, double heightAdd,
                                double speed) {
        return new Layer(Shape.SPIRAL, anchor, particle, count, radiusMul, radiusAdd, heightMul, heightAdd,
                0.020D, speed, 0.08D, 1, 1, 0.0D);
    }

    private static Layer trail(Supplier<? extends ParticleOptions> particle, int perStep,
                               double stepSize, double spread, double speed) {
        return new Layer(Shape.TRAIL, Anchor.POS, particle, perStep, 0.0D, stepSize, 0.0D, 0.0D,
                spread, speed, 0.0D, 1, 1, 0.0D);
    }

    private static Layer comet(Supplier<? extends ParticleOptions> particle, int steps, int perStep,
                               double stepDistance, double spread, double speed) {
        return new Layer(Shape.COMET, Anchor.POS, particle, steps, 0.0D, stepDistance, 0.0D, 0.0D,
                spread, speed, 0.0D, perStep, 1, 0.0D);
    }

    private static Layer rays(Anchor anchor, Supplier<? extends ParticleOptions> particle, int rays, int steps,
                              double radiusMul, double radiusAdd, double speed, double yLift) {
        return new Layer(Shape.RAYS, anchor, particle, rays, radiusMul, radiusAdd, 0.0D, yLift,
                0.030D, speed, 0.10D, steps, 1, 0.0D);
    }

    private static Layer arc(Supplier<? extends ParticleOptions> particle, int count,
                             double radiusMul, double radiusAdd, double speed) {
        return new Layer(Shape.ARC, Anchor.POS, particle, count, radiusMul, radiusAdd, 0.0D, 0.0D,
                0.025D, speed, 0.82D, 1, 1, 0.0D);
    }

    private static Layer wings(Supplier<? extends ParticleOptions> particle,
                               double widthMul, double widthAdd, double heightMul, double heightAdd,
                               double speed) {
        return new Layer(Shape.WINGS, Anchor.POS, particle, 54, widthMul, widthAdd, heightMul, heightAdd,
                0.026D, speed, 0.56D, 1, 1, 0.0D);
    }

    private record EffectTemplate(List<Layer> immediate, List<Layer> persistent) {
        private void renderImmediate(ClientLevel level, RpgEffectPacket packet, Vec3 pos, Vec3 target,
                                     RandomSource random) {
            for (Layer layer : immediate) {
                layer.render(level, packet, pos, target, 0, random, false);
            }
        }

        private void renderPersistent(ClientLevel level, RpgEffectPacket packet, Vec3 pos, Vec3 target,
                                      int age, RandomSource random) {
            for (Layer layer : persistent) {
                layer.render(level, packet, pos, target, age, random, true);
            }
        }
    }

    private record Layer(Shape shape, Anchor anchor, Supplier<? extends ParticleOptions> particle,
                         int count, double radiusMul, double radiusAdd, double heightMul, double heightAdd,
                         double spread, double speed, double yOffset, int repeats, int interval,
                         double phase) {
        private Layer every(int newInterval) {
            return new Layer(shape, anchor, particle, count, radiusMul, radiusAdd, heightMul, heightAdd,
                    spread, speed, yOffset, repeats, Math.max(1, newInterval), phase);
        }

        private void render(ClientLevel level, RpgEffectPacket packet, Vec3 pos, Vec3 target, int age,
                            RandomSource random, boolean persistent) {
            if (persistent && interval > 1 && age % interval != 0) {
                return;
            }

            ParticleOptions particleType = particle.get();
            Vec3 center = anchor.resolve(pos, target).add(0.0D, yOffset, 0.0D);
            double radius = Math.max(0.06D, packet.radius() * radiusMul + radiusAdd);
            double height = Math.max(0.05D, packet.scale() * heightMul + heightAdd);
            double spin = phase + age * 0.18D;

            switch (shape) {
                case BURST -> renderBurst(level, particleType, center, count, radius, height, speed, random);
                case RING -> renderRing(level, particleType, center, count, radius, speed, spin, random);
                case DISC -> renderDisc(level, particleType, center, count, radius, speed, spin, random);
                case COLUMN -> renderColumn(level, particleType, center, count, radius, height, speed, spin, random);
                case SPIRAL -> renderSpiral(level, particleType, center, count, radius, height, speed, spin, random);
                case TRAIL -> renderTrail(level, particleType, pos, target, radiusAdd, count, spread, speed, random);
                case COMET -> renderComet(level, particleType, pos, target, count, repeats, radiusAdd, spread, speed, random);
                case RAYS -> renderRays(level, particleType, center, count, Math.max(2, repeats), radius, height, speed, spin, random);
                case ARC -> renderArc(level, particleType, pos, target, count, radius, yOffset, speed, random);
                case WINGS -> renderWings(level, particleType, center, radius, height, spread, speed, random);
            }
        }
    }

    private enum Shape {
        BURST,
        RING,
        DISC,
        COLUMN,
        SPIRAL,
        TRAIL,
        COMET,
        RAYS,
        ARC,
        WINGS
    }

    private enum Anchor {
        POS,
        TARGET,
        MIDPOINT;

        private Vec3 resolve(Vec3 pos, Vec3 target) {
            return switch (this) {
                case POS -> pos;
                case TARGET -> hasTarget(pos, target) ? target : pos;
                case MIDPOINT -> hasTarget(pos, target) ? pos.add(target).scale(0.5D) : pos;
            };
        }
    }

    private static void renderBurst(ClientLevel level, ParticleOptions particle, Vec3 center, int count,
                                    double radius, double height, double speed, RandomSource random) {
        int particles = Math.max(1, count);
        for (int i = 0; i < particles; i++) {
            double angle = random.nextDouble() * TWO_PI;
            double distance = radius * Math.sqrt(random.nextDouble());
            double y = randomCentered(random, height);
            Vec3 pos = center.add(Math.cos(angle) * distance, y, Math.sin(angle) * distance);
            double outward = speed * (0.55D + random.nextDouble() * 0.75D);
            ClientRpgEffects.addParticle(level, particle, pos,
                    Math.cos(angle) * outward + randomCentered(random, speed * 0.35D),
                    Math.abs(speed) * 0.35D + random.nextDouble() * Math.abs(speed) * 0.75D,
                    Math.sin(angle) * outward + randomCentered(random, speed * 0.35D));
        }
    }

    private static void renderRing(ClientLevel level, ParticleOptions particle, Vec3 center, int count,
                                   double radius, double speed, double spin, RandomSource random) {
        int particles = Math.max(8, count);
        for (int i = 0; i < particles; i++) {
            double angle = spin + TWO_PI * i / particles;
            Vec3 pos = center.add(Math.cos(angle) * radius, randomCentered(random, 0.025D), Math.sin(angle) * radius);
            ClientRpgEffects.addParticle(level, particle, pos,
                    Math.cos(angle) * speed + randomCentered(random, Math.abs(speed) * 0.25D),
                    Math.abs(speed) * 0.25D,
                    Math.sin(angle) * speed + randomCentered(random, Math.abs(speed) * 0.25D));
        }
    }

    private static void renderDisc(ClientLevel level, ParticleOptions particle, Vec3 center, int count,
                                   double radius, double speed, double spin, RandomSource random) {
        int rings = Math.max(2, Math.min(6, (int) Math.ceil(radius * 1.8D)));
        int perRing = Math.max(10, count / rings);
        for (int ring = 1; ring <= rings; ring++) {
            double localRadius = radius * ring / rings;
            renderRing(level, particle, center, perRing, localRadius, speed * (0.55D + ring * 0.08D),
                    spin + ring * 0.27D, random);
        }
    }

    private static void renderColumn(ClientLevel level, ParticleOptions particle, Vec3 center, int count,
                                     double radius, double height, double speed, double spin, RandomSource random) {
        int particles = Math.max(4, count);
        for (int i = 0; i < particles; i++) {
            double progress = i / (double) Math.max(1, particles - 1);
            double angle = spin + progress * TWO_PI * 3.0D + randomCentered(random, 0.18D);
            double localRadius = radius * (0.35D + random.nextDouble() * 0.75D);
            Vec3 pos = center.add(Math.cos(angle) * localRadius, progress * height, Math.sin(angle) * localRadius);
            ClientRpgEffects.addParticle(level, particle, pos,
                    -Math.sin(angle) * speed,
                    Math.abs(speed) * (0.40D + random.nextDouble() * 0.65D),
                    Math.cos(angle) * speed);
        }
    }

    private static void renderSpiral(ClientLevel level, ParticleOptions particle, Vec3 center, int count,
                                     double radius, double height, double speed, double spin, RandomSource random) {
        int particles = Math.max(6, count);
        for (int i = 0; i < particles; i++) {
            double progress = i / (double) Math.max(1, particles - 1);
            double angle = spin + progress * TWO_PI * 2.35D;
            double localRadius = radius * (0.32D + 0.70D * progress);
            Vec3 pos = center.add(Math.cos(angle) * localRadius, progress * height, Math.sin(angle) * localRadius);
            ClientRpgEffects.addParticle(level, particle, pos,
                    -Math.sin(angle) * speed + randomCentered(random, speed * 0.18D),
                    Math.abs(speed) * (0.25D + progress * 0.45D),
                    Math.cos(angle) * speed + randomCentered(random, speed * 0.18D));
        }
    }

    private static void renderTrail(ClientLevel level, ParticleOptions particle, Vec3 from, Vec3 to,
                                    double stepSize, int perStep, double spread, double speed, RandomSource random) {
        if (!hasTarget(from, to)) {
            return;
        }
        Vec3 delta = to.subtract(from);
        double length = delta.length();
        if (length <= 0.08D) {
            return;
        }

        Vec3 step = delta.normalize().scale(Math.max(0.05D, stepSize));
        int count = Math.max(1, perStep);
        for (double d = 0.0D; d < length; d += Math.max(0.05D, stepSize)) {
            Vec3 center = from.add(step.scale(d / Math.max(0.05D, stepSize)));
            for (int i = 0; i < count; i++) {
                Vec3 pos = center.add(randomCentered(random, spread), randomCentered(random, spread), randomCentered(random, spread));
                ClientRpgEffects.addParticle(level, particle, pos,
                        randomCentered(random, speed),
                        randomCentered(random, speed),
                        randomCentered(random, speed));
            }
        }
    }

    private static void renderComet(ClientLevel level, ParticleOptions particle, Vec3 pos, Vec3 directionPacket,
                                    int steps, int perStep, double stepDistance, double spread, double speed,
                                    RandomSource random) {
        Vec3 backward = directionPacket.lengthSqr() > 0.001D
                ? directionPacket.normalize().scale(-1.0D)
                : new Vec3(0.0D, 0.0D, -1.0D);
        int stepCount = Math.max(2, steps);
        int count = Math.max(1, perStep);
        for (int step = 0; step < stepCount; step++) {
            Vec3 center = pos.add(backward.scale(step * Math.max(0.04D, stepDistance)));
            double localSpread = spread * (0.45D + step / (double) stepCount);
            for (int i = 0; i < count; i++) {
                Vec3 particlePos = center.add(
                        randomCentered(random, localSpread),
                        randomCentered(random, localSpread),
                        randomCentered(random, localSpread)
                );
                ClientRpgEffects.addParticle(level, particle, particlePos,
                        backward.x * speed + randomCentered(random, speed * 0.35D),
                        backward.y * speed * 0.50D + randomCentered(random, speed * 0.35D),
                        backward.z * speed + randomCentered(random, speed * 0.35D));
            }
        }
    }

    private static void renderRays(ClientLevel level, ParticleOptions particle, Vec3 center, int rays, int steps,
                                   double radius, double yLift, double speed, double spin, RandomSource random) {
        int rayCount = Math.max(3, rays);
        int stepCount = Math.max(2, steps);
        for (int ray = 0; ray < rayCount; ray++) {
            double angle = spin + TWO_PI * ray / rayCount + randomCentered(random, 0.06D);
            Vec3 direction = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
            for (int step = 1; step <= stepCount; step++) {
                double progress = step / (double) stepCount;
                Vec3 pos = center.add(direction.scale(radius * progress))
                        .add(0.0D, yLift * progress + randomCentered(random, spreadFor(progress)), 0.0D);
                ClientRpgEffects.addParticle(level, particle, pos,
                        direction.x * speed * (0.45D + progress),
                        Math.abs(speed) * (0.20D + progress * 0.35D),
                        direction.z * speed * (0.45D + progress));
            }
        }
    }

    private static void renderArc(ClientLevel level, ParticleOptions particle, Vec3 pos, Vec3 target, int count,
                                  double radius, double yOffset, double speed, RandomSource random) {
        Vec3 forward = direction(pos, target);
        Vec3 side = sideVector(forward);
        Vec3 center = pos.add(0.0D, yOffset, 0.0D);
        int particles = Math.max(12, count);
        for (int i = 0; i < particles; i++) {
            double progress = i / (double) Math.max(1, particles - 1);
            double angle = -1.25D + progress * 2.5D;
            Vec3 offset = forward.scale(Math.cos(angle) * radius * 0.44D)
                    .add(side.scale(Math.sin(angle) * radius))
                    .add(0.0D, Math.sin(progress * Math.PI) * radius * 0.28D, 0.0D);
            Vec3 particlePos = center.add(offset).add(
                    randomCentered(random, 0.025D),
                    randomCentered(random, 0.025D),
                    randomCentered(random, 0.025D)
            );
            Vec3 velocity = offset.lengthSqr() > 0.001D ? offset.normalize().scale(speed) : Vec3.ZERO;
            ClientRpgEffects.addParticle(level, particle, particlePos, velocity.x, velocity.y * 0.45D, velocity.z);
        }
    }

    private static void renderWings(ClientLevel level, ParticleOptions particle, Vec3 center,
                                    double width, double height, double spread, double speed,
                                    RandomSource random) {
        Vec3 chest = center.add(0.0D, 0.22D, 0.0D);
        for (int sideSign : new int[]{-1, 1}) {
            double side = sideSign;
            Vec3 root = chest.add(side * 0.20D, 0.05D, 0.0D);
            Vec3 upper = chest.add(side * width * 0.78D, height * 0.82D, -0.22D);
            Vec3 middle = chest.add(side * width, height * 0.08D, -0.38D);
            Vec3 lower = chest.add(side * width * 0.62D, -height * 0.55D, -0.18D);

            renderTrail(level, particle, root, upper, 0.12D, 3, spread, speed, random);
            renderTrail(level, particle, root, middle, 0.12D, 3, spread, speed, random);
            renderTrail(level, particle, root, lower, 0.14D, 3, spread, speed, random);
            renderTrail(level, particle, upper, middle, 0.14D, 2, spread * 0.85D, speed * 0.75D, random);
            renderTrail(level, particle, middle, lower, 0.14D, 2, spread * 0.85D, speed * 0.75D, random);

            for (int i = 0; i < 9; i++) {
                double t = (i + 1.0D) / 10.0D;
                Vec3 featherRoot = root.lerp(middle, t).add(0.0D, 0.18D - t * 0.34D, 0.0D);
                Vec3 featherTip = upper.lerp(lower, t).add(side * (0.12D + t * 0.24D), 0.0D, -0.07D);
                renderTrail(level, particle, featherRoot, featherTip, 0.13D, 2, spread * 0.80D, speed * 0.65D, random);
            }
        }

        renderRing(level, particle, chest.add(0.0D, -0.70D, 0.0D), 28, Math.max(0.55D, width * 0.26D),
                speed * 0.70D, random.nextDouble() * TWO_PI, random);
    }

    private static double spreadFor(double progress) {
        return 0.020D + progress * 0.035D;
    }

    private static Vec3 direction(Vec3 pos, Vec3 target) {
        if (!hasTarget(pos, target)) {
            return new Vec3(0.0D, 0.0D, 1.0D);
        }
        return target.subtract(pos).normalize();
    }

    private static Vec3 sideVector(Vec3 forward) {
        Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
        if (side.lengthSqr() < 0.001D) {
            return new Vec3(1.0D, 0.0D, 0.0D);
        }
        return side.normalize();
    }

    private static boolean hasTarget(Vec3 pos, Vec3 target) {
        return target.lengthSqr() > 0.001D && target.distanceToSqr(pos) > 0.01D;
    }

    private static double randomCentered(RandomSource random, double scale) {
        return (random.nextDouble() - 0.5D) * scale * 2.0D;
    }
}
