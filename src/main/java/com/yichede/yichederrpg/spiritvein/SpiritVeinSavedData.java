package com.yichede.yichederrpg.spiritvein;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class SpiritVeinSavedData extends SavedData {
    private static final String DATA_NAME = YiCheDeRPG.MOD_ID + "_spirit_veins";
    private static final long GATHERING_PLATFORM_ACTIVE_TICKS = 100L;

    public static final SavedDataType<SpiritVeinSavedData> TYPE =
            RpgSavedDataBridge.type(DATA_NAME, SpiritVeinSavedData::new, SpiritVeinSavedData::load, SpiritVeinSavedData::save);

    private final Map<String, SpiritVein> veins = new LinkedHashMap<>();
    private final Map<String, Map<BlockPos, Long>> gatheringPlatformsByVein = new LinkedHashMap<>();

    public static SpiritVeinSavedData get(ServerLevel level) {
        return RpgSavedDataBridge.overworld(level, TYPE);
    }

    public static SpiritVeinSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        SpiritVeinSavedData data = new SpiritVeinSavedData();
        ListTag list = tag.getListOrEmpty("veins");
        for (Tag entry : list) {
            if (entry instanceof CompoundTag compound) {
                SpiritVein vein = SpiritVein.load(compound);
                data.veins.put(vein.id(), vein);
            }
        }
        return data;
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (SpiritVein vein : veins.values()) {
            list.add(vein.save());
        }
        tag.put("veins", list);
        return tag;
    }

    public Optional<SpiritVein> findNearest(ServerLevel level, BlockPos pos, double maxDistance) {
        return findNearest(level.dimension().identifier().toString(), pos, maxDistance);
    }

    public Optional<SpiritVein> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(veins.get(id));
    }

    public Optional<SpiritVein> findNearest(String dimension, BlockPos pos, double maxDistance) {
        double maxDistanceSqr = maxDistance * maxDistance;
        return veins.values().stream()
                .filter(vein -> vein.dimension().equals(dimension))
                .filter(vein -> vein.horizontalDistanceToSqr(pos) <= maxDistanceSqr)
                .min(Comparator.comparingDouble(vein -> vein.horizontalDistanceToSqr(pos)));
    }

    public SpiritVein getOrCreateForVillage(ServerLevel level, BlockPos villageAnchor, BlockPos center) {
        String dimension = level.dimension().identifier().toString();
        String id = createId(dimension, villageAnchor);
        if (veins.containsKey(id)) {
            return veins.get(id);
        }

        SpiritVeinTier tier = rollTier(level, dimension, villageAnchor);
        SpiritVein vein = SpiritVein.create(id, dimension, center, tier, level.getGameTime());
        veins.put(id, vein);
        setDirty();
        YiCheDeRPG.LOGGER.info("Created spirit vein {} at {} {} {} ({})",
                tier.id(), center.getX(), center.getY(), center.getZ(), dimension);
        return vein;
    }

    public boolean recoverAll(long gameTime) {
        boolean changed = false;
        for (SpiritVein vein : veins.values()) {
            changed |= vein.recoverTo(gameTime);
        }
        if (changed) {
            setDirty();
        }
        return changed;
    }

    public boolean recoverAll(ServerLevel level) {
        boolean changed = false;
        for (SpiritVein vein : veins.values()) {
            if (vein.dimension().equals(level.dimension().identifier().toString())) {
                changed |= vein.recoverTo(level);
            }
        }
        if (changed) {
            setDirty();
        }
        return changed;
    }

    public boolean recover(SpiritVein vein, ServerLevel level) {
        if (vein == null || level == null) {
            return false;
        }
        boolean changed = vein.recoverTo(level);
        if (changed) {
            setDirty();
        }
        return changed;
    }

    public int extractAura(SpiritVein vein, int amount, long gameTime) {
        int extracted = vein.extractAura(amount, gameTime);
        if (extracted > 0) {
            setDirty();
        }
        return extracted;
    }

    public int extractAura(SpiritVein vein, int amount, ServerLevel level) {
        int extracted = vein.extractAura(amount, level);
        if (extracted > 0) {
            setDirty();
        }
        return extracted;
    }

    public boolean stabilize(SpiritVein vein, int amount, long gameTime) {
        if (vein == null) {
            return false;
        }
        boolean changed = vein.stabilize(amount, gameTime);
        if (changed) {
            setDirty();
        }
        return changed;
    }

    public void markPhenomenon(SpiritVein vein, long gameTime) {
        if (vein == null) {
            return;
        }
        vein.markPhenomenon(gameTime);
        setDirty();
    }

    public boolean registerGatheringPlatform(SpiritVein vein, ServerLevel level, BlockPos pos, int limit) {
        if (vein == null || level == null || pos == null || limit <= 0) {
            return false;
        }
        long gameTime = level.getGameTime();
        Map<BlockPos, Long> platforms = gatheringPlatformsByVein.computeIfAbsent(vein.id(), key -> new LinkedHashMap<>());
        pruneGatheringPlatforms(platforms, gameTime);
        platforms.put(pos.immutable(), gameTime);
        if (platforms.size() <= limit) {
            return true;
        }

        return platforms.keySet().stream()
                .sorted(SpiritVeinSavedData::compareBlockPos)
                .limit(limit)
                .anyMatch(pos::equals);
    }

    private static void pruneGatheringPlatforms(Map<BlockPos, Long> platforms, long gameTime) {
        platforms.entrySet().removeIf(entry -> gameTime - entry.getValue() > GATHERING_PLATFORM_ACTIVE_TICKS);
    }

    private static int compareBlockPos(BlockPos left, BlockPos right) {
        int x = Integer.compare(left.getX(), right.getX());
        if (x != 0) {
            return x;
        }
        int z = Integer.compare(left.getZ(), right.getZ());
        if (z != 0) {
            return z;
        }
        return Integer.compare(left.getY(), right.getY());
    }

    public int size() {
        return veins.size();
    }

    public Collection<SpiritVein> allVeins() {
        return java.util.Collections.unmodifiableCollection(veins.values());
    }

    private static SpiritVeinTier rollTier(ServerLevel level, String dimension, BlockPos villageAnchor) {
        long seed = level.getSeed();
        seed ^= (long) dimension.hashCode() * 0x9E3779B97F4A7C15L;
        seed ^= (long) villageAnchor.getX() * 341_873_128_712L;
        seed ^= (long) villageAnchor.getZ() * 132_897_987_541L;
        return SpiritVeinTier.roll(RandomSource.create(seed));
    }

    private static String createId(String dimension, BlockPos villageAnchor) {
        int chunkX = Math.floorDiv(villageAnchor.getX(), 16);
        int chunkZ = Math.floorDiv(villageAnchor.getZ(), 16);
        return dimension + ":" + chunkX + ":" + chunkZ;
    }
}
