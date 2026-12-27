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

public final class WorldBossEventSavedData extends SavedData {
    private static final String DATA_NAME = YiCheDeRPG.MOD_ID + "_world_boss_event";

    public static final SavedDataType<WorldBossEventSavedData> TYPE = RpgSavedDataBridge.type(
            DATA_NAME,
            WorldBossEventSavedData::new,
            WorldBossEventSavedData::load,
            WorldBossEventSavedData::save
    );

    private UUID eventId;
    private BlockPos entrancePos;
    private State state = State.NONE;
    private long createdGameTime;
    private long stateChangedGameTime;
    private long nextEventGameTime;
    private long combatDeadlineGameTime;
    private long emptySinceGameTime;
    private UUID bossId;
    private int bossLevel = 1;
    private int peakParticipants = 1;
    private boolean settlementSuccess;
    private final java.util.Map<UUID, Double> contributions = new java.util.HashMap<>();
    private final java.util.Map<UUID, Integer> participation = new java.util.HashMap<>();

    public static WorldBossEventSavedData get(ServerLevel level) {
        return RpgSavedDataBridge.overworld(level, TYPE);
    }

    public static WorldBossEventSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        WorldBossEventSavedData data = new WorldBossEventSavedData();
        data.eventId = readUuid(tag.getStringOr("EventId", ""));
        if (tag.contains("EntrancePos")) {
            data.entrancePos = BlockPos.of(tag.getLongOr("EntrancePos", BlockPos.ZERO.asLong()));
        }
        data.state = State.fromName(tag.getStringOr("State", State.NONE.name()));
        data.createdGameTime = tag.getLongOr("CreatedGameTime", 0L);
        data.stateChangedGameTime = tag.getLongOr("StateChangedGameTime", 0L);
        data.nextEventGameTime = tag.getLongOr("NextEventGameTime", 0L);
        data.combatDeadlineGameTime = tag.getLongOr("CombatDeadlineGameTime", 0L);
        data.emptySinceGameTime = tag.getLongOr("EmptySinceGameTime", 0L);
        data.bossId = readUuid(tag.getStringOr("BossId", ""));
        data.bossLevel = Math.max(1, tag.getIntOr("BossLevel", 1));
        data.peakParticipants = Math.max(1, tag.getIntOr("PeakParticipants", 1));
        data.settlementSuccess = tag.getBooleanOr("SettlementSuccess", false);
        CompoundTag damage = tag.getCompoundOrEmpty("Contributions"), time = tag.getCompoundOrEmpty("Participation");
        for (String key : damage.keySet()) { UUID id = readUuid(key); double amount = damage.getDoubleOr(key, 0);
            if (id != null && Double.isFinite(amount) && amount > 0) data.contributions.put(id, amount); }
        for (String key : time.keySet()) { UUID id = readUuid(key); int seconds = time.getIntOr(key, 0);
            if (id != null && seconds > 0) data.participation.put(id, seconds); }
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
        tag.putLong("CreatedGameTime", createdGameTime);
        tag.putLong("StateChangedGameTime", stateChangedGameTime);
        tag.putLong("NextEventGameTime", nextEventGameTime);
        tag.putLong("CombatDeadlineGameTime", combatDeadlineGameTime);
        tag.putLong("EmptySinceGameTime", emptySinceGameTime);
        if (bossId != null) {
            tag.putString("BossId", bossId.toString());
        }
        tag.putInt("BossLevel", bossLevel);
        tag.putInt("PeakParticipants", peakParticipants);
        tag.putBoolean("SettlementSuccess", settlementSuccess);
        CompoundTag damage = new CompoundTag(), time = new CompoundTag();
        contributions.forEach((id, value) -> damage.putDouble(id.toString(), value));
        participation.forEach((id, value) -> time.putInt(id.toString(), value));
        tag.put("Contributions", damage); tag.put("Participation", time);
        return tag;
    }

    public boolean hasEvent() {
        return eventId != null && entrancePos != null && state != State.NONE;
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

    public long createdGameTime() {
        return createdGameTime;
    }

    public long stateChangedGameTime() {
        return stateChangedGameTime;
    }

    public long nextEventGameTime() {
        return nextEventGameTime;
    }

    public long combatDeadlineGameTime() {
        return combatDeadlineGameTime;
    }

    public long emptySinceGameTime() {
        return emptySinceGameTime;
    }

    public Optional<UUID> bossId() {
        return Optional.ofNullable(bossId);
    }

    public int bossLevel() {
        return bossLevel;
    }

    public int peakParticipants() {
        return peakParticipants;
    }

    public void scheduleNext(long gameTime) {
        nextEventGameTime = gameTime;
        setDirty();
    }

    public void createEvent(BlockPos entrance, long gameTime, UUID scope) {
        eventId = scope;
        contributions.clear(); participation.clear(); settlementSuccess = false;
        entrancePos = entrance.immutable();
        state = State.AVAILABLE;
        createdGameTime = gameTime;
        stateChangedGameTime = gameTime;
        combatDeadlineGameTime = 0L;
        emptySinceGameTime = 0L;
        bossId = null;
        bossLevel = 1;
        peakParticipants = 1;
        setDirty();
    }

    public void beginAssembly(long gameTime, int level, int participants) {
        state = State.ASSEMBLING;
        stateChangedGameTime = gameTime;
        bossLevel = Math.max(1, level);
        peakParticipants = Math.max(1, participants);
        setDirty();
    }

    public void beginCombat(long gameTime, long deadline, UUID bossUuid) {
        state = State.ACTIVE;
        stateChangedGameTime = gameTime;
        combatDeadlineGameTime = deadline;
        emptySinceGameTime = 0L;
        bossId = bossUuid;
        setDirty();
    }

    public void updatePeakParticipants(int participants) {
        if (participants > peakParticipants) {
            peakParticipants = participants;
            setDirty();
        }
    }

    public void updateBossId(UUID bossUuid) {
        if (!java.util.Objects.equals(bossId, bossUuid)) {
            bossId = bossUuid;
            setDirty();
        }
    }

    public void setEmptySince(long gameTime) {
        if (emptySinceGameTime != gameTime) {
            emptySinceGameTime = gameTime;
            setDirty();
        }
    }

    public void clearEmptySince() {
        if (emptySinceGameTime != 0L) {
            emptySinceGameTime = 0L;
            setDirty();
        }
    }

    public void clearEvent(long nextGameTime) {
        contributions.clear(); participation.clear(); settlementSuccess = false;
        eventId = null;
        entrancePos = null;
        state = State.NONE;
        createdGameTime = 0L;
        stateChangedGameTime = 0L;
        combatDeadlineGameTime = 0L;
        emptySinceGameTime = 0L;
        bossId = null;
        bossLevel = 1;
        peakParticipants = 1;
        nextEventGameTime = nextGameTime;
        setDirty();
    }

    public void recordDamage(UUID player, double damage) {
        if (state != State.ACTIVE || !Double.isFinite(damage) || damage <= 0) return;
        contributions.merge(player, damage, (a, b) -> Math.min(1.0E15, a + b)); setDirty();
    }
    public void recordParticipation(UUID player) {
        if (state != State.ACTIVE) return;
        participation.merge(player, 1, (a, b) -> Math.min(86_400, a + b)); setDirty();
    }
    public java.util.Set<UUID> participants() {
        var result = new java.util.HashSet<>(contributions.keySet()); result.addAll(participation.keySet()); return result;
    }
    public double contribution(UUID player) { return contributions.getOrDefault(player, 0.0); }
    public int participationSeconds(UUID player) { return participation.getOrDefault(player, 0); }
    public void beginSettlement(boolean success) {
        if (state == State.SETTLING) return;
        state = State.SETTLING; settlementSuccess = success; setDirty();
    }
    public boolean settlementSuccess() { return settlementSuccess; }

    private static UUID readUuid(String value) {
        try {
            return value.isBlank() ? null : UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public enum State {
        NONE,
        AVAILABLE,
        ASSEMBLING,
        ACTIVE,
        SETTLING;

        private static State fromName(String value) {
            try {
                return valueOf(value);
            } catch (IllegalArgumentException ignored) {
                return NONE;
            }
        }
    }
}
