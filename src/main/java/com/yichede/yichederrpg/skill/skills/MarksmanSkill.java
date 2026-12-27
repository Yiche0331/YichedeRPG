package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class MarksmanSkill extends PassiveSkill {

    private static final double MAX_EFFECTIVE_DISTANCE = 30.0;
    private static final double MIN_DISTANCE_THRESHOLD = 5.0;
    private static final double MAX_BONUS_DISTANCE = MAX_EFFECTIVE_DISTANCE - MIN_DISTANCE_THRESHOLD;

    public MarksmanSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "marksman"),
            Component.translatable("skill.yichederrpg.marksman"),
            Rarity.LEGENDARY,
            5,
            PassiveTriggerType.NONE
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 10;
    }

    @Override
    public Component getDescription(int level) {
        double bonusPerBlock = level * 1.5;
        int maxBonus = (int)(bonusPerBlock * MAX_BONUS_DISTANCE);
        return Component.translatable("skill.yichederrpg.marksman.desc", 
            String.format("%.1f", bonusPerBlock), maxBonus);
    }

    @Override
    public float modifyOutgoingProjectileDamage(Player player, int level, float originalDamage,
                                                 LivingEntity target) {
        double distance = player.distanceTo(target);
        
        // Comment removed: encoding was corrupted.
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        double minDistance = Math.max(2.0D, MIN_DISTANCE_THRESHOLD - runeLevel);
        if (distance < minDistance) return originalDamage;
        
        // Comment removed: encoding was corrupted.
        double effectiveDistance = Math.min(distance - minDistance, MAX_BONUS_DISTANCE + runeLevel * 2.0D);
        
        // Bonus increases by 1.5% per skill level for each effective distance block.
        double bonusPerBlock = level * 0.015;
        float damageMultiplier = 1.0f + (float)(effectiveDistance * bonusPerBlock);
        
        float newDamage = originalDamage * damageMultiplier;

        if (YiCheDeRPG.LOGGER.isDebugEnabled()) {
            YiCheDeRPG.LOGGER.debug("[Marksman] Lv{}: distance={}, damage {} -> {} (multiplier={})",
                level, distance, originalDamage, newDamage, damageMultiplier);
        }
        return newDamage;
    }
}
