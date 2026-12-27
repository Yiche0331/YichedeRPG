package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

public class EvasionSkill extends PassiveSkill {

    public EvasionSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "evasion"),
            Component.translatable("skill.yichederrpg.evasion"),
            Rarity.RARE,
            10,
            PassiveTriggerType.ON_HURT
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 8 + level; // SP: 9~18
    }

    @Override
    public Component getDescription(int level) {
        int evadeChance = (int)(10 + level * 1.5);
        int spCost = getStaminaCost(level);
        return Component.translatable("skill.yichederrpg.evasion.desc", evadeChance, spCost);
    }

    @Override
    public boolean canCast(Player player, int level) {
        // Comment removed: encoding was corrupted.
        float baseEvadeChance = 0.10f;
        float levelBonus = level * 0.015f;
        float finalEvadeChance = baseEvadeChance + levelBonus;
        
        return player.getRandom().nextFloat() < finalEvadeChance;
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        if (player.level().isClientSide()) return;

        // Comment removed: encoding was corrupted.
        // Comment removed: encoding was corrupted.
        
        ServerLevel serverLevel = (ServerLevel) player.level();
        
        // Comment removed: encoding was corrupted.
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.GENERIC_CLOUD_SELF,
                player.position().add(0.0D, 1.0D, 0.0D), 1.0D, level, 0);
        
        // Comment removed: encoding was corrupted.
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6f, 1.5f);
        
        // Client-side localized message is handled elsewhere.
        // localized client message removed
    }
}
