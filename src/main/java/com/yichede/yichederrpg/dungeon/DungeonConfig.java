package com.yichede.yichederrpg.dungeon;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class DungeonConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue MAX_MEMBERS, RECONNECT_SECONDS, PREPARED_SLOTS, PREPARATION_SECONDS;
    public static final ModConfigSpec.IntValue PREPARED_BASE;
    public static final ModConfigSpec.IntValue DISK_WARN_MIB, DISK_PAUSE_MIB;
    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        MAX_MEMBERS = b.defineInRange("maxMembers", 32, 1, 128);
        RECONNECT_SECONDS = b.defineInRange("reconnectSeconds", 180, 30, 900);
        PREPARED_SLOTS = b.comment("Maximum prepared sites per type (0 disables preparation).")
                .defineInRange("preparedSlotsPerType", 5, 0, 5);
        PREPARED_BASE = b.comment("Sites per type at startup and when idle. -1 initializes the new 3/5 defaults once.",
                        "While online each of the last two successful launches in 30 minutes adds one, up to the maximum.")
                .defineInRange("preparedBasePerType", -1, -1, 5);
        PREPARATION_SECONDS = b.defineInRange("preparationTimeoutSeconds", 600, 60, 1800);
        DISK_WARN_MIB = b.comment("Warn and pause background preparation below this much usable world storage (MiB).")
                .defineInRange("diskWarnMiB", 5120, 0, 1048576);
        DISK_PAUSE_MIB = b.comment("Also stop new dungeon admissions below this floor (MiB). Active sessions are not evicted.")
                .defineInRange("diskPauseMiB", 1024, 0, 1048576);
        SPEC = b.build();
    }
    // An absent base is the migration marker. A cap of 2 set after migration is intentional.
    static int migratedCap(int base, int cap) {
        return base == -1 && cap == 2 ? 5 : cap;
    }

    static void initializePool() {
        if (PREPARED_BASE.get() != -1) return;
        PREPARED_SLOTS.set(migratedCap(PREPARED_BASE.get(), PREPARED_SLOTS.get()));
        PREPARED_BASE.set(3);
        SPEC.save();
    }

    static int preparedBase() {
        int value = PREPARED_BASE.get();
        return value < 0 ? 3 : value;
    }

    private DungeonConfig() {}
}
