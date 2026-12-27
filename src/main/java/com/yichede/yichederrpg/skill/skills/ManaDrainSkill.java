package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

public class ManaDrainSkill extends PassiveSkill {

    public ManaDrainSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "mana_drain"),
            Component.translatable("skill.yichederrpg.mana_drain"),
            Rarity.RARE,
            10,
            PassiveTriggerType.ON_ATTACK
        );
    }

    @Override
    public Component getDescription(int level) {
        int mpRestore = (int)(5 + level * 0.5);
        return Component.translatable("skill.yichederrpg.mana_drain.desc", mpRestore);
    }

    @Override
    public boolean canCast(Player player, int level) {
        return true;
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        if (player.level().isClientSide()) return;

        var resourceAPI = RPGSystemAPI.getResourceAPI();
        if (resourceAPI.isEmpty()) return;

        // Comment removed: encoding was corrupted.
        double mpRestore = 5.0 + level * 0.5;
        
        double currentMana = resourceAPI.get().getCurrentMana(player);
        double maxMana = resourceAPI.get().getMaxMana(player);
        double newMana = Math.min(currentMana + mpRestore, maxMana);
        
        resourceAPI.get().setCurrentMana(player, newMana);
        
        // Comment removed: encoding was corrupted.
        if (player.level() instanceof ServerLevel serverLevel) {
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.MANA_DRAIN,
                    player.position().add(0.0D, 1.0D, 0.0D), 0.6D, level, 0);
        }
    }
}
