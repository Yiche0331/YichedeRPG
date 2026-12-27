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

public class BackstabMasterySkill extends PassiveSkill {

    public BackstabMasterySkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "backstab_mastery"),
                Component.translatable("skill.yichederrpg.backstab_mastery"),
                Rarity.RARE,
                10,
                PassiveTriggerType.ON_ATTACK
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 7 + level;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(8, 16 - level);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.backstab_mastery",
                format(damageBonus(level) * 100.0D),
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
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.GENERIC_SWEEP_HIT,
                target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D),
                target.getBbWidth(), Math.max(1.0F, target.getBbHeight()), 0);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.75F, 1.55F);
    }

    public static double damageBonus(int level) {
        return 0.16D + level * 0.025D;
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
