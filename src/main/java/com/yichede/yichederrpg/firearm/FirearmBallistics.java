package com.yichede.yichederrpg.firearm;

/** Shared deterministic math: sweep motion, then apply gravity once per tick. */
public final class FirearmBallistics {
    private FirearmBallistics() {}

    public static double drop(double time, double gravity) {
        double ticks = Math.floor(time);
        return gravity * (ticks * (ticks - 1.0) * 0.5 + ticks * (time - ticks));
    }

    /** Earliest low arc, or -1 if unreachable within the projectile lifetime. */
    public static double flightTime(double horizontalSquared, double vertical, double speed, double gravity, int life) {
        if (speed <= 0 || life <= 0) return -1;
        double previous = 0;
        for (int step = 1; step <= life * 8; step++) {
            double time = step / 8.0;
            double y = vertical + drop(time, gravity);
            if (horizontalSquared + y * y <= speed * speed * time * time) {
                double low = previous, high = time;
                for (int i = 0; i < 40; i++) {
                    double mid = (low + high) * 0.5;
                    double height = vertical + drop(mid, gravity);
                    if (horizontalSquared + height * height > speed * speed * mid * mid) low = mid;
                    else high = mid;
                }
                return high;
            }
            previous = time;
        }
        return -1;
    }

    public static double coneCosine(double degrees, double uniform) {
        return 1.0 - Math.max(0, Math.min(1, uniform)) * (1.0 - Math.cos(Math.toRadians(degrees)));
    }

    public static int reticleRadius(double degrees, double verticalFov, int height) {
        return Math.max(2, (int) Math.ceil(height * 0.5 * Math.tan(Math.toRadians(degrees))
                / Math.tan(Math.toRadians(Math.max(10, Math.min(170, verticalFov))) * 0.5)));
    }
}
