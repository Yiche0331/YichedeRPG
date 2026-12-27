package com.yichede.yichederrpg.firearm.client;

/** Pure, server-acknowledged animation curves. Units are GeckoLib model units / radians. */
public record FirearmAnimationPose(float roll, float actionZ, float actionXRotation,
                                   float magazineX, float magazineY, float magazineXRotation) {
    public static FirearmAnimationPose sample(String id, float shotAgeTicks, float reloadProgress) {
        float shot = shotAgeTicks >= 0 && shotAgeTicks < 5
                ? (float) Math.sin(Math.PI * shotAgeTicks / 5) : 0;
        float reload = reloadProgress > 0 && reloadProgress < 1
                ? (float) Math.pow(Math.sin(Math.PI * reloadProgress), 2) : 0;
        float withdraw = smooth(0.12F, 0.38F, reloadProgress) * (1 - smooth(0.60F, 0.88F, reloadProgress));
        float action = shot * 1.25F + reload * 0.6F;
        float magX = 0, magY = -6 * withdraw, magRot = 0, actionRot = 0;
        switch (id) {
            case "spirit_revolver" -> { magX = 3 * reload; magY = 0; action = 0; actionRot = -0.35F * shot; }
            case "spirit_shotgun" -> { action = 3 * Math.max(shot, reload); magY = 0; }
            case "spirit_sniper" -> { action = 2.4F * Math.max(shot, reload); actionRot = -0.3F * Math.max(shot, reload); }
            case "spirit_grenade_launcher" -> { magY = 0; magRot = 0.55F * reload; action = 0; }
            case "spirit_machine_gun" -> { actionRot = -0.75F * reload; action = shot * 0.3F; }
            case "starpath_spirit_gun" -> action = shot * 0.65F + reload * 0.2F;
            default -> { }
        }
        // Root is centered on the muzzle; rolling cannot move it or turn its bore axis.
        return new FirearmAnimationPose(0.025F * shot + 0.24F * reload, action, actionRot, magX, magY, magRot);
    }

    private static float smooth(float start, float end, float t) {
        float x = Math.clamp((t - start) / (end - start), 0, 1);
        return x * x * (3 - 2 * x);
    }
}
