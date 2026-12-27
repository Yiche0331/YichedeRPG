package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.effect.BossVisuals;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class RiftGuardianTelegraphManager {
    private static final int THINK_INTERVAL_TICKS = 10;
    private static final int BASE_COOLDOWN_TICKS = 110;
    private static final int MIN_WARNING_TICKS = 30;
    private static final int MAX_WARNING_TICKS = 60;
    private static final double NORMAL_VERTICAL_RANGE = 4.0D;
    private static final double FINAL_PHASE_VERTICAL_RANGE = 8.0D;
    private static final double TARGET_RANGE = 36.0D;
    private static final double TARGET_CIRCLE_DAMAGE_MULTIPLIER = 1.35D;
    private static final double LINE_DAMAGE_MULTIPLIER = 1.50D;
    private static final double CONE_DAMAGE_MULTIPLIER = 1.45D;
    private static final double COMBO_CIRCLE_DAMAGE_MULTIPLIER = 1.20D;
    private static final double FINAL_PHASE_DAMAGE_MULTIPLIER = 1.75D;

    private static final List<Telegraph> ACTIVE_TELEGRAPHS = new ArrayList<>();
    private static final Map<UUID, Integer> NEXT_CAST_TICK = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Set<UUID>> GUARDIANS = new ConcurrentHashMap<>();

    private RiftGuardianTelegraphManager() {
    }

    public static void tick(MinecraftServer server) {
        int gameTick = server.getTickCount();
        tickTelegraphs(server, gameTick);

        if (gameTick % THINK_INTERVAL_TICKS == 0) {
            tickGuardianCasting(server, gameTick);
        }
    }

    public static void clear() {
        ACTIVE_TELEGRAPHS.clear();
        NEXT_CAST_TICK.clear();
        GUARDIANS.clear();
    }

    public static void registerGuardian(ServerLevel level, Mob guardian) {
        if (level == null || guardian == null) {
            return;
        }
        GUARDIANS.computeIfAbsent(level.dimension(), ignored -> ConcurrentHashMap.newKeySet())
                .add(guardian.getUUID());
    }

    public static void unregisterGuardian(LivingEntity guardian) {
        if (guardian == null) {
            return;
        }
        BossVisuals.cancel(guardian);
        GUARDIANS.values().forEach(ids -> ids.remove(guardian.getUUID()));
        NEXT_CAST_TICK.remove(guardian.getUUID());
        ACTIVE_TELEGRAPHS.removeIf(telegraph -> telegraph.casterId().equals(guardian.getUUID()));
    }

    public static List<Mob> livingGuardians(MinecraftServer server) {
        List<Mob> result = new ArrayList<>();
        for (Map.Entry<ResourceKey<Level>, Set<UUID>> entry : GUARDIANS.entrySet()) {
            ServerLevel level = server.getLevel(entry.getKey());
            if (level == null) {
                entry.getValue().clear();
                continue;
            }
            collectLivingGuardians(level, entry.getValue(), result);
        }
        GUARDIANS.entrySet().removeIf(entry -> entry.getValue().isEmpty());
        return result;
    }

    public static List<Mob> livingGuardians(ServerLevel level) {
        List<Mob> result = new ArrayList<>();
        Set<UUID> ids = GUARDIANS.get(level.dimension());
        if (ids != null) {
            collectLivingGuardians(level, ids, result);
            if (ids.isEmpty()) {
                GUARDIANS.remove(level.dimension());
            }
        }
        return result;
    }

    private static void collectLivingGuardians(ServerLevel level, Set<UUID> ids, List<Mob> result) {
        Iterator<UUID> iterator = ids.iterator();
        while (iterator.hasNext()) {
            Entity entity = level.getEntity(iterator.next());
            if (entity instanceof Mob guardian && guardian.isAlive() && RiftGuardianCombatRules.isRiftGuardian(guardian)) {
                if (occupied(level, guardian)) result.add(guardian);
            } else {
                iterator.remove();
            }
        }
    }

    public static void queueFinalPhaseBurst(ServerLevel level, Mob boss) {
        if (!occupied(level, boss)) return;
        queue(level, new Telegraph(
                level.dimension(),
                boss.getUUID(),
                Shape.CIRCLE,
                boss.position(),
                boss.getForward(),
                15.0D,
                0.0D,
                0.0D,
                0.0D,
                FINAL_PHASE_VERTICAL_RANGE,
                level.getServer().getTickCount(),
                level.getServer().getTickCount() + warningDelayTicks(level),
                true
        ));
    }

    private static void tickGuardianCasting(MinecraftServer server, int gameTick) {
        for (Mob boss : livingGuardians(server)) {
            if (!(boss.level() instanceof ServerLevel level) || !ModDimensions.isDungeon(level) || level.players().isEmpty()) {
                continue;
            }
            if (com.yichede.yichederrpg.boss.BossControlRules.active(boss)
                    || hasActiveTelegraph(boss.getUUID()) || gameTick < NEXT_CAST_TICK.getOrDefault(boss.getUUID(), 0)) {
                continue;
            }
            ServerPlayer target = findTarget(level, boss);
            if (target == null) {
                continue;
            }
            startRandomTelegraph(level, boss, target, gameTick);
            NEXT_CAST_TICK.put(boss.getUUID(), gameTick + cooldownTicks(level, boss));
        }
    }

    private static void startRandomTelegraph(ServerLevel level, Mob boss, ServerPlayer target, int gameTick) {
        int pattern = level.getRandom().nextInt(4);
        Vec3 bossPos = boss.position();
        Vec3 targetPos = target.position();
        Vec3 direction = horizontalDirection(bossPos, targetPos);

        if (pattern == 0) {
            queueCircle(level, boss, targetPos, 3.7D, gameTick, warningDelayTicks(level), false);
        } else if (pattern == 1) {
            Vec3 origin = bossPos.add(direction.scale(1.35D));
            queue(level, new Telegraph(level.dimension(), boss.getUUID(), Shape.LINE, origin, direction,
                    0.0D, 13.5D, 2.6D, 0.0D, NORMAL_VERTICAL_RANGE, gameTick, gameTick + warningDelayTicks(level), false));
        } else if (pattern == 2) {
            queue(level, new Telegraph(level.dimension(), boss.getUUID(), Shape.CONE, bossPos, direction,
                    0.0D, 10.5D, 0.0D, Math.cos(Math.toRadians(36.0D)), NORMAL_VERTICAL_RANGE, gameTick, gameTick + warningDelayTicks(level), false));
        } else {
            int firstDelay = warningDelayTicks(level, 12);
            queueCircle(level, boss, targetPos, 3.2D, gameTick, firstDelay, false);
            queueCircle(level, boss, targetPos.add(randomOffset(level, 4.0D, 6.0D)), 2.8D, gameTick, firstDelay + 6, false);
            queueCircle(level, boss, targetPos.add(randomOffset(level, 4.0D, 6.0D)), 2.8D, gameTick, firstDelay + 12, false);
        }

        level.playSound(null, boss.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 0.8F, 1.65F);
    }

    private static void queueCircle(ServerLevel level, Mob boss, Vec3 center, double radius, int gameTick, int delayTicks, boolean wither) {
        queue(level, new Telegraph(level.dimension(), boss.getUUID(), Shape.CIRCLE, center, boss.getForward(),
                radius, 0.0D, 0.0D, 0.0D, NORMAL_VERTICAL_RANGE, gameTick, gameTick + delayTicks, wither));
    }

    private static void queue(ServerLevel level, Telegraph telegraph) {
        ACTIVE_TELEGRAPHS.add(telegraph);
        renderWarning(level, telegraph);
    }

    private static void tickTelegraphs(MinecraftServer server, int gameTick) {
        Iterator<Telegraph> iterator = ACTIVE_TELEGRAPHS.iterator();
        while (iterator.hasNext()) {
            Telegraph telegraph = iterator.next();
            ServerLevel level = server.getLevel(telegraph.levelKey());
            if (level == null) {
                iterator.remove();
                continue;
            }

            Entity caster = level.getEntity(telegraph.casterId());
            if (!(caster instanceof Mob boss) || !boss.isAlive() || com.yichede.yichederrpg.boss.BossControlRules.active(boss)) {
                if (caster instanceof LivingEntity living) BossVisuals.cancelSlot(living, visualSlot(telegraph));
                iterator.remove();
                continue;
            }

            if (!occupied(level, boss)) {
                BossVisuals.cancelSlot(boss, visualSlot(telegraph));
                iterator.remove();
                continue;
            }

            if (gameTick >= telegraph.impactTick()) {
                resolveTelegraph(level, boss, telegraph);
                iterator.remove();
            }
        }
    }

    private static void resolveTelegraph(ServerLevel level, Mob boss, Telegraph telegraph) {
        renderImpact(level, telegraph);
        boss.getPersistentData().putDouble(
                RiftGuardianCombatRules.TELEGRAPH_DAMAGE_MULTIPLIER_TAG,
                telegraphDamageMultiplier(telegraph)
        );
        try {
            for (ServerPlayer player : level.players()) {
                if (!isHurtable(player) || !isInside(player.position(), telegraph)) {
                    continue;
                }

                // Ground circles/curses are magic; the line and cone strikes are physical.
                RpgDamageBridge.hurt(player, telegraph.shape() == Shape.CIRCLE || telegraph.wither()
                        ? RpgDamageBridge.magic(level, boss) : RpgDamageBridge.mobAttack(boss), 1.0F);
                if (telegraph.wither()) {
                    RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.WITHER, 100, 1));
                }
            }
        } finally {
            boss.getPersistentData().remove(RiftGuardianCombatRules.TELEGRAPH_DAMAGE_MULTIPLIER_TAG);
        }
        level.playSound(null, telegraph.origin().x, telegraph.origin().y, telegraph.origin().z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.85F, 1.15F);
    }

    private static double telegraphDamageMultiplier(Telegraph telegraph) {
        if (telegraph.wither()) {
            return FINAL_PHASE_DAMAGE_MULTIPLIER;
        }
        return switch (telegraph.shape()) {
            case LINE -> LINE_DAMAGE_MULTIPLIER;
            case CONE -> CONE_DAMAGE_MULTIPLIER;
            case CIRCLE -> telegraph.radius() >= 3.5D ? TARGET_CIRCLE_DAMAGE_MULTIPLIER : COMBO_CIRCLE_DAMAGE_MULTIPLIER;
        };
    }

    private static String visualSlot(Telegraph t) {
        return "rift:" + t.startTick() + ":" + t.impactTick() + ":" + t.shape() + ":" + t.origin().hashCode() + ":" + t.direction().hashCode();
    }

    private static String visualStyle(LivingEntity boss) {
        return "rift_" + com.yichede.yichederrpg.platform.RpgRegistryBridge.entityTypeId(boss.getType()).getPath();
    }

    private static void renderWarning(ServerLevel level, Telegraph telegraph) {
        if (!(level.getEntity(telegraph.casterId()) instanceof LivingEntity boss)) return;
        double radius = telegraph.shape() == Shape.LINE ? telegraph.width() * 0.5 :
                telegraph.shape() == Shape.CONE ? telegraph.angleCos() : telegraph.radius();
        BossVisuals.warning(boss, visualSlot(telegraph), visualStyle(boss),
                telegraph.shape().name().toLowerCase(java.util.Locale.ROOT), telegraph.origin(), telegraph.direction(),
                radius, telegraph.length(), Math.max(1, telegraph.impactTick() - telegraph.startTick()));
    }

    private static void renderImpact(ServerLevel level, Telegraph telegraph) {
        if (!(level.getEntity(telegraph.casterId()) instanceof LivingEntity boss)) return;
        BossVisuals.cancelSlot(boss, visualSlot(telegraph));
        BossVisuals.impact(boss, visualStyle(boss), telegraph.origin(),
                telegraph.origin().add(telegraph.direction().scale(telegraph.length())),
                telegraph.shape() == Shape.CIRCLE ? telegraph.radius() : telegraph.length());
    }

    private static boolean isInside(Vec3 pos, Telegraph telegraph) {
        if (Math.abs(pos.y - telegraph.origin().y) > telegraph.verticalRange()) {
            return false;
        }

        Vec3 flatDelta = new Vec3(pos.x - telegraph.origin().x, 0.0D, pos.z - telegraph.origin().z);

        if (telegraph.shape() == Shape.CIRCLE) {
            return flatDelta.lengthSqr() <= telegraph.radius() * telegraph.radius();
        }

        if (telegraph.shape() == Shape.LINE) {
            Vec3 direction = telegraph.direction();
            double forward = flatDelta.dot(direction);
            if (forward < 0.0D || forward > telegraph.length()) {
                return false;
            }
            double side = Math.abs(flatDelta.x * direction.z - flatDelta.z * direction.x);
            return side <= telegraph.width() * 0.5D;
        }

        if (telegraph.shape() == Shape.CONE) {
            double distance = flatDelta.length();
            if (distance <= 0.001D || distance > telegraph.length()) {
                return false;
            }
            Vec3 normalized = flatDelta.normalize();
            return normalized.dot(telegraph.direction()) >= telegraph.angleCos();
        }

        return false;
    }

    private static boolean occupied(ServerLevel level, Mob boss) {
        UUID instance = DungeonSessions.owner(boss);
        return instance != null && level.players().stream().anyMatch(player ->
                DungeonSessions.member(player, instance)
                && DungeonManager.findInstanceAt(level, player.blockPosition())
                    .filter(info -> info.uuid().equals(instance)).isPresent());
    }

    private static ServerPlayer findTarget(ServerLevel level, Mob boss) {
        LivingEntity currentTarget = boss.getTarget();
        UUID instance = DungeonSessions.owner(boss);
        if (instance == null) return null;
        if (currentTarget instanceof ServerPlayer player && player.level() == level && player.isAlive() && !player.isSpectator()
                && DungeonSessions.member(player, instance)) {
            return player;
        }

        ServerPlayer best = null;
        double bestDistance = TARGET_RANGE * TARGET_RANGE;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || !DungeonSessions.member(player, instance)) {
                continue;
            }

            double distance = player.distanceToSqr(boss);
            if (distance < bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static boolean isHurtable(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isCreative();
    }

    private static boolean hasActiveTelegraph(UUID bossId) {
        for (Telegraph telegraph : ACTIVE_TELEGRAPHS) {
            if (telegraph.casterId().equals(bossId)) {
                return true;
            }
        }
        return false;
    }

    private static int cooldownTicks(ServerLevel level, Mob boss) {
        int phase = boss.getPersistentData().getIntOr("yichederrpg:boss_phase", 0);
        int cooldown = BASE_COOLDOWN_TICKS - phase * 10 + level.getRandom().nextInt(31);
        return Math.clamp(cooldown, 72, 138);
    }

    private static int warningDelayTicks(ServerLevel level) {
        return warningDelayTicks(level, 0);
    }

    private static int warningDelayTicks(ServerLevel level, int reservedFollowupTicks) {
        int maxDelay = Math.max(MIN_WARNING_TICKS, MAX_WARNING_TICKS - reservedFollowupTicks);
        return MIN_WARNING_TICKS + level.getRandom().nextInt(maxDelay - MIN_WARNING_TICKS + 1);
    }

    private static Vec3 horizontalDirection(Vec3 from, Vec3 to) {
        Vec3 direction = new Vec3(to.x - from.x, 0.0D, to.z - from.z);
        if (direction.lengthSqr() < 0.0001D) {
            return new Vec3(0.0D, 0.0D, 1.0D);
        }
        return direction.normalize();
    }

    private static Vec3 randomOffset(ServerLevel level, double min, double max) {
        double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
        double distance = min + level.getRandom().nextDouble() * (max - min);
        return new Vec3(Math.cos(angle) * distance, 0.0D, Math.sin(angle) * distance);
    }

    private enum Shape {
        CIRCLE,
        LINE,
        CONE
    }

    private record Telegraph(
            ResourceKey<Level> levelKey,
            UUID casterId,
            Shape shape,
            Vec3 origin,
            Vec3 direction,
            double radius,
            double length,
            double width,
            double angleCos,
            double verticalRange,
            int startTick,
            int impactTick,
            boolean wither
    ) {
    }
}
