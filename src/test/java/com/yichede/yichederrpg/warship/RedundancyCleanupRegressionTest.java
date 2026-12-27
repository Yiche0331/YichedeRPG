package com.yichede.yichederrpg.warship;

import com.mojang.serialization.JsonOps;
import com.yichede.yichederrpg.hubraid.MaintenanceTickGate;
import com.yichede.yichederrpg.job.ClassQuestContainer;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.lifeskill.LifeSkillContainer;
import com.yichede.yichederrpg.lifeskill.LifeSkillModule;
import com.yichede.yichederrpg.lifeskill.LifeSkillType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static com.yichede.yichederrpg.warship.MaintenanceRegressionTest.require;

/** Offline state/codec/listener checks, not world interaction acceptance. */
public final class RedundancyCleanupRegressionTest {
    public static void run() throws Exception {
        var gate = new MaintenanceTickGate();
        for (long tick = 0; tick < 1000; tick++) {
            require(gate.due(tick, 20) == (tick % 20 == 0), "core checks bounded to once per second");
            require(!gate.due(tick, 20), "duplicate tick cannot repeat maintenance");
        }
        require(gate.due(0, 20), "world clock rewind retries immediately");
        require(gate.due(20, 20), "maintenance resumes after rewind");

        for (var stage : PlayerClass.values()) {
            var data = new ClassQuestContainer();
            data.setCurrentClass(stage);
            data.startQuest(stage);
            data.addKill(20);
            data.startTraining("legacy-trial");
            for (int tier = 1; tier <= 3; tier++) data.setStarterSupplyFlow(tier, "ranged");
            var json = ClassQuestContainer.CODEC.codec().encodeStart(JsonOps.INSTANCE, data).getOrThrow();
            var decoded = ClassQuestContainer.CODEC.codec().parse(JsonOps.INSTANCE, json).getOrThrow();
            var clone = new ClassQuestContainer();
            clone.copyFrom(decoded);
            require(clone.getCurrentClass() == stage, "equipment band preserved");
            require(clone.getActiveQuest() == stage && clone.isTrainingActive(), "legacy save fields preserved");
            for (int tier = 1; tier <= 3; tier++) {
                require(clone.hasClaimedStarterSupply(tier), "claimed supply survives codec and clone");
                require(clone.getStarterSupplyFlow(tier).equals("ranged"), "supply flow preserved");
            }
        }
        var life = new LifeSkillContainer();
        for (var type : LifeSkillType.values()) {
            life.addExp(type, 1234.0);
            var json = LifeSkillContainer.CODEC.codec().encodeStart(JsonOps.INSTANCE, life).getOrThrow();
            var restored = LifeSkillContainer.CODEC.codec().parse(JsonOps.INSTANCE, json).getOrThrow();
            require(restored.getLevel(type) == life.getLevel(type), "life skill level round trip");
            require(restored.getExp(type) == life.getExp(type), "life skill XP round trip");
        }
        var module = new LifeSkillModule();
        var field = LifeSkillModule.class.getDeclaredField("eventHandler");
        field.setAccessible(true);
        module.onLoad();
        try {
            var handler = field.get(module);
            require(handler != null, "life skill event registration restored");
            module.onLoad();
            require(handler == field.get(module), "life skill registration is idempotent");
        } finally {
            module.onUnload();
        }
        require(field.get(module) == null, "life skill handler released on unload");
        module.onUnload();
        var registry = Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/core/ModuleManager.java"));
        require(registry.contains("new com.yichede.yichederrpg.lifeskill.LifeSkillModule()"), "module wired at startup");
        var event = Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/job/ClassQuestEventHandler.java"));
        require(event.contains("SpiritVeinMainQuestManager.recordActiveSkillUsed"), "main quest skill hook retained");
        require(!event.contains("onLivingDamagePost") && !event.contains("recordRpgMonsterKill"), "retired combat observers removed");
        for (String path : List.of("models/item/spirit_tempering_table.json", "models/block/spirit_tempering_table.json",
                "textures/block/spirit_tempering_table.png", "textures/block/spirit_tempering_table_crystal.png",
                "textures/item/remaining_surface/spirit_tempering_table.png")) {
            require(!Files.exists(Path.of("build/resources/main/assets/yichederrpg", path)), "retired art not processed: " + path);
        }
        require(com.yichede.yichederrpg.dungeon.DungeonLayoutEquivalenceTest.run() > 0, "all dungeon platform placements match 1.1.188");
    }
}
