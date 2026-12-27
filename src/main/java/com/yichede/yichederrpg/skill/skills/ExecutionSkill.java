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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Locale;

public class ExecutionSkill extends PassiveSkill {

    public ExecutionSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "execution"),
                Component.translatable("skill.yichederrpg.execution"),
                Rarity.EPIC,
                10,
                PassiveTriggerType.ON_ATTACK
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 12 + level;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(30, 58 - level * 2);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.execution",
                format(healthThreshold(level) * 100.0D),
                format(damageMultiplier(level) * 100.0D),
                format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return AssassinSkillHelper.hasUsableDagger(player);
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        LivingEntity target = context.target();
        if (target == null || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.EXECUTION_MARK,
                target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D),
                target.getBbWidth(), Math.max(1.0F, target.getBbHeight()), 0);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.WITHER_HURT, SoundSource.PLAYERS, 0.45F, 1.75F);
    }

    public static double healthThreshold(int level) {
        return Math.min(0.28D, 0.18D + level * 0.008D);
    }

    public static double damageMultiplier(int level) {
        return 0.22D + level * 0.035D;
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
