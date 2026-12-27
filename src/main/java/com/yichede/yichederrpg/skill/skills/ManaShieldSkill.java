package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.AccessorySpecialEffectHandler;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

public class ManaShieldSkill extends PassiveSkill {

    public ManaShieldSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "mana_shield"),
            Component.translatable("skill.yichederrpg.mana_shield"),
            Rarity.RARE,
            10,
            PassiveTriggerType.ON_HURT
        );
    }

    @Override
    public Component getDescription(int level) {
        double efficiency = level == 10 ? 2.0 : (1.0 + level * 0.1);
        return Component.translatable("skill.yichederrpg.mana_shield.desc", String.format("%.1f", efficiency));
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
    }
    
    public float absorbDamage(Player player, int level, float damage) {
        if (damage <= 0) return 0;
        
        var resourceAPI = RPGSystemAPI.getResourceAPI();
        if (resourceAPI.isEmpty()) return damage;
        
        double currentMana = resourceAPI.get().getCurrentMana(player);
        if (currentMana <= 0) return damage;
        
        double efficiency = level == 10 ? 2.0 : (1.0 + level * 0.1);
        
        double neededMana = damage / efficiency;
        double consumedMana = Math.min(currentMana, neededMana);
        float absorbedDamage = (float)(consumedMana * efficiency);
        
        resourceAPI.get().consumeMana(player, consumedMana);
        AccessorySpecialEffectHandler.refundManaShield(player, consumedMana);
        if (absorbedDamage > 0.0F && player.level() instanceof ServerLevel serverLevel) {
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.MANA_SHIELD_ABSORB,
                    player.position().add(0.0D, player.getBbHeight() * 0.55D, 0.0D),
                    0.95D, 0.70F + level * 0.04F, 0);
        }
        
        return Math.max(0, damage - absorbedDamage);
    }
}
