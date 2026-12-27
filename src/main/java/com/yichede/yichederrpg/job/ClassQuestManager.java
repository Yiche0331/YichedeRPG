package com.yichede.yichederrpg.job;

import com.yichede.yichederrpg.dimension.HubIslandGenerator;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.equipment.ClassStarterEquipment;
import com.yichede.yichederrpg.network.packet.SyncClassQuestPacket;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

import java.util.List;

import com.yichede.yichederrpg.equipment.StageEquipmentService;

/** Compatibility facade. Life ranks own growth; StageEquipmentService owns supplies.
 * Legacy attachment fields and payload IDs are retained for save/add-on compatibility. */
public final class ClassQuestManager {
    public static final int REQUIRED_LEVEL = 100;
    public static final int APPRENTICE_REQUIRED_LEVEL = 50;
    public static final int SECOND_JOB_REQUIRED_LEVEL = 200;
    public static final int THIRD_JOB_REQUIRED_LEVEL = 300;
    public static final int SECOND_JOB_REQUIRED_GROWTH_LEVEL = SECOND_JOB_REQUIRED_LEVEL;
    public static final int THIRD_JOB_REQUIRED_GROWTH_LEVEL = THIRD_JOB_REQUIRED_LEVEL;
    public static final int ELITE_LEVEL_CAP = com.yichede.yichederrpg.progression.LifeRank.MAX_LEVEL;
    public static final int REQUIRED_KILLS = 20;
    public static final int REQUIRED_SECONDARY = 10;
    public static final int WARRIOR_REQUIRED_HITS_TAKEN = 30;
    public static final int CLASS_ATTRIBUTE_POINTS_PER_LEVEL = 5;
    public static final int SECOND_JOB_ATTRIBUTE_POINTS_PER_LEVEL = 6;
    public static final int THIRD_JOB_ATTRIBUTE_POINTS_PER_LEVEL = 7;
    public static final String SKILL_INSTRUCTOR_NPC_TYPE = "skill_instructor";
    public static final PlayerClass STAGE_APPRENTICE_CLASS = AdvancementStage.APPRENTICE.representativeClass();
    public static final PlayerClass STAGE_FIRST_CLASS = AdvancementStage.FIRST.representativeClass();
    public static final PlayerClass STAGE_SECOND_CLASS = AdvancementStage.SECOND.representativeClass();
    public static final PlayerClass STAGE_THIRD_CLASS = AdvancementStage.THIRD.representativeClass();
    public static final String TRAINING_MOB_TAG = "yichederrpg:class_training_mob";
    public static final String TRAINING_OWNER_TAG = "yichederrpg:class_training_owner";
    public static final String TRAINING_CLASS_TAG = "yichederrpg:class_training_class";



    private ClassQuestManager() {}

    public static boolean shouldShowInstructorAvailable(ServerPlayer player, String npcType) {
        return false;
    }

    public static boolean shouldShowInstructorInProgress(ServerPlayer player, String npcType) {
        return false;
    }

    public static boolean shouldShowInstructorTurnIn(ServerPlayer player, String npcType) {
        return false;
    }

    public static boolean handleInstructorInteract(ServerPlayer player, String npcType) {
        if (!isSkillInstructorNpcType(npcType) && PlayerClass.fromInstructorNpcType(npcType) == PlayerClass.NONE) return false;
        RpgPlayerBridge.sendClientMessage(player, Component.translatable("life_growth.yichederrpg.instructor"), false);
        return true;
    }

    public static boolean acceptQuest(ServerPlayer player, PlayerClass requestedClass) {
        RpgPlayerBridge.sendClientMessage(player, Component.translatable("life_growth.yichederrpg.instructor"), false);
        return false;
    }

    public static boolean forceClassChange(ServerPlayer player, PlayerClass playerClass) {
        RpgPlayerBridge.sendClientMessage(player, Component.translatable("life_growth.yichederrpg.instructor"), false);
        return false;
    }

    public static boolean forceStage(ServerPlayer player, int stage) {
        RpgPlayerBridge.sendClientMessage(player, Component.translatable("life_growth.yichederrpg.instructor"), false);
        return false;
    }

