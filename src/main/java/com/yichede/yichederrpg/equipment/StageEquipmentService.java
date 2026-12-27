package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.equipment.ClassStarterEquipment;
import com.yichede.yichederrpg.equipment.EquipmentProgression;
import com.yichede.yichederrpg.network.packet.SyncClassQuestPacket;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;


import com.yichede.yichederrpg.job.ClassQuestContainer;
import com.yichede.yichederrpg.job.PlayerClass;

/** Current life-rank equipment supplies; legacy quest progress is not consulted. */
public final class StageEquipmentService {
    private StageEquipmentService() {}

    public static int attributePointsPerLevel(ServerPlayer player) {
        int level = Math.max(1, player.experienceLevel);
        return attributePointBudget(player, level) - attributePointBudget(player, level - 1);
    }

    public static int attributePointBudget(ServerPlayer player, int classLevel) {
        return com.yichede.yichederrpg.progression.LifeGrowthRules.pointBudget(classLevel, RPGConfig.INSTANCE.pointsPerLevel.get());
    }

    public static int permanentGrowthPoints(ServerPlayer player, int classLevel) {
        return 0;
    }

    public static boolean grantFirstJobStarterEquipment(ServerPlayer player) {
        ClassQuestContainer container = RpgPlayerBridge.classQuests(player);
        if (!container.getCurrentClass().isFirstJob()) {
            return false;
        }
        if (grantFirstJobStarterEquipment(player, container.getCurrentClass()) <= 0) {
            return false;
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                "message.yichederrpg.first_job_starter_equipment_granted",
                container.getCurrentClass().displayName()
        ), false);
        return true;
    }

    public static boolean grantCurrentClassStarterEquipment(ServerPlayer player) {
        PlayerClass currentClass = RpgPlayerBridge.classQuests(player).getCurrentClass();
        if (currentClass == PlayerClass.NONE || currentClass.isApprentice() || currentClass.tier() <= 0) {
            return false;
        }
        if (grantClassStarterEquipment(player, currentClass) <= 0) {
            return false;
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                "message.yichederrpg.class_starter_equipment_granted",
                currentClass.displayName()
        ), false);
        return true;
    }

    public static boolean grantCurrentStageStarterEquipment(ServerPlayer player, ClassStarterEquipment.StarterFlow flow) {
        PlayerClass currentClass = RpgPlayerBridge.classQuests(player).getCurrentClass();
        int tier = currentClass.tier();
        if (currentClass == PlayerClass.NONE || currentClass.isApprentice() || tier <= 0) {
            return false;
        }
        ClassStarterEquipment.StarterFlow safeFlow = flow == null ? ClassStarterEquipment.StarterFlow.MELEE : flow;
        if (grantStageStarterEquipment(player, tier, safeFlow) <= 0) {
            return false;
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                "message.yichederrpg.class_starter_equipment_granted_flow",
                EquipmentProgression.stageName(tier),
                ClassStarterEquipment.flowName(safeFlow)
        ), false);
        return true;
    }

    public static boolean claimCurrentStageStarterEquipment(ServerPlayer player, ClassStarterEquipment.StarterFlow flow) {
        ClassQuestContainer container = RpgPlayerBridge.classQuests(player);
        PlayerClass currentClass = container.getCurrentClass();
        int tier = currentClass.tier();
        if (currentClass == PlayerClass.NONE || currentClass.isApprentice() || tier <= 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                    "message.yichederrpg.class_starter_equipment_flow_failed"
            ), true);
            return false;
        }
        if (container.hasClaimedStarterSupply(tier)) {
            ClassStarterEquipment.StarterFlow claimedFlow = ClassStarterEquipment.StarterFlow.fromId(container.getStarterSupplyFlow(tier));
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                    "message.yichederrpg.class_starter_equipment_already_claimed",
                    EquipmentProgression.stageName(tier),
                    ClassStarterEquipment.flowName(claimedFlow)
            ), true);
            return false;
        }

        ClassStarterEquipment.StarterFlow safeFlow = flow == null ? ClassStarterEquipment.StarterFlow.MELEE : flow;
        if (grantStageStarterEquipment(player, tier, safeFlow) <= 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                    "message.yichederrpg.class_starter_equipment_flow_failed"
            ), true);
            return false;
        }
        container.setStarterSupplyFlow(tier, safeFlow.id());
        SyncClassQuestPacket.sync(player);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                "message.yichederrpg.class_starter_equipment_granted_flow",
                EquipmentProgression.stageName(tier),
                ClassStarterEquipment.flowName(safeFlow)
        ), false);
        return true;
    }

    private static int grantClassStarterEquipment(ServerPlayer player, PlayerClass playerClass) {
        int granted = 0;
        for (ItemStack stack : ClassStarterEquipment.createSet(playerClass)) {
            if (!stack.isEmpty()) {
                addOrDrop(player, stack);
                granted++;
            }
        }
        return granted;
    }

    private static int grantStageStarterEquipment(ServerPlayer player, int tier, ClassStarterEquipment.StarterFlow flow) {
        int granted = 0;
        for (ItemStack stack : ClassStarterEquipment.createSet(tier, flow)) {
            if (!stack.isEmpty()) {
                addOrDrop(player, stack);
                granted++;
            }
        }
        return granted;
    }

    private static void addOrDrop(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
    }

    private static int grantFirstJobStarterEquipment(ServerPlayer player, PlayerClass playerClass) {
        return grantClassStarterEquipment(player, playerClass);
    }

}
