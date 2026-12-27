package com.yichede.yichederrpg.hubraid;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.entity.HubRaidGuardEntity;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public class HubRaidSavedData extends SavedData {
    private static final String DATA_NAME = YiCheDeRPG.MOD_ID + "_hub_raid";
    private static final int GUARD_ROLE_COUNT = HubRaidGuardEntity.Role.values().length;

    public static final SavedDataType<HubRaidSavedData> TYPE =
            RpgSavedDataBridge.type(DATA_NAME, HubRaidSavedData::new, HubRaidSavedData::load, HubRaidSavedData::save);

    boolean enabled;
    boolean active;
    boolean warning;
    boolean manualChallengeWindow;
    // An accepted request is saved before asynchronous defense discovery. No timer runs yet.
    String pendingRaidReason = "";
    boolean pendingRaidForced;
    boolean paused;
    boolean forced;
    boolean bossSpawned;
    boolean coreExposed;
    long cooldownUntilTick;
    long penaltyUntilTick;
    long nextRandomCheckTick;
    long warningEndTick;
    long raidEndTick;
    long nextBatchTick;
    long lastRepairTick;
    long lastSyncTick;
    long pauseStartTick;
    long shieldDamageWindowStartTick;
    long coreDamageWindowStartTick;
    long nextEmergencyRepairTick;
    long nextAnchorDamageTick;
    long raidInstanceId;
    int waveIndex;
    int batchesRemaining;
    int shieldHealth;
    int shieldMax;
    int shieldCrack;
    int coreHealth;
    int coreMax;
    int spawnedTotal;
    int killedTotal;
    int shieldUpgradeLevel;
    int shieldDamageWindowTaken;
    int coreDamageWindowTaken;
    int emergencyRepairPulsesRemaining;
    int emergencyRepairUses;
    int medalBarrierRepairUses;
    int anchorDamageBreaks;
    int raidDirection = -1;
    int serviceUnsealProgress;
    int guardDeathsThisRaid;
    int pendingGuardRecruitments;
    final int[] guardDeathsByRoleThisRaid = new int[GUARD_ROLE_COUNT];
    final int[] pendingGuardRecruitmentsByRole = new int[GUARD_ROLE_COUNT];
    final Set<UUID> mirrorEntrants = new LinkedHashSet<>();

    public static HubRaidSavedData get(MinecraftServer server) {
        return RpgSavedDataBridge.overworld(server, TYPE);
    }

    public static HubRaidSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        HubRaidSavedData data = new HubRaidSavedData();
        data.enabled = tag.getBooleanOr("Enabled", false);
        data.active = tag.getBooleanOr("Active", false);
        data.warning = tag.getBooleanOr("Warning", false);
        if (!data.active) {
            data.pendingRaidReason = tag.getStringOr("PendingRaidReason", "");
            data.pendingRaidForced = !data.pendingRaidReason.isEmpty() && tag.getBooleanOr("PendingRaidForced", false);
        }
        data.manualChallengeWindow = tag.getBooleanOr("ManualChallengeWindow", false);
        data.paused = tag.getBooleanOr("Paused", false);
        data.forced = tag.getBooleanOr("Forced", false);
        data.bossSpawned = tag.getBooleanOr("BossSpawned", false);
        data.coreExposed = tag.getBooleanOr("CoreExposed", false);
        data.cooldownUntilTick = tag.getLongOr("CooldownUntilTick", 0L);
        data.penaltyUntilTick = tag.getLongOr("PenaltyUntilTick", 0L);
        data.nextRandomCheckTick = tag.getLongOr("NextRandomCheckTick", 0L);
        data.warningEndTick = tag.getLongOr("WarningEndTick", 0L);
        data.raidEndTick = tag.getLongOr("RaidEndTick", 0L);
        data.nextBatchTick = tag.getLongOr("NextBatchTick", 0L);
        data.lastRepairTick = tag.getLongOr("LastRepairTick", 0L);
        data.lastSyncTick = tag.getLongOr("LastSyncTick", 0L);
        data.pauseStartTick = tag.getLongOr("PauseStartTick", 0L);
        data.shieldDamageWindowStartTick = tag.getLongOr("ShieldDamageWindowStartTick", 0L);
        data.coreDamageWindowStartTick = tag.getLongOr("CoreDamageWindowStartTick", 0L);
        data.nextEmergencyRepairTick = tag.getLongOr("NextEmergencyRepairTick", 0L);
        data.nextAnchorDamageTick = tag.getLongOr("NextAnchorDamageTick", 0L);
        data.raidInstanceId = Math.max(0L, tag.getLongOr("RaidInstanceId", 0L));
        data.waveIndex = Math.max(0, tag.getIntOr("WaveIndex", 0));
        data.batchesRemaining = Math.max(0, tag.getIntOr("BatchesRemaining", 0));
        data.shieldHealth = Math.max(0, tag.getIntOr("ShieldHealth", 0));
        data.shieldMax = Math.max(0, tag.getIntOr("ShieldMax", 0));
        data.shieldCrack = Math.max(0, tag.getIntOr("ShieldCrack", 0));
        data.coreHealth = Math.max(0, tag.getIntOr("CoreHealth", 0));
        data.coreMax = Math.max(0, tag.getIntOr("CoreMax", 0));
        data.spawnedTotal = Math.max(0, tag.getIntOr("SpawnedTotal", 0));
        data.killedTotal = Math.max(0, tag.getIntOr("KilledTotal", 0));
        data.shieldUpgradeLevel = Math.max(0, tag.getIntOr("ShieldUpgradeLevel", 0));
        data.shieldDamageWindowTaken = Math.max(0, tag.getIntOr("ShieldDamageWindowTaken", 0));
        data.coreDamageWindowTaken = Math.max(0, tag.getIntOr("CoreDamageWindowTaken", 0));
        data.emergencyRepairPulsesRemaining = Math.max(0, tag.getIntOr("EmergencyRepairPulsesRemaining", 0));
        data.emergencyRepairUses = Math.max(0, tag.getIntOr("EmergencyRepairUses", 0));
        data.medalBarrierRepairUses = Math.max(0, tag.getIntOr("MedalBarrierRepairUses", 0));
        data.anchorDamageBreaks = Math.max(0, tag.getIntOr("AnchorDamageBreaks", 0));
        data.raidDirection = tag.getIntOr("RaidDirection", -1);
        data.serviceUnsealProgress = Math.max(0, tag.getIntOr("ServiceUnsealProgress", 0));
        data.guardDeathsThisRaid = Math.max(0, tag.getIntOr("GuardDeathsThisRaid", 0));
        data.pendingGuardRecruitments = Math.max(0, tag.getIntOr("PendingGuardRecruitments", 0));
        for (int i = 0; i < GUARD_ROLE_COUNT; i++) {
            data.guardDeathsByRoleThisRaid[i] = Math.max(0, tag.getIntOr("GuardDeathsByRole" + i, 0));
            data.pendingGuardRecruitmentsByRole[i] = Math.max(0, tag.getIntOr("PendingGuardRecruitmentsByRole" + i, 0));
        }
        data.normalizeGuardRecruitmentsFromLegacy();
        ListTag entrants = tag.getListOrEmpty("MirrorEntrants");
        for (int i = 0; i < entrants.size(); i++) {
            String uuid = entrants.getCompoundOrEmpty(i).getStringOr("Uuid", "");
            try {
                if (!uuid.isBlank()) {
                    data.mirrorEntrants.add(UUID.fromString(uuid));
                }
            } catch (IllegalArgumentException ignored) {
                // Ignore stale malformed player ids from older test data.
            }
        }
        return data;
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putBoolean("Enabled", enabled);
        tag.putBoolean("Active", active);
        tag.putBoolean("Warning", warning);
        if (!active && !pendingRaidReason.isEmpty()) {
            tag.putString("PendingRaidReason", pendingRaidReason);
            tag.putBoolean("PendingRaidForced", pendingRaidForced);
        }
        tag.putBoolean("ManualChallengeWindow", manualChallengeWindow);
        tag.putBoolean("Paused", paused);
        tag.putBoolean("Forced", forced);
        tag.putBoolean("BossSpawned", bossSpawned);
        tag.putBoolean("CoreExposed", coreExposed);
        tag.putLong("CooldownUntilTick", cooldownUntilTick);
        tag.putLong("PenaltyUntilTick", penaltyUntilTick);
        tag.putLong("NextRandomCheckTick", nextRandomCheckTick);
        tag.putLong("WarningEndTick", warningEndTick);
        tag.putLong("RaidEndTick", raidEndTick);
        tag.putLong("NextBatchTick", nextBatchTick);
        tag.putLong("LastRepairTick", lastRepairTick);
        tag.putLong("LastSyncTick", lastSyncTick);
        tag.putLong("PauseStartTick", pauseStartTick);
        tag.putLong("ShieldDamageWindowStartTick", shieldDamageWindowStartTick);
        tag.putLong("CoreDamageWindowStartTick", coreDamageWindowStartTick);
        tag.putLong("NextEmergencyRepairTick", nextEmergencyRepairTick);
        tag.putLong("NextAnchorDamageTick", nextAnchorDamageTick);
        tag.putLong("RaidInstanceId", raidInstanceId);
        tag.putInt("WaveIndex", waveIndex);
        tag.putInt("BatchesRemaining", batchesRemaining);
        tag.putInt("ShieldHealth", shieldHealth);
        tag.putInt("ShieldMax", shieldMax);
        tag.putInt("ShieldCrack", shieldCrack);
        tag.putInt("CoreHealth", coreHealth);
        tag.putInt("CoreMax", coreMax);
        tag.putInt("SpawnedTotal", spawnedTotal);
        tag.putInt("KilledTotal", killedTotal);
        tag.putInt("ShieldUpgradeLevel", shieldUpgradeLevel);
        tag.putInt("ShieldDamageWindowTaken", shieldDamageWindowTaken);
        tag.putInt("CoreDamageWindowTaken", coreDamageWindowTaken);
        tag.putInt("EmergencyRepairPulsesRemaining", emergencyRepairPulsesRemaining);
        tag.putInt("EmergencyRepairUses", emergencyRepairUses);
        tag.putInt("MedalBarrierRepairUses", medalBarrierRepairUses);
        tag.putInt("AnchorDamageBreaks", anchorDamageBreaks);
        tag.putInt("RaidDirection", raidDirection);
        tag.putInt("ServiceUnsealProgress", serviceUnsealProgress);
        tag.putInt("GuardDeathsThisRaid", guardDeathsThisRaid);
        tag.putInt("PendingGuardRecruitments", pendingGuardRecruitments);
        for (int i = 0; i < GUARD_ROLE_COUNT; i++) {
            tag.putInt("GuardDeathsByRole" + i, guardDeathsByRoleThisRaid[i]);
            tag.putInt("PendingGuardRecruitmentsByRole" + i, pendingGuardRecruitmentsByRole[i]);
        }
        ListTag entrants = new ListTag();
        for (UUID uuid : mirrorEntrants) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Uuid", uuid.toString());
            entrants.add(entry);
        }
        tag.put("MirrorEntrants", entrants);
        return tag;
    }

    public boolean penaltyActive(long gameTime) {
        return penaltyUntilTick > gameTime;
    }

    public int effectiveShieldMax() {
        return Math.max(1, shieldMax - shieldCrack);
    }

    public void resetRaidState() {
        pendingRaidReason = "";
        pendingRaidForced = false;
        active = false;
        warning = false;
        manualChallengeWindow = false;
        paused = false;
        forced = false;
        bossSpawned = false;
        coreExposed = false;
        warningEndTick = 0L;
        raidEndTick = 0L;
        nextBatchTick = 0L;
        lastRepairTick = 0L;
        lastSyncTick = 0L;
        pauseStartTick = 0L;
        shieldDamageWindowStartTick = 0L;
        coreDamageWindowStartTick = 0L;
        nextEmergencyRepairTick = 0L;
        nextAnchorDamageTick = 0L;
        waveIndex = 0;
        batchesRemaining = 0;
        shieldHealth = 0;
        shieldMax = 0;
        shieldCrack = 0;
        coreHealth = 0;
        coreMax = 0;
        spawnedTotal = 0;
        killedTotal = 0;
        shieldDamageWindowTaken = 0;
        coreDamageWindowTaken = 0;
        emergencyRepairPulsesRemaining = 0;
        emergencyRepairUses = 0;
        medalBarrierRepairUses = 0;
        anchorDamageBreaks = 0;
        raidDirection = -1;
        resetGuardDeathsThisRaid();
        mirrorEntrants.clear();
    }

    void resetGuardDeathsThisRaid() {
        guardDeathsThisRaid = 0;
        Arrays.fill(guardDeathsByRoleThisRaid, 0);
    }

    void recordGuardDeath(HubRaidGuardEntity.Role role) {
        guardDeathsThisRaid++;
        int index = roleIndex(role);
        guardDeathsByRoleThisRaid[index]++;
    }

    int pendingGuardRecruitmentTotal() {
        int total = 0;
        for (int amount : pendingGuardRecruitmentsByRole) {
            total += Math.max(0, amount);
        }
        return total;
    }

    int pendingGuardRecruitmentFor(HubRaidGuardEntity.Role role) {
        return pendingGuardRecruitmentsByRole[roleIndex(role)];
    }

    boolean hasPendingGuardRecruitment(HubRaidGuardEntity.Role role) {
        return pendingGuardRecruitmentFor(role) > 0;
    }

    void consumePendingGuardRecruitment(HubRaidGuardEntity.Role role) {
        int index = roleIndex(role);
        pendingGuardRecruitmentsByRole[index] = Math.max(0, pendingGuardRecruitmentsByRole[index] - 1);
        refreshPendingGuardRecruitments();
    }

    int openGuardRecruitmentsFromDeaths() {
        int before = pendingGuardRecruitmentTotal();
        for (HubRaidGuardEntity.Role role : HubRaidGuardEntity.Role.values()) {
            int index = role.id();
            if (index < 0 || index >= GUARD_ROLE_COUNT || guardDeathsByRoleThisRaid[index] <= 0) {
                continue;
            }
            pendingGuardRecruitmentsByRole[index] = Math.min(1,
                    pendingGuardRecruitmentsByRole[index] + guardDeathsByRoleThisRaid[index]);
        }
        refreshPendingGuardRecruitments();
        return Math.max(0, pendingGuardRecruitments - before);
    }

    private void refreshPendingGuardRecruitments() {
        pendingGuardRecruitments = Math.min(GUARD_ROLE_COUNT, pendingGuardRecruitmentTotal());
    }

    private void normalizeGuardRecruitmentsFromLegacy() {
        int roleTotal = pendingGuardRecruitmentTotal();
        int legacyTotal = Math.min(GUARD_ROLE_COUNT, Math.max(0, pendingGuardRecruitments));
        if (roleTotal <= 0 && legacyTotal > 0) {
            for (int i = 0; i < legacyTotal && i < pendingGuardRecruitmentsByRole.length; i++) {
                pendingGuardRecruitmentsByRole[i] = 1;
            }
        }
        refreshPendingGuardRecruitments();
    }

    private static int roleIndex(HubRaidGuardEntity.Role role) {
        int index = role == null ? HubRaidGuardEntity.Role.WARRIOR.id() : role.id();
        return Math.max(0, Math.min(GUARD_ROLE_COUNT - 1, index));
    }
}
