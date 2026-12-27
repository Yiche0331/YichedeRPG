package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellDamage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class SteadyAimSkill extends PassiveSkill {

    public SteadyAimSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "steady_aim"),
            Component.translatable("skill.yichederrpg.steady_aim"),
            Rarity.UNCOMMON,
            10,
            PassiveTriggerType.ON_PROJECTILE_HIT
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 8;
    }

    @Override
    public Component getDescription(int level) {
        int critChance = level * 3;
        int critDmg = 150 + level * 10;
        return Component.translatable("skill.yichederrpg.steady_aim.desc", critChance, critDmg);
    }

    @Override
    public boolean canCast(Player player, int level) {
        // Comment removed: encoding was corrupted.
        float critChance = level * 0.03f;
        return player.getRandom().nextFloat() < critChance;
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        LivingEntity target = context.target();
        if (target == null || player.level().isClientSide()) return;

        ServerLevel serverLevel = (ServerLevel) player.level();
        
        // Comment removed: encoding was corrupted.
        float critMultiplier = 1.5f + (level * 0.1f);
        float extraDamage = context.damage() * (critMultiplier - 1.0f);
        
        // Comment removed: encoding was corrupted.
        SpellDamage.physical(serverLevel, player, target, extraDamage);
        
        // Comment removed: encoding was corrupted.
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.GENERIC_CRIT_HIT,
                target.position().add(0.0D, target.getBbHeight() * 0.8D, 0.0D),
                0.6D, 1.0F + level * 0.2F, 0);
        
        // Comment removed: encoding was corrupted.
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
            SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0f, 1.5f);

        if (YiCheDeRPG.LOGGER.isDebugEnabled()) {
            YiCheDeRPG.LOGGER.debug("[Steady Aim] Lv{}: critical projectile bonus damage={}", level, extraDamage);
        }
    }
}