    public static PlayerClass stageClass(int stage) {
        return switch (stage) {
            case 1 -> STAGE_APPRENTICE_CLASS;
            case 2 -> STAGE_FIRST_CLASS;
            case 3 -> STAGE_SECOND_CLASS;
            case 4 -> STAGE_THIRD_CLASS;
            default -> PlayerClass.NONE;
        };
    }

    public static ClassQuestContainer data(ServerPlayer player) {
        return RpgPlayerBridge.classQuests(player);
    }

    public static void syncToClient(ServerPlayer player) {
        SyncClassQuestPacket.sync(player);
    }

    public static boolean isTrainingMob(Mob mob) {
        return mob.getPersistentData().getBooleanOr(TRAINING_MOB_TAG, false);
    }

    public static PlayerClass trainingMobClass(Mob mob) {
        return PlayerClass.fromId(mob.getPersistentData().getStringOr(TRAINING_CLASS_TAG, ""));
    }

    public static String trainingMobOwner(Mob mob) {
        return mob.getPersistentData().getStringOr(TRAINING_OWNER_TAG, "");
    }

    public static boolean isSkillInstructorNpcType(String npcType) {
        return SKILL_INSTRUCTOR_NPC_TYPE.equals(npcType);
    }

    public static boolean isNearSkillInstructor(ServerPlayer player) {
        return isNearNpcType(player, SKILL_INSTRUCTOR_NPC_TYPE);
    }

    public static boolean isNearClassInstructor(ServerPlayer player, PlayerClass instructorClass) {
        PlayerClass safeClass = instructorClass == null ? PlayerClass.NONE : instructorClass.baseClass();
        return safeClass.isFirstJob() && isNearNpcType(player, safeClass.instructorNpcType());
    }

    private static boolean isNearNpcType(ServerPlayer player, String npcType) {
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        if (npcType == null || npcType.isBlank()) {
            return false;
        }
        AABB bounds = player.getBoundingBox().inflate(8.0D);
        return !level.getEntitiesOfClass(Villager.class, bounds, villager ->
                npcType.equals(villager.getPersistentData().getStringOr("yichederrpg:npc_type", ""))
        ).isEmpty();
    }

    public static int secondaryTarget(PlayerClass playerClass) {
        return REQUIRED_SECONDARY;
    }

    public static String secondaryProgressKey(PlayerClass playerClass) {
        return "message.yichederrpg.class_quest_secondary_generic";
    }

    public static String secondaryObjectiveKey(PlayerClass playerClass) {
        return "screen.yichederrpg.class_quest_offer.objective.generic";
    }

    public static String secondaryHudKey(PlayerClass playerClass) {
        return "screen.yichederrpg.quest_hud.class_specialty_generic";
    }

    public static List<ItemRequirement> requirements(PlayerClass playerClass) {
        if (playerClass == null || playerClass == PlayerClass.NONE) {
            return List.of();
        }
        if (playerClass.isApprentice()) {
            return List.of(
                    new ItemRequirement(Items.IRON_INGOT, 12),
                    new ItemRequirement(Items.LEATHER, 8),
                    new ItemRequirement(Items.LAPIS_LAZULI, 8)
            );
        }
        if (playerClass.isFirstJob()) {
            return List.of(
                    new ItemRequirement(Items.IRON_INGOT, 48),
                    new ItemRequirement(Items.AMETHYST_SHARD, 24),
                    new ItemRequirement(Items.GUNPOWDER, 24)
            );
        }
        if (playerClass.isSecondJob()) {
            return List.of(
                    new ItemRequirement(Items.DIAMOND, 8),
                    new ItemRequirement(Items.ENDER_PEARL, 8),
                    new ItemRequirement(Items.BLAZE_POWDER, 32)
            );
        }
        if (playerClass.isThirdJob()) {
            return List.of(
                    new ItemRequirement(Items.NETHERITE_INGOT, 2),
                    new ItemRequirement(Items.BLAZE_ROD, 8),
                    new ItemRequirement(Items.ENDER_EYE, 4)
            );
        }
        return List.of();
    }

