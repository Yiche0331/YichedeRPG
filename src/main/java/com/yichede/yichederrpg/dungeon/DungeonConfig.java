package com.yichede.yichederrpg.dungeon;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class DungeonConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue MAX_MEMBERS, RECONNECT_SECONDS, PREPARED_SLOTS, PREPARATION_SECONDS;
    public static final ModConfigSpec.IntValue DISK_WARN_MIB, DISK_PAUSE_MIB;
    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        MAX_MEMBERS = b.defineInRange("maxMembers", 32, 1, 128);
        RECONNECT_SECONDS = b.defineInRange("reconnectSeconds", 180, 30, 900);
        PREPARED_SLOTS = b.defineInRange("preparedSlotsPerType", 2, 0, 5);
        PREPARATION_SECONDS = b.defineInRange("preparationTimeoutSeconds", 600, 60, 1800);
        DISK_WARN_MIB = b.comment("Warn and pause background preparation below this much usable world storage (MiB).")
                .defineInRange("diskWarnMiB", 5120, 0, 1048576);
        DISK_PAUSE_MIB = b.comment("Also stop new dungeon admissions below this floor (MiB). Active sessions are not evicted.")
                .defineInRange("diskPauseMiB", 1024, 0, 1048576);
        SPEC = b.build();
    }
    private DungeonConfig() {}
}
