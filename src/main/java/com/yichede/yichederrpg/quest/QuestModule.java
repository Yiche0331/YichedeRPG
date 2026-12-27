package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.quest.IQuestAPI;
import com.yichede.yichederrpg.api.quest.QuestTemplate;
import com.yichede.yichederrpg.api.quest.QuestMode;
import com.yichede.yichederrpg.core.EventModule;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;

import java.util.Map;

public class QuestModule extends EventModule {
    
    public static final String MODULE_ID = "quests";
    
    private QuestAPIImpl api;
    
    @Override
    public String getModuleId() {
        return MODULE_ID;
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{"skills", "parties"};
    }

    @Override
    public void onLoad() {
        YiCheDeRPG.LOGGER.info("正在執行 QuestModule.onLoad()...");
        api = new QuestAPIImpl();
        
        // 註冊預設任務類型
        registerDefaultQuestTypes();
        
        // 註冊事件處理器
        registerHandler(new QuestEventHandler(api));
        registerHandler(new TutorialQuestEventHandler());
        registerHandler(new SpiritVeinMainQuestEventHandler());
        
        YiCheDeRPG.LOGGER.info("任務系統載入完成！");
    }
    
    @Override
    public Map<Class<?>, Object> getAPIInstances() {
        return Map.of(IQuestAPI.class, api);
    }

    public IQuestAPI getAPI() {
        return api;
    }
    
