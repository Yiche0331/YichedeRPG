package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

public class BerserkerSoulSkill extends PassiveSkill {

    public BerserkerSoulSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "berserker_soul"),
            Component.translatable("skill.yichederrpg.berserker_soul"),
            Rarity.EPIC,
            10,
            PassiveTriggerType.CONTINUOUS
        );
    }

    @Override
    public Component getDescription(int level) {
        double attackSpeed = 5 + level * 0.5;
        double moveSpeed = 3 + level * 0.3;
        return Component.translatable("skill.yichederrpg.berserker_soul.desc", 
            String.format("%.1f", attackSpeed), String.format("%.1f", moveSpeed));
    }

    @Override
    public int getCooldown(int level) {
        return 20;
    }

    @Override
    public boolean canCast(Player player, int level) {
        return player.getHealth() < player.getMaxHealth();
    }

    @Override
    public void onPassiveTick(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        double maxHealth = Math.max(1.0D, player.getMaxHealth());
        double missingRatio = Math.max(0.0D, 1.0D - player.getHealth() / maxHealth);
        if (missingRatio <= 0.02D) {
            return;
        }
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.BERSERKER_SOUL_SURGE,
                player.position().add(0.0D, 0.85D, 0.0D),
                0.75D + missingRatio * 0.55D,
                (float) (0.55D + missingRatio * 0.65D + level * 0.03D),
                0);
    }
    
    public static double getAttackSpeedBonus(Player player, int level) {
        double currentHealth = player.getHealth();
        double maxHealth = player.getMaxHealth();
        double healthPercent = currentHealth / maxHealth;
        double missingHealthPercent = 1.0 - healthPercent;
        
        // Comment removed: encoding was corrupted.
        int runeLevel = SkillRuneHooks.variantLevel(player, "yichederrpg:berserker_soul");
        double bonusPerTenPercent = 0.05 + level * 0.005 + runeLevel * 0.0025;
        return (missingHealthPercent * 10) * bonusPerTenPercent;
    }
    
    public static double getMoveSpeedBonus(Player player, int level) {
        double currentHealth = player.getHealth();
        double maxHealth = player.getMaxHealth();
        double healthPercent = currentHealth / maxHealth;
        double missingHealthPercent = 1.0 - healthPercent;
        
        // Comment removed: encoding was corrupted.
        int runeLevel = SkillRuneHooks.variantLevel(player, "yichederrpg:berserker_soul");
        double bonusPerTenPercent = 0.03 + level * 0.003 + runeLevel * 0.0015;
        return (missingHealthPercent * 10) * bonusPerTenPercent;
    }
}
