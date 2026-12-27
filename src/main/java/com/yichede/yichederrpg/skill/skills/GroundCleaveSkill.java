package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.entity.WarriorSkillEffectEntity;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellControlHelper;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class GroundCleaveSkill extends ActiveSkill {
    public GroundCleaveSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "ground_cleave"),
                Component.translatable("skill.yichederrpg.ground_cleave"),
                Rarity.RARE,
                10,
                220,
                0,
                9.5F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 28 + level * 3;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(95, 220 - level * 8);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.ground_cleave",
                flatDamage(level),
                WarriorSkillHelper.format(attackScale(level)),
                WarriorSkillHelper.format(length(level)),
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

        Vec3 direction = WarriorSkillHelper.horizontalLook(player);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        double length = length(level);
        double width = 1.35D + level * 0.05D + Math.max(0, runeLevel) * 0.08D;
        Vec3 start = player.position().add(0.0D, 0.05D, 0.0D);
        Vec3 end = start.add(direction.scale(length));
        AABB area = new AABB(start, end).inflate(width, 1.15D, width);
        float damage = WarriorSkillHelper.physicalDamage(player, flatDamage(level), attackScale(level));

        for (LivingEntity target : SpellArea.livingTargetsInBox(serverLevel, player, area)) {
            Vec3 toTarget = target.position().subtract(player.position());
            double forward = toTarget.dot(direction);
            if (forward < 0.0D || forward > length + 1.0D) {
                continue;
            }
            Vec3 closest = player.position().add(direction.scale(forward));
            if (WarriorSkillHelper.horizontalDistance(target.position(), closest) > width + target.getBbWidth() * 0.5D) {
                continue;
            }

            WarriorSkillHelper.damage(serverLevel, player, target, damage);
            if (!SpellControlHelper.isControlImmune(target)) {
                RpgDamageBridge.push(target, direction.x * 0.25D, 0.20D, direction.z * 0.25D);
                target.syncVelocity = true;
            }
        }

        WarriorSkillHelper.spawnEffect(serverLevel, start.add(direction.scale(length * 0.48D)),
                WarriorSkillEffectEntity.GROUND_CLEAVE, direction, Math.max(0.85F, (float) (length / 7.0D)), 26);
        WarriorSkillHelper.drawGroundLine(serverLevel, start, direction, length, 24);
        SkillVisualEffects.playLine(serverLevel, SkillVisualEffects.GROUND_CLEAVE_IMPACT, start, end, length);
        if (runeLevel > 0) {
            Vec3 side = new Vec3(-direction.z, 0.0D, direction.x).normalize();
            for (int sign : new int[]{-1, 1}) {
                Vec3 branchStart = start.add(direction.scale(length * 0.45D));
                Vec3 branchDir = direction.scale(0.72D).add(side.scale(sign * 0.44D)).normalize();
                double branchLength = length * (0.46D + runeLevel * 0.04D);
                Vec3 branchEnd = branchStart.add(branchDir.scale(branchLength));
                SkillVisualEffects.playLine(serverLevel, SkillVisualEffects.WARRIOR_LINE, branchStart, branchEnd, branchLength);
                for (LivingEntity target : SpellArea.livingTargetsInBox(serverLevel, player,
                        new AABB(branchStart, branchEnd).inflate(1.0D, 1.1D, 1.0D), 5 + runeLevel)) {
                    WarriorSkillHelper.damage(serverLevel, player, target, damage * (0.20F + runeLevel * 0.04F));
                }
            }
        }
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.STONE.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 1.1F, 0.55F);
        serverLevel.playSound(null, end.x, end.y, end.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.55F, 0.85F);
        return SkillCastResult.success();
    }

    private static int flatDamage(int level) {
        return 14 + level * 8;
    }

    private static double attackScale(int level) {
        return 0.80D + level * 0.06D;
    }

    private static double length(int level) {
        return 5.0D + level * 0.4D;
    }
}
