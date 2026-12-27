package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class HubAnimalDockingSavedData extends SavedData {
    private static final String DATA_NAME = YiCheDeRPG.MOD_ID + "_hub_animal_docking";
    private static final String TAG_ANCHORS = "anchors";

    public static final SavedDataType<HubAnimalDockingSavedData> TYPE =
            RpgSavedDataBridge.type(DATA_NAME, HubAnimalDockingSavedData::new, HubAnimalDockingSavedData::load, HubAnimalDockingSavedData::save);

    private final Set<BlockPos> anchors = new LinkedHashSet<>();

    public static HubAnimalDockingSavedData get(MinecraftServer server) {
        return RpgSavedDataBridge.overworld(server, TYPE);
    }

    public static HubAnimalDockingSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        HubAnimalDockingSavedData data = new HubAnimalDockingSavedData();
        ListTag list = tag.getListOrEmpty(TAG_ANCHORS);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompoundOrEmpty(i);
            data.anchors.add(new BlockPos(entry.getIntOr("x", 0), entry.getIntOr("y", 0), entry.getIntOr("z", 0)));
        }
        return data;
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (BlockPos pos : anchors) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("x", pos.getX());
            entry.putInt("y", pos.getY());
            entry.putInt("z", pos.getZ());
            list.add(entry);
        }
        tag.put(TAG_ANCHORS, list);
        return tag;
    }

    public void addAnchor(BlockPos pos) {
        if (anchors.add(pos.immutable())) {
            setDirty();
        }
    }

    public void removeAnchor(BlockPos pos) {
        if (anchors.remove(pos.immutable())) {
            setDirty();
        }
    }

    public List<BlockPos> getValidatedAnchors(ServerLevel hubLevel) {
        boolean changed = false;
        List<BlockPos> valid = new ArrayList<>();
        for (BlockPos pos : new ArrayList<>(anchors)) {
            if (hubLevel.getBlockState(pos).is(ModBlocks.ANIMAL_DOCKING_ANCHOR.get())) {
                valid.add(pos);
            } else {
                anchors.remove(pos);
                changed = true;
            }
        }
        if (changed) {
            setDirty();
        }
        return valid;
    }
}
