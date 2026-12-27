package com.yichede.yichederrpg.warship.client;

import net.minecraft.world.phys.AABB;

/** Pure CPU policies shared by the renderer and offline workload checks. */
public final class WarshipRenderPolicy {
    public static final int LIGHT_INTERVAL_TICKS = 4;
    public static final int LIGHT_BLOCK_BUDGET_PER_SHIP_TICK = 8192;
    private WarshipRenderPolicy() {}
    public static AABB worldBounds(int sx,int sy,int sz,int width,int depth,double x,double y,double z,float yaw) {
        double a=Math.toRadians(-yaw),c=Math.cos(a),s=Math.sin(a);
        double cx=sx*16+8-width/2.0,cz=sz*16+8-depth/2.0;
        double wx=x+cx*c-cz*s,wz=z+cx*s+cz*c;
        double radius=8*(Math.abs(c)+Math.abs(s))+3; // Conservative margin for block overhangs.
        return new AABB(wx-radius,y+sy*16-3,wz-radius,wx+radius,y+sy*16+19,wz+radius);
    }
    public static boolean due(long now,long previous) { return now<previous || now-previous>=LIGHT_INTERVAL_TICKS; }
    public static final int BUILD_PER_FRAME = 8192;
    public static final int LIGHT_PER_FRAME = 8192;

    /** One shared lane per work type. Reserve the first section for the oldest waiting ship.
     * An unused reservation lasts one frame. IDs only, never retain levels or entities. */
    public static final class FrameLane {
        private final java.util.LinkedHashSet<Integer> waiting = new java.util.LinkedHashSet<>();
        private int remaining;
        private Integer reserved;
        private final int limit;

        public FrameLane(int limit) { this.limit = remaining = limit; }

        public void begin() {
            remaining = limit;
            reserved = waiting.isEmpty() ? null : waiting.removeFirst();
        }

        public boolean take(int ship, int blocks) {
            boolean priority = reserved != null && reserved == ship;
            int held = reserved != null && !priority ? 4096 : 0;
            if (blocks > remaining - held) {
                waiting.add(ship);
                return false;
            }
            if (priority) reserved = null;
            remaining -= blocks;
            return true;
        }

        public void forget(int ship) {
            waiting.remove(ship);
            if (reserved != null && reserved == ship) reserved = null;
        }
    }

    /** Break same-frame ties by distance, but don't starve a far section on a constantly edited hull. */
    public static final class SectionWait {
        private final java.util.Map<Long, Long> waiting = new java.util.HashMap<>();
        public long since(long key) { return waiting.getOrDefault(key, Long.MAX_VALUE); }
        public void deferred(long key, long frame) { waiting.putIfAbsent(key, frame); }
        public void completed(long key) { waiting.remove(key); }
        public void retain(java.util.Set<Long> keys) { waiting.keySet().retainAll(keys); }
        public void clear() { waiting.clear(); }
    }

    public static final class Budget {
        private long tick=Long.MIN_VALUE;
        private int used;
        public boolean fits(long now, int blocks) {
            return (tick == now ? used : 0) + blocks <= LIGHT_BLOCK_BUDGET_PER_SHIP_TICK;
        }
        public boolean take(long now,int blocks) {
            if(tick!=now){tick=now;used=0;}
            if(used+blocks>LIGHT_BLOCK_BUDGET_PER_SHIP_TICK)return false;
            used+=blocks;return true;
        }
    }
}
