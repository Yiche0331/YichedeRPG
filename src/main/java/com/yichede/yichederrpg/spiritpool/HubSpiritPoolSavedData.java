package com.yichede.yichederrpg.spiritpool;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public class HubSpiritPoolSavedData extends SavedData {
    public static final int CAPACITY = 1_000_000;
    public static final int SURPLUS_BONUS_RATIO_PERCENT = 80;
    public static final int UPGRADE_MATERIAL_NONE = 0;
    public static final int UPGRADE_MATERIAL_HIGH_SPIRIT_STONE = 1;
    public static final int UPGRADE_MATERIAL_PEAK_SPIRIT_STONE = 2;
    public static final int UPGRADE_MATERIAL_HEAVENLY_SPIRIT_STONE = 3;
    private static final String DATA_NAME = YiCheDeRPG.MOD_ID + "_hub_spirit_pool";

    public static final SavedDataType<HubSpiritPoolSavedData> TYPE =
            RpgSavedDataBridge.type(DATA_NAME, HubSpiritPoolSavedData::new, HubSpiritPoolSavedData::load, HubSpiritPoolSavedData::save);

    private int liquid;
    private int totalInfused;
    private int highUpgradeStones;
    private int peakUpgradeStones;
    private int heavenlyUpgradeStones;

    public static HubSpiritPoolSavedData get(MinecraftServer server) {
        return RpgSavedDataBridge.overworld(server, TYPE);
    }

    public static HubSpiritPoolSavedData get(ServerLevel level) {
        return get(level.getServer());
    }

    public static HubSpiritPoolSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        HubSpiritPoolSavedData data = new HubSpiritPoolSavedData();
        int savedLiquid = Math.max(0, tag.getIntOr("Liquid", 0));
        data.totalInfused = tag.contains("TotalInfused") ? Math.max(0, tag.getIntOr("TotalInfused", 0)) : savedLiquid;
        if (data.totalInfused < savedLiquid) {
            data.totalInfused = savedLiquid;
        }
        data.highUpgradeStones = Math.max(0, tag.getIntOr("HighUpgradeStones", 0));
        data.peakUpgradeStones = Math.max(0, tag.getIntOr("PeakUpgradeStones", 0));
        data.heavenlyUpgradeStones = Math.max(0, tag.getIntOr("HeavenlyUpgradeStones", 0));
        data.liquid = savedLiquid;
        return data;
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putInt("Liquid", liquid);
        tag.putInt("TotalInfused", totalInfused);
        tag.putInt("HighUpgradeStones", highUpgradeStones);
        tag.putInt("PeakUpgradeStones", peakUpgradeStones);
        tag.putInt("HeavenlyUpgradeStones", heavenlyUpgradeStones);
        return tag;
    }

    public static int availableFuelTicks(Level level) {
        if (!(level instanceof ServerLevel serverLevel) || !ModDimensions.isRPGHub(serverLevel)) return 0;
        HubSpiritPoolSavedData data = get(serverLevel);
        return fuelTicksFromLiquid(data.liquid(), data.tier().fuelCostMultiplier(data.surplusActive()), Integer.MAX_VALUE);
    }

    public static int extractFuel(Level level, int maxAmount) {
        if (!(level instanceof ServerLevel serverLevel) || !ModDimensions.isRPGHub(serverLevel) || maxAmount <= 0) {
            return 0;
        }
        HubSpiritPoolSavedData data = get(serverLevel);
        int extracted = data.extractFuelTicks(HubRaidManager.adjustedSpiritPoolOutput(level, maxAmount));
        if (extracted > 0) {
            SpiritPoolVisuals.update(serverLevel);
        }
        return extracted;
    }

    public int liquid() {
        return liquid;
    }

    public int capacity() {
        return tier().capacity();
    }

    public int totalInfused() {
        return totalInfused;
    }

    public SpiritPoolTier tier() {
        return SpiritPoolTier.fromProgress(totalInfused, highUpgradeStones, peakUpgradeStones, heavenlyUpgradeStones);
    }

    public int level() {
        return tier().level();
    }

    public boolean upgradeToNextLevel(ServerLevel level) {
        return upgradeToLevel(level, level() + 1);
    }

    public boolean upgradeToLevel(ServerLevel level, int targetLevel) {
        SpiritPoolTier targetTier = tierForLevel(targetLevel);
        if (targetTier.level() <= level()) {
            return false;
        }

        totalInfused = Math.max(totalInfused, targetTier.requiredTotalInfused());
        if (targetTier.level() >= SpiritPoolTier.LEVEL_3.level()) {
            highUpgradeStones = Math.max(highUpgradeStones, SpiritPoolTier.LEVEL_3_REQUIRED_HIGH_STONES);
        }
        if (targetTier.level() >= SpiritPoolTier.LEVEL_4.level()) {
            peakUpgradeStones = Math.max(peakUpgradeStones, SpiritPoolTier.LEVEL_4_REQUIRED_PEAK_STONES);
        }
        if (targetTier.level() >= SpiritPoolTier.LEVEL_5.level()) {
            heavenlyUpgradeStones = Math.max(heavenlyUpgradeStones, SpiritPoolTier.LEVEL_5_REQUIRED_HEAVENLY_STONES);
        }

        setDirty();
        SpiritPoolVisuals.update(level);
        return true;
    }

    public double liquidRatio() {
        int capacity = capacity();
        return capacity <= 0 ? 0.0D : (double) liquid / capacity;
    }

    public boolean surplusActive() {
        return liquidRatio() >= SURPLUS_BONUS_RATIO_PERCENT / 100.0D;
    }

    public int sharedFuelCostPercent() {
        return tier().fuelCostPercent(surplusActive());
    }

    public int cultivationExperienceReward() {
        return tier().cultivationExperience();
    }

    public int cultivationLiquidCost() {
        return tier().cultivationLiquidCost();
    }

    public int passiveLiquidPerMinute() {
        return tier().passiveLiquidPerMinute();
    }

    public int nextRequiredTotalInfused() {
        if (totalInfused < SpiritPoolTier.LEVEL_2.requiredTotalInfused()) {
            return SpiritPoolTier.LEVEL_2.requiredTotalInfused();
        }
        if (totalInfused < SpiritPoolTier.LEVEL_3.requiredTotalInfused()
                || highUpgradeStones < SpiritPoolTier.LEVEL_3_REQUIRED_HIGH_STONES) {
            return SpiritPoolTier.LEVEL_3.requiredTotalInfused();
        }
        if (totalInfused < SpiritPoolTier.LEVEL_4.requiredTotalInfused()
                || peakUpgradeStones < SpiritPoolTier.LEVEL_4_REQUIRED_PEAK_STONES) {
            return SpiritPoolTier.LEVEL_4.requiredTotalInfused();
        }
        if (totalInfused < SpiritPoolTier.LEVEL_5.requiredTotalInfused()
                || heavenlyUpgradeStones < SpiritPoolTier.LEVEL_5_REQUIRED_HEAVENLY_STONES) {
            return SpiritPoolTier.LEVEL_5.requiredTotalInfused();
        }
        return 0;
    }

    public int upgradeMaterialType() {
        if (totalInfused >= SpiritPoolTier.LEVEL_3.requiredTotalInfused()
                && highUpgradeStones < SpiritPoolTier.LEVEL_3_REQUIRED_HIGH_STONES) {
            return UPGRADE_MATERIAL_HIGH_SPIRIT_STONE;
        }
        if (totalInfused >= SpiritPoolTier.LEVEL_4.requiredTotalInfused()
                && peakUpgradeStones < SpiritPoolTier.LEVEL_4_REQUIRED_PEAK_STONES) {
            return UPGRADE_MATERIAL_PEAK_SPIRIT_STONE;
        }
        if (totalInfused >= SpiritPoolTier.LEVEL_5.requiredTotalInfused()
                && heavenlyUpgradeStones < SpiritPoolTier.LEVEL_5_REQUIRED_HEAVENLY_STONES) {
            return UPGRADE_MATERIAL_HEAVENLY_SPIRIT_STONE;
        }
        return UPGRADE_MATERIAL_NONE;
    }

    public int upgradeMaterialProgress() {
        return switch (upgradeMaterialType()) {
            case UPGRADE_MATERIAL_HIGH_SPIRIT_STONE -> highUpgradeStones;
            case UPGRADE_MATERIAL_PEAK_SPIRIT_STONE -> peakUpgradeStones;
            case UPGRADE_MATERIAL_HEAVENLY_SPIRIT_STONE -> heavenlyUpgradeStones;
            default -> 0;
        };
    }

    public int upgradeMaterialRequired() {
        return switch (upgradeMaterialType()) {
            case UPGRADE_MATERIAL_HIGH_SPIRIT_STONE -> SpiritPoolTier.LEVEL_3_REQUIRED_HIGH_STONES;
            case UPGRADE_MATERIAL_PEAK_SPIRIT_STONE -> SpiritPoolTier.LEVEL_4_REQUIRED_PEAK_STONES;
            case UPGRADE_MATERIAL_HEAVENLY_SPIRIT_STONE -> SpiritPoolTier.LEVEL_5_REQUIRED_HEAVENLY_STONES;
            default -> 0;
        };
    }

    public boolean canAcceptUpgradeMaterial(ItemStack stack) {
        return switch (upgradeMaterialType()) {
            case UPGRADE_MATERIAL_HIGH_SPIRIT_STONE -> stack.is(ModItems.HIGH_SPIRIT_STONE.get());
            case UPGRADE_MATERIAL_PEAK_SPIRIT_STONE -> stack.is(ModItems.PEAK_SPIRIT_STONE.get());
            case UPGRADE_MATERIAL_HEAVENLY_SPIRIT_STONE -> stack.is(ModItems.HEAVENLY_SPIRIT_STONE.get());
            default -> false;
        };
    }

    public boolean addUpgradeMaterial(ServerLevel level, ItemStack stack) {
        if (!canAcceptUpgradeMaterial(stack)) {
            return false;
        }
        switch (upgradeMaterialType()) {
            case UPGRADE_MATERIAL_HIGH_SPIRIT_STONE -> highUpgradeStones++;
            case UPGRADE_MATERIAL_PEAK_SPIRIT_STONE -> peakUpgradeStones++;
            case UPGRADE_MATERIAL_HEAVENLY_SPIRIT_STONE -> heavenlyUpgradeStones++;
            default -> {
                return false;
            }
        }
        stack.shrink(1);
        setDirty();
        SpiritPoolVisuals.update(level);
        return true;
    }

    public boolean generatePassiveLiquid(ServerLevel level) {
        if (ModDimensions.isRPGHubMirror(level)) return false;
        return addGeneratedLiquid(level, HubRaidManager.adjustedSpiritPoolOutput(level, passiveLiquidPerMinute()));
    }

    public int space() {
        return Math.max(0, capacity() - liquid);
    }

    public boolean canAcceptFull(int amount) {
        if (amount <= 0) {
            return false;
        }
        int projectedTotal = safeAdd(totalInfused, amount);
        int projectedCapacity = SpiritPoolTier.fromProgress(projectedTotal, highUpgradeStones, peakUpgradeStones,
                heavenlyUpgradeStones).capacity();
        return liquid <= projectedCapacity - amount;
    }

    public boolean addLiquid(ServerLevel level, int amount) {
        if (amount <= 0) {
            return false;
        }
        int projectedTotal = safeAdd(totalInfused, amount);
        int projectedCapacity = SpiritPoolTier.fromProgress(projectedTotal, highUpgradeStones, peakUpgradeStones,
                heavenlyUpgradeStones).capacity();
        if (liquid >= projectedCapacity) {
            return false;
        }
        int accepted = Math.min(amount, Math.max(0, projectedCapacity - liquid));
        if (accepted <= 0) {
            return false;
        }
        liquid += accepted;
        totalInfused = safeAdd(totalInfused, accepted);
        setDirty();
        SpiritPoolVisuals.update(level);
        return true;
    }

    private boolean addGeneratedLiquid(ServerLevel level, int amount) {
        if (amount <= 0 || liquid >= capacity()) {
            return false;
        }
        int accepted = Math.min(amount, space());
        if (accepted <= 0) {
            return false;
        }
        liquid += accepted;
        setDirty();
        SpiritPoolVisuals.update(level);
        return true;
    }

    public boolean consumeLiquid(ServerLevel level, int amount) {
        if (amount <= 0 || liquid < amount) {
            return false;
        }
        liquid -= amount;
        setDirty();
        SpiritPoolVisuals.update(level);
        return true;
    }

    private int extractFuelTicks(int maxFuelTicks) {
        if (maxFuelTicks <= 0 || liquid <= 0) {
            return 0;
        }
        double multiplier = tier().fuelCostMultiplier(surplusActive());
        int fuelTicks = maxFuelTicks;
        int liquidCost = fuelLiquidCost(fuelTicks, multiplier);
        if (liquid < liquidCost) {
            fuelTicks = fuelTicksFromLiquid(liquid, multiplier, maxFuelTicks);
            liquidCost = fuelLiquidCost(fuelTicks, multiplier);
        }
        if (fuelTicks <= 0 || liquidCost <= 0 || liquid < liquidCost) {
            return 0;
        }
        liquid -= liquidCost;
        setDirty();
        return fuelTicks;
    }

    private static int fuelLiquidCost(int fuelTicks, double multiplier) {
        return Math.max(1, (int) Math.ceil(fuelTicks * Math.max(0.05D, multiplier)));
    }

    private static int fuelTicksFromLiquid(int liquid, double multiplier, int maxFuelTicks) {
        if (liquid <= 0) {
            return 0;
        }
        int fuelTicks = (int) Math.floor(liquid / Math.max(0.05D, multiplier));
        return Math.max(0, Math.min(maxFuelTicks, fuelTicks));
    }

    private static SpiritPoolTier tierForLevel(int level) {
        if (level <= SpiritPoolTier.LEVEL_1.level()) {
            return SpiritPoolTier.LEVEL_1;
        }
        if (level == SpiritPoolTier.LEVEL_2.level()) {
            return SpiritPoolTier.LEVEL_2;
        }
        if (level == SpiritPoolTier.LEVEL_3.level()) {
            return SpiritPoolTier.LEVEL_3;
        }
        if (level == SpiritPoolTier.LEVEL_4.level()) {
            return SpiritPoolTier.LEVEL_4;
        }
        return SpiritPoolTier.LEVEL_5;
    }

    private static int safeAdd(int value, int amount) {
        long result = (long) value + amount;
        return result > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) result;
    }
}
