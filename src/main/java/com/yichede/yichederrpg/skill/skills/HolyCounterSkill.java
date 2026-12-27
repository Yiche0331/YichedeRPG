package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellDamage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

public class HolyCounterSkill extends PassiveSkill {

    public HolyCounterSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "holy_counter"),
            Component.translatable("skill.yichederrpg.holy_counter"),
            Rarity.EPIC,
            5,
            PassiveTriggerType.ON_HURT
        );
    }

    @Override
    public int getManaCost(int level) {
        return 15;
    }

    @Override
    public int getCooldown(int level) {
        return 200 - (level - 1) * 20; 
    }

    @Override
    public Component getDescription(int level) {
        float damage = 4.0f + level * 2.0f;
        return Component.translatable("skill.yichederrpg.holy_counter.desc", String.format("%.1f", damage));
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        if (player.level().isClientSide()) return;
        
        ServerLevel serverLevel = (ServerLevel) player.level();
        float damage = 4.0f + level * 2.0f;

        SkillVisualEffects.play(serverLevel, SkillVisualEffects.GENERIC_ENCHANT_HIT,
                player.position().add(0.0D, 1.0D, 0.0D), 1.0D, level, 0);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.PLAYERS, 1.0f, 1.5f);

        for (net.minecraft.world.entity.LivingEntity entity : SpellArea.livingTargets(serverLevel, player, player.position(), 3.0D, 3.0D)) {
            SpellDamage.magic(serverLevel, player, entity, damage);
        }
    }
}