    public static void abortTraining(ServerPlayer player) {
        ClassQuestContainer container = data(player);
        if (!container.isTrainingActive()) {
            return;
        }
        ServerLevel trainingLevel = player.level().getServer().getLevel(ModDimensions.RPG_HUB_LEVEL);
        cleanupTrainingMobs(trainingLevel != null ? trainingLevel : player.level(), player.getStringUUID());
        container.stopTraining();
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.class_quest_training_failed"), false);
        syncToClient(player);
    }

    private static void cleanupTrainingMobs(ServerLevel level, String playerUuid) {
        level.getEntitiesOfClass(Mob.class, trainingArenaBounds(), mob ->
                isTrainingMob(mob) && playerUuid.equals(trainingMobOwner(mob))
        ).forEach(Mob::discard);
    }

    private static AABB trainingArenaBounds() {
        int r = HubIslandGenerator.TRAINING_ARENA_RADIUS + 3;
        return new AABB(
                HubIslandGenerator.TRAINING_ARENA_CENTER_X - r,
                HubIslandGenerator.TRAINING_ARENA_BASE_Y,
                HubIslandGenerator.TRAINING_ARENA_CENTER_Z - r,
                HubIslandGenerator.TRAINING_ARENA_CENTER_X + r,
                HubIslandGenerator.TRAINING_ARENA_BASE_Y + 10,
                HubIslandGenerator.TRAINING_ARENA_CENTER_Z + r
        );
    }

    public static int attributePointsPerLevel(ServerPlayer player) {
        return StageEquipmentService.attributePointsPerLevel(player);
    }

    public static int attributePointBudget(ServerPlayer player, int classLevel) {
        return StageEquipmentService.attributePointBudget(player, classLevel);
    }

    public static int permanentGrowthPoints(ServerPlayer player, int classLevel) {
        return StageEquipmentService.permanentGrowthPoints(player, classLevel);
    }

    public static boolean grantFirstJobStarterEquipment(ServerPlayer player) {
        return StageEquipmentService.grantFirstJobStarterEquipment(player);
    }

    public static boolean grantCurrentClassStarterEquipment(ServerPlayer player) {
        return StageEquipmentService.grantCurrentClassStarterEquipment(player);
    }

    public static boolean grantCurrentStageStarterEquipment(ServerPlayer player, ClassStarterEquipment.StarterFlow flow) {
        return StageEquipmentService.grantCurrentStageStarterEquipment(player, flow);
    }

    public static boolean claimCurrentStageStarterEquipment(ServerPlayer player, ClassStarterEquipment.StarterFlow flow) {
        return StageEquipmentService.claimCurrentStageStarterEquipment(player, flow);
    }

    /** Retired quest entry point; deliberately cannot grant progress or rewards. */
    @Deprecated(forRemoval = false)
    public static void recordRpgMonsterKill(ServerPlayer player) {}

    /** Retired quest entry point; deliberately cannot grant progress or rewards. */
    @Deprecated(forRemoval = false)
    public static void recordSecondaryProgress(ServerPlayer player) {}

    /** Retired quest entry point; deliberately cannot grant progress or rewards. */
    @Deprecated(forRemoval = false)
    public static void recordSecondaryProgress(ServerPlayer player, PlayerClass ignoredQuestClass) {}

    /** Retired quest entry point; deliberately cannot grant progress or rewards. */
    @Deprecated(forRemoval = false)
    public static void recordActiveSkillUse(ServerPlayer player) {}

    /** Retired quest entry point; deliberately cannot grant progress or rewards. */
    @Deprecated(forRemoval = false)
    public static void completeTraining(ServerPlayer player, PlayerClass playerClass) {}

    /** Old trial mobs may still exist in saves; stop the trial without promotion. */
    @Deprecated(forRemoval = false)
    public static void finishTrainingTrial(ServerPlayer player, PlayerClass playerClass) {
        abortTraining(player);
    }

    public record ItemRequirement(Item item, int count) {}
}
