package com.yichede.yichederrpg.spiritpool;

public enum SpiritPoolTier {
    LEVEL_1(1, 0, 1_000_000, 1.00D, 5, 30, 1),
    LEVEL_2(2, 120_000, 1_250_000, 0.92D, 5, 30, 2),
    LEVEL_3(3, 600_000, 1_800_000, 0.84D, 5, 30, 3),
    LEVEL_4(4, 1_800_000, 2_800_000, 0.76D, 5, 30, 5),
    LEVEL_5(5, 4_200_000, 4_500_000, 0.68D, 5, 30, 8);

    public static final int LEVEL_3_REQUIRED_HIGH_STONES = 10;
    public static final int LEVEL_4_REQUIRED_PEAK_STONES = 10;
    public static final int LEVEL_5_REQUIRED_HEAVENLY_STONES = 5;

    private final int level;
    private final int requiredTotalInfused;
    private final int capacity;
    private final double fuelCostMultiplier;
    private final int cultivationExperience;
    private final int cultivationLiquidCost;
    private final int passiveLiquidPerMinute;

    SpiritPoolTier(int level, int requiredTotalInfused, int capacity, double fuelCostMultiplier,
            int cultivationExperience, int cultivationLiquidCost, int passiveLiquidPerMinute) {
        this.level = level;
        this.requiredTotalInfused = requiredTotalInfused;
        this.capacity = capacity;
        this.fuelCostMultiplier = fuelCostMultiplier;
        this.cultivationExperience = cultivationExperience;
        this.cultivationLiquidCost = cultivationLiquidCost;
        this.passiveLiquidPerMinute = passiveLiquidPerMinute;
    }

    public static SpiritPoolTier fromProgress(int totalInfused, int highUpgradeStones, int peakUpgradeStones,
            int heavenlyUpgradeStones) {
        if (totalInfused < LEVEL_2.requiredTotalInfused) {
            return LEVEL_1;
        }
        if (totalInfused < LEVEL_3.requiredTotalInfused || highUpgradeStones < LEVEL_3_REQUIRED_HIGH_STONES) {
            return LEVEL_2;
        }
        if (totalInfused < LEVEL_4.requiredTotalInfused || peakUpgradeStones < LEVEL_4_REQUIRED_PEAK_STONES) {
            return LEVEL_3;
        }
        if (totalInfused < LEVEL_5.requiredTotalInfused || heavenlyUpgradeStones < LEVEL_5_REQUIRED_HEAVENLY_STONES) {
            return LEVEL_4;
        }
        return LEVEL_5;
    }

    public int requiredTotalInfused() {
        return requiredTotalInfused;
    }

    public int level() {
        return level;
    }

    public int capacity() {
        return capacity;
    }

    public int cultivationExperience() {
        return cultivationExperience;
    }

    public int cultivationLiquidCost() {
        return cultivationLiquidCost;
    }

    public int passiveLiquidPerMinute() {
        return passiveLiquidPerMinute;
    }

    public int fuelCostPercent(boolean surplusActive) {
        return Math.max(1, (int) Math.round(fuelCostMultiplier(surplusActive) * 100.0D));
    }

    public double fuelCostMultiplier(boolean surplusActive) {
        return fuelCostMultiplier * (surplusActive ? 0.95D : 1.0D);
    }
}
