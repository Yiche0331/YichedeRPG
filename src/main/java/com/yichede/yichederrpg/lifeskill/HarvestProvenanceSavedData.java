package com.yichede.yichederrpg.lifeskill;

import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

/** Dimension-local provenance. Placed resources do not become natural after a timeout/restart. */
public final class HarvestProvenanceSavedData extends SavedData {
    public static final SavedDataType<HarvestProvenanceSavedData> TYPE = RpgSavedDataBridge.type(
            "yichederrpg_harvest_provenance", HarvestProvenanceSavedData::new,
            HarvestProvenanceSavedData::load, HarvestProvenanceSavedData::save);
    private final Map<Long, Entry> placed = new HashMap<>();
    private long revision;
    private record Entry(String block, long revision) {}

    public static HarvestProvenanceSavedData get(ServerLevel level) {
        return RpgSavedDataBridge.dimension(level, TYPE);
    }
    public void put(BlockPos pos, String block) {
        placed.put(pos.asLong(), new Entry(block, ++revision));
        setDirty();
    }
    public String block(BlockPos pos) {
        Entry entry = placed.get(pos.asLong());
        return entry == null ? "" : entry.block;
    }
    public long token(BlockPos pos) {
        Entry entry = placed.get(pos.asLong());
        return entry == null ? 0 : entry.revision;
    }
    public void remove(BlockPos pos) {
        if (placed.remove(pos.asLong()) != null) setDirty();
    }
    public void removeIfUnchanged(BlockPos pos, long token) {
        if (token != 0 && token(pos) == token) remove(pos);
    }
    public int size() { return placed.size(); }
    public boolean consumeNatural(BlockPos pos) {
        // Stripping/waxing and other in-place state changes do not make a placed resource natural.
        boolean natural = !placed.containsKey(pos.asLong());
        remove(pos);
        return natural;
    }
    public void move(List<BlockPos> sources, Map<BlockPos, String> snapshot, Direction direction) {
        // Snapshot first, clear all overlaps, then apply: adjacent blocks must not eat each other's marks.
        for (BlockPos pos : sources) {
            remove(pos);
            remove(pos.relative(direction));
        }
        snapshot.forEach((pos, block) -> put(pos.relative(direction), block));
    }
    public static HarvestProvenanceSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        HarvestProvenanceSavedData data = new HarvestProvenanceSavedData();
        ListTag entries = tag.getListOrEmpty("Placed");
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompoundOrEmpty(i);
            String block = entry.getStringOr("Block", "");
            if (!block.isBlank()) data.placed.put(entry.getLongOr("Pos", 0), new Entry(block, ++data.revision));
        }
        return data;
    }
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag entries = new ListTag();
        placed.forEach((pos, value) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Pos", pos);
            entry.putString("Block", value.block);
            entries.add(entry);
        });
        tag.put("Placed", entries);
        return tag;
    }
}
