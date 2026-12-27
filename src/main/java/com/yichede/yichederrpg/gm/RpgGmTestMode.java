package com.yichede.yichederrpg.gm;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.LearnedSkill;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.network.packet.SyncSkillsPacket;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.skill.SkillContainer;
import com.yichede.yichederrpg.skill.rune.SkillRuneRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class RpgGmTestMode {
    private static final int TEST_PROGRESS_VALUE = 999_999;

    private RpgGmTestMode() {
    }

    public static boolean isEnabled(Player player) {
        if (player == null) {
            return false;
        }
        try {
            return RpgPlayerBridge.skills(player).isGmTestMode();
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    public static UnlockSummary enableAndUnlock(ServerPlayer player) {
        UnlockSummary summary = unlockAll(player);
        setEnabled(player, true);
        return summary;
    }

    public static void setEnabled(ServerPlayer player, boolean enabled) {
        if (player == null) {
            return;
        }
        SkillContainer container = RpgPlayerBridge.skills(player);
        container.setGmTestMode(enabled);
        if (enabled) {
            container.clearCooldowns();
        }
        SyncSkillsPacket.sync(player);
    }

    public static UnlockSummary unlockAll(ServerPlayer player) {
        if (player == null) {
            return new UnlockSummary(0, 0);
        }
        SkillContainer container = RpgPlayerBridge.skills(player);
        int skills = 0;
        var skillApi = RPGSystemAPI.getSkillAPI();
        if (skillApi.isPresent()) {
            for (Skill skill : skillApi.get().getAllSkills()) {
                if (skill == null) {
                    continue;
                }
                String skillId = skill.getStringId();
                int level = Math.max(1, skill.getMaxLevel());
                LearnedSkill current = container.getLearnedSkill(skillId);
                if (current == null || current.level() < level
                        || current.usageCount() < TEST_PROGRESS_VALUE
                        || current.booksUsed() < TEST_PROGRESS_VALUE) {
                    container.updateLearnedSkill(skillId,
                            new LearnedSkill(skillId, level, TEST_PROGRESS_VALUE, TEST_PROGRESS_VALUE));
                }
                skills++;
            }
        }

        int runes = 0;
        for (var rune : SkillRuneRegistry.all()) {
            container.unlockRune(rune.stringId(), rune.maxLevel());
            runes++;
        }
        container.clearCooldowns();
        SyncSkillsPacket.sync(player);
        return new UnlockSummary(skills, runes);
    }

    public record UnlockSummary(int skills, int runes) {
    }
}
