package com.yichede.yichederrpg.warship;

/** Model-space +Z is forward; yaw and pitch use Minecraft's degree conventions. */
public final class WarshipAimMath {
    private WarshipAimMath() {}
    public record Offset(double x, double y, double z) {}
    public static Offset muzzle(double height, double length, double pivotY, double pivotZ, float yaw, float pitch) {
        double a = Math.toRadians(yaw), p = Math.toRadians(pitch);
        double y = pivotY + (height - pivotY) * Math.cos(p) - (length - pivotZ) * Math.sin(p);
        double z = pivotZ + (height - pivotY) * Math.sin(p) + (length - pivotZ) * Math.cos(p);
        return new Offset(-Math.sin(a) * z, y, Math.cos(a) * z);
    }
}
