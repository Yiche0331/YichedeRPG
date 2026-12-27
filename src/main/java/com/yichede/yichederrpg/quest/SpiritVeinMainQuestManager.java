package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.api.quest.Quest;
import com.yichede.yichederrpg.api.quest.QuestDifficulty;
import com.yichede.yichederrpg.api.quest.QuestMode;
import com.yichede.yichederrpg.api.quest.QuestReward;
import com.yichede.yichederrpg.experience.ExperienceBalance;
import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.job.AdvancementStage;
import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.network.packet.quest.SyncQuestsPacket;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.spiritpool.HubSpiritPoolSavedData;
import com.yichede.yichederrpg.spiritvein.SpiritVein;
import com.yichede.yichederrpg.spiritvein.SpiritVeinSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class SpiritVeinMainQuestManager {
    private static final String MAIN_TYPE = "yichederrpg:spirit_mainline";
    private static final String TAG_STARTED = "yichederrpg:spirit_main_started";
    private static final String TAG_DONE = "yichederrpg:spirit_main_done";
    private static final String TAG_STEP = "yichederrpg:spirit_main_step";
    private static final String TAG_COMPASS_GIVEN = "yichederrpg:spirit_main_compass_given";
    private static final String TAG_RECORD_BOOK_GIVEN = "yichederrpg:spirit_main_record_book_given";
    private static final String TAG_CURRENT_VEIN = "yichederrpg:spirit_main_current_vein";
    private static final String TAG_VISITED_VEINS = "yichederrpg:spirit_main_visited_veins";
    private static final String TAG_POLLUTION_KILLS = "yichederrpg:spirit_main_pollution_kills";
    private static final String TAG_STABILIZE_ACTIONS = "yichederrpg:spirit_main_stabilize_actions";
    private static final String TAG_POOL_BASELINE = "yichederrpg:spirit_main_pool_baseline";
    private static final String TAG_CHAPTER2_VISITED_VEINS = "yichederrpg:spirit_main_chapter2_visited_veins";
    private static final String TAG_CHAPTER2_STABILIZE_ACTIONS = "yichederrpg:spirit_main_chapter2_stabilize_actions";
    private static final String TAG_CHAPTER2_RECONNECTED_VEINS = "yichederrpg:spirit_main_chapter2_reconnected_veins";
    private static final String TAG_CHAPTER2_RECORD_BOOK_REVIEWED = "yichederrpg:spirit_main_chapter2_record_book_reviewed";
    private static final String TAG_CHAPTER2_STABILIZER_TUNINGS = "yichederrpg:spirit_main_chapter2_stabilizer_tunings";
    private static final String TAG_CHAPTER2_SKILL_CASTS = "yichederrpg:spirit_main_chapter2_skill_casts";
    private static final String TAG_CHAPTER3_GUIDING_NODES = "yichederrpg:spirit_main_chapter3_guiding_nodes";
    private static final String TAG_CHAPTER3_RIFT_GUARDIAN_DEFEATED = "yichederrpg:spirit_main_chapter3_rift_guardian_defeated";
    private static final String TAG_CHAPTER4_DUNGEON_DOMAINS = "yichederrpg:spirit_main_chapter4_dungeon_domains";
    private static final String TAG_CHAPTER4_PILL_USED = "yichederrpg:spirit_main_chapter4_pill_used";
    private static final String TAG_CHAPTER4_RIFT_GUARDIAN_DEFEATED = "yichederrpg:spirit_main_chapter4_rift_guardian_defeated";
    private static final String TAG_CHAPTER4_FIVE_DOMAIN_GUARDIAN_DEFEATED = "yichederrpg:spirit_main_chapter4_five_domain_guardian_defeated";

    private static final int STEP_FIRST_VEIN = 0;
    private static final int STEP_GATHER_STONE = 1;
    private static final int STEP_CLEAR_BREATH = 2;
    private static final int STEP_THREE_VILLAGES = 3;
    private static final int STEP_RECOVERY = 4;
    private static final int STEP_SPIRIT_POOL = 5;
    private static final int STEP_NEST_SOURCE = 6;
    private static final int STEP_RECHECK_VEINS = 7;
    private static final int STEP_RIFT_ECHO = 8;
    private static final int STEP_STABLE_NODES = 9;
    private static final int STEP_POOL_EXPANSION = 10;
    private static final int STEP_CLASS_TRIAL = 11;
    private static final int STEP_DEEP_NEST = 12;
    private static final int STEP_NETWORK_RECONNECT = 13;
    private static final int STEP_RIFT_TRACE_MATERIALS = 14;
    private static final int STEP_CHAIN_NESTS = 15;
    private static final int STEP_POOL_ATTUNEMENT = 16;
    private static final int STEP_FIRST_JOB_TRIAL = 17;
    private static final int STEP_RIFT_GUARDIAN = 18;
    private static final int STEP_FIVE_DOMAIN_EVENTS = 19;
    private static final int STEP_FIVE_DOMAIN_PILL_READY = 20;
    private static final int STEP_FIRST_JOB_RESONANCE = 21;
    private static final int STEP_DOMAIN_GUARDIAN = 22;
    private static final int STEP_STABLE_NETWORK_REPORT = 23;
    private static final int STABILIZE_TARGET = 3;
    private static final int VISIT_TARGET = 3;
    private static final int POOL_LIQUID_TARGET = 1_200;
    private static final int CHAPTER2_VISIT_TARGET = 3;
    private static final int CHAPTER2_STABILIZE_TARGET = 2;
    private static final int CHAPTER2_STABILIZER_TUNING_TARGET = 1;
    private static final int CHAPTER2_SKILL_CAST_TARGET = 3;
    private static final int NETWORK_RECONNECT_TARGET = 3;
    private static final int RIFT_TRACE_MATERIAL_TARGET = 4;
    private static final int CHAPTER3_GUIDING_NODE_TARGET = 3;
    private static final int CHAPTER4_DUNGEON_DOMAIN_TARGET = 5;
    private static final double RECOVERY_REQUIRED_RATIO = 0.75D;

    private static final List<MainStep> STEPS = List.of(
            new MainStep("spirit_main_01_first_vein", "主線：初聞靈脈",
                    "前往主世界村莊，找到可視化的靈脈節點或靈脈守望者。", 1),
            new MainStep("spirit_main_02_gather_platform", "主線：立台引靈",
                    "放置引靈台並凝聚任意一顆靈石。取得後再與靈脈守望者確認。", 1),
            new MainStep("spirit_main_03_polluted_breath", "主線：脈息混濁",
                    "在目前靈脈節點使用草木精華或靈氣精華，穩定混濁脈息。", STABILIZE_TARGET),
            new MainStep("spirit_main_04_three_villages", "主線：三村巡脈",
                    "探索不同村莊，向三處靈脈守望者確認靈脈狀態。", VISIT_TARGET),
            new MainStep("spirit_main_05_recovery", "主線：枯竭與復甦",
                    "確認任一已發現靈脈恢復到 75% 以上。過度開採時需等待恢復。", 1),
            new MainStep("spirit_main_06_spirit_pool", "主線：聚靈歸池",
                    "回到 RPG 大廳，向聚靈池投入靈石，累積至少 1200 靈液。", POOL_LIQUID_TARGET),
            new MainStep("spirit_main_07_source", "主線：靈脈異動的源頭",
                    "完成一次巢穴事件，清除干擾主世界靈脈的源頭。", 1)
    );

    private static final List<MainStep> CHAPTER_TWO_STEPS = List.of(
            new MainStep("spirit_main_08_recheck", "第二章：污染回潮",
                    "回到三處靈脈，確認污染是否重新滲出。", CHAPTER2_VISIT_TARGET),
            new MainStep("spirit_main_09_rift_echo", "第二章：靈脈判讀",
                    "開啟靈脈記錄冊，判讀回訪後的靈脈紀錄。", 1),
            new MainStep("spirit_main_10_stable_nodes", "第二章：穩固節點",
                    "再次穩定兩處靈脈節點，讓巡守者能重新連上防線。", CHAPTER2_STABILIZE_TARGET),
            new MainStep("spirit_main_11_pool_expansion", "第二章：調律器試運轉",
                    "在靈脈附近佈署靈脈調律器，讓它完成 1 次調律脈衝。", CHAPTER2_STABILIZER_TUNING_TARGET),
            new MainStep("spirit_main_12_class_trial", "第二章：進階確認",
                    "完成任一進階任務，達到見習冒險者以上階級。獎勵的武器類型技能殘頁包會依使用時手上的武器發出對應殘頁；空手或未符合武器時會給通用殘頁。", 1),
            new MainStep("spirit_main_13_deep_nest", "第二章：戰技校準",
                    "施放任一主動技能 3 次，確認進階力量能承受裂隙干擾。", CHAPTER2_SKILL_CAST_TARGET),
            new MainStep("spirit_main_14_network_reconnect", "第二章：靈脈重連",
                    "向三處靈脈巡守者回報，完成主城與村落靈脈網路的重連。", NETWORK_RECONNECT_TARGET)
    );

    private static final List<MainStep> CHAPTER_THREE_STEPS = List.of(
            new MainStep("spirit_main_15_rift_trace_materials", "第三章：裂隙定位",
                    "提交 2 個裂隙武器碎片與 2 個裂隙飾品碎片，用來校準污染核心的座標。", RIFT_TRACE_MATERIAL_TARGET),
            new MainStep("spirit_main_16_chain_nests", "第三章：導引陣列",
                    "放置 3 個導引陣、導引中繼陣或引靈樁，建立封印座標的導引線。", CHAPTER3_GUIDING_NODE_TARGET),
            new MainStep("spirit_main_17_pool_attunement", "第三章：靈鍛修復",
                    "向靈脈引路人領取損壞的巡脈短劍，用靈鍛砧修復後交還。", 1),
            new MainStep("spirit_main_18_first_job_trial", "第三章：冒險者試煉",
                    "成為冒險者，讓修行力量足以承受核心裂隙的反噬。", 1),
            new MainStep("spirit_main_19_rift_guardian", "第三章：裂隙守衛",
                    "進入裂隙秘境並擊退裂隙守衛，取得封印核心的最後依據。", 1)
    );

    private static final List<MainStep> CHAPTER_FOUR_STEPS = List.of(
            new MainStep("spirit_main_20_five_domain_events", "第四章：五域共鳴",
                    "完成平原、沙漠、冰原、下界、裂隙各一個副本特殊事件，收集五域共鳴。",
                    CHAPTER4_DUNGEON_DOMAIN_TARGET,
                    MainObjective.of(ObjectiveType.COMPLETE_DUNGEON_EVENT_DOMAINS),
                    List.of(
                            QuestReward.item(new ItemStack(ModItems.HEAVENLY_SPIRIT_STONE.get(), 1)),
                            QuestReward.item(new ItemStack(ModItems.ALCHEMY_FORMULA_FRAGMENT.get(), 3)),
                            QuestReward.experience(1_700))),
            new MainStep("spirit_main_21_five_domain_pool", "第四章：戰前丹藥整備",
                    "服用任一丹藥，確認五域共鳴後的戰鬥補給節奏。",
                    1,
                    MainObjective.legacy(),
                    List.of(
                            QuestReward.item(new ItemStack(ModItems.PEAK_SPIRIT_STONE.get(), 2)),
                            QuestReward.item(new ItemStack(ModItems.CLASS_SKILL_PAGE_PACK.get(), 1)),
                            QuestReward.experience(1_900))),
            new MainStep("spirit_main_22_five_domain_cores", "第四章：五域核心",
                    "收集草原核心、雪地核心、沙漠核心、地獄核心、終界核心各 1 個。回報時只檢查持有，不會消耗核心。",
                    5,
                    MainObjective.of(ObjectiveType.HAS_FIVE_DOMAIN_CORES),
                    List.of(
                            QuestReward.item(new ItemStack(ModItems.FIVE_DOMAIN_ALTAR.get(), 5)),
                            QuestReward.item(new ItemStack(ModItems.SKILL_UPGRADE_POTION.get(), 4)),
                            QuestReward.item(new ItemStack(ModItems.ENHANCEMENT_TICKET.get(), 6)),
                            QuestReward.experience(2_100))),
            new MainStep("spirit_main_23_five_domain_guardian", "第四章：五域守衛",
                    "將 5 座五域祭壇排成 X 形，每座祭壇嵌入 1 種不同核心，進入開啟的五域通道並擊敗五域守衛。",
                    1,
                    MainObjective.of(ObjectiveType.DEFEAT_FIVE_DOMAIN_GUARDIAN),
                    List.of(
                            QuestReward.item(new ItemStack(ModItems.RIFT_UNIDENTIFIED_ACCESSORY_BOX.get(), 1)),
                            QuestReward.item(new ItemStack(ModItems.RIFT_WEAPON_FRAGMENT.get(), 4)),
                            QuestReward.item(new ItemStack(ModItems.RIFT_ACCESSORY_FRAGMENT.get(), 4)),
                            QuestReward.experience(2_400))),
            new MainStep("spirit_main_24_stable_network_report", "第四章：五域靈脈完成",
                    "回報引導員，完成五域靈脈的初步穩定。",
                    1,
                    MainObjective.of(ObjectiveType.REPORT_GUIDE),
                    List.of(
                            QuestReward.item(new ItemStack(ModItems.SPIRIT_GUIDING_ARRAY.get(), 1)),
                            QuestReward.item(new ItemStack(ModItems.HEAVENLY_SPIRIT_STONE.get(), 2)),
                            QuestReward.experience(2_600)))
    );

    private static final List<MainStep> ALL_STEPS = allSteps();

    private static List<MainStep> allSteps() {
        List<MainStep> steps = new ArrayList<>(STEPS.size() + CHAPTER_TWO_STEPS.size() + CHAPTER_THREE_STEPS.size() + CHAPTER_FOUR_STEPS.size());
        steps.addAll(STEPS);
        steps.addAll(CHAPTER_TWO_STEPS);
        steps.addAll(CHAPTER_THREE_STEPS);
        steps.addAll(CHAPTER_FOUR_STEPS);
        return List.copyOf(steps);
    }

    private SpiritVeinMainQuestManager() {
    }

    public static boolean isMainQuest(Quest quest) {
        return quest != null && ("true".equals(quest.params().get("spirit_mainline")) || quest.id().startsWith("spirit_main_"));
    }

    public static boolean shouldShowGuideAvailable(ServerPlayer player) {
        return !isStarted(player) && !isDone(player);
    }

    public static boolean shouldShowGuideTurnIn(ServerPlayer player) {
        if (isDone(player)) {
            return false;
        }
        int step = currentStep(player);
        MainStep stepDefinition = stepDefinition(step);
        if (stepDefinition != null && stepDefinition.dataDriven()) {
            return dataDrivenProgress(player, stepDefinition) >= stepDefinition.targetAmount();
        }
        if (step == STEP_SPIRIT_POOL && poolProgress(player) >= POOL_LIQUID_TARGET) {
            return true;
        }
        if (step == STEP_RIFT_TRACE_MATERIALS && riftTraceMaterialProgress(player) >= RIFT_TRACE_MATERIAL_TARGET) {
            return true;
        }
        if (step == STEP_POOL_ATTUNEMENT) {
            return hasRepairedRepairCommissionItem(player);
        }
        if (step == STEP_CLASS_TRIAL && hasAnyAdvancementStage(player)) {
            return true;
        }
        if (step == STEP_FIRST_JOB_TRIAL && hasFirstAdvancementTier(player)) {
            return true;
        }
        if (step == STEP_NEST_SOURCE
                || step == STEP_RIFT_ECHO
                || step == STEP_POOL_EXPANSION
                || step == STEP_DEEP_NEST
                || step == STEP_CHAIN_NESTS
                || step == STEP_RIFT_GUARDIAN
                || step == STEP_FIVE_DOMAIN_PILL_READY) {
            return activeMainQuest(player)
                    .map(quest -> quest.completed() && !quest.rewardClaimed())
                    .orElse(false);
        }
        return false;
    }

    public static boolean shouldShowGuideInProgress(ServerPlayer player) {
        return isStarted(player)
                && !isDone(player)
                && !shouldShowGuideTurnIn(player)
                && isGuideStep(currentStep(player));
    }

    public static boolean shouldShowWardenAvailable(ServerPlayer player) {
        return !isStarted(player) && !isDone(player);
    }

    public static boolean shouldShowWardenTurnIn(ServerPlayer player, Villager villager) {
        if (!isStarted(player) || isDone(player)) {
            return false;
        }
        int step = currentStep(player);
        return switch (step) {
            case STEP_FIRST_VEIN -> true;
            case STEP_GATHER_STONE -> hasAnySpiritStone(player);
            case STEP_CLEAR_BREATH -> stabilizeProgress(player) >= STABILIZE_TARGET;
            case STEP_THREE_VILLAGES -> resolveVein(player, villager)
                    .map(vein -> !visitedVeinIds(player).contains(vein.id()))
                    .orElse(false);
            case STEP_RECOVERY -> resolveVein(player, villager)
                    .map(vein -> vein.auraRatio() >= RECOVERY_REQUIRED_RATIO)
                    .orElse(false);
            case STEP_RECHECK_VEINS -> resolveVein(player, villager)
                    .map(vein -> !chapter2VisitedVeinIds(player).contains(vein.id()))
                    .orElse(false);
            case STEP_STABLE_NODES -> chapter2StabilizeProgress(player) >= CHAPTER2_STABILIZE_TARGET;
            case STEP_NETWORK_RECONNECT -> resolveVein(player, villager)
                    .map(vein -> !reconnectedVeinIds(player).contains(vein.id()))
                    .orElse(false);
            default -> false;
        };
    }

    public static boolean shouldShowWardenInProgress(ServerPlayer player) {
        return isStarted(player)
                && !isDone(player)
                && isWardenStep(currentStep(player));
    }

    private static boolean isGuideStep(int step) {
        return !isWardenStep(step);
    }

    private static boolean isWardenStep(int step) {
        return switch (step) {
            case STEP_FIRST_VEIN,
                    STEP_GATHER_STONE,
                    STEP_CLEAR_BREATH,
                    STEP_THREE_VILLAGES,
                    STEP_RECOVERY,
                    STEP_RECHECK_VEINS,
                    STEP_STABLE_NODES,
                    STEP_NETWORK_RECONNECT -> true;
            default -> false;
        };
    }

    public static void handleGuideInteract(ServerPlayer player) {
        if (isDone(player)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("靈脈巡查已告一段落。之後若有新的異動，我會再通知你。")
                    .withStyle(ChatFormatting.AQUA), false);
            return;
        }

        ensureStarted(player, true);
        int step = currentStep(player);
        MainStep stepDefinition = stepDefinition(step);
        if (stepDefinition != null && stepDefinition.dataDriven()) {
            handleDataDrivenGuideInteract(player, stepDefinition);
            return;
        }
        if (step == STEP_RIFT_TRACE_MATERIALS) {
            int progress = riftTraceMaterialProgress(player);
            updateCurrentQuestProgress(player, progress);
            if (progress >= RIFT_TRACE_MATERIAL_TARGET) {
                consumeRiftTraceMaterials(player);
                completeCurrentStep(player);
            } else {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("裂隙定位材料 " + progress + " / " + RIFT_TRACE_MATERIAL_TARGET
                        + "。需要 2 個裂隙武器碎片與 2 個裂隙飾品碎片。").withStyle(ChatFormatting.GRAY), false);
            }
            return;
        }

        if (step == STEP_POOL_ATTUNEMENT) {
            int progress = repairCommissionProgress(player);
            updateCurrentQuestProgress(player, progress);
            if (progress >= 1) {
                consumeRepairedRepairCommissionItem(player);
                completeCurrentStep(player);
            } else {
                boolean issued = giveRepairCommissionItemIfNeeded(player);
                var message = issued
                        ? Component.literal("這把巡脈短劍快撐不住了。把它放進靈鍛砧，用靈石或靈液供能修復，再拿回來。")
                        : Component.literal("請把損壞的巡脈短劍放進靈鍛砧修復。修好後再交還給我。");
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, message.withStyle(ChatFormatting.GRAY), false);
            }
            return;
        }

        if (step == STEP_SPIRIT_POOL) {
            int target = POOL_LIQUID_TARGET;
            int progress = poolProgress(player);
            updateCurrentQuestProgress(player, progress);
            if (progress >= target) {
                completeCurrentStep(player);
            } else {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("聚靈池進度 " + progress + " / " + target + "。投入更多靈石後，這裡會自動感應進度。")
                        .withStyle(ChatFormatting.GRAY), false);
            }
            return;
        }

        if (step == STEP_CLASS_TRIAL || step == STEP_FIRST_JOB_TRIAL) {
            boolean ready = step == STEP_FIRST_JOB_TRIAL ? hasFirstAdvancementTier(player) : hasAnyAdvancementStage(player);
            if (ready) {
                completeCurrentStep(player);
            } else {
                String message = step == STEP_FIRST_JOB_TRIAL
                        ? "先成為冒險者，再回來承接核心裂隙的封印任務。"
                        : "先完成任一進階任務，達到見習冒險者以上階級後再回來。";
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal(message)
                        .withStyle(ChatFormatting.GRAY), false);
            }
            return;
        }

        if (step == STEP_NEST_SOURCE
                || step == STEP_RIFT_ECHO
                || step == STEP_POOL_EXPANSION
                || step == STEP_DEEP_NEST
                || step == STEP_CHAIN_NESTS
                || step == STEP_RIFT_GUARDIAN
                || step == STEP_FIVE_DOMAIN_PILL_READY) {
            if (activeMainQuest(player).map(quest -> quest.completed() && !quest.rewardClaimed()).orElse(false)) {
                completeCurrentStep(player);
            } else {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal(guideReminderForSourceStep(step))
                        .withStyle(ChatFormatting.LIGHT_PURPLE), false);
            }
            return;
        }

        remindCurrentStep(player);
    }

    private static String guideReminderForSourceStep(int step) {
        return switch (step) {
            case STEP_RIFT_ECHO -> "請使用靈脈記錄冊判讀回訪紀錄，完成後再回來回報。";
            case STEP_POOL_EXPANSION -> "請在靈脈附近佈署靈脈調律器，放入靈石粉並讓它完成 1 次調律。";
            case STEP_DEEP_NEST -> "請施放任一主動技能 3 次，完成戰技校準後再回報。";
            case STEP_CHAIN_NESTS -> "請放置 3 個導引陣、導引中繼陣或引靈樁，建立封印導引線。";
            case STEP_RIFT_GUARDIAN -> "進入裂隙秘境並擊退裂隙守衛後，再回來回報封印結果。";
            case STEP_FIVE_DOMAIN_PILL_READY -> "請服用任一丹藥，確認戰前補給後再回報。";
            default -> "異動源頭在怪物巢穴事件裡。完成巢穴後，主線進度會自動記錄。";
        };
    }

    public static void handleWardenInteract(ServerPlayer player, Villager villager) {
        Optional<SpiritVein> veinOptional = resolveVein(player, villager);
        if (veinOptional.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("這位守望者暫時感應不到對應的靈脈。靠近靈脈節點再試一次。")
                    .withStyle(ChatFormatting.RED), false);
            return;
        }

        SpiritVein vein = veinOptional.get();
        ensureStarted(player, true);
        rememberCurrentVein(player, vein);

        int step = currentStep(player);
        if (step == STEP_FIRST_VEIN) {
            addVisitedVein(player, vein.id());
            completeCurrentStep(player);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("守望者交給你一座引靈台。找個靠近村莊靈脈的位置放下，就能凝聚靈石。")
                    .withStyle(ChatFormatting.AQUA), false);
        } else if (step == STEP_GATHER_STONE) {
            if (hasAnySpiritStone(player)) {
                completeCurrentStep(player);
            } else {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("先用引靈台凝聚任意靈石。輸出滿了記得取出。")
                        .withStyle(ChatFormatting.GRAY), false);
            }
        } else if (step == STEP_CLEAR_BREATH) {
            int progress = stabilizeProgress(player);
            updateCurrentQuestProgress(player, progress);
            if (progress >= STABILIZE_TARGET) {
                completeCurrentStep(player);
            } else {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("已穩定脈息 " + progress + " / " + STABILIZE_TARGET
                        + "，請在靈脈節點使用草木精華或靈氣精華。").withStyle(ChatFormatting.GRAY), false);
            }
        } else if (step == STEP_THREE_VILLAGES) {
            addVisitedVein(player, vein.id());
            int visited = visitedVeinCount(player);
            updateCurrentQuestProgress(player, visited);
            if (visited >= VISIT_TARGET) {
                completeCurrentStep(player);
            } else {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("已確認 " + visited + " / " + VISIT_TARGET
                        + " 處靈脈。繼續探索其他村莊。").withStyle(ChatFormatting.AQUA), false);
            }
        } else if (step == STEP_RECOVERY) {
            SpiritVeinSavedData.get(player.level()).recoverAll(player.level());
            if (vein.auraRatio() >= RECOVERY_REQUIRED_RATIO) {
                completeCurrentStep(player);
            } else {
                int percent = (int) Math.round(vein.auraRatio() * 100.0D);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("這條靈脈尚未恢復，目前 " + percent
                        + "%。暫停開採、等待恢復後再確認。").withStyle(ChatFormatting.YELLOW), false);
            }
        } else if (step == STEP_RECHECK_VEINS) {
            addChapter2VisitedVein(player, vein.id());
            int visited = chapter2VisitedVeinCount(player);
            updateCurrentQuestProgress(player, visited);
            if (visited >= CHAPTER2_VISIT_TARGET) {
                completeCurrentStep(player);
            } else {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("已回訪 " + visited + " / " + CHAPTER2_VISIT_TARGET
                        + " 處靈脈。再確認其他巡守者的情況。").withStyle(ChatFormatting.AQUA), false);
            }
        } else if (step == STEP_STABLE_NODES) {
            int progress = chapter2StabilizeProgress(player);
            updateCurrentQuestProgress(player, progress);
            if (progress >= CHAPTER2_STABILIZE_TARGET) {
                completeCurrentStep(player);
            } else {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("已穩固節點 " + progress + " / " + CHAPTER2_STABILIZE_TARGET
                        + "。繼續在靈脈節點使用穩定材料。").withStyle(ChatFormatting.GRAY), false);
            }
        } else if (step == STEP_NETWORK_RECONNECT) {
            addReconnectedVein(player, vein.id());
            int reconnected = reconnectedVeinCount(player);
            updateCurrentQuestProgress(player, reconnected);
            if (reconnected >= NETWORK_RECONNECT_TARGET) {
                completeCurrentStep(player);
            } else {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("已重連 " + reconnected + " / " + NETWORK_RECONNECT_TARGET
                        + " 處靈脈。繼續向其他巡守者回報。").withStyle(ChatFormatting.AQUA), false);
            }
        } else {
            remindCurrentStep(player);
        }
    }

    public static void recordNodeInspected(ServerPlayer player, SpiritVein vein) {
        if (isDone(player)) {
            return;
        }
        ensureStarted(player, true);
        rememberCurrentVein(player, vein);
        recordKnownVein(player, vein);
        if (currentStep(player) == STEP_FIRST_VEIN) {
            addVisitedVein(player, vein.id());
            completeCurrentStep(player);
        }
    }

    public static void recordCompassUsed(ServerPlayer player) {
        if (!isDone(player)) {
            ensureStarted(player, false);
        }
    }

    public static void recordRecordBookReviewed(ServerPlayer player, int knownVeinCount) {
        if (!isStarted(player) || isDone(player) || currentStep(player) != STEP_RIFT_ECHO) {
            return;
        }
        player.getPersistentData().putInt(TAG_CHAPTER2_RECORD_BOOK_REVIEWED, Math.max(1, knownVeinCount));
        updateCurrentQuestProgress(player, 1);
    }

    public static void recordStabilizerTuned(ServerPlayer player) {
        if (!isStarted(player) || isDone(player) || currentStep(player) != STEP_POOL_EXPANSION) {
            return;
        }
        CompoundTag tag = player.getPersistentData();
        int progress = Math.min(CHAPTER2_STABILIZER_TUNING_TARGET,
                tag.getIntOr(TAG_CHAPTER2_STABILIZER_TUNINGS, 0) + 1);
        tag.putInt(TAG_CHAPTER2_STABILIZER_TUNINGS, progress);
        updateCurrentQuestProgress(player, progress);
    }

    public static void recordActiveSkillUsed(ServerPlayer player) {
        if (!isStarted(player) || isDone(player) || currentStep(player) != STEP_DEEP_NEST) {
            return;
        }
        CompoundTag tag = player.getPersistentData();
        int progress = Math.min(CHAPTER2_SKILL_CAST_TARGET, tag.getIntOr(TAG_CHAPTER2_SKILL_CASTS, 0) + 1);
        tag.putInt(TAG_CHAPTER2_SKILL_CASTS, progress);
        updateCurrentQuestProgress(player, progress);
    }

    public static void recordGuidingNodePlaced(ServerPlayer player) {
        if (!isStarted(player) || isDone(player) || currentStep(player) != STEP_CHAIN_NESTS) {
            return;
        }
        CompoundTag tag = player.getPersistentData();
        int progress = Math.min(CHAPTER3_GUIDING_NODE_TARGET, tag.getIntOr(TAG_CHAPTER3_GUIDING_NODES, 0) + 1);
        tag.putInt(TAG_CHAPTER3_GUIDING_NODES, progress);
        updateCurrentQuestProgress(player, progress);
    }

    public static void recordRepairCommissionRepaired(ServerPlayer player) {
        if (!isStarted(player) || isDone(player) || currentStep(player) != STEP_POOL_ATTUNEMENT) {
            return;
        }
        updateCurrentQuestProgress(player, 1);
    }

    public static void recordAlchemyPillUsed(ServerPlayer player) {
        if (!isStarted(player) || isDone(player) || currentStep(player) != STEP_FIVE_DOMAIN_PILL_READY) {
            return;
        }
        player.getPersistentData().putInt(TAG_CHAPTER4_PILL_USED, 1);
        updateCurrentQuestProgress(player, 1);
    }

    public static void recordMonsterKill(ServerPlayer player, LivingEntity killed) {
        // 靈脈主線的修復步驟改為穩定節點，不再依賴擊殺怪物推進。
    }

    public static void recordVeinStabilized(ServerPlayer player, SpiritVein vein) {
        if (isDone(player)) {
            return;
        }
        ensureStarted(player, true);
        rememberCurrentVein(player, vein);
        recordKnownVein(player, vein);
        int step = currentStep(player);
        if (step == STEP_STABLE_NODES) {
            CompoundTag tag = player.getPersistentData();
            int progress = Math.min(CHAPTER2_STABILIZE_TARGET, chapter2StabilizeProgress(player) + 1);
            tag.putInt(TAG_CHAPTER2_STABILIZE_ACTIONS, progress);
            updateCurrentQuestProgress(player, progress);
            return;
        }
        if (step != STEP_CLEAR_BREATH) {
            return;
        }
        CompoundTag tag = player.getPersistentData();
        int progress = Math.min(STABILIZE_TARGET, stabilizeProgress(player) + 1);
        tag.putInt(TAG_STABILIZE_ACTIONS, progress);
        updateCurrentQuestProgress(player, progress);
    }

    public static void recordNestCompleted(ServerPlayer player) {
        int step = currentStep(player);
        if (step == STEP_NEST_SOURCE) {
            updateCurrentQuestProgress(player, 1);
        }
    }

    public static void recordRiftGuardianDefeated(ServerPlayer player) {
        if (!isStarted(player) || isDone(player)) {
            return;
        }
        int stepIndex = currentStep(player);
        MainStep step = stepDefinition(stepIndex);
        if (step != null && step.objective().type() == ObjectiveType.DEFEAT_RIFT_GUARDIAN) {
            player.getPersistentData().putInt(TAG_CHAPTER4_RIFT_GUARDIAN_DEFEATED, 1);
            updateCurrentQuestProgress(player, 1);
        } else if (stepIndex == STEP_RIFT_GUARDIAN) {
            player.getPersistentData().putInt(TAG_CHAPTER3_RIFT_GUARDIAN_DEFEATED, 1);
            updateCurrentQuestProgress(player, 1);
        }
    }

    public static void recordFiveDomainGuardianDefeated(ServerPlayer player) {
        if (!isStarted(player) || isDone(player)) {
            return;
        }
        int stepIndex = currentStep(player);
        MainStep step = stepDefinition(stepIndex);
        if (step == null || step.objective().type() != ObjectiveType.DEFEAT_FIVE_DOMAIN_GUARDIAN) {
            return;
        }
        player.getPersistentData().putInt(TAG_CHAPTER4_FIVE_DOMAIN_GUARDIAN_DEFEATED, 1);
        updateCurrentQuestProgress(player, 1);
    }

    public static void recordDungeonEventCompleted(ServerPlayer player, String dungeonTypeId) {
        if (!isStarted(player) || isDone(player)) {
            return;
        }
        int stepIndex = currentStep(player);
        MainStep step = stepDefinition(stepIndex);
        if (step == null || step.objective().type() != ObjectiveType.COMPLETE_DUNGEON_EVENT_DOMAINS) {
            return;
        }
        String domain = normalizeDungeonDomain(dungeonTypeId);
        if (addDelimitedId(player, TAG_CHAPTER4_DUNGEON_DOMAINS, domain)) {
            updateCurrentQuestProgress(player, chapter4DungeonDomainCount(player));
        }
    }

    public static void tick(ServerPlayer player) {
        if (!isStarted(player) || isDone(player)) {
            return;
        }
        ensureActiveQuest(player);
        int step = currentStep(player);
        MainStep stepDefinition = stepDefinition(step);
        if (stepDefinition != null && stepDefinition.dataDriven()) {
            updateCurrentQuestProgress(player, dataDrivenProgress(player, stepDefinition));
            return;
        }
        if (step == STEP_GATHER_STONE && hasAnySpiritStone(player)) {
            updateCurrentQuestProgress(player, 1);
        } else if (step == STEP_RIFT_ECHO) {
            updateCurrentQuestProgress(player, recordBookReviewProgress(player));
        } else if (step == STEP_RIFT_TRACE_MATERIALS) {
            updateCurrentQuestProgress(player, riftTraceMaterialProgress(player));
        } else if (step == STEP_SPIRIT_POOL) {
            updateCurrentQuestProgress(player, Math.min(POOL_LIQUID_TARGET, poolProgress(player)));
        } else if (step == STEP_POOL_EXPANSION) {
            updateCurrentQuestProgress(player, stabilizerTuningProgress(player));
        } else if (step == STEP_RECHECK_VEINS) {
            int progress = chapter2VisitedVeinCount(player);
            updateCurrentQuestProgress(player, progress);
        } else if (step == STEP_STABLE_NODES) {
            int progress = chapter2StabilizeProgress(player);
            updateCurrentQuestProgress(player, progress);
        } else if (step == STEP_CLASS_TRIAL) {
            int progress = hasAnyAdvancementStage(player) ? 1 : 0;
            updateCurrentQuestProgress(player, progress);
        } else if (step == STEP_DEEP_NEST) {
            updateCurrentQuestProgress(player, chapter2SkillCastProgress(player));
        } else if (step == STEP_CHAIN_NESTS) {
            updateCurrentQuestProgress(player, guidingNodeProgress(player));
        } else if (step == STEP_POOL_ATTUNEMENT) {
            updateCurrentQuestProgress(player, repairCommissionProgress(player));
        } else if (step == STEP_FIRST_JOB_TRIAL) {
            int progress = hasFirstAdvancementTier(player) ? 1 : 0;
            updateCurrentQuestProgress(player, progress);
        } else if (step == STEP_RIFT_GUARDIAN) {
            updateCurrentQuestProgress(player, riftGuardianDefeated(player) ? 1 : 0);
        } else if (step == STEP_FIVE_DOMAIN_PILL_READY) {
            updateCurrentQuestProgress(player, chapter4PillUsed(player) ? 1 : 0);
        } else if (step == STEP_NETWORK_RECONNECT) {
            int progress = reconnectedVeinCount(player);
            updateCurrentQuestProgress(player, progress);
        }
    }

    public static void copyPersistentData(ServerPlayer original, ServerPlayer target) {
        CompoundTag from = original.getPersistentData();
        CompoundTag to = target.getPersistentData();
        copyBoolean(from, to, TAG_STARTED);
        copyBoolean(from, to, TAG_DONE);
        copyBoolean(from, to, TAG_COMPASS_GIVEN);
        copyBoolean(from, to, TAG_RECORD_BOOK_GIVEN);
        copyInt(from, to, TAG_STEP);
        copyInt(from, to, TAG_POLLUTION_KILLS);
        copyInt(from, to, TAG_STABILIZE_ACTIONS);
        copyInt(from, to, TAG_POOL_BASELINE);
        copyInt(from, to, TAG_CHAPTER2_STABILIZE_ACTIONS);
        copyInt(from, to, TAG_CHAPTER2_RECORD_BOOK_REVIEWED);
        copyInt(from, to, TAG_CHAPTER2_STABILIZER_TUNINGS);
        copyInt(from, to, TAG_CHAPTER2_SKILL_CASTS);
        copyInt(from, to, TAG_CHAPTER3_GUIDING_NODES);
        copyInt(from, to, TAG_CHAPTER3_RIFT_GUARDIAN_DEFEATED);
        copyInt(from, to, TAG_CHAPTER4_PILL_USED);
        copyInt(from, to, TAG_CHAPTER4_RIFT_GUARDIAN_DEFEATED);
        copyInt(from, to, TAG_CHAPTER4_FIVE_DOMAIN_GUARDIAN_DEFEATED);
        copyString(from, to, TAG_CURRENT_VEIN);
        copyString(from, to, TAG_VISITED_VEINS);
        copyString(from, to, TAG_CHAPTER2_VISITED_VEINS);
        copyString(from, to, TAG_CHAPTER2_RECONNECTED_VEINS);
        copyString(from, to, TAG_CHAPTER4_DUNGEON_DOMAINS);
    }

    private static void ensureStarted(ServerPlayer player, boolean giveCompass) {
        if (!isStarted(player)) {
            CompoundTag tag = player.getPersistentData();
            tag.putBoolean(TAG_STARTED, true);
            tag.putBoolean(TAG_DONE, false);
            tag.putInt(TAG_STEP, STEP_FIRST_VEIN);
            tag.putInt(TAG_POLLUTION_KILLS, 0);
            tag.putInt(TAG_STABILIZE_ACTIONS, 0);
            tag.putInt(TAG_CHAPTER2_STABILIZE_ACTIONS, 0);
            tag.putInt(TAG_CHAPTER2_RECORD_BOOK_REVIEWED, 0);
            tag.putInt(TAG_CHAPTER2_STABILIZER_TUNINGS, 0);
            tag.putInt(TAG_CHAPTER2_SKILL_CASTS, 0);
            tag.putInt(TAG_CHAPTER3_GUIDING_NODES, 0);
            tag.putInt(TAG_CHAPTER3_RIFT_GUARDIAN_DEFEATED, 0);
            tag.putInt(TAG_CHAPTER4_PILL_USED, 0);
            tag.putInt(TAG_CHAPTER4_RIFT_GUARDIAN_DEFEATED, 0);
            tag.putInt(TAG_CHAPTER4_FIVE_DOMAIN_GUARDIAN_DEFEATED, 0);
            tag.putString(TAG_CURRENT_VEIN, "");
            tag.putString(TAG_VISITED_VEINS, "");
            tag.putString(TAG_CHAPTER2_VISITED_VEINS, "");
            tag.putString(TAG_CHAPTER2_RECONNECTED_VEINS, "");
            tag.putString(TAG_CHAPTER4_DUNGEON_DOMAINS, "");
            tag.putInt(TAG_POOL_BASELINE, HubSpiritPoolSavedData.get(player.level().getServer()).liquid());
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("靈脈主線已開啟。先在主世界村莊附近尋找靈脈。")
                    .withStyle(ChatFormatting.AQUA), false);
        }
        if (giveCompass) {
            giveCompassOnce(player);
            giveRecordBookOnce(player);
        }
        ensureActiveQuest(player);
    }

    private static void giveCompassOnce(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        if (tag.getBooleanOr(TAG_COMPASS_GIVEN, false) || hasItem(player, ModItems.SPIRIT_VEIN_COMPASS.get())) {
            tag.putBoolean(TAG_COMPASS_GIVEN, true);
            return;
        }
        giveOrDrop(player, new ItemStack(ModItems.SPIRIT_VEIN_COMPASS.get()));
        tag.putBoolean(TAG_COMPASS_GIVEN, true);
    }

    private static void giveRecordBookOnce(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        if (tag.getBooleanOr(TAG_RECORD_BOOK_GIVEN, false) || hasItem(player, ModItems.SPIRIT_VEIN_RECORD_BOOK.get())) {
            tag.putBoolean(TAG_RECORD_BOOK_GIVEN, true);
            return;
        }
        giveOrDrop(player, new ItemStack(ModItems.SPIRIT_VEIN_RECORD_BOOK.get()));
        tag.putBoolean(TAG_RECORD_BOOK_GIVEN, true);
    }

    private static void ensureActiveQuest(ServerPlayer player) {
        int stepIndex = currentStep(player);
        if (stepIndex < 0 || stepIndex >= ALL_STEPS.size()) {
            finish(player);
            return;
        }

        QuestContainer container = RpgPlayerBridge.quests(player);
        MainStep step = ALL_STEPS.get(stepIndex);
        Quest active = container.getActiveQuests().get(step.id());
        if (active != null) {
            Quest expected = createQuest(player, stepIndex);
            if (mainQuestDefinitionChanged(active, expected)) {
                container.updateQuest(expected);
                SyncQuestsPacket.sync(player);
            }
            return;
        }

        removeMainActiveQuest(player);
        container.acceptQuest(createQuest(player, stepIndex));
        SyncQuestsPacket.sync(player);
    }

    private static boolean mainQuestDefinitionChanged(Quest active, Quest expected) {
        if (active.completed() || active.rewardClaimed()) {
            return false;
        }
        return active.targetAmount() != expected.targetAmount()
                || active.currentProgress() != expected.currentProgress()
                || !active.displayName().getString().equals(expected.displayName().getString())
                || !active.description().getString().equals(expected.description().getString());
    }

    private static void completeCurrentStep(ServerPlayer player) {
        int stepIndex = currentStep(player);
        if (stepIndex < 0 || stepIndex >= ALL_STEPS.size()) {
            finish(player);
            return;
        }

        MainStep step = ALL_STEPS.get(stepIndex);
        QuestContainer container = RpgPlayerBridge.quests(player);
        Quest quest = container.getActiveQuests().get(step.id());
        if (quest != null) {
            container.updateQuest(quest.withProgress(quest.targetAmount()).withRewardClaimed());
            container.completeQuest(step.id());
        }
        grantRewards(player, stepIndex);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("完成：" + step.title()).withStyle(ChatFormatting.GREEN), false);

        int next = stepIndex + 1;
        player.getPersistentData().putInt(TAG_STEP, next);
        if (next >= ALL_STEPS.size()) {
            finish(player);
            return;
        }

        onStepStarted(player, next);
        container.acceptQuest(createQuest(player, next));
        SyncQuestsPacket.sync(player);
    }

    private static void finish(ServerPlayer player) {
        player.getPersistentData().putBoolean(TAG_DONE, true);
        player.getPersistentData().putInt(TAG_STEP, ALL_STEPS.size());
        removeMainActiveQuest(player);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("靈脈主線第四章完成。五域共鳴已接入主城靈脈網路，後續可以擴展到更高階裂隙戰線。")
                .withStyle(ChatFormatting.GOLD), false);
        SyncQuestsPacket.sync(player);
    }

    private static void onStepStarted(ServerPlayer player, int stepIndex) {
        MainStep step = stepDefinition(stepIndex);
        if (step != null && step.dataDriven()) {
            onDataDrivenStepStarted(player, step);
            return;
        }
        if (stepIndex == STEP_SPIRIT_POOL) {
            player.getPersistentData().putInt(TAG_POOL_BASELINE, HubSpiritPoolSavedData.get(player.level().getServer()).liquid());
        } else if (stepIndex == STEP_RIFT_ECHO) {
            player.getPersistentData().putInt(TAG_CHAPTER2_RECORD_BOOK_REVIEWED, 0);
        } else if (stepIndex == STEP_RECHECK_VEINS) {
            player.getPersistentData().putString(TAG_CHAPTER2_VISITED_VEINS, "");
        } else if (stepIndex == STEP_STABLE_NODES) {
            player.getPersistentData().putInt(TAG_CHAPTER2_STABILIZE_ACTIONS, 0);
        } else if (stepIndex == STEP_POOL_EXPANSION) {
            player.getPersistentData().putInt(TAG_CHAPTER2_STABILIZER_TUNINGS, 0);
        } else if (stepIndex == STEP_DEEP_NEST) {
            player.getPersistentData().putInt(TAG_CHAPTER2_SKILL_CASTS, 0);
        } else if (stepIndex == STEP_NETWORK_RECONNECT) {
            player.getPersistentData().putString(TAG_CHAPTER2_RECONNECTED_VEINS, "");
        } else if (stepIndex == STEP_CHAIN_NESTS) {
            player.getPersistentData().putInt(TAG_CHAPTER3_GUIDING_NODES, 0);
        } else if (stepIndex == STEP_POOL_ATTUNEMENT) {
            giveRepairCommissionItemIfNeeded(player);
        } else if (stepIndex == STEP_RIFT_GUARDIAN) {
            player.getPersistentData().putInt(TAG_CHAPTER3_RIFT_GUARDIAN_DEFEATED, 0);
        } else if (stepIndex == STEP_FIVE_DOMAIN_PILL_READY) {
            player.getPersistentData().putInt(TAG_CHAPTER4_PILL_USED, 0);
        }
    }

    private static Quest createQuest(ServerPlayer player, int stepIndex) {
        MainStep step = ALL_STEPS.get(stepIndex);
        Map<String, String> params = new HashMap<>();
        params.put("spirit_mainline", "true");
        params.put("step", step.id());
        int progress = currentProgress(player, stepIndex);
        return new Quest(
                step.id(),
                Component.literal(step.title()),
                Component.literal(step.description()),
                MAIN_TYPE,
                null,
                QuestDifficulty.NORMAL,
                QuestMode.SOLO,
                false,
                step.targetAmount(),
                Math.min(step.targetAmount(), progress),
                rewards(stepIndex),
                Map.copyOf(params),
                progress >= step.targetAmount(),
                false
        );
    }

    private static void updateCurrentQuestProgress(ServerPlayer player, int progress) {
        int stepIndex = currentStep(player);
        if (stepIndex < 0 || stepIndex >= ALL_STEPS.size()) {
            return;
        }
        MainStep step = ALL_STEPS.get(stepIndex);
        QuestContainer container = RpgPlayerBridge.quests(player);
        Quest quest = container.getActiveQuests().get(step.id());
        if (quest == null) {
            ensureActiveQuest(player);
            quest = container.getActiveQuests().get(step.id());
        }
        if (quest == null) {
            return;
        }
        int clamped = Math.max(0, Math.min(quest.targetAmount(), progress));
        if (clamped != quest.currentProgress()) {
            container.updateQuest(quest.withProgress(clamped));
            SyncQuestsPacket.sync(player);
        }
    }

    private static int currentProgress(ServerPlayer player, int stepIndex) {
        MainStep step = stepDefinition(stepIndex);
        if (step != null && step.dataDriven()) {
            return dataDrivenProgress(player, step);
        }
        return switch (stepIndex) {
            case STEP_FIRST_VEIN -> currentVein(player).isPresent() ? 1 : 0;
            case STEP_GATHER_STONE -> hasAnySpiritStone(player) ? 1 : 0;
            case STEP_CLEAR_BREATH -> stabilizeProgress(player);
            case STEP_THREE_VILLAGES -> visitedVeinCount(player);
            case STEP_RECOVERY -> currentVein(player).filter(vein -> vein.auraRatio() >= RECOVERY_REQUIRED_RATIO).isPresent() ? 1 : 0;
            case STEP_SPIRIT_POOL -> poolProgress(player);
            case STEP_RIFT_ECHO -> recordBookReviewProgress(player);
            case STEP_RECHECK_VEINS -> chapter2VisitedVeinCount(player);
            case STEP_STABLE_NODES -> chapter2StabilizeProgress(player);
            case STEP_POOL_EXPANSION -> stabilizerTuningProgress(player);
            case STEP_CLASS_TRIAL -> hasAnyAdvancementStage(player) ? 1 : 0;
            case STEP_DEEP_NEST -> chapter2SkillCastProgress(player);
            case STEP_NETWORK_RECONNECT -> reconnectedVeinCount(player);
            case STEP_RIFT_TRACE_MATERIALS -> riftTraceMaterialProgress(player);
            case STEP_CHAIN_NESTS -> guidingNodeProgress(player);
            case STEP_POOL_ATTUNEMENT -> repairCommissionProgress(player);
            case STEP_FIRST_JOB_TRIAL -> hasFirstAdvancementTier(player) ? 1 : 0;
            case STEP_RIFT_GUARDIAN -> riftGuardianDefeated(player) ? 1 : 0;
            case STEP_FIVE_DOMAIN_PILL_READY -> chapter4PillUsed(player) ? 1 : 0;
            default -> 0;
        };
    }

    private static List<QuestReward> rewards(int stepIndex) {
        MainStep step = stepDefinition(stepIndex);
        if (step != null && !step.configuredRewards().isEmpty()) {
            return step.configuredRewards();
        }
        return switch (stepIndex) {
            case STEP_FIRST_VEIN -> List.of(
                    QuestReward.item(new ItemStack(ModItems.SPIRIT_GATHERING_PLATFORM.get())),
                    QuestReward.item(new ItemStack(Items.BREAD, 8)),
                    QuestReward.experience(80));
            case STEP_GATHER_STONE -> List.of(
                    QuestReward.item(new ItemStack(ModItems.SUPPLY_TICKET.get(), 1)),
                    QuestReward.experience(120));
            case STEP_CLEAR_BREATH -> List.of(
                    QuestReward.item(new ItemStack(ModItems.ENHANCEMENT_TICKET.get(), 1)),
                    QuestReward.experience(160));
            case STEP_THREE_VILLAGES -> List.of(
                    QuestReward.item(new ItemStack(ModItems.MID_SPIRIT_STONE.get(), 1)),
                    QuestReward.item(new ItemStack(ModItems.ALCHEMY_FORMULA_CLUE.get(), 2)),
                    QuestReward.experience(220));
            case STEP_RECOVERY -> List.of(
                    QuestReward.item(new ItemStack(ModItems.LOW_SPIRIT_STONE.get(), 2)),
                    QuestReward.experience(180));
            case STEP_SPIRIT_POOL -> List.of(
                    QuestReward.item(new ItemStack(ModItems.SPIRIT_GATHERING_PILL_FORMULA.get(), 1)),
                    QuestReward.item(new ItemStack(ModItems.ALCHEMY_FORMULA_CLUE.get(), 2)),
                    QuestReward.experience(260));
            case STEP_NEST_SOURCE -> List.of(
                    QuestReward.item(new ItemStack(ModItems.ENHANCEMENT_TICKET.get(), 3)),
                    QuestReward.item(new ItemStack(ModItems.SUPPLY_TICKET.get(), 3)),
                    QuestReward.item(new ItemStack(ModItems.ALCHEMY_FORMULA_CLUE.get(), 3)),
                    QuestReward.experience(400));
            case STEP_RECHECK_VEINS -> List.of(
                    QuestReward.item(new ItemStack(ModItems.MID_SPIRIT_STONE.get(), 1)),
                    QuestReward.item(new ItemStack(ModItems.ALCHEMY_FORMULA_CLUE.get(), 2)),
                    QuestReward.experience(260));
            case STEP_RIFT_ECHO -> List.of(
                    QuestReward.item(new ItemStack(ModItems.SPIRIT_STONE_POWDER.get(), 8)),
                    QuestReward.item(new ItemStack(ModItems.ALCHEMY_FORMULA_CLUE.get(), 2)),
                    QuestReward.experience(320));
            case STEP_STABLE_NODES -> List.of(
                    QuestReward.item(new ItemStack(ModItems.SPIRIT_VEIN_STABILIZER.get(), 1)),
                    QuestReward.item(new ItemStack(ModItems.SPIRIT_STONE_POWDER.get(), 8)),
                    QuestReward.experience(360));
            case STEP_POOL_EXPANSION -> List.of(
                    QuestReward.item(new ItemStack(ModItems.SPIRIT_GUIDING_ARRAY.get(), 6)),
                    QuestReward.item(new ItemStack(ModItems.SPIRIT_GUIDING_STAKE.get(), 4)),
                    QuestReward.item(new ItemStack(ModItems.ALCHEMY_FORMULA_FRAGMENT.get(), 1)),
                    QuestReward.experience(420));
            case STEP_CLASS_TRIAL -> List.of(
                    QuestReward.item(new ItemStack(ModItems.CLASS_SKILL_PAGE_PACK.get(), 1)),
                    QuestReward.item(new ItemStack(ModItems.SKILL_UPGRADE_POTION.get(), 2)),
                    QuestReward.experience(500));
            case STEP_DEEP_NEST -> List.of(
                    QuestReward.item(new ItemStack(ModItems.SKILL_UPGRADE_POTION.get(), 2)),
                    QuestReward.item(new ItemStack(ModItems.ENHANCEMENT_TICKET.get(), 4)),
                    QuestReward.experience(600));
            case STEP_NETWORK_RECONNECT -> List.of(
                    QuestReward.item(new ItemStack(ModItems.SPIRIT_GUIDING_RELAY.get(), 1)),
                    QuestReward.item(new ItemStack(ModItems.PEAK_SPIRIT_STONE.get(), 1)),
                    QuestReward.item(new ItemStack(ModItems.ALCHEMY_FORMULA_CLUE.get(), 3)),
                    QuestReward.experience(800));
            case STEP_RIFT_TRACE_MATERIALS -> List.of(
                    QuestReward.item(new ItemStack(ModItems.HEAVENLY_SPIRIT_STONE.get(), 1)),
                    QuestReward.item(new ItemStack(ModItems.ALCHEMY_FORMULA_FRAGMENT.get(), 3)),
                    QuestReward.experience(900));
            case STEP_CHAIN_NESTS -> List.of(
                    QuestReward.item(new ItemStack(ModItems.RIFT_WEAPON_FRAGMENT.get(), 2)),
                    QuestReward.item(new ItemStack(ModItems.RIFT_ACCESSORY_FRAGMENT.get(), 2)),
                    QuestReward.experience(1_000));
            case STEP_POOL_ATTUNEMENT -> List.of(
                    QuestReward.item(new ItemStack(ModItems.HEAVENLY_SPIRIT_STONE.get(), 1)),
                    QuestReward.item(new ItemStack(ModItems.CLASS_SKILL_PAGE_PACK.get(), 1)),
                    QuestReward.experience(1_100));
            case STEP_FIRST_JOB_TRIAL -> List.of(
                    QuestReward.item(new ItemStack(ModItems.SKILL_UPGRADE_POTION.get(), 3)),
                    QuestReward.item(new ItemStack(ModItems.ENHANCEMENT_TICKET.get(), 6)),
                    QuestReward.experience(1_200));
            case STEP_RIFT_GUARDIAN -> List.of(
                    QuestReward.item(new ItemStack(ModItems.RIFT_UNIDENTIFIED_ACCESSORY_BOX.get(), 1)),
                    QuestReward.item(new ItemStack(ModItems.RIFT_WEAPON_FRAGMENT.get(), 4)),
                    QuestReward.item(new ItemStack(ModItems.RIFT_ACCESSORY_FRAGMENT.get(), 4)),
                    QuestReward.experience(1_600));
            default -> List.of();
        };
    }

    private static void handleDataDrivenGuideInteract(ServerPlayer player, MainStep step) {
        int progress = dataDrivenProgress(player, step);
        updateCurrentQuestProgress(player, progress);
        if (progress >= step.targetAmount()) {
            completeCurrentStep(player);
            return;
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal(step.title() + "：" + progress + " / "
                + step.targetAmount() + "，" + dataDrivenHint(player, step))
                .withStyle(ChatFormatting.GRAY), false);
    }

    private static int dataDrivenProgress(ServerPlayer player, MainStep step) {
        return switch (step.objective().type()) {
            case COMPLETE_DUNGEON_EVENT_DOMAINS -> Math.min(step.targetAmount(), chapter4DungeonDomainCount(player));
            case INFUSE_SPIRIT_POOL -> Math.min(step.targetAmount(), poolProgress(player));
            case HAS_FIRST_ADVANCEMENT_TIER -> hasFirstAdvancementTier(player) ? 1 : 0;
            case HAS_FIVE_DOMAIN_CORES -> Math.min(step.targetAmount(), fiveDomainCoreProgress(player));
            case DEFEAT_RIFT_GUARDIAN -> chapter4RiftGuardianDefeated(player) ? 1 : 0;
            case DEFEAT_FIVE_DOMAIN_GUARDIAN -> chapter4FiveDomainGuardianDefeated(player) ? 1 : 0;
            case REPORT_GUIDE -> step.targetAmount();
            case LEGACY -> 0;
        };
    }

    private static String dataDrivenHint(ServerPlayer player, MainStep step) {
        return switch (step.objective().type()) {
            case COMPLETE_DUNGEON_EVENT_DOMAINS -> {
                List<String> domains = chapter4DungeonDomains(player);
                yield domains.isEmpty()
                        ? "尚未完成任何指定副本特殊事件。"
                        : "已紀錄：" + String.join(", ", domains) + "。";
            }
            case INFUSE_SPIRIT_POOL -> "請繼續向主城靈池補入靈液。";
            case HAS_FIRST_ADVANCEMENT_TIER -> "請先成為冒險者。";
            case HAS_FIVE_DOMAIN_CORES -> fiveDomainCoreHint(player);
            case DEFEAT_RIFT_GUARDIAN -> "請進入裂隙副本並擊退裂隙守衛。";
            case DEFEAT_FIVE_DOMAIN_GUARDIAN -> "請將 5 座五域祭壇排成 X 形，每座祭壇放入 1 種不同核心，進入五域通道並擊敗五域守衛。";
            case REPORT_GUIDE -> "請回報引導員。";
            case LEGACY -> "請完成目前主線目標。";
        };
    }

    private static void onDataDrivenStepStarted(ServerPlayer player, MainStep step) {
        CompoundTag tag = player.getPersistentData();
        switch (step.objective().type()) {
            case COMPLETE_DUNGEON_EVENT_DOMAINS -> tag.putString(TAG_CHAPTER4_DUNGEON_DOMAINS, "");
            case INFUSE_SPIRIT_POOL -> tag.putInt(TAG_POOL_BASELINE, HubSpiritPoolSavedData.get(player.level().getServer()).liquid());
            case DEFEAT_RIFT_GUARDIAN -> tag.putInt(TAG_CHAPTER4_RIFT_GUARDIAN_DEFEATED, 0);
            case DEFEAT_FIVE_DOMAIN_GUARDIAN -> tag.putInt(TAG_CHAPTER4_FIVE_DOMAIN_GUARDIAN_DEFEATED, 0);
            default -> {
            }
        }
    }

    private static void grantRewards(ServerPlayer player, int stepIndex) {
        for (QuestReward reward : rewards(stepIndex)) {
            if (reward.type() == QuestReward.RewardType.EXPERIENCE) {
                com.yichede.yichederrpg.experience.ExperienceBalance.grantExperienceAndGetActual(player, ExperienceBalance.applyDynamicQuestReward(
                        reward.amount(),
                        QuestDifficulty.NORMAL,
                        ExperienceBalance.QuestRewardKind.MAIN_STORY,
                        player
                ));
            } else if (reward.type() == QuestReward.RewardType.ITEM && !reward.itemStack().isEmpty()) {
                giveOrDrop(player, reward.itemStack().copy());
            }
        }
    }

    private static void remindCurrentStep(ServerPlayer player) {
        int step = currentStep(player);
        if (step < 0 || step >= ALL_STEPS.size()) {
            return;
        }
        MainStep current = ALL_STEPS.get(step);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal(current.title() + "：" + current.description())
                .withStyle(ChatFormatting.GRAY), false);
    }

    private static Optional<SpiritVein> resolveVein(ServerPlayer player, Villager villager) {
        if (player.level().dimension() != Level.OVERWORLD) {
            return Optional.empty();
        }
        SpiritVeinSavedData data = SpiritVeinSavedData.get(player.level());
        data.recoverAll(player.level());
        String id = villager.getPersistentData().getStringOr("yichederrpg:spirit_vein_id", "");
        Optional<SpiritVein> byId = data.findById(id);
        if (byId.isPresent()) {
            return byId;
        }
        return data.findNearest(player.level(), villager.blockPosition(), 32.0D);
    }

    private static Optional<SpiritVein> currentVein(ServerPlayer player) {
        if (player.level().dimension() != Level.OVERWORLD) {
            ServerLevel overworld = player.level().getServer().overworld();
            return SpiritVeinSavedData.get(overworld).findById(player.getPersistentData().getStringOr(TAG_CURRENT_VEIN, ""));
        }
        return SpiritVeinSavedData.get(player.level()).findById(player.getPersistentData().getStringOr(TAG_CURRENT_VEIN, ""));
    }

    private static void rememberCurrentVein(ServerPlayer player, SpiritVein vein) {
        player.getPersistentData().putString(TAG_CURRENT_VEIN, vein.id());
    }

    public static boolean recordKnownVein(ServerPlayer player, SpiritVein vein) {
        if (vein == null) {
            return false;
        }
        rememberCurrentVein(player, vein);
        boolean added = addVisitedVein(player, vein.id());
        if (isStarted(player) && !isDone(player)) {
            int step = currentStep(player);
            if (step == STEP_THREE_VILLAGES) {
                int visited = visitedVeinCount(player);
                updateCurrentQuestProgress(player, visited);
                if (visited >= VISIT_TARGET) {
                    completeCurrentStep(player);
                }
            } else if (step == STEP_RECHECK_VEINS) {
                boolean chapter2Added = addChapter2VisitedVein(player, vein.id());
                int visited = chapter2VisitedVeinCount(player);
                updateCurrentQuestProgress(player, visited);
                if (visited >= CHAPTER2_VISIT_TARGET) {
                    completeCurrentStep(player);
                }
                added = added || chapter2Added;
            }
        }
        return added;
    }

    public static List<String> knownVeinIds(ServerPlayer player) {
        return List.copyOf(visitedVeinIds(player));
    }

    private static boolean addVisitedVein(ServerPlayer player, String veinId) {
        return addDelimitedId(player, TAG_VISITED_VEINS, veinId);
    }

    private static boolean addChapter2VisitedVein(ServerPlayer player, String veinId) {
        return addDelimitedId(player, TAG_CHAPTER2_VISITED_VEINS, veinId);
    }

    private static boolean addReconnectedVein(ServerPlayer player, String veinId) {
        return addDelimitedId(player, TAG_CHAPTER2_RECONNECTED_VEINS, veinId);
    }

    private static int visitedVeinCount(ServerPlayer player) {
        return visitedVeinIds(player).size();
    }

    private static int chapter2VisitedVeinCount(ServerPlayer player) {
        return chapter2VisitedVeinIds(player).size();
    }

    private static int reconnectedVeinCount(ServerPlayer player) {
        return reconnectedVeinIds(player).size();
    }

    private static int stabilizeProgress(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        return Math.max(tag.getIntOr(TAG_STABILIZE_ACTIONS, 0), tag.getIntOr(TAG_POLLUTION_KILLS, 0));
    }

    private static int chapter2StabilizeProgress(ServerPlayer player) {
        return Math.max(0, player.getPersistentData().getIntOr(TAG_CHAPTER2_STABILIZE_ACTIONS, 0));
    }

    private static int recordBookReviewProgress(ServerPlayer player) {
        return player.getPersistentData().getIntOr(TAG_CHAPTER2_RECORD_BOOK_REVIEWED, 0) > 0 ? 1 : 0;
    }

    private static int stabilizerTuningProgress(ServerPlayer player) {
        return Math.max(0, player.getPersistentData().getIntOr(TAG_CHAPTER2_STABILIZER_TUNINGS, 0));
    }

    private static int chapter2SkillCastProgress(ServerPlayer player) {
        return Math.max(0, player.getPersistentData().getIntOr(TAG_CHAPTER2_SKILL_CASTS, 0));
    }

    private static int guidingNodeProgress(ServerPlayer player) {
        return Math.max(0, player.getPersistentData().getIntOr(TAG_CHAPTER3_GUIDING_NODES, 0));
    }

    private static int repairCommissionProgress(ServerPlayer player) {
        return hasRepairedRepairCommissionItem(player) ? 1 : 0;
    }

    private static boolean riftGuardianDefeated(ServerPlayer player) {
        return player.getPersistentData().getIntOr(TAG_CHAPTER3_RIFT_GUARDIAN_DEFEATED, 0) > 0;
    }

    private static boolean chapter4PillUsed(ServerPlayer player) {
        return player.getPersistentData().getIntOr(TAG_CHAPTER4_PILL_USED, 0) > 0;
    }

    private static boolean chapter4RiftGuardianDefeated(ServerPlayer player) {
        return player.getPersistentData().getIntOr(TAG_CHAPTER4_RIFT_GUARDIAN_DEFEATED, 0) > 0;
    }

    private static boolean chapter4FiveDomainGuardianDefeated(ServerPlayer player) {
        return player.getPersistentData().getIntOr(TAG_CHAPTER4_FIVE_DOMAIN_GUARDIAN_DEFEATED, 0) > 0;
    }

    private static List<String> chapter4DungeonDomains(ServerPlayer player) {
        return delimitedIds(player, TAG_CHAPTER4_DUNGEON_DOMAINS);
    }

    private static int chapter4DungeonDomainCount(ServerPlayer player) {
        return chapter4DungeonDomains(player).size();
    }

    private static String normalizeDungeonDomain(String typeId) {
        if (typeId == null || typeId.isBlank()) {
            return "";
        }
        String normalized = typeId.trim().toLowerCase(java.util.Locale.ROOT);
        return switch (normalized) {
            case "plains", "desert", "ice", "nether", "rift" -> normalized;
            default -> "";
        };
    }

    private static List<String> visitedVeinIds(ServerPlayer player) {
        return delimitedIds(player, TAG_VISITED_VEINS);
    }

    private static List<String> chapter2VisitedVeinIds(ServerPlayer player) {
        return delimitedIds(player, TAG_CHAPTER2_VISITED_VEINS);
    }

    private static List<String> reconnectedVeinIds(ServerPlayer player) {
        return delimitedIds(player, TAG_CHAPTER2_RECONNECTED_VEINS);
    }

    private static boolean addDelimitedId(ServerPlayer player, String key, String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        List<String> ids = delimitedIds(player, key);
        if (!ids.contains(id)) {
            ids.add(id);
            player.getPersistentData().putString(key, String.join("|", ids));
            return true;
        }
        return false;
    }

    private static List<String> delimitedIds(ServerPlayer player, String key) {
        String raw = player.getPersistentData().getStringOr(key, "");
        List<String> ids = new ArrayList<>();
        if (raw.isBlank()) {
            return ids;
        }
        for (String id : raw.split("\\|")) {
            if (!id.isBlank() && !ids.contains(id)) {
                ids.add(id);
            }
        }
        return ids;
    }

    private static int poolProgress(ServerPlayer player) {
        int baseline = player.getPersistentData().getIntOr(TAG_POOL_BASELINE, 0);
        int current = HubSpiritPoolSavedData.get(player.level().getServer()).liquid();
        return Math.max(0, current - baseline);
    }

    private static boolean hasAnySpiritStone(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (SpiritStoneItem.tierOf(player.getInventory().getItem(i)).isPresent()) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasAnyAdvancementStage(ServerPlayer player) {
        return ClassQuestManager.data(player).hasAdvancementStage();
    }

    private static boolean hasFirstAdvancementTier(ServerPlayer player) {
        return AdvancementStage.hasTierAtLeast(ClassQuestManager.data(player), 1);
    }

    private static int riftTraceMaterialProgress(ServerPlayer player) {
        int weaponFragments = Math.min(2, countItem(player, ModItems.RIFT_WEAPON_FRAGMENT.get()));
        int accessoryFragments = Math.min(2, countItem(player, ModItems.RIFT_ACCESSORY_FRAGMENT.get()));
        return weaponFragments + accessoryFragments;
    }

    private static int fiveDomainCoreProgress(ServerPlayer player) {
        int count = 0;
        count += countItem(player, ModItems.PLAINS_CORE.get()) > 0 ? 1 : 0;
        count += countItem(player, ModItems.SNOW_CORE.get()) > 0 ? 1 : 0;
        count += countItem(player, ModItems.DESERT_CORE.get()) > 0 ? 1 : 0;
        count += countItem(player, ModItems.NETHER_CORE.get()) > 0 ? 1 : 0;
        count += countItem(player, ModItems.END_CORE.get()) > 0 ? 1 : 0;
        return count;
    }

    private static String fiveDomainCoreHint(ServerPlayer player) {
        List<String> missing = new ArrayList<>();
        if (countItem(player, ModItems.PLAINS_CORE.get()) <= 0) {
            missing.add("草原核心");
        }
        if (countItem(player, ModItems.SNOW_CORE.get()) <= 0) {
            missing.add("雪地核心");
        }
        if (countItem(player, ModItems.DESERT_CORE.get()) <= 0) {
            missing.add("沙漠核心");
        }
        if (countItem(player, ModItems.NETHER_CORE.get()) <= 0) {
            missing.add("地獄核心");
        }
        if (countItem(player, ModItems.END_CORE.get()) <= 0) {
            missing.add("終界核心");
        }
        return missing.isEmpty()
                ? "五種核心都已備齊，回報後會取得五域祭壇。"
                : "缺少：" + String.join("、", missing) + "。核心可在對應地形或維度擊殺敵對怪物取得。";
    }

    private static void consumeRiftTraceMaterials(ServerPlayer player) {
        consumeItem(player, ModItems.RIFT_WEAPON_FRAGMENT.get(), 2);
        consumeItem(player, ModItems.RIFT_ACCESSORY_FRAGMENT.get(), 2);
    }

    public static boolean isRepairCommissionItem(ItemStack stack) {
        return !stack.isEmpty() && RpgItemDataBridge.getOrDefault(stack, ModDataComponents.SPIRIT_MAIN_REPAIR_COMMISSION, false);
    }

    public static boolean isRepairedRepairCommissionItem(ItemStack stack) {
        return isRepairCommissionItem(stack)
                && RpgItemDataBridge.getOrDefault(stack, ModDataComponents.SPIRIT_MAIN_REPAIR_COMMISSION_REPAIRED, false);
    }

    public static void markRepairCommissionRepaired(ItemStack stack) {
        if (!isRepairCommissionItem(stack)) {
            return;
        }
        RpgItemDataBridge.set(stack, ModDataComponents.SPIRIT_MAIN_REPAIR_COMMISSION_REPAIRED, true);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("修復完成的巡脈短劍").withStyle(ChatFormatting.AQUA));
    }

    private static boolean giveRepairCommissionItemIfNeeded(ServerPlayer player) {
        if (hasRepairCommissionItem(player)) {
            return false;
        }
        giveOrDrop(player, createDamagedRepairCommissionItem());
        return true;
    }

    private static ItemStack createDamagedRepairCommissionItem() {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        RpgItemDataBridge.set(stack, ModDataComponents.SPIRIT_MAIN_REPAIR_COMMISSION, true);
        RpgItemDataBridge.set(stack, ModDataComponents.SPIRIT_MAIN_REPAIR_COMMISSION_REPAIRED, false);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("損壞的巡脈短劍").withStyle(ChatFormatting.GRAY));
        if (stack.isDamageableItem() && stack.getMaxDamage() > 1) {
            stack.setDamageValue(stack.getMaxDamage() - 1);
        }
        return stack;
    }

    private static boolean hasRepairCommissionItem(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (isRepairCommissionItem(player.getInventory().getItem(i))) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasRepairedRepairCommissionItem(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (isRepairedRepairCommissionItem(player.getInventory().getItem(i))) {
                return true;
            }
        }
        return false;
    }

    private static void consumeRepairedRepairCommissionItem(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (isRepairedRepairCommissionItem(stack)) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    player.getInventory().setItem(i, ItemStack.EMPTY);
                }
                player.getInventory().setChanged();
                return;
            }
        }
    }

    private static void consumeItem(ServerPlayer player, Item item, int amount) {
        int remaining = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) {
                int consumed = Math.min(remaining, stack.getCount());
                stack.shrink(consumed);
                remaining -= consumed;
            }
        }
        player.getInventory().setChanged();
    }

    private static boolean hasItem(ServerPlayer player, Item item) {
        return countItem(player, item) > 0;
    }

    private static int countItem(ServerPlayer player, Item item) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item)) {
                count += player.getInventory().getItem(i).getCount();
            }
        }
        return count;
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        player.getInventory().setChanged();
    }

    private static void removeMainActiveQuest(ServerPlayer player) {
        QuestContainer container = RpgPlayerBridge.quests(player);
        List<String> ids = new ArrayList<>(container.getActiveQuests().keySet());
        for (String id : ids) {
            Quest quest = container.getActiveQuests().get(id);
            if (isMainQuest(quest)) {
                container.abandonQuest(id);
            }
        }
    }

    private static Optional<Quest> activeMainQuest(ServerPlayer player) {
        QuestContainer container = RpgPlayerBridge.quests(player);
        return container.getActiveQuests().values().stream()
                .filter(SpiritVeinMainQuestManager::isMainQuest)
                .findFirst();
    }

    private static int currentStep(ServerPlayer player) {
        return Math.max(0, player.getPersistentData().getIntOr(TAG_STEP, 0));
    }

    private static MainStep stepDefinition(int stepIndex) {
        return stepIndex >= 0 && stepIndex < ALL_STEPS.size() ? ALL_STEPS.get(stepIndex) : null;
    }

    private static boolean isStarted(ServerPlayer player) {
        return player.getPersistentData().getBooleanOr(TAG_STARTED, false);
    }

    private static boolean isDone(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        if (tag.getBooleanOr(TAG_DONE, false) && currentStep(player) < ALL_STEPS.size()) {
            tag.putBoolean(TAG_DONE, false);
            return false;
        }
        return tag.getBooleanOr(TAG_DONE, false);
    }

    private static void copyBoolean(CompoundTag from, CompoundTag to, String key) {
        if (from.contains(key)) {
            to.putBoolean(key, from.getBooleanOr(key, false));
        }
    }

    private static void copyInt(CompoundTag from, CompoundTag to, String key) {
        if (from.contains(key)) {
            to.putInt(key, from.getIntOr(key, 0));
        }
    }

    private static void copyString(CompoundTag from, CompoundTag to, String key) {
        if (from.contains(key)) {
            to.putString(key, from.getStringOr(key, ""));
        }
    }

    private record MainStep(String id, String title, String description, int targetAmount,
                            MainObjective objective, List<QuestReward> configuredRewards) {
        private MainStep(String id, String title, String description, int targetAmount) {
            this(id, title, description, targetAmount, MainObjective.legacy(), List.of());
        }

        private boolean dataDriven() {
            return objective.type() != ObjectiveType.LEGACY;
        }
    }

    private record MainObjective(ObjectiveType type) {
        private static MainObjective legacy() {
            return new MainObjective(ObjectiveType.LEGACY);
        }

        private static MainObjective of(ObjectiveType type) {
            return new MainObjective(type);
        }
    }

    private enum ObjectiveType {
        LEGACY,
        COMPLETE_DUNGEON_EVENT_DOMAINS,
        INFUSE_SPIRIT_POOL,
        HAS_FIRST_ADVANCEMENT_TIER,
        DEFEAT_RIFT_GUARDIAN,
        REPORT_GUIDE,
        HAS_FIVE_DOMAIN_CORES,
        DEFEAT_FIVE_DOMAIN_GUARDIAN
    }
}