    private void registerDefaultQuestTypes() {
        // 註冊任務類型
        Identifier killMobId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "kill_mob");
        Identifier killSpecificId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "kill_specific");
        Identifier collectItemId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "collect_item");
        Identifier compositeCollectId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "composite_collect");
        Identifier exploreId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "explore");
        Identifier dungeonId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "dungeon_complete");
        Identifier killAndSubmitId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "kill_and_submit");
        Identifier universalId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "universal");

        api.registerQuestType(new KillMobQuestType(killMobId));
        api.registerQuestType(new KillSpecificMobQuestType(killSpecificId));
        api.registerQuestType(new CollectItemQuestType(collectItemId));
        api.registerQuestType(new CompositeCollectQuestType(compositeCollectId));
        api.registerQuestType(new ExploreLocationQuestType(exploreId));
        api.registerQuestType(new DungeonCompleteQuestType(dungeonId));
        api.registerQuestType(new KillAndSubmitQuestType(killAndSubmitId));
        api.registerQuestType(new UniversalQuestType(universalId));
        
        // 註冊任務模板
        
        // 1. 擊殺類
        api.addToQuestPool(QuestTemplate.builder(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "hunt_zombie"),
                Component.translatable("quest_template.yichederrpg.zombie_cleanup"),
                killSpecificId.toString())
                .param("entity", "minecraft:zombie")
                .mode(QuestMode.SOLO)
                .weight(100).build());

        api.addToQuestPool(QuestTemplate.builder(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "hunt_skeleton"),
                Component.translatable("quest_template.yichederrpg.skeleton_hunter"),
                killSpecificId.toString())
                .param("entity", "minecraft:skeleton")
                .mode(QuestMode.SOLO)
                .weight(100).build());

        // 2. 採集/提交類 (單一)
        api.addToQuestPool(QuestTemplate.builder(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "collect_bone"),
                Component.translatable("quest_template.yichederrpg.bone_collector"),
                collectItemId.toString())
                .param("item", "minecraft:bone")
                .mode(QuestMode.SOLO)
                .weight(80).build());

        api.addToQuestPool(QuestTemplate.builder(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "collect_wood"),
                Component.translatable("quest_template.yichederrpg.wood_shortage"),
                collectItemId.toString())
                .param("item", "minecraft:oak_log")
                .mode(QuestMode.SOLO)
                .weight(80).build());

        // 3. 複合型採集任務
        api.addToQuestPool(QuestTemplate.builder(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "basic_materials"),
                Component.translatable("quest_template.yichederrpg.basic_building_materials"),
                compositeCollectId.toString())
                .param("item_count", "2")
                .param("item_0", "minecraft:oak_log")
                .param("amount_0", "16")
                .param("item_1", "minecraft:cobblestone")
                .param("amount_1", "16")
                .mode(QuestMode.SOLO)
                .weight(60).build());

        api.addToQuestPool(QuestTemplate.builder(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "survival_kit"),
                Component.translatable("quest_template.yichederrpg.field_survival_supplies"),
                compositeCollectId.toString())
                .param("item_count", "3")
                .param("item_0", "minecraft:apple")
                .param("amount_0", "5")
                .param("item_1", "minecraft:torch")
                .param("amount_1", "10")
                .param("item_2", "minecraft:coal")
                .param("amount_2", "8")
                .mode(QuestMode.SOLO)
                .weight(50).build());

        api.addToQuestPool(QuestTemplate.builder(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "farm_harvest"),
                Component.translatable("quest_template.yichederrpg.harvest_festival"),
                compositeCollectId.toString())
                .param("item_count", "3")
                .param("item_0", "minecraft:wheat")
                .param("amount_0", "20")
                .param("item_1", "minecraft:carrot")
                .param("amount_1", "10")
                .param("item_2", "minecraft:potato")
                .param("amount_2", "10")
                .mode(QuestMode.SOLO)
                .weight(50).build());

        api.addToQuestPool(QuestTemplate.builder(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "herbalist_basic_harvest"),
                Component.translatable("quest_template.yichederrpg.herbalist_basic_harvest"),
                compositeCollectId.toString())
                .param("item_count", "3")
                .param("item_0", "yichederrpg:bloodbud_herb")
                .param("amount_0", "12")
                .param("item_1", "yichederrpg:manadew_flower")
                .param("amount_1", "12")
                .param("item_2", "yichederrpg:windbreath_herb")
                .param("amount_2", "12")
                .mode(QuestMode.SOLO)
                .weight(55).build());

        api.addToQuestPool(QuestTemplate.builder(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "herbalist_spirit_roots"),
                Component.translatable("quest_template.yichederrpg.herbalist_spirit_roots"),
                compositeCollectId.toString())
                .param("item_count", "3")
                .param("item_0", "yichederrpg:spiritroot_herb")
                .param("amount_0", "6")
                .param("item_1", "yichederrpg:frostlotus_flower")
                .param("amount_1", "6")
                .param("item_2", "yichederrpg:embercap_fungus")
                .param("amount_2", "6")
                .mode(QuestMode.SOLO)
                .weight(38).build());

        api.addToQuestPool(QuestTemplate.builder(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "herbalist_rare_balance"),
                Component.translatable("quest_template.yichederrpg.herbalist_rare_balance"),
                compositeCollectId.toString())
                .param("item_count", "4")
                .param("item_0", "yichederrpg:jadeheart_herb")
                .param("amount_0", "4")
                .param("item_1", "yichederrpg:earthmarrow_root")
                .param("amount_1", "4")
                .param("item_2", "yichederrpg:moonshade_leaf")
                .param("amount_2", "4")
                .param("item_3", "yichederrpg:sunflare_blossom")
                .param("amount_3", "4")
                .mode(QuestMode.SOLO)
                .weight(25).build());

        api.addToQuestPool(QuestTemplate.builder(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "herbalist_thunder_soul"),
                Component.translatable("quest_template.yichederrpg.herbalist_thunder_soul"),
                compositeCollectId.toString())
                .param("item_count", "2")
                .param("item_0", "yichederrpg:thundervein_herb")
                .param("amount_0", "3")
                .param("item_1", "yichederrpg:soulbloom_orchid")
                .param("amount_1", "2")
                .mode(QuestMode.SOLO)
                .weight(15).build());

        // 4. 探索與副本
        api.addToQuestPool(QuestTemplate.builder(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "visit_nether"),
                Component.translatable("quest_template.yichederrpg.nether_tour"),
                exploreId.toString())
                .param("dimension", "minecraft:the_nether")
                .mode(QuestMode.SOLO)
                .weight(50).build());

        api.addToQuestPool(QuestTemplate.builder(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "dungeon_plains"),
                Component.translatable("quest_template.yichederrpg.plains_dungeon_master"),
                dungeonId.toString())
                .param("biome", "plains")
                .mode(QuestMode.PARTY)
                .dungeon(true)
                .weight(70).build());
                
        YiCheDeRPG.LOGGER.info("已註冊多樣化任務模板池，包含複合型任務");
    }
}
