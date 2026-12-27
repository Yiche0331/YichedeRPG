package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class LifeStealSkill extends PassiveSkill {

    public LifeStealSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "life_steal"),
            Component.translatable("skill.yichederrpg.life_steal"),
            Rarity.UNCOMMON,
            5,
            PassiveTriggerType.ON_ATTACK
        );
    }

    @Override
    public Component getDescription(int level) {
        float percent = level * 2.0f;
        return Component.translatable("skill.yichederrpg.life_steal.desc", String.format("%.1f", percent));
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        float damage = context.damage();
        if (damage <= 0) return;

        float healAmount = damage * (level * 0.02f);
        if (healAmount > 0) {
            RpgDamageBridge.heal(player, healAmount);
            playDrainEffect(player, level, context.target());
        }
    }

    private static void playDrainEffect(Player player, int level, LivingEntity target) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 playerCenter = player.position().add(0.0D, player.getBbHeight() * 0.55D, 0.0D);
        if (target != null) {
            Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.LIFE_STEAL_DRAIN,
                    targetCenter, playerCenter, Math.max(0.8D, target.getBbWidth() + 0.35D),
                    0.8F + level * 0.05F, 0);
        }
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.HEAL_PULSE,
                playerCenter, 0.85D, 0.65F + level * 0.05F, 0);
    }
}
