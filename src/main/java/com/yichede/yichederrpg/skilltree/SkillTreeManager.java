package com.yichede.yichederrpg.skilltree;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.network.packet.SyncSkillTreePacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class SkillTreeManager {
    private static final int RESET_SCROLL_COST = 1;

    private SkillTreeManager() {
    }

    public static void sync(ServerPlayer player, boolean openScreen) {
        pruneInvalidNodes(player);
        SkillTreeContainer tree = RpgPlayerBridge.skillTree(player);
        int total = SkillTreeRules.totalPoints(player);
        int spent = tree.spentPoints();
        RpgNetworkBridge.sendToPlayer(player, new SyncSkillTreePacket(
                tree.allRanks(),
                total,
                spent,
                RpgPlayerBridge.classQuests(player).getAdvancementStage().id(),
                Math.max(1, player.experienceLevel),
                openScreen
        ));
    }

    public static boolean unlockNode(ServerPlayer player, String nodeId) {
        pruneInvalidNodes(player);
        if (SkillTreeRules.totalPoints(player) <= 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_tree.locked"), true);
            sync(player, false);
            return false;
        }
        if (SkillTreeRules.availablePoints(player) <= 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_tree.no_points"), true);
            sync(player, false);
            return false;
        }

        String skillId = SkillTreeRules.skillIdFromNode(nodeId);
        SkillTreeNodeType type = SkillTreeRules.typeFromNode(nodeId);
        Skill skill = RPGSystemAPI.getSkillAPI()
                .flatMap(api -> api.getSkill(skillId))
                .orElse(null);
        if (skill == null || !RPGSystemAPI.getSkillAPI().map(api -> api.hasLearned(player, skillId)).orElse(false)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_tree.need_learned"), true);
            sync(player, false);
            return false;
        }
        if (!SkillTreeRules.isNodeAvailable(skill, type)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_tree.node_unavailable"), true);
            sync(player, false);
            return false;
        }

        SkillTreeContainer tree = RpgPlayerBridge.skillTree(player);
        if (!tree.increaseRank(nodeId, type.maxRank())) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_tree.max_rank"), true);
            sync(player, false);
            return false;
        }

        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                "message.yichederrpg.skill_tree.unlocked",
                skill.getDisplayName(),
                Component.translatable(type.translationKey()),
                tree.getRank(nodeId),
                type.maxRank()
        ), true);
        sync(player, false);
        return true;
    }

    public static void reset(ServerPlayer player) {
        RpgPlayerBridge.skillTree(player).clear();
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_tree.reset"), true);
        sync(player, false);
    }

    public static boolean resetWithCost(ServerPlayer player) {
        pruneInvalidNodes(player);
        SkillTreeContainer tree = RpgPlayerBridge.skillTree(player);
        if (tree.spentPoints() <= 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_tree.reset_no_points"), true);
            sync(player, false);
            return false;
        }

        boolean consumedCost = false;
        if (!player.getAbilities().instabuild) {
            int held = countResetScrolls(player);
            if (held < RESET_SCROLL_COST) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                        "message.yichederrpg.skill_tree.reset_missing_item",
                        RESET_SCROLL_COST
                ), true);
                sync(player, false);
                return false;
            }
            consumeResetScrolls(player, RESET_SCROLL_COST);
            consumedCost = true;
        }

        tree.clear();
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, consumedCost
                ? Component.translatable("message.yichederrpg.skill_tree.reset_cost", RESET_SCROLL_COST)
                : Component.translatable("message.yichederrpg.skill_tree.reset"), true);
        sync(player, false);
        return true;
    }

    public static int resetScrollCost() {
        return RESET_SCROLL_COST;
    }

    public static void pruneInvalidNodes(ServerPlayer player) {
        SkillTreeContainer tree = RpgPlayerBridge.skillTree(player);
        RPGSystemAPI.getSkillAPI().ifPresent(api -> {
            tree.removeIf(nodeId -> {
                String skillId = SkillTreeRules.skillIdFromNode(nodeId);
                Skill skill = api.getSkill(skillId).orElse(null);
                return skillId.isBlank()
                        || skill == null
                        || !api.hasLearned(player, skillId)
                        || !SkillTreeRules.isNodeAvailable(skill, SkillTreeRules.typeFromNode(nodeId));
            });
            for (var entry : java.util.List.copyOf(tree.allRanks().entrySet())) {
                int maxRank = SkillTreeRules.typeFromNode(entry.getKey()).maxRank();
                if (entry.getValue() > maxRank) {
                    tree.setRank(entry.getKey(), maxRank);
                }
            }
        });
    }

    private static int countResetScrolls(ServerPlayer player) {
        int count = 0;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.is(ModItems.SKILL_TREE_RESET_SCROLL.get())) {
                count += stack.getCount();
            }
        }
        for (ItemStack stack : java.util.List.of(player.getOffhandItem())) {
            if (stack.is(ModItems.SKILL_TREE_RESET_SCROLL.get())) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void consumeResetScrolls(ServerPlayer player, int amount) {
        int remaining = amount;
        remaining = consumeResetScrolls(player.getInventory().getNonEquipmentItems(), remaining);
        if (remaining > 0) {
            consumeResetScrolls(java.util.List.of(player.getOffhandItem()), remaining);
        }
        player.getInventory().setChanged();
    }

    private static int consumeResetScrolls(Iterable<ItemStack> stacks, int remaining) {
        for (ItemStack stack : stacks) {
            if (remaining <= 0) {
                return 0;
            }
            if (!stack.is(ModItems.SKILL_TREE_RESET_SCROLL.get())) {
                continue;
            }
            int consumed = Math.min(remaining, stack.getCount());
            stack.shrink(consumed);
            remaining -= consumed;
        }
        return remaining;
    }
}
