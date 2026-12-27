package com.yichede.yichederrpg.hubraid;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;
import static com.yichede.yichederrpg.hubraid.HubRaidManager.SHIELD_VISUAL_RADIUS;
import static com.yichede.yichederrpg.hubraid.HubRaidManager.SHIELD_VISUAL_HALF_HEIGHT;
import static com.yichede.yichederrpg.hubraid.HubRaidManager.SHIELD_EDGE_DUST;
import static com.yichede.yichederrpg.hubraid.HubRaidManager.SHIELD_CORE_DUST;
import static com.yichede.yichederrpg.hubraid.HubRaidManager.SHIELD_CRACK_DUST;
import static com.yichede.yichederrpg.hubraid.HubRaidManager.shieldVisualCenter;
import static com.yichede.yichederrpg.hubraid.HubRaidManager.crackPercent;

/** Existing shield effects only; does not mutate raid state or change particle budgets. */
final class HubRaidShieldEffects {
    private HubRaidShieldEffects() {}

    static void render(ServerLevel hub, HubRaidSavedData data) {
        long time = hub.getGameTime();
        if (time % 10L != 0L) {
            return;
        }
        Vec3 center = shieldVisualCenter();
        renderShieldPulse(hub, center, time, data.warning);
        if (data.shieldHealth < data.effectiveShieldMax() * 0.55D || data.shieldCrack > data.shieldMax * 0.18D) {
            renderShieldCracks(hub, center, data, time);
        }
        if (data.shieldHealth < data.effectiveShieldMax() * 0.35D) {
            com.yichede.yichederrpg.platform.RpgParticleBridge.send(hub, ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z,
                    18, SHIELD_VISUAL_RADIUS * 0.28D, 5.0D, SHIELD_VISUAL_RADIUS * 0.28D, 0.02D);
        }
    }

    private static void renderShieldPulse(ServerLevel hub, Vec3 center, long time, boolean warning) {
        if (time % 16L != 0L) {
            return;
        }
        int points = warning ? 20 : 16;
        double sweep = time * 0.020D;
        for (int i = 0; i < points; i++) {
            double t = i / (double) (points - 1);
            double angle = sweep + t * Math.PI * 1.65D;
            double radius = SHIELD_VISUAL_RADIUS;
            double y = center.y - SHIELD_VISUAL_HALF_HEIGHT + t * SHIELD_VISUAL_HALF_HEIGHT * 2.0D;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            com.yichede.yichederrpg.platform.RpgParticleBridge.send(hub, i % 4 == 0 ? SHIELD_EDGE_DUST : SHIELD_CORE_DUST,
                    x, y, z, 1, 0.01D, 0.018D, 0.01D, 0.0D);
        }
    }

    private static void renderShieldCracks(ServerLevel hub, Vec3 center, HubRaidSavedData data, long time) {
        int crackLines = Math.max(2, Math.min(5, crackPercent(data) / 16 + 2));
        for (int line = 0; line < crackLines; line++) {
            double angle = line * Math.PI * 2.0D / crackLines + time * 0.002D;
            double startY = center.y + SHIELD_VISUAL_HALF_HEIGHT * 0.35D - line * 2.4D;
            for (int step = 0; step < 6; step++) {
                double jag = Math.sin(time * 0.07D + line * 1.7D + step * 1.15D) * 0.11D;
                double y = startY - step * 3.1D;
                double radius = SHIELD_VISUAL_RADIUS;
                double x = center.x + Math.cos(angle + jag) * radius;
                double z = center.z + Math.sin(angle + jag) * radius;
                com.yichede.yichederrpg.platform.RpgParticleBridge.send(hub, SHIELD_CRACK_DUST, x, y, z, 1, 0.018D, 0.018D, 0.018D, 0.0D);
                if (step % 3 == 0) {
                    com.yichede.yichederrpg.platform.RpgParticleBridge.send(hub, ParticleTypes.WITCH, x, y, z, 1, 0.03D, 0.03D, 0.03D, 0.0D);
                }
            }
        }
    }

}
