package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.network.packet.SyncSwordFlightPacket;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillCastContext;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SwordFlightSkill extends PassiveSkill {
    public static final String SKILL_ID = "yichederrpg:sword_flight";

    private static final int MAX_LEVEL = 5;
    private static final double COLLISION_MIN_SPEED_SQR = 0.0016D;
    private static final double COLLISION_BLADE_START_FORWARD = 0.45D;
    private static final double COLLISION_TIP_FORWARD = 2.35D;
    private static final double COLLISION_TIP_Y_OFFSET = 0.25D;
    private static final double COLLISION_RADIUS = 0.95D;
    private static final double COLLISION_VERTICAL_RADIUS = 0.85D;
    private static final Map<UUID, FlightState> ACTIVE = new ConcurrentHashMap<>();

    public SwordFlightSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "sword_flight"),
                Component.translatable("skill.yichederrpg.sword_flight"),
                Rarity.LEGENDARY,
                MAX_LEVEL,
                PassiveTriggerType.CONTINUOUS
        );
    }

    @Override
    public int getManaCost(int level) {
        return sustainManaCost(level);
    }

    @Override
    public int getCooldown(int level) {
        return 20;
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.sword_flight",
                sustainManaCost(level),
                sustainManaCost(1),
                sustainManaCost(MAX_LEVEL),
                collisionFlatDamage(level),
                Math.round(collisionAttackScale(level) * 100.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return player.getAbilities().flying && !player.onGround() && !player.isPassenger();
    }

    @Override
    public void onPassiveTick(Player player, int level) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!serverPlayer.getAbilities().flying || serverPlayer.onGround()) {
            stop(serverPlayer, null, false);
            return;
        }
        startOrRefresh(serverPlayer, serverLevel, level);
    }

    public static void ensureActive(ServerPlayer serverPlayer, int level) {
        if (!(serverPlayer.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!serverPlayer.getAbilities().flying || serverPlayer.onGround()) {
            stop(serverPlayer, null, false);
            return;
        }
        startOrRefresh(serverPlayer, serverLevel, level);
    }

    private static void startOrRefresh(ServerPlayer serverPlayer, ServerLevel serverLevel, int level) {
        boolean started = !isActive(serverPlayer);
        ACTIVE.put(serverPlayer.getUUID(), new FlightState(clampedLevel(level),
                SkillRuneHooks.variantLevel(serverPlayer, SKILL_ID)));
        enableFlight(serverPlayer);
        serverPlayer.getAbilities().flying = true;
        serverPlayer.onUpdateAbilities();
        serverPlayer.fallDistance = 0.0F;

        if (!started) {
            return;
        }
        SyncSwordFlightPacket.syncTrackingAndSelf(serverPlayer);
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.SWORD_FLIGHT_CAST,
                serverPlayer.position().add(0.0D, 0.25D, 0.0D), 2.2D, 1.0F, 0);
        serverLevel.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                SoundEvents.TRIDENT_RIPTIDE_1, SoundSource.PLAYERS, 0.85F, 1.28F);
        serverLevel.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.55F, 1.45F);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable("message.yichederrpg.sword_flight.start"), true);
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        FlightState state = ACTIVE.get(player.getUUID());
        if (state == null) {
            return;
        }

        if (!player.isAlive()) {
            stop(player, null, false);
            return;
        }
        if (!player.getAbilities().flying || !hasPassiveSwordFlight(player)) {
            stop(player, null, false);
            return;
        }
        if (player.onGround()) {
            stop(player, null, false);
            FlightSkill.stopFlying(player);
            return;
        }

        enableFlight(player);
        player.fallDistance = 0.0F;
        checkSwordTipCollision(player, state);
    }

    private static void checkSwordTipCollision(ServerPlayer player, FlightState state) {
        if (!(player.level() instanceof ServerLevel serverLevel) || player.isSpectator()) {
            return;
        }
        int level = state.level();
        int runeLevel = state.runeLevel();

        Vec3 direction = movementDirection(player);
        if (direction.lengthSqr() < 0.0001D) {
            return;
        }

        Vec3 previousBase = new Vec3(player.xOld, player.yOld + COLLISION_TIP_Y_OFFSET, player.zOld);
        Vec3 currentBase = player.position().add(0.0D, COLLISION_TIP_Y_OFFSET, 0.0D);
        Vec3 previousBladeStart = previousBase.add(direction.scale(COLLISION_BLADE_START_FORWARD));
        Vec3 currentBladeStart = currentBase.add(direction.scale(COLLISION_BLADE_START_FORWARD));
        double tipForward = COLLISION_TIP_FORWARD + Math.max(0, runeLevel) * 0.22D;
        Vec3 previousTip = previousBase.add(direction.scale(tipForward));
        Vec3 currentTip = currentBase.add(direction.scale(tipForward));
        AABB sweep = sweepBox(previousBladeStart, currentBladeStart, previousTip, currentTip).inflate(
                COLLISION_RADIUS + Math.max(0, runeLevel) * 0.08D,
                COLLISION_VERTICAL_RADIUS,
                COLLISION_RADIUS + Math.max(0, runeLevel) * 0.08D
        );

        LivingEntity target = findCollisionTarget(
                serverLevel,
                player,
                sweep,
                previousBladeStart,
                currentBladeStart,
                previousTip,
                currentTip
        );
        if (target == null) {
            return;
        }

        float damage = collisionDamage(player, level);
        SpellDamage.physical(serverLevel, player, target, damage, 2);
        if (runeLevel > 0) {
            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                    36 + runeLevel * 6, 0, false, true, true), player);
            SkillVisualEffects.playLine(serverLevel, SkillVisualEffects.WARRIOR_LINE,
                    player.getEyePosition(), target.getEyePosition(), 0.8D + runeLevel * 0.12D);
        }
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.GENERIC_SWEEP_HIT,
                target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D),
                1.15D, 12.0F, 0);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.95F, 1.55F);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.75F, 1.12F);

        stop(player, Component.translatable("message.yichederrpg.sword_flight.collision_hit"), false);
        FlightSkill.disableFlight(player);
    }

    private static LivingEntity findCollisionTarget(ServerLevel level, ServerPlayer player, AABB sweep,
                                                   Vec3 previousBladeStart, Vec3 currentBladeStart,
                                                   Vec3 previousTip, Vec3 currentTip) {
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, sweep,
                entity -> isSwordTipTarget(player, entity))) {
            if (!intersectsBladePath(target, previousBladeStart, currentBladeStart, previousTip, currentTip)) {
                continue;
            }
            double distance = target.distanceToSqr(currentTip);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = target;
            }
        }
        return best;
    }

    private static boolean intersectsBladePath(LivingEntity target, Vec3 previousBladeStart, Vec3 currentBladeStart,
                                               Vec3 previousTip, Vec3 currentTip) {
        AABB hitbox = target.getBoundingBox().inflate(
                COLLISION_RADIUS,
                COLLISION_VERTICAL_RADIUS,
                COLLISION_RADIUS
        );
        return hitbox.contains(previousBladeStart)
                || hitbox.contains(currentBladeStart)
                || hitbox.contains(previousTip)
                || hitbox.contains(currentTip)
                || hitbox.clip(previousBladeStart, currentBladeStart).isPresent()
                || hitbox.clip(previousTip, currentTip).isPresent()
                || hitbox.clip(currentBladeStart, currentTip).isPresent()
                || hitbox.clip(previousBladeStart, currentTip).isPresent();
    }

    private static AABB sweepBox(Vec3 first, Vec3... rest) {
        double minX = first.x;
        double minY = first.y;
        double minZ = first.z;
        double maxX = first.x;
        double maxY = first.y;
        double maxZ = first.z;
        for (Vec3 point : rest) {
            minX = Math.min(minX, point.x);
            minY = Math.min(minY, point.y);
            minZ = Math.min(minZ, point.z);
            maxX = Math.max(maxX, point.x);
            maxY = Math.max(maxY, point.y);
            maxZ = Math.max(maxZ, point.z);
        }
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static boolean isSwordTipTarget(ServerPlayer player, LivingEntity target) {
        return target instanceof Enemy
                && SpellTargeting.isValidTarget(target, player)
                && !target.isAlliedTo(player);
    }

    private static Vec3 movementDirection(ServerPlayer player) {
        Vec3 velocity = player.getDeltaMovement();
        Vec3 horizontal = new Vec3(velocity.x, 0.0D, velocity.z);
        if (horizontal.lengthSqr() < COLLISION_MIN_SPEED_SQR) {
            double dx = player.getX() - player.xOld;
            double dz = player.getZ() - player.zOld;
            horizontal = new Vec3(dx, 0.0D, dz);
        }
        if (horizontal.lengthSqr() < COLLISION_MIN_SPEED_SQR) {
            return Vec3.ZERO;
        }
        return horizontal.normalize();
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ACTIVE.remove(player.getUUID());
            SyncSwordFlightPacket.stopTrackingAndSelf(player);
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isActive(player)) {
            SyncSwordFlightPacket.syncTrackingAndSelf(player);
        }
    }

    public static boolean isActive(Player player) {
        if (player == null) {
            return false;
        }
        FlightState state = ACTIVE.get(player.getUUID());
        return state != null;
    }

    public static void syncTo(ServerPlayer viewer, ServerPlayer target) {
        SyncSwordFlightPacket.syncTo(viewer, target);
    }

    public static void stop(ServerPlayer player, Component message, boolean softenFall) {
        FlightState removed = ACTIVE.remove(player.getUUID());
        if (removed == null) {
            return;
        }
        if (!hasAnyPassiveFlight(player)) {
            FlightSkill.disableFlight(player);
        }
        player.fallDistance = 0.0F;
        SyncSwordFlightPacket.stopTrackingAndSelf(player);
        if (message != null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, message, true);
        }
    }

    private static void enableFlight(ServerPlayer player) {
        FlightSkill.enableFlight(player);
    }

    private static boolean hasAnyPassiveFlight(ServerPlayer player) {
        return RPGSystemAPI.getSkillAPI()
                .map(api -> api.getEquippedPassiveSkills(player).contains(SKILL_ID)
                        && api.getSkillLevel(player, SKILL_ID) > 0)
                .orElse(false);
    }

    private static boolean hasPassiveSwordFlight(ServerPlayer player) {
        return RPGSystemAPI.getSkillAPI()
                .map(api -> api.getEquippedPassiveSkills(player).contains(SKILL_ID)
                        && api.getSkillLevel(player, SKILL_ID) > 0)
                .orElse(false);
    }

    private static int sustainManaCost(int level) {
        return Math.max(5, 14 - clampedLevel(level) * 2);
    }

    private static float collisionDamage(ServerPlayer player, int level) {
        int clamped = clampedLevel(level);
        return SkillCastContext.create(player, clamped)
                .map(context -> context.physicalDamage(collisionFlatDamage(clamped), collisionAttackScale(clamped)))
                .orElse((float) collisionFlatDamage(clamped));
    }

    private static int collisionFlatDamage(int level) {
        return 24 + clampedLevel(level) * 8;
    }

    private static double collisionAttackScale(int level) {
        return 0.30D + clampedLevel(level) * 0.03D;
    }

    private static int clampedLevel(int level) {
        return Math.max(1, Math.min(MAX_LEVEL, level));
    }

    private record FlightState(int level, int runeLevel) {
    }

}
