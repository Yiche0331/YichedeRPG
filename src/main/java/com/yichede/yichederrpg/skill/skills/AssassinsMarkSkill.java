package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.nbt.CompoundTag;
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

public class AssassinsMarkSkill extends ActiveSkill {
    static final String OWNER_KEY = "yichederrpg:assassin_mark_owner";
    static final String UNTIL_KEY = "yichederrpg:assassin_mark_until";
    static final String BONUS_KEY = "yichederrpg:assassin_mark_bonus";

    public AssassinsMarkSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "assassins_mark"),
                Component.translatable("skill.yichederrpg.assassins_mark"),
                Rarity.EPIC,
                10,
                150,
                0,
                24.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 18 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(85, 160 - level * 6);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.assassins_mark",
                format(markDuration(level) / 20.0D),
                format(markBonus(level) * 100.0D),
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

        LivingEntity target = SpellTargeting.findLookHit(player, castRange).target();
        if (target == null || !target.isAlive()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NO_TARGET);
        }

        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        applyMark(player, serverLevel, target, level, runeLevel, 1.0D);
        if (runeLevel > 0) {
            int copied = 0;
            for (LivingEntity nearby : SpellArea.livingTargets(serverLevel, player, target.position(),
                    2.4D + runeLevel * 0.35D, 2.4D, 4 + runeLevel)) {
                if (nearby == target || copied >= runeLevel) {
                    continue;
                }
                applyMark(player, serverLevel, nearby, level, runeLevel, 0.55D);
                copied++;
            }
        }

        SkillVisualEffects.play(serverLevel, SkillVisualEffects.ASSASSIN_MARK,
                target.position().add(0.0D, target.getBbHeight() * 0.6D, 0.0D),
                target.getBbWidth(), (float) target.getBbHeight(), 0);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 0.75F, 1.35F);
        return SkillCastResult.success();
    }

    private static void applyMark(Player player, ServerLevel serverLevel, LivingEntity target,
                                  int level, int runeLevel, double bonusScale) {
        CompoundTag data = target.getPersistentData();
        data.putString(OWNER_KEY, player.getUUID().toString());
        data.putLong(UNTIL_KEY, serverLevel.getGameTime() + markDuration(level) + Math.max(0, runeLevel) * 10L);
        data.putDouble(BONUS_KEY, markBonus(level) * bonusScale);
        RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.GLOWING,
                markDuration(level) + Math.max(0, runeLevel) * 10, 0, false, false, true));
    }

    static boolean hasValidMark(LivingEntity target, Player player, long gameTime) {
        CompoundTag data = target.getPersistentData();
        if (data.getLongOr(UNTIL_KEY, 0L) < gameTime) {
            clearMark(target);
            return false;
        }
        return player.getUUID().toString().equals(data.getStringOr(OWNER_KEY, ""));
    }

    static double markBonus(LivingEntity target) {
        return Math.max(0.0D, target.getPersistentData().getDoubleOr(BONUS_KEY, 0.0D));
    }

    static void clearMark(LivingEntity target) {
        CompoundTag data = target.getPersistentData();
        data.remove(OWNER_KEY);
        data.remove(UNTIL_KEY);
        data.remove(BONUS_KEY);
    }

    private static int markDuration(int level) {
        return 120 + level * 10;
    }

    private static double markBonus(int level) {
        return 0.08D + level * 0.015D;
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
