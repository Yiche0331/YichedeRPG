package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.resource.VoidLethalityHandler;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

public class HealPassiveSkill extends PassiveSkill {

    public HealPassiveSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "heal"),
            Component.translatable("skill.yichederrpg.heal"),
            Rarity.UNCOMMON,
            10,
            PassiveTriggerType.ON_HURT
        );
    }

    @Override
    public int getManaCost(int level) {
        return 20;
    }

    @Override
    public int getCooldown(int level) {
        return 400; // 20秒
    }

    @Override
    public Component getDescription(int level) {
        float healPercent = 20.0f + (level * 5.0f); 
        return Component.translatable("skill.yichederrpg.heal.desc", String.format("%.1f", healPercent));
    }

    @Override
    public boolean canCast(Player player, int level) {
        return player.getHealth() < player.getMaxHealth() * 0.4f;
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        if (player.level().isClientSide()) return;
        if (VoidLethalityHandler.shouldBlockHealing(player)) return;

        float healPercent = 0.20f + (level * 0.05f);
        float healAmount = player.getMaxHealth() * healPercent;
        RpgDamageBridge.heal(player, healAmount);

        if (player.level() instanceof ServerLevel serverLevel) {
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.HEAL_PULSE,
                    player.position().add(0.0D, 1.0D, 0.0D), 1.0D);
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.2f);
        }
    }
}
