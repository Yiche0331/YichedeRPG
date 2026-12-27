package com.yichede.yichederrpg.firearm.skill;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.skill.PassiveSkill;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class SteadyGripSkill extends PassiveSkill {
    public SteadyGripSkill() {
        super(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "steady_grip"),
                Component.translatable("skill.yichederrpg.steady_grip"),
                Rarity.UNCOMMON, 5, Skill.PassiveTriggerType.CONTINUOUS);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable("skill.yichederrpg.steady_grip.desc",
                Math.round(level * 6.0F), Math.round(level * 5.5F));
    }
}
