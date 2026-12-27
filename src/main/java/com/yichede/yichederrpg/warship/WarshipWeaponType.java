package com.yichede.yichederrpg.warship;

import com.mojang.serialization.Codec;
import net.minecraft.world.item.Item;

import java.util.Locale;

public enum WarshipWeaponType {
    RAILGUN("railgun", 5, 5, 11, 100, 8_000, 120.0F, 4.5D, 120, true),
    PULSE_CANNON("pulse_cannon", 3, 3, 4, 16, 700, 24.0F, 2.6D, 55, false),
    MISSILE_LAUNCHER("missile_launcher", 3, 3, 3, 50, 2_000, 52.0F, 1.35D, 160, true),
    POINT_DEFENSE("point_defense", 3, 3, 3, 5, 250, 10.0F, 3.2D, 35, false);

    public static final Codec<WarshipWeaponType> CODEC = Codec.STRING.xmap(
            name -> valueOf(name.toUpperCase(Locale.ROOT)),
            type -> type.name().toLowerCase(Locale.ROOT));

    private final String id;
    private final int width;
    private final int height;
    private final int length;
    private final int cooldownTicks;
    private final int energyCost;
    private final float damage;
    private final double projectileSpeed;
    private final int projectileLifetime;
    private final boolean requiresAmmo;

    WarshipWeaponType(String id, int width, int height, int length, int cooldownTicks, int energyCost,
                      float damage, double projectileSpeed, int projectileLifetime, boolean requiresAmmo) {
        this.id = id;
        this.width = width;
        this.height = height;
        this.length = length;
        this.cooldownTicks = cooldownTicks;
        this.energyCost = energyCost;
        this.damage = damage;
        this.projectileSpeed = projectileSpeed;
        this.projectileLifetime = projectileLifetime;
        this.requiresAmmo = requiresAmmo;
    }

    public String id() {
        return id;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public int length() {
        return length;
    }

    public int cooldownTicks() {
        return cooldownTicks;
    }

    public int energyCost() {
        return energyCost;
    }

    public float damage() {
        return damage;
    }

    public double projectileSpeed() {
        return projectileSpeed;
    }

    public int projectileLifetime() {
        return projectileLifetime;
    }

    public boolean requiresAmmo() {
        return requiresAmmo;
    }

    public Item ammoItem() {
        return switch (this) {
            case RAILGUN -> WarshipContent.RAILGUN_SHELL.get();
            case MISSILE_LAUNCHER -> WarshipContent.WARSHIP_MISSILE.get();
            default -> null;
        };
    }

    public float maxPitch() {
        return this == RAILGUN ? 15.0F : 55.0F;
    }

    public double muzzleHeight() {
        return switch (this) {
            case RAILGUN -> 2.75D;
            case PULSE_CANNON -> 1.75D;
            case MISSILE_LAUNCHER -> 1.875D;
            case POINT_DEFENSE -> 1.6875D;
        };
    }

    public double barrelPivotHeight() { return this == MISSILE_LAUNCHER ? 29.0D / 16 : muzzleHeight(); }
    public double barrelPivotForward() { return this == RAILGUN ? 20.0D / 16 : 12.0D / 16; }

    public double barrelLength() {
        return switch (this) {
            case RAILGUN -> 11.625D;
            case PULSE_CANNON -> 4.375D;
            case MISSILE_LAUNCHER -> 3.25D;
            case POINT_DEFENSE -> 3.625D;
        };
    }
}
