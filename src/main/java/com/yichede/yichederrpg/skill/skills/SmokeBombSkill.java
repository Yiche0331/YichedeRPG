package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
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

public class SmokeBombSkill extends ActiveSkill {

    public SmokeBombSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "smoke_bomb"),
                Component.translatable("skill.yichederrpg.smoke_bomb"),
                Rarity.RARE,
                10,
                180,
                0,
                0.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 22 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(95, 190 - level * 7);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.smoke_bomb",
                format(duration(level) / 20.0D),
                format(radius(level)),
                format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return AssassinSkillHelper.hasUsableDagger(player);
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        int duration = duration(level);
        double radius = radius(level);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.INVISIBILITY, duration, 0, false, false, true));
        RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SPEED, duration, runeLevel > 0 ? 2 : 1, false, true, true));

        for (LivingEntity target : SpellArea.livingTargets(serverLevel, player, player.position(),
                runeLevel > 0 ? radius + 0.35D * runeLevel : radius, radius)) {
            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.BLINDNESS, 45 + level * 5, 0, false, true, true));
            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, 55 + level * 5, 1, false, true, true));
            if (runeLevel > 0) {
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                        45 + runeLevel * 10, 0, false, true, true), player);
            }
        }

        SkillVisualEffects.play(serverLevel, SkillVisualEffects.SMOKE_BOMB, player.position(),
                runeLevel > 0 ? radius + 0.35D * runeLevel : radius, level, 0);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.85F, 0.75F);
        return SkillCastResult.success();
    }

    private static int duration(int level) {
        return 70 + level * 7;
    }

    private static double radius(int level) {
        return 3.2D + level * 0.16D;
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
