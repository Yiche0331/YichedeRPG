package com.yichede.yichederrpg.effect;

import com.yichede.yichederrpg.network.packet.RpgEffectPacket;

/** Bound network-driven work before constructing geometry or particle loops. */
public final class EffectPolicy {
    private EffectPolicy() {}
    public static long endTick(long now, int duration, long serverEnd) {
        return serverEnd > 0 ? serverEnd : now + Math.max(1, duration);
    }
    public static boolean expired(long now, long end, boolean seenOwner, boolean ownerPresent, boolean ownerAlive) {
        return now >= end || ownerPresent && !ownerAlive || seenOwner && !ownerPresent;
    }
    public static void cancel(java.util.Map<String, ?> entries, String key, boolean exact) {
        if (key.isEmpty()) return;
        entries.keySet().removeIf(id -> exact ? id.equals(key) : id.startsWith(key));
    }
    public static boolean valid(RpgEffectPacket p) {
        return p.effectId() != null && p.effectId().length() <= 128
                && validBossId(p.effectId())
                && p.instanceKey() != null && p.instanceKey().length() <= 128
                && p.dimension() != null && p.dimension().length() <= 256
                && (!p.effectId().startsWith("__cancel") || !p.instanceKey().isEmpty())
                && finite(p.x()) && finite(p.y()) && finite(p.z())
                && finite(p.targetX()) && finite(p.targetY()) && finite(p.targetZ())
                && Float.isFinite(p.radius()) && Math.abs(p.radius()) <= 256
                && Float.isFinite(p.scale()) && Math.abs(p.scale()) <= 256
                && p.durationTicks() >= 0 && p.durationTicks() <= 2400;
    }
    private static boolean finite(double n) { return Double.isFinite(n) && Math.abs(n) <= 3.2e7; }
    private static boolean validBossId(String id) {
        if (!id.startsWith("boss_")) return true;
        String[] parts = id.split("\\|");
        if (parts.length != 3 || parts[1].isEmpty()) return false;
        if (parts[0].equals("boss_hit")) return parts[2].equals("burst");
        return parts[0].equals("boss_warn") && java.util.Set.of("box", "calamity", "line", "cone", "cross", "mark", "circle", "safe", "ring").contains(parts[2]);
    }
}
