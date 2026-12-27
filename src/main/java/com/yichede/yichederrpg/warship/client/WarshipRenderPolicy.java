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
    public static final class Budget {
        private long tick=Long.MIN_VALUE;
        private int used;
        public boolean take(long now,int blocks) {
            if(tick!=now){tick=now;used=0;}
            if(used+blocks>LIGHT_BLOCK_BUDGET_PER_SHIP_TICK)return false;
            used+=blocks;return true;
        }
    }
}
