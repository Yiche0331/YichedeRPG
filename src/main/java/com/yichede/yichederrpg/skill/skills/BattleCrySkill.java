package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.entity.WarriorSkillEffectEntity;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class BattleCrySkill extends ActiveSkill {
    private static final int DURATION_TICKS = 240;

    public BattleCrySkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "battle_cry"),
                Component.translatable("skill.yichederrpg.battle_cry"),
                Rarity.EPIC,
                10,
                700,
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
        return 40 + level * 4;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(430, 700 - level * 18);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.battle_cry",
                WarriorSkillHelper.format(radius(level)),
                WarriorSkillHelper.format(DURATION_TICKS / 20.0D),
                WarriorSkillHelper.format(attackBonus(level)),
                WarriorSkillHelper.format(reduction(level)),
                WarriorSkillHelper.format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        double radius = radius(level);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        for (ServerPlayer target : SpellArea.playersNear(serverLevel, player.position(), radius, radius)) {
            WarriorSkillEffectHandler.applyBattleCry(target, DURATION_TICKS, attackBonus(level), reduction(level));
            WarriorSkillEffectHandler.renderBattleCryApplied(target);
        }
        if (runeLevel > 0) {
            for (LivingEntity target : SpellArea.livingTargets(serverLevel, player, player.position(),
                    radius * 0.72D, 2.8D, 18 + runeLevel * 4)) {
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                        70 + runeLevel * 12, 0, false, true, true), player);
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS,
                        50 + runeLevel * 10, 0, false, true, true), player);
            }
        }

        WarriorSkillHelper.spawnEffect(serverLevel, player.position().add(0.0D, 0.05D, 0.0D),
                WarriorSkillEffectEntity.BATTLE_CRY, WarriorSkillHelper.horizontalLook(player),
                Math.max(0.9F, (float) (radius / 8.0D)), 42);
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.BATTLE_CRY,
                player.position().add(0.0D, 1.0D, 0.0D), radius, level, 0);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.75F, 1.15F);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.45F, 0.85F);
        return SkillCastResult.success();
    }

    private static double radius(int level) {
        return 8.0D + level * 0.3D;
    }

    private static double attackBonus(int level) {
        return 4.0D + level * 0.8D;
    }

    private static double reduction(int level) {
        return 3.0D + level * 0.5D;
    }
}
