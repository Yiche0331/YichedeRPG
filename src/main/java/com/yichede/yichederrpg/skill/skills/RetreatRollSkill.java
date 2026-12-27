package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.dungeon.DungeonAPI;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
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
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public class RetreatRollSkill extends ActiveSkill {
    private static final double TARGET_ROLL_DISTANCE = 3.0D;
    private static final double ROLL_CHECK_STEP = 0.25D;

    public RetreatRollSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "retreat_roll"),
                Component.translatable("skill.yichederrpg.retreat_roll"),
                Rarity.UNCOMMON,
                10,
                90,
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
        return 14 + level;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(42, 92 - level * 5);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.retreat_roll",
                HunterSkillHelper.format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return player.onGround() && !player.isPassenger();
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(serverPlayer.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        Vec3 start = serverPlayer.position();
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        Vec3 backward = backwardDirection(serverPlayer);
        Vec3 destination = findRollDestination(serverPlayer, backward);
        serverPlayer.teleportTo(serverLevel, destination.x, destination.y, destination.z,
                Set.of(), serverPlayer.getYRot(), serverPlayer.getXRot(), false);
        serverPlayer.setDeltaMovement(Vec3.ZERO);
        markMoved(serverPlayer);
        serverPlayer.fallDistance = 0.0F;
        RpgDamageBridge.addEffect(serverPlayer, new MobEffectInstance(MobEffects.SPEED, 45 + level * 3, 0, false, true, true));
        RpgDamageBridge.addEffect(serverPlayer, new MobEffectInstance(MobEffects.RESISTANCE, 16 + level * 2, 0, false, true, true));
        if (runeLevel > 0) {
            double radius = 1.9D + runeLevel * 0.22D;
            for (LivingEntity target : SpellArea.livingTargets(serverLevel, serverPlayer, start, radius, 1.8D, 6 + runeLevel)) {
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS,
                        34 + runeLevel * 7, 1, false, true, true), serverPlayer);
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.BLINDNESS,
                        18 + runeLevel * 3, 0, false, true, true), serverPlayer);
            }
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.SMOKE_BOMB,
                    start.add(0.0D, 0.35D, 0.0D), radius, 0.82F, 0);
        }

        SkillVisualEffects.play(serverLevel, SkillVisualEffects.HUNTER_RETREAT_ROLL,
                start.add(0.0D, 0.55D, 0.0D), 1.0D, 1.0F, 0);
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.HUNTER_RETREAT_ROLL,
                destination.add(0.0D, 0.55D, 0.0D), 1.0D, 1.0F, 4);
        serverLevel.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.55F, 1.75F);
        return SkillCastResult.success();
    }

    private static Vec3 backwardDirection(Player player) {
        return HunterSkillHelper.horizontalLook(player).scale(-1.0D).normalize();
    }

    private static Vec3 findRollDestination(ServerPlayer player, Vec3 direction) {
        Vec3 start = player.position();
        for (double distance = TARGET_ROLL_DISTANCE; distance >= ROLL_CHECK_STEP; distance -= ROLL_CHECK_STEP) {
            Vec3 candidate = start.add(direction.scale(distance));
            if (!DungeonAPI.allowsStep(player, candidate.x, candidate.y, candidate.z)) continue;
            Vec3 offset = candidate.subtract(start);
            if (player.level().noCollision(player, player.getBoundingBox().move(offset))) {
                return candidate;
            }
        }
        return start;
    }

    private static void markMoved(Player player) {
        player.syncVelocity = true;
    }

}
