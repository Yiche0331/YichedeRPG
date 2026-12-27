package com.yichede.yichederrpg.dungeon;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class DungeonConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue MAX_MEMBERS, RECONNECT_SECONDS, PREPARED_SLOTS, PREPARATION_SECONDS;
    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        MAX_MEMBERS = b.defineInRange("maxMembers", 32, 1, 128);
        RECONNECT_SECONDS = b.defineInRange("reconnectSeconds", 180, 30, 900);
        PREPARED_SLOTS = b.defineInRange("preparedSlotsPerType", 2, 0, 5);
        PREPARATION_SECONDS = b.defineInRange("preparationTimeoutSeconds", 600, 60, 1800);
        SPEC = b.build();
    }
    private DungeonConfig() {}
}
