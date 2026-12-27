package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.resource.VoidLethalityHandler;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

public class HealthRegenSkill extends PassiveSkill {

    public HealthRegenSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "health_regen"),
            Component.translatable("skill.yichederrpg.health_regen"),
            Rarity.RARE,
            5,
            PassiveTriggerType.CONTINUOUS
        );
    }

    @Override
    public int getCooldown(int level) {
        return 100 - (level - 1) * 10; // 5秒 -> 3秒 觸發一次
    }

    @Override
    public Component getDescription(int level) {
        float amount = 0.5f + (level - 1) * 0.5f;
        float seconds = getCooldown(level) / 20.0f;
        return Component.translatable("skill.yichederrpg.health_regen.desc", String.format("%.1f", seconds), String.format("%.1f", amount));
    }

    @Override
    public void onPassiveTick(Player player, int level) {
        if (VoidLethalityHandler.shouldBlockHealing(player)) {
            return;
        }
        float before = player.getHealth();
        float amount = 0.5f + (level - 1) * 0.5f;
        RpgDamageBridge.heal(player, amount);
        if (player.getHealth() > before && player.level() instanceof ServerLevel serverLevel) {
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.HEALTH_REGEN_TICK,
                    player.position().add(0.0D, 0.95D, 0.0D), 0.75D, 0.55F + level * 0.08F, 0);
        }
    }
}
