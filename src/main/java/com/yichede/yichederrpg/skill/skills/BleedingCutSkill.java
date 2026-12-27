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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Locale;

public class BleedingCutSkill extends PassiveSkill {

    public BleedingCutSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "bleeding_cut"),
                Component.translatable("skill.yichederrpg.bleeding_cut"),
                Rarity.RARE,
                10,
                PassiveTriggerType.ON_ATTACK
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 6;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(14, 28 - level);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.bleeding_cut",
                format(triggerChance(level) * 100.0F),
                format(duration(level) / 20.0D),
                amplifier(level) + 1,
                format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return AssassinSkillHelper.hasUsableDagger(player)
                && player.getRandom().nextFloat() < triggerChance(level);
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        LivingEntity target = context.target();
        if (target == null) {
            return;
        }
        RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WITHER, duration(level), amplifier(level), false, true, true));
        if (player.level() instanceof ServerLevel serverLevel) {
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.BLEEDING_CUT_WOUND,
                    target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D),
                    target.getBbWidth(), Math.max(1.0F, target.getBbHeight()), 0);
            serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.55F, 1.75F);
        }
    }

    private static float triggerChance(int level) {
        return Math.min(0.48F, 0.20F + level * 0.028F);
    }

    private static int duration(int level) {
        return 60 + level * 8;
    }

    private static int amplifier(int level) {
        return Math.min(2, level / 4);
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
