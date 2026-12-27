package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.dungeon.DungeonAPI;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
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

public class ShadowStepSkill extends ActiveSkill {

    public ShadowStepSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "shadow_step"),
                Component.translatable("skill.yichederrpg.shadow_step"),
                Rarity.RARE,
                10,
                110,
                0,
                20.0F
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
        return Math.max(55, 115 - level * 5);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.shadow_step",
                flatDamage(level),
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

        SpellTargeting.SpellHit hit = SpellTargeting.findLookHit(player, castRange);
        LivingEntity target = hit.target();
        if (target == null || !target.isAlive()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NO_TARGET);
        }

        Vec3 before = player.position();
        Vec3 behind = target.position().subtract(target.getLookAngle().normalize().scale(target.getBbWidth() + 0.95D));
        if (!DungeonAPI.allowsStep(player, behind.x, target.getY(), behind.z))
            return SkillCastResult.fail(SkillCastResult.FailReason.NO_TARGET);
        player.teleportTo(behind.x, target.getY(), behind.z);
        player.setYRot(target.getYRot());
        player.setXRot(0.0F);
        player.setDeltaMovement(Vec3.ZERO);

        float damage = (float) (flatDamage(level) + AssassinSkillHelper.physicalAttack(player) * 1.35D);
        SpellDamage.physical(serverLevel, player, target, damage);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        if (runeLevel > 0) {
            RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.INVISIBILITY,
                    24 + runeLevel * 5, 0, false, false, true));
            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                    38 + runeLevel * 6, 0, false, true, true), player);
            for (LivingEntity nearby : SpellArea.livingTargets(serverLevel, player, target.position(),
                    1.7D + runeLevel * 0.25D, 2.0D, 4 + runeLevel)) {
                if (nearby != target) {
                    RpgDamageBridge.addEffect(nearby, new MobEffectInstance(MobEffects.BLINDNESS,
                            22 + runeLevel * 4, 0, false, true, true), player);
                }
            }
        }

        SkillVisualEffects.play(serverLevel, SkillVisualEffects.SHADOW_STEP,
                before.add(0.0D, 0.8D, 0.0D),
                target.position().add(0.0D, target.getBbHeight() * 0.45D, 0.0D),
                target.getBbWidth(), Math.max(1.0F, target.getBbHeight()), 0);
        serverLevel.playSound(null, before.x, before.y, before.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.55F, 1.45F);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.65F);
        return SkillCastResult.success();
    }

    private static int flatDamage(int level) {
        return 18 + level * 16;
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
