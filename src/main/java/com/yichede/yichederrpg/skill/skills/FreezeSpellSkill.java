package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.entity.FrostBoltEntity;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.FrozenMobHandler;
import com.yichede.yichederrpg.skill.StaffSpellWindup;
import com.yichede.yichederrpg.skill.SkillCastContext;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellControlHelper;
import com.yichede.yichederrpg.skill.SpellDamage;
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

import java.util.Locale;

public class FreezeSpellSkill extends ActiveSkill {

    public FreezeSpellSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "freeze_spell"),
                Component.translatable("skill.yichederrpg.freeze_spell"),
                Rarity.RARE,
                10,
                105,
                20,
                30.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 20 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(70, 120 - level * 4);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.freeze_spell",
                flatDamage(level),
                Math.round(freezeChance(level) * 100.0F),
                format(freezeDuration(level) / 20.0D),
                format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        var context = SkillCastContext.create(player, level);
        if (context.isEmpty()) {
            return SkillCastResult.success();
        }

        SkillCastContext ctx = context.get();
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        if (runeLevel > 0) {
            return castIcePrison(ctx, player, level, runeLevel);
        }

        StaffSpellWindup.WindupPose windupPose = StaffSpellWindup.currentOrMagicCirclePose(player);
        Vec3 start = windupPose.center();
        Vec3 direction = windupPose.direction();
        float damage = ctx.magicDamage(flatDamage(level), 0.32D);
        FrostBoltEntity frostBolt = new FrostBoltEntity(ctx.level(), player, damage, freezeChance(level), freezeDuration(level));
        frostBolt.setPos(start.x, start.y, start.z);
        frostBolt.shoot(direction.x, direction.y, direction.z, 1.65F + level * 0.025F, 0.35F);
        ctx.level().addFreshEntity(frostBolt);

        SkillVisualEffects.play(ctx.level(), SkillVisualEffects.FROST_CAST,
                start.subtract(direction.scale(0.50D)), start, 1.0D, 1.0F, 0);
        ctx.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.9F, 0.75F);
        return SkillCastResult.success();
    }

    private static SkillCastResult castIcePrison(SkillCastContext ctx, Player player, int level, int runeLevel) {
        SpellTargeting.SpellHit hit = ctx.lookHit(30.0F);
        LivingEntity directTarget = hit.target();
        Vec3 center = directTarget == null
                ? hit.location()
                : directTarget.position().add(0.0D, directTarget.getBbHeight() * 0.45D, 0.0D);
        ServerLevel serverLevel = ctx.level();
        double radius = 1.65D + runeLevel * 0.28D + level * 0.035D;
        float damage = ctx.magicDamage(flatDamage(level) * 0.72D, 0.24D);
        int duration = freezeDuration(level) + runeLevel * 18;

        for (LivingEntity target : SpellArea.livingTargets(serverLevel, player, center, radius, 2.0D, 8 + runeLevel * 2)) {
            SpellDamage.magic(serverLevel, player, target, damage, 2);
            if (SpellControlHelper.isControlImmune(target)) {
                FrozenMobHandler.renderControlImmuneIce(serverLevel, target);
            } else {
                FrozenMobHandler.applyFreeze(target, duration);
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, duration, 1, false, true, true), player);
            }
        }

        SkillVisualEffects.play(serverLevel, SkillVisualEffects.FROZEN_BURST, center, radius, 1.12F, 0);
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.FROZEN_SHELL, center, radius, 1.0F, Math.max(30, duration / 2));
        serverLevel.playSound(null, center.x, center.y, center.z,
                SoundEvents.GLASS.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 0.7F, 0.72F);
        return SkillCastResult.success();
    }

    private static int flatDamage(int level) {
        return 8 + level * 8;
    }

    private static float freezeChance(int level) {
        return Math.min(0.78F, 0.34F + level * 0.045F);
    }

    private static int freezeDuration(int level) {
        return 45 + level * 9;
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
