package com.yichede.yichederrpg.dungeon;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/** Uses the existing offline registry fixture. No world, server, or client is opened. */
public final class DungeonBoundaryTest {
    private DungeonBoundaryTest() {}

    public static void run() {
        for (var mode : DungeonDifficulty.values()) {
            require(!DungeonAPI.invalidChallenge(0, mode.getId()), "auto level rejected");
            require(!DungeonAPI.invalidChallenge(500, mode.getId()), "maximum level rejected");
            require(DungeonAPI.invalidChallenge(-1, mode.getId()), "negative challenge allowed");
            require(DungeonAPI.invalidChallenge(501, mode.getId()), "above-cap challenge allowed");
        }
        for (String invalid : List.of("", "NORMAL", "normal ", "new_mode")) {
            require(DungeonAPI.invalidChallenge(1, invalid), "unknown difficulty allowed: " + invalid);
        }

        UUID owner = UUID.randomUUID();
        for (String type : List.of("rift", "plains")) {
            for (float progress : new float[]{0.999f, 1.0f, 1.1f}) {
                var info = new DungeonSavedData.InstanceInfo(owner, type, "test:world", 0L, 0, 0, 450, progress, false, true);
                var snapshot = DungeonAPI.Instance.from(info);
                require(snapshot.id().equals(owner) && snapshot.typeId().equals(type)
                        && snapshot.targetLevel() == 450 && snapshot.animalTransportUsed(), "incomplete instance snapshot");
                require(snapshot.riftBossPhase() == ("rift".equals(type) && progress >= 1.0f), "incorrect rift spawn guard");
            }
        }

        var loot = new DungeonLootSavedData();
        var stack = new ItemStack(Items.DIAMOND, 2);
        var drops = new ArrayList<>(List.of(stack));
        loot.replaceLoot(owner, Collections.nCopies(DungeonLootSavedData.MAX_LOOT_SLOTS, new ItemStack(Items.STONE, 64)));
        require(!DungeonLootRouting.store(loot, owner, drops, Function.identity()) && drops.size() == 1
                && drops.getFirst() == stack && stack.getCount() == 2, "full inbox consumed world drops");
        loot.replaceLoot(owner, List.of());
        require(DungeonLootRouting.store(loot, owner, drops, Function.identity()) && drops.isEmpty(), "successful route did not clear drops");
        stack.shrink(1);
        var stored = loot.getLoot(owner);
        require(stored.size() == 1 && stored.getFirst().is(Items.DIAMOND) && stored.getFirst().getCount() == 2,
                "inbox retained mutable source stack");
        System.out.println("PASS: dungeon entry bounds, instance snapshots and full-inbox fallback");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
