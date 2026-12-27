package com.yichede.yichederrpg.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class RpgParticle extends SingleQuadParticle {
    private final SpriteSet sprites;
    private final Style style;
    private final float startSize;
    private com.yichede.yichederrpg.effect.ParticlePolicy.Lease liveBudget;

    private RpgParticle(ClientLevel level, double x, double y, double z,
                        double xSpeed, double ySpeed, double zSpeed,
                        SpriteSet sprites, Style style) {
        super(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites.first());
        this.sprites = sprites;
        this.style = style;
        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;
        this.friction = style.friction;
        this.gravity = style.gravity;
        this.lifetime = ClientParticleBudget.particleLifetime(style.minLifetime + this.random.nextInt(style.lifetimeRange + 1));
        this.startSize = style.baseSize + this.random.nextFloat() * style.sizeVariance;
        this.quadSize = this.startSize;
        this.alpha = style.alpha;
        this.setColor(style.red, style.green, style.blue);
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.removed) {
            return;
        }
        float progress = this.age / (float) this.lifetime;
        this.quadSize = this.startSize * (1.0F + (this.style.endSizeMultiplier - 1.0F) * progress);
        this.alpha = com.yichede.yichederrpg.effect.ParticlePolicy.alpha(this.style.alpha, progress,
                this.style == Style.SMOKE_WISP || this.style == Style.STEAM_WISP || this.style == Style.FROST_MIST);
        this.setSpriteFromAge(this.sprites);
    }

    @Override
    public void remove() {
        super.remove();
        if (liveBudget != null) { liveBudget.release(); liveBudget = null; }
    }

    @Override
    public SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    public enum Style {
        SPARK(1.00F, 0.88F, 0.34F, 0.95F, 0.91F, 0.00F, 8, 7, 0.055F, 0.045F, 0.45F),
        ICE_SHARD(0.55F, 0.92F, 1.00F, 0.88F, 0.86F, 0.018F, 14, 9, 0.070F, 0.060F, 0.50F),
        VOID_MOTE(0.62F, 0.18F, 0.95F, 0.82F, 0.94F, -0.004F, 18, 14, 0.075F, 0.070F, 0.60F),
        EMBER(1.00F, 0.42F, 0.07F, 0.95F, 0.89F, -0.012F, 10, 8, 0.070F, 0.070F, 0.38F),
        SMOKE_WISP(0.30F, 0.30F, 0.34F, 0.58F, 0.93F, -0.010F, 22, 16, 0.095F, 0.080F, 1.85F),
        SNOW_WISP(0.78F, 0.96F, 1.00F, 0.82F, 0.90F, 0.006F, 18, 12, 0.075F, 0.065F, 0.75F),
        LIGHTNING_SPARK(0.56F, 0.90F, 1.00F, 0.96F, 0.74F, -0.018F, 6, 6, 0.050F, 0.050F, 0.25F),
        EARTH_CHIP(0.55F, 0.38F, 0.22F, 0.92F, 0.82F, 0.045F, 14, 8, 0.065F, 0.060F, 0.62F),
        HEAL_MOTE(0.42F, 1.00F, 0.48F, 0.88F, 0.91F, -0.015F, 18, 14, 0.060F, 0.060F, 0.58F),
        POISON_MOTE(0.58F, 0.95F, 0.20F, 0.82F, 0.90F, -0.006F, 18, 13, 0.070F, 0.065F, 1.35F),
        ARCANE_MOTE(0.36F, 0.72F, 1.00F, 0.90F, 0.88F, -0.008F, 16, 12, 0.060F, 0.065F, 0.52F),
        WATER_DROP(0.28F, 0.74F, 1.00F, 0.88F, 0.84F, 0.032F, 12, 8, 0.055F, 0.045F, 0.50F),
        STEAM_WISP(0.78F, 0.86F, 0.90F, 0.58F, 0.94F, -0.014F, 24, 18, 0.105F, 0.090F, 1.95F),
        BLOOD_MOTE(0.82F, 0.06F, 0.06F, 0.90F, 0.86F, 0.018F, 14, 10, 0.060F, 0.060F, 0.72F),
        HOLY_MOTE(1.00F, 0.95F, 0.54F, 0.92F, 0.90F, -0.016F, 18, 14, 0.070F, 0.060F, 0.64F),
        WIND_SLIVER(0.70F, 0.95F, 0.92F, 0.76F, 0.96F, -0.006F, 10, 8, 0.070F, 0.075F, 0.30F),
        METAL_SPARK(0.78F, 0.82F, 0.88F, 0.95F, 0.76F, 0.022F, 8, 6, 0.050F, 0.045F, 0.34F),
        LEAF_MOTE(0.34F, 0.86F, 0.28F, 0.84F, 0.90F, 0.010F, 18, 12, 0.070F, 0.060F, 0.82F),
        RUNE_GLYPH(0.48F, 0.92F, 1.00F, 0.92F, 0.86F, -0.010F, 20, 14, 0.085F, 0.070F, 0.78F),
        SHOCKWAVE_RING(0.92F, 0.90F, 0.78F, 0.72F, 0.88F, 0.000F, 8, 5, 0.150F, 0.110F, 2.60F),
        SAND_DUST(0.78F, 0.62F, 0.38F, 0.66F, 0.92F, 0.018F, 20, 14, 0.085F, 0.075F, 1.70F),
        ASH_FLAKE(0.38F, 0.36F, 0.34F, 0.62F, 0.88F, 0.010F, 22, 16, 0.075F, 0.060F, 1.20F),
        STAR_MOTE(0.70F, 0.88F, 1.00F, 0.94F, 0.87F, -0.018F, 16, 12, 0.060F, 0.055F, 0.48F),
        MOON_MOTE(0.62F, 0.78F, 1.00F, 0.88F, 0.90F, -0.012F, 20, 14, 0.070F, 0.060F, 0.72F),
        SUN_FLARE(1.00F, 0.78F, 0.20F, 0.94F, 0.86F, -0.018F, 12, 9, 0.085F, 0.070F, 0.42F),
        SPIRIT_MOTE(0.36F, 1.00F, 0.86F, 0.88F, 0.90F, -0.010F, 20, 16, 0.070F, 0.070F, 0.70F),
        QI_STREAM(0.52F, 0.96F, 0.72F, 0.78F, 0.95F, -0.006F, 16, 12, 0.075F, 0.075F, 0.46F),
        SWORD_GLINT(0.82F, 0.94F, 1.00F, 0.96F, 0.78F, 0.000F, 6, 5, 0.045F, 0.040F, 0.24F),
        BULLET_SPARK(1.00F, 0.84F, 0.34F, 0.96F, 0.72F, 0.018F, 6, 5, 0.044F, 0.038F, 0.22F),
        LAVA_SPARK(1.00F, 0.24F, 0.04F, 0.96F, 0.82F, 0.020F, 10, 8, 0.065F, 0.060F, 0.36F),
        FROST_MIST(0.72F, 0.94F, 1.00F, 0.60F, 0.94F, -0.010F, 24, 16, 0.100F, 0.080F, 1.90F),
        SHADOW_WISP(0.18F, 0.10F, 0.28F, 0.72F, 0.92F, -0.008F, 22, 16, 0.090F, 0.080F, 1.45F),
        CRYSTAL_SHARD(0.66F, 0.95F, 1.00F, 0.90F, 0.84F, 0.016F, 14, 9, 0.075F, 0.060F, 0.44F),
        PETAL_MOTE(1.00F, 0.46F, 0.74F, 0.82F, 0.90F, 0.006F, 20, 14, 0.075F, 0.060F, 0.90F),
        BARRIER_SHARD(0.68F, 0.82F, 1.00F, 0.86F, 0.86F, 0.004F, 16, 12, 0.080F, 0.060F, 0.50F),
        CURSE_MOTE(0.42F, 0.05F, 0.62F, 0.82F, 0.90F, -0.006F, 20, 14, 0.075F, 0.065F, 1.12F),
        GOLDEN_SPARK(1.00F, 0.78F, 0.18F, 0.96F, 0.78F, -0.006F, 8, 7, 0.052F, 0.045F, 0.30F),
        SPATIAL_RIFT(0.34F, 0.10F, 0.86F, 0.82F, 0.94F, -0.012F, 20, 16, 0.085F, 0.075F, 0.62F),
        IMPACT_DUST(0.54F, 0.50F, 0.46F, 0.64F, 0.88F, 0.024F, 18, 12, 0.090F, 0.080F, 1.55F),
        BUBBLE_MOTE(0.46F, 0.86F, 1.00F, 0.62F, 0.92F, -0.020F, 18, 14, 0.060F, 0.055F, 1.35F),
        MANA_SPARK(0.25F, 0.62F, 1.00F, 0.94F, 0.82F, -0.012F, 10, 8, 0.052F, 0.050F, 0.34F),
        SONIC_RING(0.72F, 0.88F, 1.00F, 0.68F, 0.90F, 0.000F, 7, 5, 0.160F, 0.120F, 2.80F),
        KNIFE_FLASH(0.90F, 0.96F, 1.00F, 0.95F, 0.80F, 0.000F, 5, 4, 0.052F, 0.045F, 0.18F),
        ARROW_TRAIL(0.74F, 0.88F, 0.72F, 0.72F, 0.93F, 0.004F, 12, 8, 0.055F, 0.050F, 0.64F),
        GUARD_SPARK(0.82F, 0.92F, 1.00F, 0.90F, 0.78F, 0.010F, 9, 7, 0.060F, 0.055F, 0.42F),
        HEAVY_SLASH(0.88F, 0.86F, 0.82F, 0.86F, 0.84F, 0.002F, 8, 6, 0.095F, 0.070F, 0.38F),
        LIGHT_SLASH(0.82F, 0.96F, 1.00F, 0.90F, 0.86F, 0.000F, 6, 5, 0.070F, 0.055F, 0.28F),
        TOTEM_GLOW(0.54F, 1.00F, 0.54F, 0.86F, 0.90F, -0.014F, 20, 14, 0.075F, 0.070F, 0.82F),
        LUCK_STAR(1.00F, 0.90F, 0.32F, 0.92F, 0.86F, -0.016F, 16, 12, 0.065F, 0.055F, 0.48F),
        SPIRIT_VEIN(0.44F, 1.00F, 0.90F, 0.82F, 0.92F, -0.008F, 22, 16, 0.090F, 0.080F, 0.74F),
        ALCHEMY_BUBBLE(0.88F, 0.60F, 1.00F, 0.72F, 0.92F, -0.018F, 18, 14, 0.070F, 0.060F, 1.20F),
        TALISMAN_GLYPH(1.00F, 0.70F, 0.28F, 0.90F, 0.88F, -0.010F, 18, 12, 0.085F, 0.070F, 0.70F),
        PORTAL_SHARD(0.40F, 0.12F, 1.00F, 0.86F, 0.90F, -0.008F, 16, 12, 0.085F, 0.070F, 0.48F),
        CHAIN_LINK(0.58F, 0.62F, 0.70F, 0.82F, 0.82F, 0.018F, 14, 10, 0.075F, 0.060F, 0.56F),
        SOUL_FLAME(0.18F, 0.86F, 1.00F, 0.88F, 0.90F, -0.016F, 18, 14, 0.080F, 0.070F, 0.58F),
        SPORE_MOTE(0.70F, 0.90F, 0.42F, 0.76F, 0.91F, -0.004F, 22, 16, 0.070F, 0.065F, 1.28F),
        BONE_SHARD(0.82F, 0.78F, 0.66F, 0.88F, 0.84F, 0.022F, 14, 10, 0.070F, 0.060F, 0.48F),
        WEB_THREAD(0.90F, 0.92F, 0.94F, 0.66F, 0.94F, 0.000F, 20, 12, 0.075F, 0.060F, 0.90F),
        DRAGON_FLAME(0.82F, 0.20F, 1.00F, 0.94F, 0.86F, -0.018F, 12, 9, 0.085F, 0.070F, 0.44F),
        DRAGON_SCALE(0.38F, 0.92F, 0.74F, 0.86F, 0.84F, 0.014F, 16, 10, 0.080F, 0.065F, 0.48F),
        METEOR_TRAIL(1.00F, 0.34F, 0.08F, 0.90F, 0.88F, -0.006F, 18, 12, 0.090F, 0.080F, 1.40F),
        THUNDER_ARC(0.62F, 0.88F, 1.00F, 0.96F, 0.76F, -0.020F, 6, 6, 0.058F, 0.055F, 0.22F),
        ROCK_FRAGMENT(0.42F, 0.34F, 0.28F, 0.88F, 0.80F, 0.036F, 14, 8, 0.075F, 0.060F, 0.56F),
        BLOOD_DROP(0.92F, 0.02F, 0.02F, 0.92F, 0.82F, 0.030F, 12, 8, 0.055F, 0.050F, 0.62F);

        private final float red;
        private final float green;
        private final float blue;
        private final float alpha;
        private final float friction;
        private final float gravity;
        private final int minLifetime;
        private final int lifetimeRange;
        private final float baseSize;
        private final float sizeVariance;
        private final float endSizeMultiplier;

        Style(float red, float green, float blue, float alpha, float friction, float gravity,
              int minLifetime, int lifetimeRange, float baseSize, float sizeVariance, float endSizeMultiplier) {
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.alpha = alpha;
            this.friction = friction;
            this.gravity = gravity;
            this.minLifetime = minLifetime;
            this.lifetimeRange = lifetimeRange;
            this.baseSize = baseSize;
            this.sizeVariance = sizeVariance;
            this.endSizeMultiplier = endSizeMultiplier;
        }
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final Style style;

        public Provider(SpriteSet sprites, Style style) {
            this.sprites = sprites;
            this.style = style;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed,
                                       RandomSource random) {
            var budget = ClientParticleBudget.acquire(level, new net.minecraft.world.phys.Vec3(x, y, z), style.minLifetime + style.lifetimeRange);
            if (budget == null) return null;
            var particle = new RpgParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites, this.style);
            particle.liveBudget = budget;
            return particle;
        }
    }
}
