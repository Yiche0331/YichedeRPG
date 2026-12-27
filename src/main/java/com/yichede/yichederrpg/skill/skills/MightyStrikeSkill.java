package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellControlHelper;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class MightyStrikeSkill extends ActiveSkill {
    private static final double ATTACK_SCALE_BASE = 0.90D;
    private static final double ATTACK_SCALE_PER_LEVEL = 0.08D;

    public MightyStrikeSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "mighty_strike"),
                Component.translatable("skill.yichederrpg.mighty_strike"),
                Rarity.COMMON,
                10,
                120,
                0,
                5.0F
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
        return Math.max(60, 120 - level * 5);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.mighty_strike",
                flatDamage(level),
                WarriorSkillHelper.format(attackScale(level)),
                WarriorSkillHelper.format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return WarriorSkillHelper.hasUsableMeleeWeapon(player);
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

        float damage = WarriorSkillHelper.physicalDamage(player, flatDamage(level), attackScale(level));
        WarriorSkillHelper.damage(serverLevel, player, target, damage);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());

        Vec3 direction = target.position().subtract(player.position());
        Vec3 horizontal = new Vec3(direction.x, 0.0D, direction.z);
        if (horizontal.lengthSqr() > 0.0001D && !SpellControlHelper.isControlImmune(target)) {
            RpgDamageBridge.push(target, horizontal.normalize().x * 0.62D, 0.18D, horizontal.normalize().z * 0.62D);
            target.syncVelocity = true;
        }

        if (runeLevel > 0) {
            double radius = 1.85D + runeLevel * 0.22D;
            for (LivingEntity nearby : SpellArea.livingTargets(serverLevel, player, target.position(), radius, 2.0D, 5 + runeLevel)) {
                if (nearby == target) {
                    continue;
                }
                WarriorSkillHelper.damage(serverLevel, player, nearby, damage * (0.26F + runeLevel * 0.04F));
                Vec3 away = nearby.position().subtract(target.position());
                Vec3 horizontalAway = new Vec3(away.x, 0.0D, away.z);
                if (horizontalAway.lengthSqr() > 0.001D && !SpellControlHelper.isControlImmune(nearby)) {
                    Vec3 push = horizontalAway.normalize().scale(0.24D + runeLevel * 0.03D);
                    RpgDamageBridge.push(nearby, push.x, 0.10D, push.z);
                    nearby.syncVelocity = true;
                }
            }
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.GROUND_CLEAVE_IMPACT,
                    target.position(), radius, 0.82F, 0);
        }

        SkillVisualEffects.play(serverLevel, SkillVisualEffects.MIGHTY_STRIKE_IMPACT,
                target.position(), WarriorSkillHelper.horizontalLook(player),
                Math.max(1.0D, target.getBbWidth() + 0.35D), Math.max(1.0F, target.getBbHeight()), 0);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.9F, 0.78F);
        return SkillCastResult.success();
    }

    private static int flatDamage(int level) {
        return 12 + level * 8;
    }

    private static double attackScale(int level) {
        return ATTACK_SCALE_BASE + level * ATTACK_SCALE_PER_LEVEL;
    }
}
