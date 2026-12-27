package com.yichede.yichederrpg.platform;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;

public final class RpgParticleBridge {
    private RpgParticleBridge() {
    }

    public static <T extends ParticleOptions> int send(ServerLevel level, T particle,
                                                       double x, double y, double z, int count,
                                                       double xOffset, double yOffset, double zOffset,
                                                       double speed) {
        if (level == null || particle == null || count <= 0) {
            return 0;
        }
        return level.sendParticles(particle, x, y, z, count, xOffset, yOffset, zOffset, speed);
    }
}
