package com.yichede.yichederrpg.firearm;

/** Client request pacing only; the server independently enforces actual shot cooldowns. */
public final class FirearmTrigger {
    private Object context;
    private Object weapon;
    private int slot = -1;
    private boolean held;
    private long nextRequest;
    private long lastTick = Long.MIN_VALUE;

    public void reset() {
        context = null;
        weapon = null;
        slot = -1;
        held = false;
        nextRequest = 0;
        lastTick = Long.MIN_VALUE;
    }

    public boolean request(Object currentContext, Object currentWeapon, int currentSlot,
                           long tick, boolean down, boolean automatic, int cooldown, boolean reloading) {
        if (context != currentContext || weapon != currentWeapon || slot != currentSlot || tick < lastTick) {
            reset();
            context = currentContext;
            weapon = currentWeapon;
            slot = currentSlot;
        }
        lastTick = tick;
        boolean pressed = down && !held;
        held = down;
        if (!down || reloading || (!automatic && !pressed)) return false;
        if (automatic && tick < nextRequest) return false;
        nextRequest = tick + Math.max(1, cooldown);
        return true;
    }
}
