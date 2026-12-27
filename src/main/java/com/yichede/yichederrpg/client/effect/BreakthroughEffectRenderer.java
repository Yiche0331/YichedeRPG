package com.yichede.yichederrpg.client.effect;

import com.yichede.yichederrpg.client.particle.ClientParticleBudget;
import com.yichede.yichederrpg.effect.BreakthroughVisuals;
import com.yichede.yichederrpg.network.packet.RpgEffectPacket;
import com.yichede.yichederrpg.progression.LifeRank;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.player.Player;

public final class BreakthroughEffectRenderer {
    private static final BreakthroughVisuals.Sessions ACTIVE = new BreakthroughVisuals.Sessions();
    private static ClientLevel world;
    private BreakthroughEffectRenderer() {}
    public static void world(ClientLevel level) {
        if (world != level) { world = level; ACTIVE.clear(); }
    }
    public static void receive(ClientLevel level, RpgEffectPacket packet) {
        world(level);
        ACTIVE.receive(packet, level.dimension().identifier().toString(), level.getGameTime());
    }
    public static void tick(ClientLevel level) {
        world(level);
        if (level == null) return;
        long now = level.getGameTime();
        ACTIVE.expire(now);
        Player viewer = Minecraft.getInstance().player;
        var iterator = ACTIVE.entries().iterator();
        while (iterator.hasNext()) {
            var session = iterator.next();
            var entity = level.getEntity(session.packet.ownerId());
            boolean present = entity != null;
            boolean matches = entity instanceof Player && session.owner.equals(entity.getUUID());
            if (session.ended(now, present, present && entity.isAlive(), matches)) { iterator.remove(); continue; }
            if (!(entity instanceof Player player)) continue;
            if (player.isSpectator()) { iterator.remove(); continue; }
            int age = session.frame(now, true, viewer != null && !player.isInvisibleTo(viewer));
            if (age < 0) continue;
            var rank = LifeRank.byId((int)session.packet.scale());
            for (var sample : BreakthroughVisuals.samples(rank, age)) {
                var pos = player.position().add(sample.offset());
                var v = sample.velocity();
                ClientParticleBudget.addTimed(level, particle(sample.ink()), pos, v.x, v.y, v.z,
                        Math.min(12, BreakthroughVisuals.DURATION - age));
            }
        }
    }
    private static ParticleOptions particle(BreakthroughVisuals.Ink ink) {
        return switch (ink) {
            case SPIRIT -> ModParticles.RPG_SPIRIT_MOTE.get(); case FLOW -> ModParticles.RPG_QI_STREAM.get();
            case RUNE -> ModParticles.RPG_RUNE_GLYPH.get(); case STAR -> ModParticles.RPG_STAR_MOTE.get();
            case GOLD -> ModParticles.RPG_GOLDEN_SPARK.get(); case RIFT -> ModParticles.RPG_SPATIAL_RIFT.get();
        };
    }
}
