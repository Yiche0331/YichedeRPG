package com.yichede.yichederrpg.worldevent;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Optional;
import java.util.UUID;

public final class AncientCaveWorldEventSavedData extends SavedData {
    private static final String DATA_NAME = YiCheDeRPG.MOD_ID + "_ancient_cave_world_event";

    public static final SavedDataType<AncientCaveWorldEventSavedData> TYPE = RpgSavedDataBridge.type(
            DATA_NAME,
            AncientCaveWorldEventSavedData::new,
            AncientCaveWorldEventSavedData::load,
            AncientCaveWorldEventSavedData::save
    );

    private UUID eventId;
    private BlockPos entrancePos;
    private State state = State.AVAILABLE;
    private UUID instanceId;
    private long createdGameTime;
    private long stateChangedGameTime;
    private long nextEventGameTime;

    public static AncientCaveWorldEventSavedData get(ServerLevel level) {
        return RpgSavedDataBridge.overworld(level, TYPE);
    }

    public static AncientCaveWorldEventSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        AncientCaveWorldEventSavedData data = new AncientCaveWorldEventSavedData();
        data.eventId = readUuid(tag.getStringOr("EventId", ""));
        if (tag.contains("EntrancePos")) {
            data.entrancePos = BlockPos.of(tag.getLongOr("EntrancePos", BlockPos.ZERO.asLong()));
        }
        data.state = State.fromName(tag.getStringOr("State", State.AVAILABLE.name()));
        data.instanceId = readUuid(tag.getStringOr("InstanceId", ""));
        data.createdGameTime = tag.getLongOr("CreatedGameTime", 0L);
        data.stateChangedGameTime = tag.getLongOr("StateChangedGameTime", 0L);
        data.nextEventGameTime = tag.getLongOr("NextEventGameTime", 0L);
        return data;
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        if (eventId != null) {
            tag.putString("EventId", eventId.toString());
        }
        if (entrancePos != null) {
            tag.putLong("EntrancePos", entrancePos.asLong());
        }
        tag.putString("State", state.name());
        if (instanceId != null) {
            tag.putString("InstanceId", instanceId.toString());
        }
        tag.putLong("CreatedGameTime", createdGameTime);
        tag.putLong("StateChangedGameTime", stateChangedGameTime);
        tag.putLong("NextEventGameTime", nextEventGameTime);
        return tag;
    }

    public boolean hasEvent() {
        return eventId != null && entrancePos != null;
    }

    public Optional<UUID> eventId() {
        return Optional.ofNullable(eventId);
    }

    public Optional<BlockPos> entrancePos() {
        return Optional.ofNullable(entrancePos);
    }

    public State state() {
        return state;
    }

    public Optional<UUID> instanceId() {
        return Optional.ofNullable(instanceId);
    }

    public long createdGameTime() {
        return createdGameTime;
    }

    public long stateChangedGameTime() {
        return stateChangedGameTime;
    }

    public long nextEventGameTime() {
        return nextEventGameTime;
    }

    public void scheduleNext(long gameTime) {
        nextEventGameTime = gameTime;
        setDirty();
    }

    public void createEvent(UUID id, BlockPos entrance, long gameTime) {
        eventId = id;
        entrancePos = entrance.immutable();
        state = State.AVAILABLE;
        instanceId = null;
        createdGameTime = gameTime;
        stateChangedGameTime = gameTime;
        setDirty();
    }

    public void markPreparing(UUID dungeonInstanceId, long gameTime) {
        state = State.PREPARING;
        instanceId = dungeonInstanceId;
        stateChangedGameTime = gameTime;
        setDirty();
    }

    public void markActive(long gameTime) {
        state = State.ACTIVE;
        stateChangedGameTime = gameTime;
        setDirty();
    }

    public void markCompleting(long gameTime) {
        state = State.COMPLETING;
        stateChangedGameTime = gameTime;
        setDirty();
    }

    public void resetAvailable(long gameTime) {
        state = State.AVAILABLE;
        instanceId = null;
        stateChangedGameTime = gameTime;
        setDirty();
    }

    public void clearEvent(long nextGameTime) {
        eventId = null;
        entrancePos = null;
        state = State.AVAILABLE;
        instanceId = null;
        createdGameTime = 0L;
        stateChangedGameTime = 0L;
        nextEventGameTime = nextGameTime;
        setDirty();
    }

    private static UUID readUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public enum State {
        AVAILABLE,
        PREPARING,
        ACTIVE,
        COMPLETING;

        private static State fromName(String name) {
            try {
                return valueOf(name);
            } catch (IllegalArgumentException ignored) {
                return AVAILABLE;
            }
        }
    }
}
