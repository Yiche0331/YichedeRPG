package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.skill.PassiveSkill;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

public class BerserkSkill extends PassiveSkill {

    public BerserkSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "berserk"),
            Component.translatable("skill.yichederrpg.berserk"),
            Rarity.RARE,
            10,
            PassiveTriggerType.NONE
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 8;
    }

    @Override
    public Component getDescription(int level) {
        double factor = level == 10 ? 1.5 : (0.1 * level + 0.5);
        return Component.translatable("skill.yichederrpg.berserk.desc", String.format("%.1f", factor));
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
    }
    
    public float getDamageMultiplier(Player player, int level) {
        float lostHpPercent = (1.0f - (player.getHealth() / player.getMaxHealth())) * 100f;
        float effectiveLost = Math.min(lostHpPercent, 75f);
        double factor = level == 10 ? 1.5 : (0.1 * level + 0.5);
        
        return 1.0f + (float)(effectiveLost * factor / 100f);
    }
}
