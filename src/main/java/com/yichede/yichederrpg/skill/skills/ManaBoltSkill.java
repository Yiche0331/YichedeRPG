package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.entity.ManaBoltEntity;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.StaffSpellWindup;
import com.yichede.yichederrpg.skill.SkillCastContext;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellAnimationScheduler;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class ManaBoltSkill extends ActiveSkill {

    public ManaBoltSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "mana_bolt"),
                Component.translatable("skill.yichederrpg.mana_bolt"),
                Rarity.COMMON,
                10,
                65,
                8,
                24.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 7 + level;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(35, 70 - level * 3);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.mana_bolt",
                flatDamage(level),
                WarriorSkillHelper.format(magicScale(level)),
                WarriorSkillHelper.format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        var context = SkillCastContext.create(player, level);
        if (context.isEmpty()) {
            return SkillCastResult.success();
        }

        SkillCastContext ctx = context.get();
        SpellTargeting.SpellHit hit = ctx.lookHit(castRange);
        LivingEntity target = hit.target();
        if (target == null || !target.isAlive()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NO_TARGET);
        }

        StaffSpellWindup.WindupPose windupPose = StaffSpellWindup.currentOrMagicCirclePose(player);
        Vec3 start = windupPose.center();
        Vec3 targetPoint = target.getEyePosition().subtract(0.0D, target.getBbHeight() * 0.18D, 0.0D);
        Vec3 direction = targetPoint.subtract(start);
        if (direction.lengthSqr() < 1.0E-4D) {
            direction = windupPose.direction();
        }

        float damage = ctx.magicDamage(flatDamage(level), magicScale(level));
        ManaBoltEntity bolt = new ManaBoltEntity(ctx.level(), player, damage, level);
        bolt.setPos(start.x, start.y, start.z);
        bolt.shoot(direction.x, direction.y, direction.z, 1.62F + level * 0.025F, 0.08F);
        ctx.level().addFreshEntity(bolt);

        SkillVisualEffects.playLine(ctx.level(), SkillVisualEffects.MANA_BOLT_TRAIL,
                start, start.add(direction.normalize().scale(1.35D)), 0.65D);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        if (runeLevel > 0) {
            scheduleStarfall(ctx.level(), player, target, damage * (0.32F + runeLevel * 0.04F), runeLevel);
        }
        ctx.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.62F, 1.72F);
        return SkillCastResult.success();
    }

    private static void scheduleStarfall(ServerLevel level, Player player, LivingEntity target,
                                         float damage, int runeLevel) {
        UUID casterId = player.getUUID();
        UUID targetId = target.getUUID();
        var dimension = level.dimension();
        SpellAnimationScheduler.schedule(level.getServer(), 5, server -> {
            ServerLevel levelRef = server.getLevel(dimension);
            Player caster = server.getPlayerList().getPlayer(casterId);
            if (levelRef == null || caster == null) {
                return;
            }
            Entity entity = levelRef.getEntity(targetId);
            Vec3 center = entity instanceof LivingEntity living && living.isAlive()
                    ? living.position().add(0.0D, living.getBbHeight() * 0.55D, 0.0D)
                    : target.position();
            Vec3 sky = center.add(0.0D, 4.8D + runeLevel * 0.45D, 0.0D);
            SkillVisualEffects.playLine(levelRef, SkillVisualEffects.MANA_BOLT_TRAIL, sky, center, 0.72D);
            SkillVisualEffects.play(levelRef, SkillVisualEffects.MANA_BOLT_HIT, center,
                    1.05D + runeLevel * 0.22D, 1.0F + runeLevel * 0.08F, 0);
            for (LivingEntity nearby : SpellArea.livingTargets(levelRef, caster, center,
                    1.15D + runeLevel * 0.22D, 1.6D, 5 + runeLevel)) {
                SpellDamage.magic(levelRef, caster, nearby, damage, 2);
            }
            levelRef.playSound(null, center.x, center.y, center.z,
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.62F, 1.95F);
        });
    }

    private static int flatDamage(int level) {
        return 8 + level * 5;
    }

    private static double magicScale(int level) {
        return 0.26D + level * 0.025D;
    }
}
