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

public class IronWillSkill extends PassiveSkill {

    public IronWillSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "iron_will"),
            Component.translatable("skill.yichederrpg.iron_will"),
            Rarity.UNCOMMON,
            10,
            PassiveTriggerType.ON_HURT
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 10 + level * 2; // SP: 12~30
    }

    @Override
    public Component getDescription(int level) {
        int damageReduction = (int)(15 + level * 2);
        int spCost = getStaminaCost(level);
        return Component.translatable("skill.yichederrpg.iron_will.desc", damageReduction, spCost);
    }

    @Override
    public boolean canCast(Player player, int level) {
        // Comment removed: encoding was corrupted.
        return (player.getHealth() / player.getMaxHealth()) < 0.30;
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        if (player.level().isClientSide()) return;

        if (player.level() instanceof ServerLevel serverLevel) {
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.GENERIC_GUARD_SELF,
                    player.position().add(0.0D, 1.0D, 0.0D), 1.0D, level, 0);
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.7f, 0.8f);
        }
    }

    public float reduceDamage(float damage, int level) {
        if (damage <= 0) {
            return 0;
        }
        float reduction = Math.min(0.50f, (15.0f + level * 2.0f) / 100.0f);
        return damage * (1.0f - reduction);
    }
}
