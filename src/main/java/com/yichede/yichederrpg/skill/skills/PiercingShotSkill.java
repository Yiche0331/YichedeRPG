package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class PiercingShotSkill extends PassiveSkill {

    public PiercingShotSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "piercing_shot"),
            Component.translatable("skill.yichederrpg.piercing_shot"),
            Rarity.RARE,
            5,
            PassiveTriggerType.NONE
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 7;
    }

    @Override
    public Component getDescription(int level) {
        int penetration = level * 8;
        return Component.translatable("skill.yichederrpg.piercing_shot.desc", penetration);
    }

    @Override
    public float modifyOutgoingProjectileDamage(Player player, int level, float originalDamage,
                                                 LivingEntity target) {
        // Comment removed: encoding was corrupted.
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        float penetrationPercent = level * 0.08f + runeLevel * 0.035F;
        
        // Comment removed: encoding was corrupted.
        float targetArmor = target.getArmorValue();
        if (targetArmor <= 0) return originalDamage;
        
        // Comment removed: encoding was corrupted.
        // Comment removed: encoding was corrupted.
        // Comment removed: encoding was corrupted.
        float ignoredArmor = targetArmor * penetrationPercent;
        float originalReduction = targetArmor / (targetArmor + 10.0f);
        float reducedArmor = Math.max(0, targetArmor - ignoredArmor);
        float newReduction = reducedArmor / (reducedArmor + 10.0f);
        
        // Comment removed: encoding was corrupted.
        // Comment removed: encoding was corrupted.
        float damageMultiplier = (1.0f - newReduction) / (1.0f - originalReduction);
        damageMultiplier = Math.max(1.0f, damageMultiplier);
        
        float newDamage = originalDamage * damageMultiplier;

        if (YiCheDeRPG.LOGGER.isDebugEnabled()) {
            YiCheDeRPG.LOGGER.debug("[Piercing Shot] Lv{}: armor={}, penetration={}%, damage {} -> {}",
                level, (int)targetArmor, (int)(penetrationPercent * 100), originalDamage, newDamage);
        }
        return newDamage;
    }
}
