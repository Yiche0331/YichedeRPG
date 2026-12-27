package com.yichede.yichederrpg.client.particle;

import com.yichede.yichederrpg.effect.ParticlePolicy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

public final class ClientParticleBudget {
    private static ClientLevel owner;
    private static ParticlePolicy.Budget budget = new ParticlePolicy.Budget();
    private static int sample;
    private static boolean preapproved;
    private static int lifetimeLimit = Integer.MAX_VALUE;
    private ClientParticleBudget() {}
    public static void world(ClientLevel level) {
        if (owner != level) { owner = level; budget = new ParticlePolicy.Budget(); sample = 0; }
    }
    public static int quality() { return Minecraft.getInstance().options.particles().get().ordinal(); }
    public static int particleLifetime(int original) {
        return ParticlePolicy.clampedLifetime(original, lifetimeLimit);
    }
    /** Scope the lifetime override to this synchronous provider call only; unrelated skills keep their styles. */
    public static void addTimed(ClientLevel level, net.minecraft.core.particles.ParticleOptions particle,
                                Vec3 pos, double xd, double yd, double zd, int ticksLeft) {
        if (ticksLeft <= 0) return;
        int previous = lifetimeLimit;
        lifetimeLimit = ticksLeft;
        try { add(level, particle, pos, xd, yd, zd); }
        finally { lifetimeLimit = previous; }
    }
    public static ParticlePolicy.Lease acquire(ClientLevel level, Vec3 pos, int lifetime) {
        world(level);
        // Native server particle packets also reach the provider; charge them here.
        if (!preapproved && !emit(level, pos)) return null;
        return budget.lease(quality(), level.getGameTime(), particleLifetime(lifetime));
    }
    public static void add(ClientLevel level, net.minecraft.core.particles.ParticleOptions particle,
                           Vec3 pos, double xd, double yd, double zd) {
        if (!emit(level, pos)) return;
        boolean previous = preapproved;
        preapproved = true;
        try { level.addParticle(particle, pos.x, pos.y, pos.z, xd, yd, zd); }
        finally { preapproved = previous; }
    }
    public static boolean emit(ClientLevel level, Vec3 pos) {
        world(level);
        var camera = Minecraft.getInstance().getCameraEntity();
        double distance = camera == null ? 0 : camera.position().distanceToSqr(pos);
        int stride = ParticlePolicy.stride(distance, quality());
        return stride != Integer.MAX_VALUE && Math.floorMod(sample++, stride) == 0 && budget.emit(level.getGameTime(), quality());
    }
}
