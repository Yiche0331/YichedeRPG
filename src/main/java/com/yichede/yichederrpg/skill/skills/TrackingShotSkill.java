package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellTargeting;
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
import net.minecraft.world.phys.Vec3;

public class TrackingShotSkill extends ActiveSkill {

    public TrackingShotSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "tracking_shot"),
                Component.translatable("skill.yichederrpg.tracking_shot"),
                Rarity.UNCOMMON,
                10,
                95,
                0,
                34.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 14 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(55, 100 - level * 4);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.tracking_shot",
                flatDamage(level),
                HunterSkillHelper.format(attackScale(level)),
                HunterSkillHelper.format(markSeconds(level)),
                HunterSkillHelper.format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return HunterSkillHelper.hasUsableRangedWeapon(player);
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        SpellTargeting.SpellHit hit = SpellTargeting.findLookHit(player, castRange);
        LivingEntity target = hit.target();
        if (target == null || !target.isAlive()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NO_TARGET);
        }

        float damage = HunterSkillHelper.physicalDamage(player, flatDamage(level), attackScale(level));
        HunterSkillHelper.damage(serverLevel, player, target, damage);
        RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.GLOWING, markDuration(level), 0, false, true, true), player);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        if (runeLevel > 0) {
            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                    markDuration(level) / 2 + runeLevel * 10, 0, false, true, true), player);
            int marked = 0;
            for (LivingEntity nearby : SpellArea.livingTargets(serverLevel, player, target.position(),
                    2.8D + runeLevel * 0.35D, 2.4D, 4 + runeLevel)) {
                if (nearby == target || marked >= runeLevel) {
                    continue;
                }
                RpgDamageBridge.addEffect(nearby, new MobEffectInstance(MobEffects.GLOWING,
                        markDuration(level) / 2, 0, false, true, true), player);
                marked++;
            }
        }

        Vec3 start = player.getEyePosition().add(player.getViewVector(1.0F).scale(0.4D));
        Vec3 end = target.getEyePosition().subtract(0.0D, target.getBbHeight() * 0.18D, 0.0D);
        SkillVisualEffects.playLine(serverLevel, SkillVisualEffects.TRACKING_SHOT_TRAIL, start, end, 0.95D);
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.TRACKING_SHOT_LOCK, end,
                Math.max(0.9D, target.getBbWidth() + 0.35D), 1.0F + level * 0.035F, markDuration(level));
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.75F, 1.75F);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.55F, 1.55F);
        return SkillCastResult.success();
    }

    private static int flatDamage(int level) {
        return 10 + level * 5;
    }

    private static double attackScale(int level) {
        return 0.42D + level * 0.025D;
    }

    private static int markDuration(int level) {
        return 70 + level * 8;
    }

    private static double markSeconds(int level) {
        return markDuration(level) / 20.0D;
    }
}
