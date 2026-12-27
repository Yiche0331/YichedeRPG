package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

public class ExperienceMasterSkill extends PassiveSkill {

    public ExperienceMasterSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "experience_master"),
            Component.translatable("skill.yichederrpg.experience_master"),
            Rarity.EPIC,
            10,
            PassiveTriggerType.CONTINUOUS
        );
    }

    @Override
    public Component getDescription(int level) {
        int expBonus = (int)(15 + level * 3);
        return Component.translatable("skill.yichederrpg.experience_master.desc", expBonus);
    }

    @Override
    public boolean canCast(Player player, int level) {
        return false;
    }
    
    public static double getExperienceMultiplier(int level) {
        // 15% base bonus plus 3% per skill level.
        return 1.0 + 0.15 + level * 0.03;
    }

    public static double getExperienceMultiplier(Player player, int level) {
        int runeLevel = SkillRuneHooks.variantLevel(player, "yichederrpg:experience_master");
        return getExperienceMultiplier(level) + runeLevel * 0.02D;
    }
}
