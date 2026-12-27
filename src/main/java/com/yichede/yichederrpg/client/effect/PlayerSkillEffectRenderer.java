package com.yichede.yichederrpg.client.effect;

import com.yichede.yichederrpg.client.particle.ClientParticleBudget;
import com.yichede.yichederrpg.effect.SkillEffectChoreography;
import com.yichede.yichederrpg.network.packet.SkillVisualEffectPacket;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import java.util.ArrayList;
import java.util.List;

/** Short visual-only phases; no prediction, hit effects, or world mutations. */
public final class PlayerSkillEffectRenderer {
    private static final List<Sequence> ACTIVE = new ArrayList<>();
    private static ClientLevel world;
    private PlayerSkillEffectRenderer() {}
    public static void world(ClientLevel level) {
        if (world != level) { world = level; ACTIVE.clear(); }
    }
    public static boolean receive(ClientLevel level, SkillVisualEffectPacket packet) {
        world(level);
        var form = SkillEffectChoreography.form(packet.effectType());
        if (form == null) return false;
        render(level, packet, 0);
        int lifetime = SkillEffectChoreography.lifetime(form);
        if (lifetime > 1) {
            if (ACTIVE.size() >= SkillEffectChoreography.MAX_ACTIVE) ACTIVE.removeFirst();
            ACTIVE.add(new Sequence(packet, level.getGameTime(), lifetime));
        }
        return true;
    }
    public static void tick(ClientLevel level) {
        world(level);
        if (level == null) return;
        var iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            var s = iterator.next();
            int age = (int) (level.getGameTime() - s.started);
            if (age >= s.lifetime || age < 0) { iterator.remove(); continue; }
            if (age > s.renderedAge) { s.renderedAge = age; render(level, s.packet, age); }
        }
    }
    private static void render(ClientLevel level, SkillVisualEffectPacket p, int age) {
        for (var sample : SkillEffectChoreography.samples(p, age)) {
            var v = sample.velocity();
            ClientParticleBudget.add(level, particle(sample.ink()), sample.position(), v.x, v.y, v.z);
        }
    }
    public static ParticleOptions particle(SkillEffectChoreography.Ink ink) {
        return switch (ink) {
            case FIRE -> ModParticles.RPG_EMBER.get(); case SMOKE -> ModParticles.RPG_SMOKE_WISP.get();
            case ICE -> ModParticles.RPG_ICE_SHARD.get(); case SNOW -> ModParticles.RPG_SNOW_WISP.get();
            case ARROW -> ModParticles.RPG_ARROW_TRAIL.get(); case BULLET -> ModParticles.RPG_BULLET_SPARK.get();
            case STONE -> ModParticles.RPG_ROCK_FRAGMENT.get(); case MANA -> ModParticles.RPG_MANA_SPARK.get();
            case BLOOD -> ModParticles.RPG_BLOOD_MOTE.get(); case HEAL -> ModParticles.RPG_HEAL_MOTE.get();
            case HOLY -> ModParticles.RPG_HOLY_MOTE.get(); case BARRIER -> ModParticles.RPG_BARRIER_SHARD.get();
            case METAL -> ModParticles.RPG_METAL_SPARK.get(); case RUNE -> ModParticles.RPG_RUNE_GLYPH.get();
            case SHADOW -> ModParticles.RPG_SHADOW_WISP.get(); case SOUL -> ModParticles.RPG_SOUL_FLAME.get();
            case POISON -> ModParticles.RPG_POISON_MOTE.get();
            case THUNDER -> ModParticles.RPG_LIGHTNING_SPARK.get(); case SHOCK -> ModParticles.RPG_SHOCKWAVE_RING.get();
            case SWORD -> ModParticles.RPG_SWORD_GLINT.get();
        };
    }
    private static final class Sequence {
        final SkillVisualEffectPacket packet;
        final long started;
        final int lifetime;
        int renderedAge;
        Sequence(SkillVisualEffectPacket packet, long started, int lifetime) {
            this.packet = packet; this.started = started; this.lifetime = lifetime;
        }
    }
}
