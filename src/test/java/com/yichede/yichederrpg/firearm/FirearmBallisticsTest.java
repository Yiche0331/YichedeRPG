package com.yichede.yichederrpg.firearm;

/** Headless math regression; no Minecraft client/world is created. */
public final class FirearmBallisticsTest {
    public static void main(String[] args) {
        check(FirearmBallistics.drop(1, .1) == 0, "first segment has no pre-applied gravity");
        check(Math.abs(FirearmBallistics.drop(2.5, .1) - .2) < 1e-10, "fractional sweep drop");
        double[][] profiles = {{4.2,.012,34},{5.2,.008,46},{4.6,.010,38},{3.7,.018,28},
                {4.8,.010,34},{7,.004,70},{2.4,.055,55},{5,.010,42},{5.8,.006,54}};
        int reachable = 0;
        for (double[] p : profiles) for (double ammo : new double[]{1, 1.08}) {
            for (double range : new double[]{1, 8, 24, 60, 100, 160}) for (double height : new double[]{-20, 0, 20}) {
                double speed = p[0] * ammo;
                double t = FirearmBallistics.flightTime(range * range, height, speed, p[1], (int) p[2]);
                if (t < 0) continue;
                double vy = (height + FirearmBallistics.drop(t, p[1])) / t, vx = range / t;
                check(Math.abs(Math.hypot(vx, vy) - speed) < 1e-7, "constant launch speed");
                double x = 0, y = 0, remaining = t;
                while (remaining > 1e-10) {
                    double dt = Math.min(1, remaining);
                    x += vx * dt; y += vy * dt; vy -= p[1]; remaining -= dt;
                }
                check(Math.abs(x - range) < 1e-6 && Math.abs(y - height) < 1e-6, "zeroed trajectory intersects sight target");
                reachable++;
            }
        }
        check(reachable > 150, "enough reachable combinations");
        check(FirearmBallistics.flightTime(1e12, 0, 2.4, .055, 55) == -1, "unreachable range");
        check(FirearmBallistics.flightTime(1, 0, 0, 0, 10) == -1, "invalid speed");
        for (double spread : new double[]{0,.12,.65,3.8,8.5,10.2}) for(int i=0;i<=1000;i++) {
            double cosine = FirearmBallistics.coneCosine(spread, i / 1000.0);
            check(cosine <= 1 && cosine >= Math.cos(Math.toRadians(spread)) - 1e-12, "bounded angular cone");
        }
        check(FirearmBallistics.reticleRadius(4, 35, 720) > FirearmBallistics.reticleRadius(4, 70, 720), "zoom projects wider angle");
        check(FirearmBallistics.reticleRadius(.4, 70, 720) < FirearmBallistics.reticleRadius(4, 70, 720), "ADS precision shrinks reticle");
        System.out.println("PASS: " + reachable + " ballistic intercepts, 6006 cone samples, FOV projection and edge cases");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
