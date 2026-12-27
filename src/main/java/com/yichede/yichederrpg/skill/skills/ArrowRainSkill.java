package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellAnimationScheduler;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class ArrowRainSkill extends ActiveSkill {
    private static final int WAVE_INTERVAL_TICKS = 10;

    public ArrowRainSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "arrow_rain"),
                Component.translatable("skill.yichederrpg.arrow_rain"),
                Rarity.UNCOMMON,
                10,
                190,
                0,
                26.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 24 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(125, 210 - level * 7);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.arrow_rain",
                getWaveCount(level),
                getArrowsPerWave(level),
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

        int arrowsPerWave = getArrowsPerWave(level);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        double arrowDamage = getArrowDamage(level);
        spawnArrowWave(serverLevel, player, target, arrowsPerWave + Math.max(0, runeLevel), arrowDamage, runeLevel);

        ResourceKey<Level> dimension = serverLevel.dimension();
        UUID playerId = player.getUUID();
        UUID targetId = target.getUUID();
        for (int wave = 1; wave < getWaveCount(level); wave++) {
            SpellAnimationScheduler.schedule(serverLevel.getServer(), wave * WAVE_INTERVAL_TICKS, server -> {
                ServerLevel levelRef = server.getLevel(dimension);
                ServerPlayer caster = server.getPlayerList().getPlayer(playerId);
                if (levelRef == null || caster == null || caster.level() != levelRef || !caster.isAlive()) {
                    return;
                }
                Entity entity = levelRef.getEntity(targetId);
                if (entity instanceof LivingEntity living && living.isAlive()) {
                    spawnArrowWave(levelRef, caster, living, arrowsPerWave + Math.max(0, runeLevel), arrowDamage, runeLevel);
                }
            });
        }

        return SkillCastResult.success();
    }

    private static int getArrowsPerWave(int level) {
        return 3 + Math.max(1, level) / 2;
    }

    private static int getWaveCount(int level) {
        return 1 + Math.max(0, level - 1) / 3;
    }

    private static double getArrowDamage(int level) {
        return 1.6D + level * 0.38D;
    }

    private static void spawnArrowWave(ServerLevel serverLevel, Player player, LivingEntity target,
                                       int arrowCount, double arrowDamage, int runeLevel) {
        for (int i = 0; i < arrowCount; i++) {
            double spread = runeLevel > 0 ? 2.4D : 3.4D;
            double offsetX = (player.getRandom().nextDouble() - 0.5D) * spread;
            double offsetZ = (player.getRandom().nextDouble() - 0.5D) * spread;

            Arrow arrow = new Arrow(EntityTypes.ARROW, serverLevel);
            arrow.setOwner(player);
            arrow.setPos(target.getX() + offsetX, target.getY() + 10.0D + player.getRandom().nextDouble() * 5.0D, target.getZ() + offsetZ);
            arrow.setDeltaMovement(new Vec3(0.0D, -1.5D - Math.max(0, runeLevel) * 0.08D, 0.0D));
            arrow.setBaseDamage(arrowDamage * (runeLevel > 0 ? 0.88D : 1.0D));
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;

            serverLevel.addFreshEntity(arrow);
        }

        SkillVisualEffects.play(serverLevel, SkillVisualEffects.HUNTER_ARROW_RAIN,
                target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D),
                Math.max(1.0D, target.getBbWidth()), 1.0F, 0);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 0.8F);
    }
}
