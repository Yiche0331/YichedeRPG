package com.yichede.yichederrpg.dungeon;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.yichede.yichederrpg.dungeon.DungeonManager.DungeonType;
import java.util.concurrent.TimeUnit;

/** No player, level, disk-backed config, server or wall-clock waits. */
final class DungeonDemandTest {
    private DungeonDemandTest() {}

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    static void verify() {
        var demand = new DungeonDemand();
        var end = DungeonType.END;
        long minute = TimeUnit.MINUTES.toNanos(1);
        long now = -1L; // System.nanoTime is not an epoch timestamp
        for (var type : DungeonType.values()) {
            check(demand.target(type,false,now,3,5)==3, "empty baseline");
            check(demand.target(type,true,now,3,5)==3, "login alone must not fill cold pools");
        }
        demand.launched(end,now);
        check(demand.target(end,true,now,3,5)==4, "one launch");
        check(demand.target(end,false,now,3,5)==3, "logout");
        check(demand.target(DungeonType.ICE,true,now,3,5)==3, "independent pools");
        demand.launched(end,now+minute);
        check(demand.target(end,true,now+minute,3,5)==5, "second launch");
        demand.launched(end,now+2*minute);
        check(demand.target(end,true,now+30*minute,3,5)==5, "two latest launches retained");
        check(demand.target(end,true,now+31*minute,3,5)==4, "one expires exactly at 30 minutes");
        check(demand.target(end,true,now+32*minute,3,5)==3, "both expire");
        demand.launched(end,now+32*minute);
        demand.launched(end,now+32*minute);
        check(demand.target(end,true,now+32*minute,3,5)==5, "two teams at same time");
        for (int cap=0;cap<=5;cap++) {
            check(demand.target(end,true,now+32*minute,3,cap)==cap, "hard limit/disabled");
            check(demand.target(end,false,now+32*minute,3,cap)==Math.min(3,cap), "offline cap");
        }
        check(demand.idleGrace(false,now), "first empty turn");
        check(!demand.idleGrace(false,now+DungeonDemand.IDLE_GRACE), "no indefinite keepalive");
        check(!demand.idleGrace(true,now+DungeonDemand.IDLE_GRACE), "online");
        check(demand.idleGrace(false,now+DungeonDemand.IDLE_GRACE+1), "new idle window");
        demand.clear();
        check(demand.target(end,true,now+32*minute,3,5)==3, "restart");
        checkConfig();
        System.out.println("PASS: dungeon demand 3/4/5, expiry, isolation, caps, idle grace and config migration");
    }

    private static void checkConfig() {
        var spec = DungeonConfig.SPEC;
        for (int cap=-1;cap<=5;cap++) {
            var data=CommentedConfig.inMemory();
            if (cap>=0) data.set("preparedSlotsPerType",cap);
            spec.correct(data);
            int base=data.getInt("preparedBasePerType");
            int expected=cap==-1 || cap==2 ? 5 : cap;
            check(base==-1 && DungeonConfig.migratedCap(base,data.getInt("preparedSlotsPerType"))==expected,
                    "new or old settings: "+cap);
            data.set("preparedBasePerType",3);
            data.set("preparedSlotsPerType",2);
            spec.correct(data);
            check(DungeonConfig.migratedCap(data.getInt("preparedBasePerType"),
                    data.getInt("preparedSlotsPerType"))==2, "explicit cap of two survives");
        }
    }
}
