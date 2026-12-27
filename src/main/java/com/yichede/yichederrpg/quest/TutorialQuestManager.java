package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.quest.Quest;
import com.yichede.yichederrpg.api.quest.QuestDifficulty;
import com.yichede.yichederrpg.api.quest.QuestMode;
import com.yichede.yichederrpg.api.quest.QuestReward;
import com.yichede.yichederrpg.experience.ExperienceBalance;
import com.yichede.yichederrpg.job.ClassQuestContainer;
import com.yichede.yichederrpg.network.packet.quest.SyncQuestsPacket;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.registry.SkillBookVariants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TutorialQuestManager {
    public static final String ACTION_OPEN_CHARACTER = "open_character";
    public static final String ACTION_OPEN_SKILLS = "open_skills";
    public static final String ACTION_LEARN_SKILL = "learn_skill";
    public static final String ACTION_EQUIP_SKILL = "equip_skill";
    public static final String ACTION_CAST_SKILL = "cast_skill";
    public static final String ACTION_FORGE_MASTER = "forge_master";
    public static final String ACTION_OPEN_ENHANCEMENT_TICKET = "open_enhancement_ticket";
    public static final String ACTION_OPEN_SUPPLY_TICKET = "open_supply_ticket";
    public static final String ACTION_DISMANTLE_MASTER = "dismantle_master";
    public static final String ACTION_OPEN_ACCESSORY = "open_accessory";
    public static final String ACTION_QUEST_BOARD = "quest_board";
    public static final String ACTION_DUNGEON_MANAGER = "dungeon_manager";
    public static final String ACTION_CLASS_INSTRUCTOR = "class_instructor";

    private static final String TAG_STEP = "yichederrpg:tutorial_step";
    private static final String TAG_DONE = "yichederrpg:tutorial_done";
    private static final String TAG_STEP_MIN_COMPLETE_TIME = "yichederrpg:tutorial_step_min_complete_time";
    private static final String TAG_ADVANCED_RESUME_REWARDED = "yichederrpg:tutorial_advanced_resume_rewarded";
    private static final String TAG_NOVICE_STARTER_SKILLS_GRANTED = "yichederrpg:novice_starter_skills_granted";
    private static final String TUTORIAL_TYPE = "yichederrpg:tutorial";
    private static final String COMPOSITE_COLLECT_TYPE = "yichederrpg:composite_collect";
    private static final long TELEPORT_BOOK_MATERIALS_READ_TIME = 20L * 8L;
    private static final List<String> NOVICE_STARTER_SKILLS = List.of(
            "yichederrpg:ground_stomp",
            "yichederrpg:stone_throw"
    );
    private static List<TutorialStep> steps;

    private TutorialQuestManager() {
    }

    public static void ensureStarted(ServerPlayer player) {
        grantNoviceStarterSkills(player);
        if (player.getPersistentData().getBooleanOr(TAG_DONE, false)) {
            if (currentStepIndex(player) >= steps().size()) {
                removeTutorialActiveQuest(player);
                return;
            }
            player.getPersistentData().putBoolean(TAG_DONE, false);
            grantAdvancedResumeSupplies(player);
        }
        alignStepWithActiveQuest(player);

        int stepIndex = currentStepIndex(player);
        if (stepIndex >= steps().size()) {
            finishTutorial(player);
            return;
        }

        QuestContainer container = RpgPlayerBridge.quests(player);
        TutorialStep step = steps().get(stepIndex);
        if (!container.getActiveQuests().containsKey(step.id())) {
            removeTutorialActiveQuest(player);
            container.acceptQuest(createQuest(step));
            markStepAccepted(player, step);
            SyncQuestsPacket.sync(player);
        }
        checkPassiveCompletion(player);
    }

    private static void grantNoviceStarterSkills(ServerPlayer player) {
        if (player.getPersistentData().getBooleanOr(TAG_NOVICE_STARTER_SKILLS_GRANTED, false)) {
            return;
        }
        ClassQuestContainer classContainer = RpgPlayerBridge.classQuests(player);
        if (classContainer.hasAdvancementStage()) {
            return;
        }

        var skillApi = RPGSystemAPI.getSkillAPI();
        if (skillApi.isEmpty()) {
            return;
        }

        boolean grantedAny = false;
        boolean complete = true;
        for (String skillId : NOVICE_STARTER_SKILLS) {
            if (skillApi.get().hasLearned(player, skillId)) {
                continue;
            }
            if (skillApi.get().learnSkill(player, skillId)) {
                grantedAny = true;
            } else {
                complete = false;
            }
        }
        if (!complete) {
            return;
        }

        player.getPersistentData().putBoolean(TAG_NOVICE_STARTER_SKILLS_GRANTED, true);
        if (grantedAny) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.novice_starter_skills_granted"), false);
        }
    }

    public static void recordAction(ServerPlayer player, String action) {
        ensureStarted(player);
        TutorialStep step = currentStep(player);
        if (step != null) {
            step.ifAction(action, matched -> completeCurrentStep(player, matched));
        }
    }

    private static void alignStepWithActiveQuest(ServerPlayer player) {
        QuestContainer container = RpgPlayerBridge.quests(player);
        for (Quest quest : container.getActiveQuests().values()) {
            if (!isTutorialQuest(quest)) {
                continue;
            }
            int activeIndex = stepIndexById(quest.id());
            if (activeIndex >= 0 && activeIndex != currentStepIndex(player)) {
                player.getPersistentData().putInt(TAG_STEP, activeIndex);
            }
            return;
        }
    }

    private static int stepIndexById(String id) {
        List<TutorialStep> allSteps = steps();
        for (int i = 0; i < allSteps.size(); i++) {
            if (allSteps.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    public static void recordSkillLearned(ServerPlayer player) {
        recordAction(player, ACTION_LEARN_SKILL);
    }

    public static void recordSkillEquipped(ServerPlayer player, boolean activeSlot) {
        if (activeSlot) {
            recordAction(player, ACTION_EQUIP_SKILL);
        }
    }

    public static void recordSkillCast(ServerPlayer player) {
        recordAction(player, ACTION_CAST_SKILL);
    }

    public static void recordForgeMaster(ServerPlayer player) {
        recordAction(player, ACTION_FORGE_MASTER);
    }

    public static void recordEnhancementTicketOpened(ServerPlayer player) {
        recordAction(player, ACTION_OPEN_ENHANCEMENT_TICKET);
    }

    public static void recordSupplyTicketOpened(ServerPlayer player) {
        recordAction(player, ACTION_OPEN_SUPPLY_TICKET);
    }

    public static void recordDismantleMaster(ServerPlayer player) {
        recordAction(player, ACTION_DISMANTLE_MASTER);
    }

    public static void recordAccessoryOpened(ServerPlayer player) {
        recordAction(player, ACTION_OPEN_ACCESSORY);
    }

    public static void recordQuestBoard(ServerPlayer player) {
        recordAction(player, ACTION_QUEST_BOARD);
    }

    public static void recordDungeonManager(ServerPlayer player) {
        recordAction(player, ACTION_DUNGEON_MANAGER);
    }

    public static void recordClassInstructor(ServerPlayer player) {
        recordAction(player, ACTION_CLASS_INSTRUCTOR);
    }

    public static void recordApprenticeClass(ServerPlayer player) {
        ensureStarted(player);
        checkPassiveCompletion(player);
    }

    public static void recordMonsterKill(ServerPlayer player, LivingEntity killed) {
        if (killed.getType().getCategory() == MobCategory.MONSTER) {
            recordAction(player, "kill_monster");
        }
    }

    public static void tick(ServerPlayer player) {
        ensureStarted(player);
        checkPassiveCompletion(player);
    }

    public static boolean isTutorialQuest(Quest quest) {
        return quest != null && ("true".equals(quest.params().get("tutorial")) || quest.id().startsWith("tutorial_"));
    }

    private static int currentStepIndex(ServerPlayer player) {
        return Math.max(0, player.getPersistentData().getIntOr(TAG_STEP, 0));
    }

    private static TutorialStep currentStep(ServerPlayer player) {
        int stepIndex = currentStepIndex(player);
        return stepIndex >= 0 && stepIndex < steps().size() ? steps().get(stepIndex) : null;
    }

    private static void checkPassiveCompletion(ServerPlayer player) {
        TutorialStep step = currentStep(player);
        if (step == null) {
            return;
        }
        if (isPassiveDelayActive(player)) {
            return;
        }
        if (step.kind() == StepKind.BASIC_MATERIALS && hasItem(player, Items.OAK_LOG, 8) && hasItem(player, Items.COBBLESTONE, 16)) {
            completeCurrentStep(player, step);
        } else if (step.kind() == StepKind.TELEPORT_BOOK_MATERIALS
                && hasItem(player, Items.OBSIDIAN, 1)
                && hasItem(player, Items.BOOK, 1)
                && hasItem(player, Items.ENDER_PEARL, 1)) {
            completeCurrentStep(player, step);
        } else if (step.kind() == StepKind.TELEPORT_BOOK && hasItem(player, ModItems.TELEPORT_BOOK.get(), 1)) {
            completeCurrentStep(player, step);
        } else if (step.kind() == StepKind.RPG_HUB && player.level().dimension().identifier().toString().equals("yichederrpg:rpg_hub")) {
            completeCurrentStep(player, step);
        } else if (step.kind() == StepKind.APPRENTICE_CLASS && hasApprenticeClass(player)) {
            completeCurrentStep(player, step);
        }
    }

    private static boolean hasApprenticeClass(ServerPlayer player) {
        return com.yichede.yichederrpg.progression.LifeProgression.rank(player).ordinal() >= 1;
    }

    private static void completeCurrentStep(ServerPlayer player, TutorialStep step) {
        if (player.getPersistentData().getBooleanOr(TAG_DONE, false)) {
            return;
        }
        if (currentStep(player) != step) {
            return;
        }

        QuestContainer container = RpgPlayerBridge.quests(player);
        Quest quest = container.getActiveQuests().get(step.id());
        if (quest == null) {
            container.acceptQuest(createQuest(step));
            quest = container.getActiveQuests().get(step.id());
        }

        if (quest != null) {
            container.updateQuest(quest.withProgress(quest.targetAmount()).withRewardClaimed());
            container.completeQuest(step.id());
        }
        grantRewards(player, step);

        int next = currentStepIndex(player) + 1;
        player.getPersistentData().putInt(TAG_STEP, next);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.tutorial_step_complete", step.displayName()), false);

        if (next >= steps().size()) {
            finishTutorial(player);
        } else {
            TutorialStep nextStep = steps().get(next);
            container.acceptQuest(createQuest(nextStep));
            markStepAccepted(player, nextStep);
            SyncQuestsPacket.sync(player);
            checkPassiveCompletion(player);
        }
    }

    private static void finishTutorial(ServerPlayer player) {
        player.getPersistentData().putBoolean(TAG_DONE, true);
        player.getPersistentData().putInt(TAG_STEP, steps().size());
        removeTutorialActiveQuest(player);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.tutorial_all_complete"), false);
        SyncQuestsPacket.sync(player);
    }

    private static void markStepAccepted(ServerPlayer player, TutorialStep step) {
        long minCompleteTime = step.kind() == StepKind.TELEPORT_BOOK_MATERIALS
                ? player.level().getGameTime() + TELEPORT_BOOK_MATERIALS_READ_TIME
                : 0L;
        player.getPersistentData().putLong(TAG_STEP_MIN_COMPLETE_TIME, minCompleteTime);
    }

    private static boolean isPassiveDelayActive(ServerPlayer player) {
        long minCompleteTime = player.getPersistentData().getLongOr(TAG_STEP_MIN_COMPLETE_TIME, 0L);
        return minCompleteTime > 0L && player.level().getGameTime() < minCompleteTime;
    }

    private static void removeTutorialActiveQuest(ServerPlayer player) {
        QuestContainer container = RpgPlayerBridge.quests(player);
        List<String> ids = new ArrayList<>(container.getActiveQuests().keySet());
        for (String id : ids) {
            Quest quest = container.getActiveQuests().get(id);
            if (isTutorialQuest(quest)) {
                container.abandonQuest(id);
            }
        }
    }

    private static Quest createQuest(TutorialStep step) {
        Map<String, String> params = new HashMap<>(step.params());
        params.put("tutorial", "true");
        params.put("step", step.id());
        return new Quest(
                step.id(),
                step.displayName(),
                step.description(),
                step.questTypeId(),
                null,
                QuestDifficulty.EASY,
                QuestMode.SOLO,
                false,
                step.targetAmount(),
                0,
                step.rewards(),
                Map.copyOf(params),
                false,
                false
        );
    }

    private static void grantRewards(ServerPlayer player, TutorialStep step) {
        for (QuestReward reward : step.rewards()) {
            if (reward.type() == QuestReward.RewardType.EXPERIENCE) {
                com.yichede.yichederrpg.experience.ExperienceBalance.grantExperienceAndGetActual(player, ExperienceBalance.applyDynamicQuestReward(
                        reward.amount(),
                        QuestDifficulty.EASY,
                        ExperienceBalance.QuestRewardKind.TUTORIAL,
                        player
                ));
            } else if (reward.type() == QuestReward.RewardType.ITEM && !reward.itemStack().isEmpty()) {
                giveOrDrop(player, reward.itemStack().copy());
            }
        }
    }

    private static void grantAdvancedResumeSupplies(ServerPlayer player) {
        if (player.getPersistentData().getBooleanOr(TAG_ADVANCED_RESUME_REWARDED, false)) {
            return;
        }
        player.getPersistentData().putBoolean(TAG_ADVANCED_RESUME_REWARDED, true);
        giveOrDrop(player, new ItemStack(ModItems.ENHANCEMENT_TICKET.get(), 1));
        giveOrDrop(player, new ItemStack(ModItems.SUPPLY_TICKET.get(), 1));
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        player.getInventory().setChanged();
    }

    private static boolean hasItem(ServerPlayer player, Item item, int amount) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) {
                count += stack.getCount();
                if (count >= amount) {
                    return true;
                }
            }
        }
        return false;
    }

    private static List<TutorialStep> createSteps() {
        return List.of(
                actionStep("tutorial_01_open_character", ACTION_OPEN_CHARACTER,
                        "quest.yichederrpg.tutorial.open_character",
                        "quest.yichederrpg.tutorial.open_character.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.MINOR_HEALTH_POTION.get(), 2)), QuestReward.item(new ItemStack(Items.BREAD, 8)), QuestReward.experience(10))),
                actionStep("tutorial_02_open_skills", ACTION_OPEN_SKILLS,
                        "quest.yichederrpg.tutorial.open_skills",
                        "quest.yichederrpg.tutorial.open_skills.desc",
                        List.of(QuestReward.item(SkillBookVariants.createSkillBook("yichederrpg:courage_slash", Rarity.COMMON)), QuestReward.item(new ItemStack(ModItems.MINOR_MANA_POTION.get(), 2)), QuestReward.item(new ItemStack(ModItems.MINOR_STAMINA_POTION.get(), 2)), QuestReward.experience(15))),
                actionStep("tutorial_03_open_weapon_slot", ACTION_OPEN_ACCESSORY,
                        "quest.yichederrpg.tutorial.open_accessory_slots",
                        "quest.yichederrpg.tutorial.open_accessory_slots.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.MINOR_STAMINA_POTION.get(), 1)), QuestReward.experience(15))),
                actionStep("tutorial_03_learn_skill", ACTION_LEARN_SKILL,
                        "quest.yichederrpg.tutorial.learn_skill",
                        "quest.yichederrpg.tutorial.learn_skill.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.SKILL_UPGRADE_POTION.get(), 1)), QuestReward.experience(20))),
                actionStep("tutorial_04_equip_skill", ACTION_EQUIP_SKILL,
                        "quest.yichederrpg.tutorial.equip_skill",
                        "quest.yichederrpg.tutorial.equip_skill.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.MINOR_STAMINA_POTION.get(), 2)), QuestReward.experience(25))),
                actionStep("tutorial_05_cast_skill", ACTION_CAST_SKILL,
                        "quest.yichederrpg.tutorial.cast_skill",
                        "quest.yichederrpg.tutorial.cast_skill.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.MINOR_MANA_POTION.get(), 2)), QuestReward.experience(25))),
                actionStep("tutorial_06_defeat_monster", "kill_monster",
                        "quest.yichederrpg.tutorial.defeat_monster",
                        "quest.yichederrpg.tutorial.defeat_monster.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.SUPPLY_TICKET.get(), 2)), QuestReward.item(new ItemStack(ModItems.MINOR_HEALTH_POTION.get(), 3)), QuestReward.experience(60))),
                passiveStep("tutorial_07_collect_materials", StepKind.BASIC_MATERIALS,
                        "quest.yichederrpg.tutorial.collect_materials",
                        "quest.yichederrpg.tutorial.collect_materials.desc",
                        List.of(QuestReward.item(new ItemStack(Items.OBSIDIAN, 1)), QuestReward.item(new ItemStack(Items.BOOK, 1)), QuestReward.item(new ItemStack(Items.ENDER_PEARL, 1)), QuestReward.experience(40))),
                passiveCompositeStep("tutorial_08_collect_teleport_book_materials", StepKind.TELEPORT_BOOK_MATERIALS,
                        "quest.yichederrpg.tutorial.collect_teleport_book_materials",
                        "quest.yichederrpg.tutorial.collect_teleport_book_materials.desc",
                        Map.of(
                                "item_count", "3",
                                "item_0", "minecraft:obsidian",
                                "amount_0", "1",
                                "item_1", "minecraft:book",
                                "amount_1", "1",
                                "item_2", "minecraft:ender_pearl",
                                "amount_2", "1"
                        ),
                        List.of(QuestReward.item(new ItemStack(ModItems.MINOR_HEALTH_POTION.get(), 1)), QuestReward.experience(20))),
                passiveStep("tutorial_09_craft_teleport_book", StepKind.TELEPORT_BOOK,
                        "quest.yichederrpg.tutorial.craft_teleport_book",
                        "quest.yichederrpg.tutorial.craft_teleport_book.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.ENHANCEMENT_TICKET.get(), 2)), QuestReward.experience(50))),
                passiveStep("tutorial_10_visit_hub", StepKind.RPG_HUB,
                        "quest.yichederrpg.tutorial.visit_hub",
                        "quest.yichederrpg.tutorial.visit_hub.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.MINOR_HEALTH_POTION.get(), 2)), QuestReward.item(new ItemStack(ModItems.MINOR_MANA_POTION.get(), 2)), QuestReward.item(new ItemStack(ModItems.MINOR_STAMINA_POTION.get(), 2)), QuestReward.experience(50))),
                actionStep("tutorial_11_meet_forge_master", ACTION_FORGE_MASTER,
                        "quest.yichederrpg.tutorial.meet_forge_master",
                        "quest.yichederrpg.tutorial.meet_forge_master.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.REFINE_STONE_NORMAL.get(), 6)), QuestReward.item(new ItemStack(ModItems.REPAIR_STONE.get(), 3)), QuestReward.item(new ItemStack(ModItems.BLESSING_SCROLL.get(), 1)), QuestReward.experience(80))),
                actionStep("tutorial_12_open_enhancement_ticket", ACTION_OPEN_ENHANCEMENT_TICKET,
                        "quest.yichederrpg.tutorial.open_enhancement_ticket",
                        "quest.yichederrpg.tutorial.open_enhancement_ticket.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.REFINE_STONE_NORMAL.get(), 3)), QuestReward.experience(40))),
                actionStep("tutorial_13_open_supply_ticket", ACTION_OPEN_SUPPLY_TICKET,
                        "quest.yichederrpg.tutorial.open_supply_ticket",
                        "quest.yichederrpg.tutorial.open_supply_ticket.desc",
                        List.of(QuestReward.item(new ItemStack(Items.BREAD, 16)), QuestReward.item(new ItemStack(ModItems.MINOR_MANA_POTION.get(), 1)), QuestReward.experience(40))),
                actionStep("tutorial_14_meet_dismantle_master", ACTION_DISMANTLE_MASTER,
                        "quest.yichederrpg.tutorial.meet_dismantle_master",
                        "quest.yichederrpg.tutorial.meet_dismantle_master.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.REPAIR_STONE.get(), 2)), QuestReward.experience(50))),
                actionStep("tutorial_15_open_accessory", ACTION_OPEN_ACCESSORY,
                        "quest.yichederrpg.tutorial.open_accessory",
                        "quest.yichederrpg.tutorial.open_accessory.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.MINOR_HEALTH_POTION.get(), 1)), QuestReward.item(new ItemStack(ModItems.MINOR_STAMINA_POTION.get(), 1)), QuestReward.experience(50))),
                actionStep("tutorial_16_open_quest_board", ACTION_QUEST_BOARD,
                        "quest.yichederrpg.tutorial.open_quest_board",
                        "quest.yichederrpg.tutorial.open_quest_board.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.SUPPLY_TICKET.get(), 1)), QuestReward.experience(60))),
                actionStep("tutorial_17_open_dungeon_selector", ACTION_DUNGEON_MANAGER,
                        "quest.yichederrpg.tutorial.open_dungeon_selector",
                        "quest.yichederrpg.tutorial.open_dungeon_selector.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.ENHANCEMENT_TICKET.get(), 1)), QuestReward.experience(60))),
                actionStep("tutorial_18_meet_class_instructor", ACTION_CLASS_INSTRUCTOR,
                        "quest.yichederrpg.tutorial.meet_class_instructor",
                        "quest.yichederrpg.tutorial.meet_class_instructor.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.SKILL_UPGRADE_POTION.get(), 1)), QuestReward.experience(80))),
                passiveStep("tutorial_19_become_apprentice", StepKind.APPRENTICE_CLASS,
                        "quest.yichederrpg.tutorial.become_apprentice",
                        "quest.yichederrpg.tutorial.become_apprentice.desc",
                        List.of(QuestReward.item(new ItemStack(ModItems.SUPPLY_TICKET.get(), 2)), QuestReward.experience(120)))
        );
    }

    private static List<TutorialStep> steps() {
        if (steps == null) {
            steps = createSteps();
        }
        return steps;
    }

    private static TutorialStep actionStep(String id, String action, String nameKey, String descKey, List<QuestReward> rewards) {
        return new TutorialStep(id, action, StepKind.ACTION, Component.translatable(nameKey), Component.translatable(descKey), rewards, TUTORIAL_TYPE, 1, Map.of());
    }

    private static TutorialStep passiveStep(String id, StepKind kind, String nameKey, String descKey, List<QuestReward> rewards) {
        return new TutorialStep(id, "", kind, Component.translatable(nameKey), Component.translatable(descKey), rewards, TUTORIAL_TYPE, 1, Map.of());
    }

    private static TutorialStep passiveCompositeStep(String id, StepKind kind, String nameKey, String descKey,
                                                     Map<String, String> params, List<QuestReward> rewards) {
        return new TutorialStep(id, "", kind, Component.translatable(nameKey), Component.translatable(descKey), rewards,
                COMPOSITE_COLLECT_TYPE, 1, params);
    }

    private record TutorialStep(String id, String action, StepKind kind, Component displayName, Component description,
                                List<QuestReward> rewards, String questTypeId, int targetAmount,
                                Map<String, String> params) {
        void ifAction(String incomingAction, java.util.function.Consumer<TutorialStep> consumer) {
            if (kind == StepKind.ACTION && action.equals(incomingAction)) {
                consumer.accept(this);
            }
        }
    }

    private enum StepKind {
        ACTION,
        BASIC_MATERIALS,
        TELEPORT_BOOK_MATERIALS,
        TELEPORT_BOOK,
        RPG_HUB,
        APPRENTICE_CLASS
    }
}
