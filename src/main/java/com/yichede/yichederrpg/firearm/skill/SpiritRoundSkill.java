package com.yichede.yichederrpg.firearm.skill;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.skill.PassiveSkill;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class SpiritRoundSkill extends PassiveSkill {
    public SpiritRoundSkill() {
        super(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "spirit_round"),
                Component.translatable("skill.yichederrpg.spirit_round"),
                Rarity.RARE, 5, Skill.PassiveTriggerType.CONTINUOUS);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable("skill.yichederrpg.spirit_round.desc",
                String.format(java.util.Locale.ROOT, "%.1f", level * 3.5F));
    }
}
