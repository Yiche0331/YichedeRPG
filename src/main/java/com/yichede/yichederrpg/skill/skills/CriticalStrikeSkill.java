package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillCastContext;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellDamage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class CriticalStrikeSkill extends PassiveSkill {

    public CriticalStrikeSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "critical_strike"),
            Component.translatable("skill.yichederrpg.critical_strike"),
            Rarity.RARE,
            10,
            PassiveTriggerType.ON_ATTACK
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 10;
    }

    @Override
    public Component getDescription(int level) {
        int critChance = (int)(5 + level * 0.5);
        int critDamage = (int)(150 + level * 5);
        return Component.translatable("skill.yichederrpg.critical_strike.desc", critChance, critDamage);
    }

    @Override
    public boolean canCast(Player player, int level) {
        // Comment removed: encoding was corrupted.
        float baseCritChance = 0.05f;
        float levelBonus = level * 0.005f;
        float finalCritChance = baseCritChance + levelBonus;
        
        return player.getRandom().nextFloat() < finalCritChance;
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        LivingEntity target = context.target();
        if (target == null || player.level().isClientSide()) return;

        ServerLevel serverLevel = (ServerLevel) player.level();
        
        // Comment removed: encoding was corrupted.
        float critMultiplier = 1.5f + (level * 0.05f);
        float physicalAttack = SkillCastContext.create(player, level)
                .map(SkillCastContext::physicalAttack)
                .orElse(0.0D)
                .floatValue();
        
        // Comment removed: encoding was corrupted.
        float baseDamage = context.damage();
        float extraDamage = baseDamage * (critMultiplier - 1.0f) + physicalAttack * 0.12f;
        float cappedDamage = Math.min(extraDamage, (float) target.getMaxHealth() * 0.10f);
        extraDamage = Math.max(1.0f, cappedDamage);
        
        // Comment removed: encoding was corrupted.
        SpellDamage.physical(serverLevel, player, target, extraDamage);
        
        // Comment removed: encoding was corrupted.
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.GENERIC_CRIT_HIT,
                target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D),
                1.0D, 1.0F + level * 0.2F, 0);
        
        // Comment removed: encoding was corrupted.
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
            SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0f, 1.2f);
    }
}
