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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class ArmorBreakSkill extends PassiveSkill {

    public ArmorBreakSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "armor_break"),
            Component.translatable("skill.yichederrpg.armor_break"),
            Rarity.UNCOMMON,
            10,
            PassiveTriggerType.ON_ATTACK
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 6;
    }

    @Override
    public Component getDescription(int level) {
        int armorReduction = (int)(5 + level * 1);
        return Component.translatable("skill.yichederrpg.armor_break.desc", armorReduction);
    }

    @Override
    public boolean canCast(Player player, int level) {
        return true;
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        LivingEntity target = context.target();
        if (target == null || player.level().isClientSide()) return;

        // Comment removed: encoding was corrupted.
        // Comment removed: encoding was corrupted.
        // Comment removed: encoding was corrupted.
        int duration = 60; // 3??
        int amplifier = Math.min(level - 1, 4);
        
        MobEffectInstance currentEffect = target.getEffect(MobEffects.MINING_FATIGUE);
        if (currentEffect != null) {
            amplifier = Math.min(currentEffect.getAmplifier() + 1, 4);
        }
        
        RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.MINING_FATIGUE, duration, amplifier, false, false, true));
        
        // Comment removed: encoding was corrupted.
        if (player.level() instanceof ServerLevel serverLevel) {
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.ARMOR_BREAK,
                    target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D),
                    0.6D, 5.0F + level, 0);
        }
    }
}
