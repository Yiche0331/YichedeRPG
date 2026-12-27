package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class WarshipDockSavedData extends SavedData {
    private static final String DATA_NAME = YiCheDeRPG.MOD_ID + "_warship_docks";
    public static final SavedDataType<WarshipDockSavedData> TYPE = RpgSavedDataBridge.type(
            DATA_NAME, WarshipDockSavedData::new, WarshipDockSavedData::load, WarshipDockSavedData::save);

    private final Set<Marker> markers = new HashSet<>();

    public static WarshipDockSavedData get(ServerLevel level) {
        return RpgSavedDataBridge.overworld(level, TYPE);
    }

    public void add(ServerLevel level, BlockPos pos) {
        if (markers.add(new Marker(level.dimension().identifier().toString(), pos.immutable()))) {
            setDirty();
        }
    }

    public void remove(ServerLevel level, BlockPos pos) {
        if (markers.remove(new Marker(level.dimension().identifier().toString(), pos.immutable()))) {
            setDirty();
        }
    }

    public Optional<DockBounds> findEnclosingDock(ServerLevel level, BlockPos corePos) {
        String dimension = level.dimension().identifier().toString();
        List<BlockPos> candidates = new ArrayList<>();
        for (Marker marker : markers) {
            BlockPos pos = marker.pos();
            if (marker.dimension().equals(dimension)
                    && pos.getY() < corePos.getY()
                    && corePos.getY() - pos.getY() <= WarshipConstants.MAX_VERTICAL_SPAN
                    && Math.abs(pos.getX() - corePos.getX()) <= WarshipConstants.MAX_DOCK_SIDE
                    && Math.abs(pos.getZ() - corePos.getZ()) <= WarshipConstants.MAX_DOCK_SIDE
                    && level.getBlockState(pos).is(WarshipContent.DOCK_MARKER.get())) {
                candidates.add(pos);
            }
        }

        DockBounds best = null;
        for (BlockPos a : candidates) {
            for (BlockPos b : candidates) {
                if (a.getY() != b.getY() || a.getX() == b.getX() || a.getZ() == b.getZ()) {
                    continue;
                }
                DockBounds bounds = new DockBounds(
                        Math.min(a.getX(), b.getX()), Math.max(a.getX(), b.getX()), a.getY(),
                        Math.min(a.getZ(), b.getZ()), Math.max(a.getZ(), b.getZ()));
                if (!bounds.validSize() || !bounds.containsHull(corePos) || !hasAllCorners(level, bounds)) {
                    continue;
                }
                if (best == null || bounds.horizontalArea() < best.horizontalArea()) {
                    best = bounds;
                }
            }
        }
        return Optional.ofNullable(best);
    }

    private boolean hasAllCorners(ServerLevel level, DockBounds bounds) {
        String dimension = level.dimension().identifier().toString();
        for (BlockPos corner : bounds.corners()) {
            if (!markers.contains(new Marker(dimension, corner))
                    || !level.getBlockState(corner).is(WarshipContent.DOCK_MARKER.get())) {
                return false;
            }
        }
        return true;
    }

    public static WarshipDockSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        WarshipDockSavedData data = new WarshipDockSavedData();
        ListTag entries = tag.getListOrEmpty("Markers");
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompoundOrEmpty(i);
            String dimension = entry.getStringOr("Dimension", "");
            if (!dimension.isBlank()) {
                data.markers.add(new Marker(dimension, new BlockPos(
                        entry.getIntOr("X", 0), entry.getIntOr("Y", 0), entry.getIntOr("Z", 0))));
            }
        }
        return data;
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag entries = new ListTag();
        for (Marker marker : markers) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Dimension", marker.dimension());
            entry.putInt("X", marker.pos().getX());
            entry.putInt("Y", marker.pos().getY());
            entry.putInt("Z", marker.pos().getZ());
            entries.add(entry);
        }
        tag.put("Markers", entries);
        return tag;
    }

    private record Marker(String dimension, BlockPos pos) {
    }
}
