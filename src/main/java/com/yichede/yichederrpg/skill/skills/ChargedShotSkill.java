package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.equipment.BowDrawSpeedHelper;
import com.yichede.yichederrpg.network.packet.SyncVisibleBowChargePacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ChargedShotSkill extends ActiveSkill {
    private static final int MAX_LEVEL = 10;
    private static final int CHARGE_TICKS = 16;
    private static final double LOCKED_TARGET_RANGE_PADDING = 4.0D;
    private static final Map<UUID, ChargeState> CHARGING = new ConcurrentHashMap<>();

    public ChargedShotSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "charged_shot"),
                Component.translatable("skill.yichederrpg.charged_shot"),
                Rarity.UNCOMMON,
                MAX_LEVEL,
                100,
                0,
                32.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 16 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(55, 105 - level * 5);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.charged_shot",
                HunterSkillHelper.format(CHARGE_TICKS / 20.0D),
                flatDamage(level),
                HunterSkillHelper.format(attackScale(level)),
                HunterSkillHelper.format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return HunterSkillHelper.hasUsableRangedWeapon(player) && !CHARGING.containsKey(player.getUUID());
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        SpellTargeting.SpellHit hit = SpellTargeting.findLookHit(player, castRange);
        LivingEntity target = hit.target();
        if (target == null || !target.isAlive()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NO_TARGET);
        }

        int safeLevel = Math.max(1, Math.min(MAX_LEVEL, level));
        CHARGING.put(player.getUUID(), new ChargeState(
                serverLevel.dimension(),
                target.getUUID(),
                safeLevel,
                SkillRuneHooks.variantLevel(player, getStringId()),
                player.tickCount
        ));

        startBowChargeVisual(serverPlayer);
        Vec3 chargePos = player.getEyePosition().add(player.getViewVector(1.0F).scale(0.45D));
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.HUNTER_CHARGED_SHOT_CHARGE,
                chargePos, player.getViewVector(1.0F), 1.05D, 1.0F + safeLevel * 0.035F, CHARGE_TICKS);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.CROSSBOW_LOADING_START, SoundSource.PLAYERS, 0.72F, 1.28F);
        return SkillCastResult.success();
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        ChargeState state = CHARGING.get(player.getUUID());
        if (state == null) {
            return;
        }

        if (!player.isAlive() || player.isPassenger() || !serverLevel.dimension().equals(state.dimension())) {
            cancelCharge(player);
            return;
        }

        int age = player.tickCount - state.startTick();
        if (age < CHARGE_TICKS) {
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x * 0.62D, motion.y, motion.z * 0.62D);
            player.syncVelocity = true;
            return;
        }

        CHARGING.remove(player.getUUID());
        stopBowChargeVisual(player);
        fireChargedShot(serverLevel, player, state);
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            cancelCharge(player);
        }
    }

    private void fireChargedShot(ServerLevel serverLevel, ServerPlayer player, ChargeState state) {
        LivingEntity target = currentAimedTarget(player);
        if (target == null) {
            target = lockedTarget(serverLevel, player, state);
        }
        if (target == null) {
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.CROSSBOW_LOADING_END, SoundSource.PLAYERS, 0.55F, 0.65F);
            return;
        }

        double distance = player.distanceTo(target);
        float damage = HunterSkillHelper.physicalDamage(player, flatDamage(state.level()), attackScale(state.level()));
        if (distance >= 12.0D) {
            damage *= 1.18F;
        }

        HunterSkillHelper.damage(serverLevel, player, target, damage);
        Vec3 start = player.getEyePosition().add(player.getViewVector(1.0F).scale(0.4D));
        Vec3 end = target.getEyePosition().subtract(0.0D, target.getBbHeight() * 0.18D, 0.0D);
        SkillVisualEffects.playLine(serverLevel, SkillVisualEffects.HUNTER_CHARGED_SHOT_TRAIL, start, end, 1.0D);
        if (state.runeLevel() > 0) {
            fireOverloadRay(serverLevel, player, target, start, end, damage, state.runeLevel());
        }
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.HUNTER_CHARGED_SHOT_HIT, end,
                Math.max(0.8D, target.getBbWidth()), 2.0F, 0);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.9F, 1.45F);
    }

    private void fireOverloadRay(ServerLevel serverLevel, ServerPlayer player, LivingEntity primary,
                                 Vec3 start, Vec3 primaryEnd, float damage, int runeLevel) {
        Vec3 direction = primaryEnd.subtract(start);
        if (direction.lengthSqr() < 1.0E-5D) {
            direction = player.getViewVector(1.0F);
        }
        direction = direction.normalize();
        double length = castRange + runeLevel * 3.0D;
        Vec3 rayEnd = start.add(direction.scale(length));
        Vec3 midpoint = start.add(direction.scale(length * 0.5D));
        double width = 0.72D + runeLevel * 0.08D;
        int pierced = 0;
        for (LivingEntity nearby : SpellArea.livingTargets(serverLevel, player, midpoint, length * 0.5D + 1.0D, 2.4D, 24)) {
            if (nearby == primary) {
                continue;
            }
            double along = nearby.getEyePosition().subtract(start).dot(direction);
            if (along <= 0.0D || along > length) {
                continue;
            }
            Vec3 closest = start.add(direction.scale(along));
            double allowed = width + nearby.getBbWidth() * 0.5D;
            if (nearby.getEyePosition().distanceToSqr(closest) > allowed * allowed) {
                continue;
            }
            HunterSkillHelper.damage(serverLevel, player, nearby, damage * (0.36F + runeLevel * 0.05F));
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.HUNTER_CHARGED_SHOT_HIT,
                    nearby.getEyePosition(), Math.max(0.65D, nearby.getBbWidth()), 1.15F, 0);
            pierced++;
            if (pierced >= 1 + runeLevel) {
                break;
            }
        }
        SkillVisualEffects.playLine(serverLevel, SkillVisualEffects.HUNTER_CHARGED_SHOT_TRAIL, primaryEnd, rayEnd,
                1.15D + runeLevel * 0.12D);
    }

    private static int flatDamage(int level) {
        return 18 + level * 9;
    }

    private static double attackScale(int level) {
        return 0.95D + level * 0.04D;
    }

    private LivingEntity currentAimedTarget(Player player) {
        LivingEntity target = SpellTargeting.findLookHit(player, castRange).target();
        return target != null && target.isAlive() ? target : null;
    }

    private LivingEntity lockedTarget(ServerLevel level, Player player, ChargeState state) {
        Entity entity = level.getEntity(state.targetId());
        if (!(entity instanceof LivingEntity target) || !SpellTargeting.isValidTarget(target, player)) {
            return null;
        }
        double range = castRange + LOCKED_TARGET_RANGE_PADDING;
        if (player.distanceToSqr(target) > range * range || !player.hasLineOfSight(target)) {
            return null;
        }
        return target;
    }

    private static void startBowChargeVisual(ServerPlayer player) {
        RpgNetworkBridge.sendToTrackingAndSelf(player, new SyncVisibleBowChargePacket(
                player.getUUID(),
                true,
                BowDrawSpeedHelper.getTotalDrawSpeedBonusPercent(player)
        ));
    }

    private static void stopBowChargeVisual(ServerPlayer player) {
        SyncVisibleBowChargePacket.stopTrackingAndSelf(player);
    }

    private static void cancelCharge(ServerPlayer player) {
        CHARGING.remove(player.getUUID());
        stopBowChargeVisual(player);
    }

    private record ChargeState(ResourceKey<Level> dimension, UUID targetId, int level, int runeLevel, int startTick) {
    }
}
