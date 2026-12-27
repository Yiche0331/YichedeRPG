package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class PrecisionShotSkill extends PassiveSkill {

    public PrecisionShotSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "precision_shot"),
            Component.translatable("skill.yichederrpg.precision_shot"),
            Rarity.COMMON,
            10,
            PassiveTriggerType.CONTINUOUS
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 5;
    }

    @Override
    public Component getDescription(int level) {
        int bonus = level * 5;
        return Component.translatable("skill.yichederrpg.precision_shot.desc", bonus);
    }

    @Override
    public PassiveTriggerType getPassiveTriggerType() {
        // Comment removed: encoding was corrupted.
        return PassiveTriggerType.NONE;
    }

    @Override
    public float modifyOutgoingProjectileDamage(Player player, int level, float originalDamage,
                                                 LivingEntity target) {
        // Comment removed: encoding was corrupted.
        float bonus = 1.0f + (level * 0.05f);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        if (runeLevel > 0 && target != null && player.hasLineOfSight(target)) {
            bonus += 0.025F * runeLevel;
        }
        float newDamage = originalDamage * bonus;

        if (YiCheDeRPG.LOGGER.isDebugEnabled()) {
            YiCheDeRPG.LOGGER.debug("[PrecisionShot] Lv{}: {} -> {} (x{})",
                level, originalDamage, newDamage, bonus);
        }
        return newDamage;
    }
}
