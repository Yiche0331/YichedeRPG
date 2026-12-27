package com.yichede.yichederrpg.spiritvein;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.MoonPhase;

public final class SpiritVeinDynamics {
    private static final long TIDE_CYCLE_TICKS = 36_000L;
    private static final double TIDE_SWING = 0.25D;
    private static final double MOON_SWING = 0.10D;

    private SpiritVeinDynamics() {
    }

    public static double regenMultiplier(ServerLevel level, SpiritVein vein) {
        return tideMultiplier(level.getGameTime(), vein)
                * moonMultiplier(level, vein)
                * stabilityMultiplier(vein);
    }

    public static double tideMultiplier(long gameTime, SpiritVein vein) {
        double wave = tideWave(gameTime, vein);
        return Math.max(0.75D, Math.min(1.25D, 1.0D + wave * TIDE_SWING));
    }

    public static String tideNameKey(long gameTime, SpiritVein vein) {
        double wave = tideWave(gameTime, vein);
        if (wave >= 0.55D) {
            return "spirit_vein_tide.yichederrpg.rising";
        }
        if (wave <= -0.55D) {
            return "spirit_vein_tide.yichederrpg.falling";
        }
        return "spirit_vein_tide.yichederrpg.steady";
    }

    public static double moonMultiplier(ServerLevel level) {
        double brightness = level.getMoonBrightness(BlockPos.ZERO);
        return moonMultiplier(brightness);
    }

    public static double moonMultiplier(ServerLevel level, SpiritVein vein) {
        double brightness = level.getMoonBrightness(vein.center());
        return moonMultiplier(brightness);
    }

    private static double moonMultiplier(double brightness) {
        return Math.max(0.90D, Math.min(1.10D, 1.0D + (brightness - 0.5D) * (MOON_SWING * 2.0D)));
    }

    public static String moonNameKey(ServerLevel level) {
        return moonNameKey(level, BlockPos.ZERO);
    }

    public static String moonNameKey(ServerLevel level, SpiritVein vein) {
        return moonNameKey(level, vein.center());
    }

    private static String moonNameKey(ServerLevel level, BlockPos pos) {
        MoonPhase phase = level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, pos);
        return switch (phase) {
            case FULL_MOON -> "spirit_vein_moon.yichederrpg.full";
            case WANING_GIBBOUS -> "spirit_vein_moon.yichederrpg.waning_gibbous";
            case THIRD_QUARTER -> "spirit_vein_moon.yichederrpg.last_quarter";
            case WANING_CRESCENT -> "spirit_vein_moon.yichederrpg.waning_crescent";
            case NEW_MOON -> "spirit_vein_moon.yichederrpg.new_moon";
            case WAXING_CRESCENT -> "spirit_vein_moon.yichederrpg.waxing_crescent";
            case FIRST_QUARTER -> "spirit_vein_moon.yichederrpg.first_quarter";
            case WAXING_GIBBOUS -> "spirit_vein_moon.yichederrpg.waxing_gibbous";
        };
    }

    public static double stabilityMultiplier(SpiritVein vein) {
        int stability = vein.stability();
        if (stability >= 80) {
            return 1.0D;
        }
        if (stability >= 50) {
            return 0.90D;
        }
        return 0.75D;
    }

    private static double tideWave(long gameTime, SpiritVein vein) {
        long offset = Math.floorMod((long) vein.id().hashCode(), TIDE_CYCLE_TICKS);
        double cycle = (double) Math.floorMod(gameTime + offset, TIDE_CYCLE_TICKS) / TIDE_CYCLE_TICKS;
        return Math.sin(cycle * Math.PI * 2.0D);
    }
}
