package com.yichede.yichederrpg.skill.rune;

import com.yichede.yichederrpg.api.skill.SkillRuneDefinition;
import com.yichede.yichederrpg.network.packet.SyncSkillRunesPacket;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.skill.SkillContainer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Optional;

public final class SkillRuneManager {
    private SkillRuneManager() {
    }

    public static List<SkillRuneDefinition> definitionsForSkill(String skillId) {
        return SkillRuneRegistry.forSkill(skillId);
    }

    public static Optional<SkillRuneDefinition> equippedRune(Player player, String skillId) {
        if (player == null || skillId == null || skillId.isBlank()) {
            return Optional.empty();
        }
        SkillContainer container = RpgPlayerBridge.skills(player);
        return SkillRuneRegistry.get(container.getEquippedRune(skillId))
                .filter(definition -> definition.matchesSkill(skillId))
                .filter(definition -> container.hasUnlockedRune(definition.stringId()));
    }

    public static int equippedRuneLevel(Player player, String skillId) {
        return equippedRune(player, skillId)
                .map(definition -> RpgPlayerBridge.skills(player).getRuneLevel(definition.stringId()))
                .orElse(0);
    }

    public static boolean unlockRune(Player player, String runeId, int level) {
        if (player == null) {
            return false;
        }
        Optional<SkillRuneDefinition> definition = SkillRuneRegistry.get(runeId);
        if (definition.isEmpty()) {
            return false;
        }
        SkillRuneDefinition rune = definition.get();
        RpgPlayerBridge.skills(player).unlockRune(rune.stringId(), rune.clampLevel(level));
        sync(player);
        return true;
    }

    public static EquipResult equipRune(Player player, String skillId, String runeId) {
        if (player == null || skillId == null || skillId.isBlank()) {
            return EquipResult.UNKNOWN_SKILL;
        }

        SkillContainer container = RpgPlayerBridge.skills(player);
        if (!container.hasLearned(skillId)) {
            return EquipResult.SKILL_NOT_LEARNED;
        }

        if (runeId == null || runeId.isBlank()) {
            container.clearEquippedRune(skillId);
            sync(player);
            return EquipResult.SUCCESS;
        }

        Optional<SkillRuneDefinition> definition = SkillRuneRegistry.get(runeId);
        if (definition.isEmpty()) {
            return EquipResult.UNKNOWN_RUNE;
        }
        SkillRuneDefinition rune = definition.get();
        if (!rune.matchesSkill(skillId)) {
            return EquipResult.WRONG_SKILL;
        }
        if (!container.hasUnlockedRune(rune.stringId())) {
            return EquipResult.RUNE_LOCKED;
        }

        container.setEquippedRune(skillId, rune.stringId());
        sync(player);
        return EquipResult.SUCCESS;
    }

    private static void sync(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            SyncSkillRunesPacket.sync(serverPlayer);
        }
    }

    public enum EquipResult {
        SUCCESS,
        UNKNOWN_SKILL,
        SKILL_NOT_LEARNED,
        UNKNOWN_RUNE,
        WRONG_SKILL,
        RUNE_LOCKED
    }
}
