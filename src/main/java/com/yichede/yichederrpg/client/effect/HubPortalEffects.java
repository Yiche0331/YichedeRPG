package com.yichede.yichederrpg.client.effect;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.client.particle.ClientParticleBudget;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.network.packet.SyncHubPortalPacket;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class HubPortalEffects {
    private static final DustParticleOptions OPEN_DUST = new DustParticleOptions(0x9DEFFF, 1.25F);
    private static final DustParticleOptions MIRROR_DUST = new DustParticleOptions(0xBB76FF, 1.15F);
    private static final DustParticleOptions PORTAL_CORE_DUST = new DustParticleOptions(0xF4FFFF, 1.05F);
    private static final DustParticleOptions PORTAL_DEEP_DUST = new DustParticleOptions(0x7234FF, 1.2F);
    private static final DustParticleOptions DORMANT_DUST = new DustParticleOptions(0x5D7080, 0.85F);

    private static SyncHubPortalPacket current;
    private static long lastFrame = Long.MIN_VALUE;

    private HubPortalEffects() {}

    public static void accept(SyncHubPortalPacket packet) {
        var level = Minecraft.getInstance().level;
        if (level == null || !ModDimensions.isRPGHubLike(level)
                || packet.mirror() != ModDimensions.isRPGHubMirror(level)) return;
        current = packet.visible() ? packet : null;
        lastFrame = Long.MIN_VALUE;
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel) current = null;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (current == null) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || mc.player == null || !ModDimensions.isRPGHubLike(level)
                || current.mirror() != ModDimensions.isRPGHubMirror(level)) {
            current = null;
            return;
        }
        long time = level.getGameTime();
        if (time == lastFrame || time % 8L != 0 || mc.isPaused() || !level.hasChunkAt(current.center())
                || !current.center().closerToCenterThan(mc.player.position(), SyncHubPortalPacket.RANGE)) return;
        lastFrame = time;
        renderPortal(level, current.open(), current, RandomSource.create(current.seed(time)));
    }

    private static Vec3 portalPoint(SyncHubPortalPacket portal, double horizontal, double y, double depth) {
        BlockPos center = portal.center();
        return portal.axisZ()
                ? new Vec3(center.getX() + 0.5D + depth, y, center.getZ() + 0.5D + horizontal)
                : new Vec3(center.getX() + 0.5D + horizontal, y, center.getZ() + 0.5D + depth);
    }

    private static void renderPortal(ClientLevel level, boolean open, SyncHubPortalPacket portal, RandomSource random) {
        BlockPos center = portal.center();
        long time = level.getGameTime();
        DustParticleOptions dust = !open ? DORMANT_DUST : ModDimensions.isRPGHubMirror(level) ? MIRROR_DUST : OPEN_DUST;
        int points = open ? 12 : 6;
        for (int i = 0; i < points; i++) {
            double angle = time * 0.055D + i * Math.PI * 2.0D / points;
            double y = center.getY() + 0.5D + Math.sin(angle) * 1.62D;
            Vec3 point = portalPoint(portal, Math.cos(angle) * 1.18D, y, 0.02D);
            emit(level, random, dust, point, 1, 0.018D, 0.018D, 0.018D, 0.0D);
            if (open && i % 3 == 0) {
                emit(level, random, ParticleTypes.REVERSE_PORTAL, point,
                        1, 0.05D, 0.08D, 0.05D, 0.02D);
            }
        }
        if (open) {
            renderPortalCurtain(level, portal, time, random);
            renderPortalHelix(level, portal, time, dust, random);
            renderPortalCore(level, portal, time, random);
        } else if (time % 24L == 0L) {
            Vec3 middle = portalPoint(portal, 0.0D, center.getY() + 0.5D, 0.02D);
            emit(level, random, ParticleTypes.SMOKE, middle,
                    2, 0.28D, 0.45D, 0.02D, 0.01D);
        }
    }

    private static void renderPortalCurtain(ClientLevel level, SyncHubPortalPacket portal, long time, RandomSource random) {
        BlockPos center = portal.center();
        int phase = (int) (time / 3L);
        for (int col = 0; col < 5; col++) {
            double tx = col / 4.0D;
            double horizontal = -1.05D + tx * 2.1D;
            for (int row = 0; row < 7; row++) {
                if (((col + row + phase) & 1) != 0) {
                    continue;
                }
                double ty = row / 6.0D;
                double y = center.getY() + 0.5D - 1.25D + ty * 2.9D;
                double wave = Math.sin(time * 0.13D + col * 0.82D + row * 0.37D) * 0.055D;
                DustParticleOptions curtainDust = ((col + row) % 3 == 0)
                        ? PORTAL_CORE_DUST
                        : ((col + row) % 2 == 0 ? OPEN_DUST : PORTAL_DEEP_DUST);
                Vec3 point = portalPoint(portal, horizontal + wave, y, 0.02D + wave * 0.35D);
                emit(level, random, curtainDust, point,
                        1, 0.012D, 0.018D, 0.012D, 0.0D);
            }
        }
    }

    private static void renderPortalHelix(ClientLevel level, SyncHubPortalPacket portal, long time, DustParticleOptions accentDust, RandomSource random) {
        BlockPos center = portal.center();
        for (int i = 0; i < 10; i++) {
            double t = i / 9.0D;
            double y = center.getY() + 0.5D - 1.15D + t * 3.0D;
            double angle = time * 0.11D + i * 0.72D;
            double radius = 0.20D + Math.sin(t * Math.PI) * 0.82D;
            for (int side = 0; side < 2; side++) {
                double a = angle + side * Math.PI;
                Vec3 point = portalPoint(portal, Math.cos(a) * radius, y, 0.02D + Math.sin(a) * 0.045D);
                emit(level, random, side == 0 ? accentDust : PORTAL_CORE_DUST, point,
                        1, 0.01D, 0.01D, 0.01D, 0.0D);
            }
        }
    }

    private static void renderPortalCore(ClientLevel level, SyncHubPortalPacket portal, long time, RandomSource random) {
        BlockPos center = portal.center();
        Vec3 middle = portalPoint(portal, 0.0D, center.getY() + 0.58D, 0.02D);
        emit(level, random, ParticleTypes.PORTAL, middle,
                14, 0.58D, 0.98D, 0.045D, 0.04D);
        emit(level, random, ParticleTypes.REVERSE_PORTAL, middle,
                8, 0.38D, 0.72D, 0.035D, 0.02D);
        if (time % 6L == 0L) {
            emit(level, random, ModParticles.RPG_SPATIAL_RIFT.get(), middle,
                    5, 0.18D, 0.38D, 0.02D, 0.01D);
            emit(level, random, ParticleTypes.END_ROD, middle,
                    6, 0.30D, 0.54D, 0.035D, 0.012D);
        }
        if (time % 15L == 0L) {
            emit(level, random, ParticleTypes.WITCH, middle,
                    7, 0.42D, 0.82D, 0.035D, 0.018D);
        }
    }

    private static void emit(ClientLevel level, RandomSource random, ParticleOptions particle, Vec3 point,
                             int count, double dx, double dy, double dz, double speed) {
        for (int i = 0; i < count; i++) {
            Vec3 pos = point.add(random.nextGaussian() * dx, random.nextGaussian() * dy, random.nextGaussian() * dz);
            ClientParticleBudget.add(level, particle, pos, random.nextGaussian() * speed,
                    random.nextGaussian() * speed, random.nextGaussian() * speed);
        }
    }
}
