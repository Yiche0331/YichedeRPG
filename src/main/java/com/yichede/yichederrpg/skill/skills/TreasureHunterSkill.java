package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

public class TreasureHunterSkill extends PassiveSkill {

    public TreasureHunterSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "treasure_hunter"),
            Component.translatable("skill.yichederrpg.treasure_hunter"),
            Rarity.EPIC,
            10,
            PassiveTriggerType.CONTINUOUS
        );
    }

    @Override
    public Component getDescription(int level) {
        int dropRate = (int)(10 + level * 2);
        int rarityBonus = (int)(5 + level * 1);
        return Component.translatable("skill.yichederrpg.treasure_hunter.desc", dropRate, rarityBonus);
    }

    @Override
    public boolean canCast(Player player, int level) {
        return false;
    }
    
    public static double getDropRateBonus(Player player, int level) {
        // 10% base bonus plus 2% per skill level.
        int runeLevel = SkillRuneHooks.variantLevel(player, "yichederrpg:treasure_hunter");
        return 0.10 + level * 0.02 + runeLevel * 0.01;
    }
    
    public static double getRarityBonus(Player player, int level) {
        // 5% base bonus plus 1% per skill level.
        int runeLevel = SkillRuneHooks.variantLevel(player, "yichederrpg:treasure_hunter");
        return 0.05 + level * 0.01 + runeLevel * 0.0125;
    }
}
