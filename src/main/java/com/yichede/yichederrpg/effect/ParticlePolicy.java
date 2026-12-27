package com.yichede.yichederrpg.effect;

/** Deterministic, independently testable visual limits. Damage never consults these limits. */
public final class ParticlePolicy {
    private ParticlePolicy() {}
    public static int clampedLifetime(int original, int limit) {
        return Math.max(1, Math.min(original, limit));
    }
    public static float alpha(float initial, float progress, boolean mist) {
        float t = Math.max(0, Math.min(1, progress));
        return Math.max(0, Math.min(1, initial)) * (mist ? (1 - t) * (1 - t) : 1 - t);
    }
    public static int tickLimit(int quality) { return quality >= 2 ? 160 : quality == 1 ? 400 : 800; }
    public static int liveLimit(int quality) { return quality >= 2 ? 768 : quality == 1 ? 2048 : 4096; }
    public static int stride(double distanceSquared, int quality) {
        if (!Double.isFinite(distanceSquared) || distanceSquared > 96 * 96) return Integer.MAX_VALUE;
        return (quality >= 2 ? 4 : quality == 1 ? 2 : 1) * (distanceSquared > 48 * 48 ? 4 : distanceSquared > 24 * 24 ? 2 : 1);
    }
    public static final class Budget {
        private final java.util.PriorityQueue<Lease> leases = new java.util.PriorityQueue<>(java.util.Comparator.comparingLong(l -> l.expiresAt));
        private long tick = Long.MIN_VALUE;
        private int emitted, live;
        public boolean emit(long now, int quality) {
            if (tick != now) { tick = now; emitted = 0; }
            if (emitted >= tickLimit(quality)) return false;
            emitted++; return true;
        }
        public boolean acquire(int quality) {
            if (live >= liveLimit(quality)) return false;
            live++; return true;
        }
        public void release() { live = Math.max(0, live - 1); }
        public int live() { return live; }
        public Lease lease(int quality, long now, int lifetime) {
            // ParticleEngine may discard an entire queue on reload without calling remove().
            while (!leases.isEmpty() && leases.peek().expiresAt <= now) leases.poll().release();
            if (!acquire(quality)) return null;
            Lease lease = new Lease(this, now + Math.max(1, lifetime) + 2);
            leases.add(lease);
            return lease;
        }
    }
    public static final class Lease {
        private final Budget owner;
        private final long expiresAt;
        private boolean released;
        private Lease(Budget owner, long expiresAt) { this.owner = owner; this.expiresAt = expiresAt; }
        public void release() {
            if (!released) { released = true; owner.release(); }
        }
    }
}
