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

public class PoisonTouchSkill extends PassiveSkill {

    public PoisonTouchSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "poison_touch"),
            Component.translatable("skill.yichederrpg.poison_touch"),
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
        int amplifier = amplifier(level);
        int duration = durationSeconds(level);
        return Component.translatable("skill.yichederrpg.poison_touch.desc", duration, (amplifier + 1));
    }

    @Override
    public boolean canCast(Player player, int level) {
        return player.getRandom().nextFloat() < triggerChance(level);
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        LivingEntity target = context.target();
        if (target == null) return;
        
        int amplifier = amplifier(level);
        int duration = durationSeconds(level) * 20;
        
        RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.POISON, duration, amplifier));
        if (player.level() instanceof ServerLevel serverLevel) {
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.POISON_TOUCH_VENOM,
                    target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D),
                    Math.max(0.7D, target.getBbWidth() + 0.25D), 0.85F + amplifier * 0.18F, 0);
        }
    }

    private static float triggerChance(int level) {
        return Math.min(0.26F, 0.14F + level * 0.012F);
    }

    private static int amplifier(int level) {
        return Math.min(2, Math.max(0, (level - 1) / 4));
    }

    private static int durationSeconds(int level) {
        return level >= 8 ? 4 : 3;
    }
}
