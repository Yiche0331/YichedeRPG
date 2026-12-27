package com.yichede.yichederrpg.client.effect;

import com.yichede.yichederrpg.client.ClientSkillVisualEffects;
import com.yichede.yichederrpg.client.particle.ClientParticleBudget;
import com.yichede.yichederrpg.network.packet.CombatVisualBatchPacket;
import com.yichede.yichederrpg.network.packet.SkillVisualEffectPacket;
import com.yichede.yichederrpg.registry.ModParticles;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

public final class ClientCombatVisuals {
    private static final DustParticleOptions BEAM = new DustParticleOptions(0x58F4FF, 1.35F);
    private static final DustParticleOptions CORE = new DustParticleOptions(0xD9FFFF, 0.95F);
    private static final DustParticleOptions IMPACT = new DustParticleOptions(0xB86CFF, 1.55F);

    private ClientCombatVisuals() {}

    public static void play(CombatVisualBatchPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        for (var effect : packet.visuals()) {
            Vec3 from = effect.from(), to = effect.to();
            switch (effect.kind()) {
                case CombatVisualBatchPacket.TRAIL -> ClientSkillVisualEffects.handle(new SkillVisualEffectPacket(
                        SkillVisualEffects.SPIRIT_GUNNER_BULLET_TRAIL, from.x, from.y, from.z,
                        to.x, to.y, to.z, .35F, 1, 0));
                case CombatVisualBatchPacket.CRIT -> critical(level, from);
                case CombatVisualBatchPacket.TURRET -> turret(level, from, to, effect.ringY());
            }
        }
    }

    private static void critical(ClientLevel level, Vec3 center) {
        var random = level.getRandom();
        for (int i = 0; i < 15; i++) {
            Vec3 p = center.add((random.nextDouble() - .5) * .6, random.nextDouble() * .8, (random.nextDouble() - .5) * .6);
            spray(level, ParticleTypes.CRIT, p, 1, 0, 0, .1);
        }
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            spray(level, ParticleTypes.GLOW, center.add(Math.cos(angle) * .4, .5, Math.sin(angle) * .4), 1, 0, .1, .05);
        }
    }

    private static void turret(ClientLevel level, Vec3 from, Vec3 to, double ringY) {
        Vec3 delta = to.subtract(from);
        int steps = Math.clamp((int)(delta.length() * .45), 6, 16);
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.lerp(to, (double)i / steps);
            spray(level, BEAM, p, 1, .012, .012, 0);
            if ((i & 3) == 0) spray(level, ParticleTypes.END_ROD, p, 1, .018, .018, 0);
        }
        spray(level, CORE, from, 12, .18, .16, .01);
        spray(level, IMPACT, to, 18, .3, .3, .035);
        spray(level, ParticleTypes.ENCHANT, to, 20, .32, .32, .08);
        spray(level, ParticleTypes.ELECTRIC_SPARK, to, 10, .24, .24, .04);
        spray(level, ModParticles.RPG_SHOCKWAVE_RING.get(), new Vec3(to.x, ringY, to.z), 1, .04, 0, .02);
    }

    private static void spray(ClientLevel level, ParticleOptions particle, Vec3 center,
                              int count, double spread, double vertical, double speed) {
        var random = level.getRandom();
        for (int i = 0; i < count; i++) {
            Vec3 pos = center.add(random.nextGaussian() * spread, random.nextGaussian() * vertical, random.nextGaussian() * spread);
            ClientParticleBudget.add(level, particle, pos, random.nextGaussian() * speed,
                    random.nextGaussian() * speed, random.nextGaussian() * speed);
        }
    }
}
