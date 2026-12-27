package com.yichede.yichederrpg.attribute;

public final class DefenseUtils {

    private DefenseUtils() {}

    public static boolean isMagic(net.minecraft.world.damagesource.DamageSource source) {
        return source.is(net.minecraft.world.damagesource.DamageTypes.MAGIC)
                || source.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC)
                || source.is(net.minecraft.world.damagesource.DamageTypes.DRAGON_BREATH)
                || source.is(net.minecraft.world.damagesource.DamageTypes.SONIC_BOOM);
    }

    public static double calcDiminishingReduction(double rating, double maxPercent) {
        return com.yichede.yichederrpg.progression.CombatBalance.reduction(rating, maxPercent);
    }

    public static double calcDiminishingReduction(double rating) {
        return calcDiminishingReduction(rating, 99.0);
    }
}
