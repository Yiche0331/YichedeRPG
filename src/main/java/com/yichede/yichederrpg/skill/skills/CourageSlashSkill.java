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

public class CourageSlashSkill extends ActiveSkill {
    public CourageSlashSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "courage_slash"),
                Component.literal("勇氣斬擊"),
                Rarity.COMMON,
                5,
                115,
                0,
                4.5F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 12 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(65, 115 - level * 10);
    }

    @Override
    public Component getDescription(int level) {
        return Component.literal("向前斬擊視線內敵人，造成物理傷害並輕微擊退。");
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
            Vec3 push = horizontal.normalize().scale(0.28D);
            RpgDamageBridge.push(target, push.x, 0.08D, push.z);
            target.syncVelocity = true;
        }

        if (runeLevel > 0) {
            for (LivingEntity nearby : SpellArea.livingTargets(serverLevel, player, target.position(),
                    1.45D + runeLevel * 0.18D, 1.8D, 2 + runeLevel)) {
                if (nearby == target) {
                    continue;
                }
                WarriorSkillHelper.damage(serverLevel, player, nearby, damage * (0.34F + runeLevel * 0.04F));
            }
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.NOVICE_COURAGE_SLASH,
                    target.position().add(0.0D, target.getBbHeight() * 0.35D, 0.0D),
                    WarriorSkillHelper.horizontalLook(player), 1.15D + runeLevel * 0.12D, 0.85F, 0);
        }

        SkillVisualEffects.play(serverLevel, SkillVisualEffects.NOVICE_COURAGE_SLASH,
                target.position(), WarriorSkillHelper.horizontalLook(player),
                Math.max(0.85D, target.getBbWidth() + 0.25D), Math.max(0.9F, target.getBbHeight()), 0);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.75F, 1.15F);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.65F, 1.05F);
        return SkillCastResult.success();
    }

    private static int flatDamage(int level) {
        return 8 + level * 5;
    }

    private static double attackScale(int level) {
        return 0.45D + level * 0.05D;
    }
}
