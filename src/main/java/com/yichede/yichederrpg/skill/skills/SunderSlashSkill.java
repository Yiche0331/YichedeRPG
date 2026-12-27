package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.entity.WarriorSkillEffectEntity;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellControlHelper;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class SunderSlashSkill extends ActiveSkill {
    private static final int DURATION_TICKS = 160;

    public SunderSlashSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "sunder_slash"),
                Component.translatable("skill.yichederrpg.sunder_slash"),
                Rarity.UNCOMMON,
                10,
                240,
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
        return 26 + level * 3;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(95, 240 - level * 8);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.sunder_slash",
                flatDamage(level),
                WarriorSkillHelper.format(attackScale(level)),
                WarriorSkillHelper.format(armorReduction(level)),
                WarriorSkillHelper.format(DURATION_TICKS / 20.0D),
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

        double reduction = armorReduction(level);
        if (SpellControlHelper.isControlImmune(target)) {
            reduction *= 0.5D;
        }
        WarriorSkillEffectHandler.applyArmorBreak(target, DURATION_TICKS, reduction);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        if (runeLevel > 0) {
            for (LivingEntity nearby : SpellArea.livingTargets(serverLevel, player, target.position(),
                    2.0D + runeLevel * 0.28D, 2.2D, 5 + runeLevel)) {
                if (nearby == target) {
                    continue;
                }
                WarriorSkillEffectHandler.applyArmorBreak(nearby, DURATION_TICKS / 2 + runeLevel * 12, reduction * 0.55D);
                SkillVisualEffects.play(serverLevel, SkillVisualEffects.SUNDER_HIT,
                        nearby.position().add(0.0D, nearby.getBbHeight() * 0.45D, 0.0D),
                        nearby.getBbWidth(), 0.72F, 0);
            }
        }

        Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.52D, 0.0D);
        WarriorSkillHelper.spawnEffect(serverLevel, center, WarriorSkillEffectEntity.SUNDER_SLASH,
                WarriorSkillHelper.horizontalLook(player), 1.08F, 22);
        WarriorSkillHelper.drawSlashArc(serverLevel, player.position().add(0.0D, 0.75D, 0.0D),
                WarriorSkillHelper.horizontalLook(player), 1.6D, ParticleTypes.SWEEP_ATTACK, 11);
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.SUNDER_HIT, center,
                target.getBbWidth(), Math.max(1.0F, target.getBbHeight()), 0);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.9F, 0.72F);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.28F, 1.45F);
        return SkillCastResult.success();
    }

    private static int flatDamage(int level) {
        return 10 + level * 7;
    }

    private static double attackScale(int level) {
        return 0.65D + level * 0.05D;
    }

    private static double armorReduction(int level) {
        return 3.0D + level * 0.7D;
    }
}
