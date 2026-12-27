package com.yichede.yichederrpg.event;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class StarterPackSavedData extends SavedData {

    private static final String NAME = YiCheDeRPG.MOD_ID + "_starter_packs";
    private final Set<UUID> claimedPlayers = new HashSet<>();

    public static final SavedDataType<StarterPackSavedData> TYPE =
            RpgSavedDataBridge.type(NAME, StarterPackSavedData::new, StarterPackSavedData::load, StarterPackSavedData::save);

    public static StarterPackSavedData get(MinecraftServer server) {
        return RpgSavedDataBridge.overworld(server, TYPE);
    }

    public boolean hasClaimed(UUID playerId) {
        return claimedPlayers.contains(playerId);
    }

    public void markClaimed(UUID playerId) {
        if (claimedPlayers.add(playerId)) {
            setDirty();
        }
    }

    private static StarterPackSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        StarterPackSavedData data = new StarterPackSavedData();
        ListTag list = tag.getListOrEmpty("claimedPlayers");
        for (int i = 0; i < list.size(); i++) {
            try {
                data.claimedPlayers.add(UUID.fromString(list.getStringOr(i, "")));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return data;
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (UUID playerId : claimedPlayers) {
            list.add(StringTag.valueOf(playerId.toString()));
        }
        tag.put("claimedPlayers", list);
        return tag;
    }
}
