package com.yichede.yichederrpg.hubraid;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.LinkedHashMap;
import java.util.Map;

public class HubRaidRepairSavedData extends SavedData {
    private static final String DATA_NAME = YiCheDeRPG.MOD_ID + "_hub_raid_repair";

    public static final SavedDataType<HubRaidRepairSavedData> TYPE =
            RpgSavedDataBridge.type(DATA_NAME, HubRaidRepairSavedData::new, HubRaidRepairSavedData::load,
                    HubRaidRepairSavedData::save);

    boolean active;
    boolean completed;
    boolean expired;
    long createdTick;
    long closedTick;
    int participantCount;
    int damageCountAtOpen;
    final Map<String, Integer> required = new LinkedHashMap<>();
    final Map<String, Integer> submitted = new LinkedHashMap<>();
    final Map<BlockPos, Integer> originalStates = new LinkedHashMap<>();

    public static HubRaidRepairSavedData get(MinecraftServer server) {
        return RpgSavedDataBridge.overworld(server, TYPE);
    }

    public static HubRaidRepairSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        HubRaidRepairSavedData data = new HubRaidRepairSavedData();
        data.active = tag.getBooleanOr("Active", false);
        data.completed = tag.getBooleanOr("Completed", false);
        data.expired = tag.getBooleanOr("Expired", false);
        data.createdTick = tag.getLongOr("CreatedTick", 0L);
        data.closedTick = tag.getLongOr("ClosedTick", 0L);
        data.participantCount = Math.max(0, tag.getIntOr("ParticipantCount", 0));
        data.damageCountAtOpen = Math.max(0, tag.getIntOr("DamageCountAtOpen", 0));

        ListTag materials = tag.getListOrEmpty("Materials");
        for (int i = 0; i < materials.size(); i++) {
            CompoundTag entry = materials.getCompoundOrEmpty(i);
            String id = entry.getStringOr("Id", "");
            if (id.isBlank()) {
                continue;
            }
            int required = Math.max(0, entry.getIntOr("Required", 0));
            int submitted = Math.max(0, entry.getIntOr("Submitted", 0));
            data.required.put(id, required);
            data.submitted.put(id, Math.min(required, submitted));
        }

        ListTag blocks = tag.getListOrEmpty("DamagedBlocks");
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag entry = blocks.getCompoundOrEmpty(i);
            BlockPos pos = new BlockPos(
                    entry.getIntOr("X", 0),
                    entry.getIntOr("Y", 0),
                    entry.getIntOr("Z", 0)
            );
            data.originalStates.put(pos, entry.getIntOr("State", 0));
        }
        return data;
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putBoolean("Active", active);
        tag.putBoolean("Completed", completed);
        tag.putBoolean("Expired", expired);
        tag.putLong("CreatedTick", createdTick);
        tag.putLong("ClosedTick", closedTick);
        tag.putInt("ParticipantCount", participantCount);
        tag.putInt("DamageCountAtOpen", damageCountAtOpen);

        ListTag materials = new ListTag();
        for (Map.Entry<String, Integer> entry : required.entrySet()) {
            CompoundTag material = new CompoundTag();
            String id = entry.getKey();
            material.putString("Id", id);
            material.putInt("Required", Math.max(0, entry.getValue()));
            material.putInt("Submitted", Math.max(0, submitted.getOrDefault(id, 0)));
            materials.add(material);
        }
        tag.put("Materials", materials);

        ListTag blocks = new ListTag();
        for (Map.Entry<BlockPos, Integer> entry : originalStates.entrySet()) {
            BlockPos pos = entry.getKey();
            CompoundTag block = new CompoundTag();
            block.putInt("X", pos.getX());
            block.putInt("Y", pos.getY());
            block.putInt("Z", pos.getZ());
            block.putInt("State", entry.getValue());
            blocks.add(block);
        }
        tag.put("DamagedBlocks", blocks);
        return tag;
    }

    void clearProject() {
        active = false;
        completed = false;
        expired = false;
        createdTick = 0L;
        closedTick = 0L;
        participantCount = 0;
        damageCountAtOpen = 0;
        required.clear();
        submitted.clear();
    }

    void clearAll() {
        clearProject();
        originalStates.clear();
        setDirty();
    }

    boolean isComplete() {
        if (required.isEmpty()) {
            return false;
        }
        for (Map.Entry<String, Integer> entry : required.entrySet()) {
            if (submitted.getOrDefault(entry.getKey(), 0) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }
}
