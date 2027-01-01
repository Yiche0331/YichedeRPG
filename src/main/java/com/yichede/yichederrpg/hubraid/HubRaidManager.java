package com.yichede.yichederrpg.hubraid;

import com.yichede.yichederrpg.debug.RpgPerformance;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.blockentity.PsynergyTurretBlockEntity;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.dimension.HubIslandGenerator;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dungeon.DungeonAPI;
import com.yichede.yichederrpg.entity.HubRaidBossEntity;
import com.yichede.yichederrpg.entity.HubRaidGuardEntity;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import com.yichede.yichederrpg.network.packet.SyncHubRaidEventPacket;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.registry.ModEntities;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.registry.ModParticles;
import com.yichede.yichederrpg.spiritpool.HubSpiritPoolSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class HubRaidManager {
    public static final String EVENT_MOB_TAG = "yichederrpg:hub_raid_mob";
    public static final String BOSS_TAG = "yichederrpg:hub_raid_boss";
    public static final String BREAKER_TAG = "yichederrpg:hub_raid_breaker";
    private static final String TEMPORARY_GUARD_TAG = "yichederrpg:temporary_hub_raid_guard";
    private static final String SACRIFICE_DEATH_TAG = "yichederrpg:hub_raid_sacrifice_death";
    private static final String SACRIFICING_TAG = "yichederrpg:hub_raid_sacrificing";
    private static final String SACRIFICE_SAMPLE_TICK_TAG = "yichederrpg:hub_raid_sacrifice_sample_tick";
    private static final String SACRIFICE_SAMPLE_DISTANCE_TAG = "yichederrpg:hub_raid_sacrifice_sample_distance";
    private static final String NEXT_SACRIFICE_TICK_TAG = "yichederrpg:hub_raid_next_sacrifice_tick";
    private static final String RALLY_SAMPLE_TICK_TAG = "yichederrpg:hub_raid_rally_sample_tick";
    private static final String RALLY_SAMPLE_DISTANCE_TAG = "yichederrpg:hub_raid_rally_sample_distance";
    private static final String NEXT_RALLY_TICK_TAG = "yichederrpg:hub_raid_next_rally_tick";
    private static final String PLAYER_AGGRO_UNTIL_TAG = "yichederrpg:hub_raid_player_aggro_until";
    private static final String PLAYER_AGGRO_UUID_TAG = "yichederrpg:hub_raid_player_aggro_uuid";
    private static final String NEXT_PATH_UPDATE_TICK_TAG = "yichederrpg:hub_raid_next_path_update_tick";
    private static final String LAST_GUARD_HIT_TICK_TAG = "yichederrpg:hub_raid_last_guard_hit";
    private static final String RAID_INSTANCE_TAG = "yichederrpg:hub_raid_instance";

    private static final int CHALLENGE_WINDOW_TICKS = 20 * 60 * 60 * 12;
    private static final int RAID_DURATION_TICKS = 20 * 60 * 30;
    private static final int COOLDOWN_TICKS = 20 * 60 * 60 * 12;
    private static final int PENALTY_TICKS = 20 * 60 * 60;
    private static final int RANDOM_CHECK_INTERVAL_TICKS = 20 * 60 * 10;
    private static final double RANDOM_TRIGGER_CHANCE = 0.25D;
    private static final int NORMAL_BATCH_INTERVAL_TICKS = 20 * 8;
    private static final int FINAL_BATCH_INTERVAL_TICKS = 20 * 15;
    private static final int TOTAL_WAVES = 4;
    private static final int RAID_ACTIVITY_CHUNK_INTERVAL_TICKS = 20 * 5;
    private static final int PLAYER_AGGRO_TICKS = 20 * 12;
    private static final int PATH_UPDATE_INTERVAL_TICKS = 12;
    private static final int MAX_PATH_REQUESTS_PER_TICK = 8;
    private static final int PATH_UPDATE_JITTER_TICKS = 8;
    private static final int MAX_LIVING_RAID_MOBS_BASE = 20;
    private static final int MAX_LIVING_RAID_MOBS_PER_DEFENDER = 8;
    private static final int SHIELD_REPAIR_INTERVAL_TICKS = 20 * 5;
    private static final int SHIELD_DAMAGE_CAP_INTERVAL_TICKS = 20 * 5;
    private static final int SHIELD_DAMAGE_CAP_PERCENT = 15;
    private static final int CORE_HEALTH_PERCENT_OF_SHIELD = 45;
    private static final int CORE_DAMAGE_CAP_INTERVAL_TICKS = 20 * 5;
    private static final int CORE_DAMAGE_CAP_PERCENT = 22;
    private static final double CORE_ATTACK_RADIUS = 3.4D;
    private static final double CORE_ENTRY_REACHED_RADIUS = 4.5D;
    private static final double CORE_DIRECT_ROUTE_RADIUS = 12.0D;
    private static final int EMERGENCY_REPAIR_TRIGGER_PERCENT = 35;
    private static final int EMERGENCY_REPAIR_MAX_USES = 2;
    private static final int EMERGENCY_REPAIR_PULSES = 6;
    private static final int EMERGENCY_REPAIR_INTERVAL_TICKS = 20;
    private static final int EMERGENCY_REPAIR_PERCENT_PER_PULSE = 5;
    private static final int EMERGENCY_REPAIR_LIQUID_COST_MULTIPLIER = 5;
    private static final int MEDAL_BARRIER_REPAIR_PERCENT = 10;
    private static final int MEDAL_BARRIER_REPAIR_MAX_USES = 5;
    private static final int TEMPORARY_GUARD_MEDAL_COST = 15;
    private static final double SHIELD_RADIUS = 25.0D;
    private static final double SHIELD_RADIUS_SQR = SHIELD_RADIUS * SHIELD_RADIUS;
    private static final double SHIELD_ATTACK_RADIUS = SHIELD_RADIUS + 3.0D;
    static final double SHIELD_VISUAL_RADIUS = SHIELD_RADIUS + 1.0D;
    static final double SHIELD_VISUAL_HALF_HEIGHT = 31.5D;
    private static final double SACRIFICE_MAX_OUTER_DISTANCE = 42.0D;
    private static final double SACRIFICE_REQUIRED_PROGRESS = 0.75D;
    private static final int SACRIFICE_STUCK_TICKS = 20 * 5;
    private static final int SACRIFICE_WINDUP_TICKS = 30;
    private static final int SACRIFICE_PULSE_INTERVAL_TICKS = 20 * 2;
    private static final int BOSS_RIFT_PULSE_INTERVAL_TICKS = 20 * 3;
    private static final double NORMAL_SACRIFICE_HEALTH_RATIO = 0.10D;
    private static final double BREAKER_SACRIFICE_HEALTH_RATIO = 0.12D;
    private static final double NORMAL_SACRIFICE_SHIELD_RATIO = 0.50D;
    private static final double BREAKER_SACRIFICE_SHIELD_RATIO = 0.75D;
    private static final double BOSS_RIFT_SHIELD_RATIO = 0.65D;
    private static final double RALLY_TARGET_OUTER_DISTANCE = 32.0D;
    private static final double RALLY_REQUIRED_PROGRESS = 0.75D;
    private static final int RALLY_STUCK_TICKS = 20 * 5;
    private static final int RALLY_COOLDOWN_TICKS = 20 * 6;
    private static final int RALLY_SEARCH_RADIUS = 10;
    private static final int MAX_CRACK_PERCENT = 65;
    private static final int MAX_SHIELD_UPGRADE_LEVEL = 5;
    private static final int SHIELD_UPGRADE_BONUS_PERCENT = 10;
    private static final int ANCHOR_BONUS_PERCENT = 5;
    private static final int MAX_ANCHOR_BONUS_PERCENT = 30;
    private static final int TURRET_SCAN_INTERVAL_TICKS = 20;
    private static final int MAX_ACTIVE_TURRETS = 16;
    private static final int TURRET_ENERGY_COST = 10;
    private static final int GUARD_SQUAD_SIZE = HubRaidGuardEntity.Role.values().length;
    private static final double GUARD_BLOCK_RADIUS = 2.6D;
    private static final double GUARD_BLOCK_RADIUS_SQR = GUARD_BLOCK_RADIUS * GUARD_BLOCK_RADIUS;
    private static final int MIRROR_DEFENSE_SYNC_INTERVAL_TICKS = 20 * 3;
    private static final int DEFENSE_REGISTRY_RECONCILE_TICKS = 20 * 60 * 5;
    private static final int RAID_MOB_RECONCILE_TICKS = 20 * 10;
    private static final double TURRET_LEVEL_DAMAGE_SCALE = 0.10D;
    private static final double TURRET_RANGE = 36.0D;
    private static final double TURRET_RANGE_SQR = TURRET_RANGE * TURRET_RANGE;
    private static final DustParticleOptions SHIELD_WARNING_DUST = new DustParticleOptions(0xF6FFFF, 1.55F);
    private static final DustParticleOptions SHIELD_COMBAT_DUST = new DustParticleOptions(0x9DEFFF, 1.35F);
    private static final DustParticleOptions SHIELD_AURA_DUST = new DustParticleOptions(0xD8FFFF, 1.05F);
    static final DustParticleOptions SHIELD_EDGE_DUST = new DustParticleOptions(0xF8FFFF, 1.45F);
    private static final DustParticleOptions SHIELD_CROWN_DUST = new DustParticleOptions(0xF2FFFF, 1.35F);
    private static final DustParticleOptions SHIELD_RUNE_DUST = new DustParticleOptions(0xD8F7FF, 1.05F);
    static final DustParticleOptions SHIELD_CORE_DUST = new DustParticleOptions(0xFFFFFF, 0.95F);
    static final DustParticleOptions SHIELD_CRACK_DUST = new DustParticleOptions(0xB65CFF, 1.75F);
    private static final DustParticleOptions RAID_CORE_DUST = new DustParticleOptions(0x88F8FF, 1.45F);
    private static final DustParticleOptions RAID_CORE_INNER_DUST = new DustParticleOptions(0xF7FFFF, 1.05F);
    private static final DustParticleOptions RAID_CORE_WOUNDED_DUST = new DustParticleOptions(0xB65CFF, 1.7F);
    private static final Random RANDOM = new Random();
    private static RaidSpawnPlan spawnPlan;
    private static final TurretVolley TURRETS = new TurretVolley();
    private static final HubDefenseIndex DEFENSE = new HubDefenseIndex();
    private static final LinkedHashSet<BlockPos> DIRTY_DEFENSE_POSITIONS = new LinkedHashSet<>();
    private static final Set<BlockPos> DEFENSE_SCAN_FOUND_POSITIONS = new LinkedHashSet<>();
    private static final Set<UUID> RAID_MOB_IDS = new LinkedHashSet<>();
    private static long pathBudgetTick = Long.MIN_VALUE;
    private static int pathRequests;
    private static final Deque<Long> PENDING_RAID_CHUNKS = new ArrayDeque<>();
    private static final Set<Long> QUEUED_RAID_CHUNKS = new HashSet<>();
    private static boolean defenseRegistryInitialized;
    private static DefenseScan defenseScan, mirrorScan;
    private static DefenseChunkProbe.Pending defenseRequest = new DefenseChunkProbe.Pending();
    private static DefenseChunkProbe.Pending mirrorRequest = new DefenseChunkProbe.Pending();
    private static final Set<BlockPos> VERIFY_DEFENSE = new LinkedHashSet<>();
    private static long nextDefenseRegistryReconcileTick;
    private static long lastDefenseRegistryScanTick = Long.MIN_VALUE;
    private static long nextRaidMobReconcileTick;
    private static CompletableFuture<?> raidChunkFuture;
    private static long raidChunkInFlight = Long.MIN_VALUE;
    private static MinecraftServer runtimeServer;
    private static boolean occupiedLastTick;

    private HubRaidManager() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        try (var timing = RpgPerformance.RAID.sample()) { tick(event.getServer()); }
    }

    @SubscribeEvent
    public static void stopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        if (runtimeServer == event.getServer()) ensureRuntimeServer(null);
    }

    @SubscribeEvent
    public static void onHomeUnload(net.neoforged.neoforge.event.level.ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel home && ModDimensions.isRPGHub(home)
                && home.getServer() == runtimeServer && runtimeServer.isSameThread()
                && event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk) {
            DEFENSE.unloading(chunk);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MinecraftServer server = player.level().getServer();
            if (server != null && ModDimensions.isRPGHub(player.level())) {
                markHubEntered(server);
            } else if (server != null && ModDimensions.isRPGHubMirror(player.level())) {
                recordMirrorEntry(player);
            }
            syncTo(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && (event.getTo() == ModDimensions.RPG_HUB_LEVEL || event.getTo() == ModDimensions.RPG_HUB_MIRROR_LEVEL)) {
            if (event.getTo() == ModDimensions.RPG_HUB_LEVEL) {
                markHubEntered(player.level().getServer());
            } else if (event.getTo() == ModDimensions.RPG_HUB_MIRROR_LEVEL) {
                recordMirrorEntry(player);
            }
            syncTo(player);
        }
    }

    @SubscribeEvent
    public static void onRaidMobJoinLevel(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof Mob mob)
                || !(event.getLevel() instanceof ServerLevel level)
                || !ModDimensions.isRPGHubLike(level)
                || !isRaidMob(mob)) {
            return;
        }
        HubRaidSavedData data = HubRaidSavedData.get(level.getServer());
        if (!belongsToActiveRaid(mob, data)) {
            mob.discard();
            return;
        }
        RAID_MOB_IDS.add(mob.getUUID());
    }

    @SubscribeEvent
    public static void onMobDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || !ModDimensions.isRPGHubLike(level)) {
            return;
        }
        if (HubRaidGuardEntity.isGuard(entity)) {
            HubRaidSavedData data = HubRaidSavedData.get(level.getServer());
            if (data.active && !data.warning
                    && !entity.getPersistentData().getBooleanOr(TEMPORARY_GUARD_TAG, false)) {
                HubRaidGuardEntity.Role role = entity instanceof HubRaidGuardEntity guard
                        ? guard.role()
                        : HubRaidGuardEntity.Role.WARRIOR;
                data.recordGuardDeath(role);
                data.setDirty();
                level.playSound(null, entity.blockPosition(), SoundEvents.VILLAGER_DEATH, SoundSource.NEUTRAL, 0.65F, 0.85F);
            }
            return;
        }
        if (!entity.getPersistentData().getBooleanOr(EVENT_MOB_TAG, false)) {
            return;
        }
        RAID_MOB_IDS.remove(entity.getUUID());

        HubRaidSavedData data = HubRaidSavedData.get(level.getServer());
        if (!belongsToActiveRaid(entity, data)) {
            return;
        }
        data.killedTotal++;
        data.setDirty();
        if (entity.getPersistentData().getBooleanOr(BOSS_TAG, false)) {
            finishSuccess(level, data, "擊敗靈潮破界者");
        }
    }

    @SubscribeEvent
    public static void onRaidMobDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || !ModDimensions.isRPGHubLike(level) || !isRaidMob(entity)) {
            return;
        }
        event.getDrops().clear();
        if (entity.getPersistentData().getBooleanOr(SACRIFICE_DEATH_TAG, false)) {
            return;
        }
        distributeRaidMobLoot(event, level, entity);
    }

    @SubscribeEvent
    public static void onRaidMobDamaged(LivingDamageEvent.Post event) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof Mob mob)
                || !(entity.level() instanceof ServerLevel level)
                || !ModDimensions.isRPGHubLike(level)
                || !isRaidMob(entity)
                || event.getHealthDamage() <= 0.0F) {
            return;
        }
        if (!belongsToActiveRaid(mob, HubRaidSavedData.get(level.getServer()))) {
            return;
        }
        ServerPlayer attacker = extractServerPlayer(event.getSource());
        if (attacker == null || !isEligibleDefender(attacker, mob.blockPosition())) {
            return;
        }
        rememberPlayerAggro(level, mob, attacker);
    }

    public static boolean isRaidMob(LivingEntity entity) {
        return entity != null && entity.getPersistentData().getBooleanOr(EVENT_MOB_TAG, false);
    }

    public static boolean isPortalOpen(MinecraftServer server) {
        if (server == null) {
            return false;
        }
        HubRaidSavedData data = HubRaidSavedData.get(server);
        if (!data.active) {
            return false;
        }
        if (data.warning || data.paused) {
            return true;
        }
        if (data.coreExposed && data.coreHealth <= 0) {
            return false;
        }
        ServerLevel hub = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        long now = hub == null ? server.overworld().getGameTime() : hub.getGameTime();
        return data.raidEndTick <= 0L || now < data.raidEndTick;
    }

    public static boolean syncMirrorDefenseNow(MinecraftServer server) {
        if (server == null) {
            return false;
        }
        ServerLevel hub = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        ServerLevel mirror = server.getLevel(ModDimensions.RPG_HUB_MIRROR_LEVEL);
        if (hub == null || mirror == null || !HubIslandGenerator.ensureIslandExists(mirror)) {
            return false;
        }
        syncMirrorDefense(hub, mirror);
        return true;
    }

    public static void markHubEntered(MinecraftServer server) {
        if (server == null) {
            return;
        }
        ServerLevel hub = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        if (hub == null) {
            return;
        }
        HubRaidSavedData data = HubRaidSavedData.get(server);
        if (!data.enabled) {
            data.enabled = true;
            data.nextRandomCheckTick = hub.getGameTime() + RANDOM_CHECK_INTERVAL_TICKS;
            data.setDirty();
            YiCheDeRPG.LOGGER.info("[HubRaid] Random hub raids enabled after first RPG Hub entry.");
        }
    }

    public static void recordMirrorEntry(ServerPlayer player) {
        if (player == null || player.level().getServer() == null) {
            return;
        }
        HubRaidSavedData data = HubRaidSavedData.get(player.level().getServer());
        if (!data.active) {
            return;
        }
        boolean changed = data.mirrorEntrants.add(player.getUUID());
        if (data.warning) {
            ServerLevel combat = raidCombatLevel(player.level().getServer());
            if (combat != null) {
                beginCombat(combat, data, combat.getGameTime());
                syncAll(player.level().getServer(), data, combat);
                return;
            }
        }
        if (changed) {
            data.setDirty();
        }
    }

    public static boolean forceRaidFromSpiritPoolUpgrade(ServerLevel level, int newPoolLevel) {
        if (level == null || !ModDimensions.isRPGHub(level)) {
            return false;
        }
        return startWarning(level, true, Component.literal("聚靈池升至 Lv." + newPoolLevel + "，靈潮被牽引而來。"));
    }

    public static boolean startManualRaid(MinecraftServer server) {
        ServerLevel hub = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        return hub != null && startWarning(hub, true, Component.literal("GM 觸發空島突襲。"));
    }

    public static boolean startManualRaid(MinecraftServer server, ServerLevel sourceLevel) {
        if (server == null) {
            return false;
        }
        ServerLevel hub = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        if (hub == null && sourceLevel != null && ModDimensions.isRPGHub(sourceLevel)) {
            hub = sourceLevel;
        }
        if (hub == null || !HubIslandGenerator.ensureIslandExists(hub)) {
            return false;
        }
        boolean started = startWarning(hub, true, Component.literal("GM \u89f8\u767c\u7a7a\u5cf6\u7a81\u8972\u3002"));
        if (started && HubRaidSavedData.get(server).active && sourceLevel != null && ModDimensions.isRPGHubMirror(sourceLevel)
                && HubIslandGenerator.ensureIslandExists(sourceLevel)) {
            syncMirrorDefense(hub, sourceLevel);
            HubRaidSavedData data = HubRaidSavedData.get(server);
            updateRaidCoreBlock(sourceLevel, data);
            syncAll(server, data, sourceLevel);
        }
        return started;
    }

    public static boolean spawnManualBoss(MinecraftServer server) {
        ServerLevel hub = raidCombatLevel(server);
        if (hub == null) {
            return false;
        }
        if (!HubIslandGenerator.ensureIslandExists(hub)) {
            return false;
        }
        HubRaidSavedData data = HubRaidSavedData.get(server);
        if (data.active && data.bossSpawned) {
            return false;
        }
        markHubEntered(server);
        boolean spawned = spawnBoss(hub, data, data.active);
        if (spawned && data.active) {
            syncAll(server, data, hub);
        }
        return spawned;
    }

    public static boolean skipWarning(MinecraftServer server) {
        ServerLevel hub = raidCombatLevel(server);
        if (hub == null) {
            return false;
        }
        HubRaidSavedData data = HubRaidSavedData.get(server);
        if (!data.active || !data.warning) {
            return false;
        }
        beginCombat(hub, data, hub.getGameTime());
        syncAll(server, data, hub);
        return true;
    }

    public static boolean finishManual(MinecraftServer server, boolean success) {
        ServerLevel hub = raidCombatLevel(server);
        if (hub == null) {
            return false;
        }
        HubRaidSavedData data = HubRaidSavedData.get(server);
        if (!data.active) {
            return false;
        }
        if (success) {
            finishSuccess(hub, data, "GM 結束");
        } else {
            finishFailure(hub, data, "GM 結束");
        }
        return true;
    }

    public static void clearPenalty(MinecraftServer server) {
        HubRaidSavedData data = HubRaidSavedData.get(server);
        data.penaltyUntilTick = 0L;
        data.serviceUnsealProgress = 0;
        data.setDirty();
    }

    public static void clearCooldown(MinecraftServer server) {
        HubRaidSavedData data = HubRaidSavedData.get(server);
        data.cooldownUntilTick = 0L;
        data.nextRandomCheckTick = 0L;
        data.setDirty();
    }

    public static boolean areHubServicesSealed(Level level) {
        return false;
    }

    public static long hubServiceSealRemainingTicks(Level level) {
        return 0L;
    }

    public static String hubServiceSealRemainingText(Level level) {
        return formatDurationSeconds(seconds(hubServiceSealRemainingTicks(level)));
    }

    public static int spiritPoolEfficiencyDivisor(Level level) {
        if (!(level instanceof ServerLevel serverLevel) || !ModDimensions.isRPGHub(serverLevel)) {
            return 1;
        }
        HubRaidSavedData data = HubRaidSavedData.get(serverLevel.getServer());
        return data.penaltyActive(serverLevel.getGameTime()) ? 3 : 1;
    }

    public static int adjustedSpiritPoolOutput(Level level, int amount) {
        if (amount <= 0) {
            return 0;
        }
        int divisor = spiritPoolEfficiencyDivisor(level);
        return divisor <= 1 ? amount : Math.max(1, amount / divisor);
    }

    public static double spiritPoweredWorkTimeMultiplier(Level level) {
        if (!(level instanceof ServerLevel serverLevel) || !ModDimensions.isRPGHub(serverLevel)) {
            return 1.0D;
        }
        HubRaidSavedData data = HubRaidSavedData.get(serverLevel.getServer());
        if (data.active) {
            return 1.25D;
        }
        return data.penaltyActive(serverLevel.getGameTime()) ? 1.5D : 1.0D;
    }

    public static boolean canAdvanceSpiritPoweredWork(Level level, BlockPos pos) {
        double multiplier = spiritPoweredWorkTimeMultiplier(level);
        if (multiplier <= 1.0D) {
            return true;
        }
        long offset = pos == null ? 0L : pos.asLong();
        long phase = level.getGameTime() + offset;
        if (multiplier >= 1.5D) {
            return Math.floorMod(phase, 3L) != 0L;
        }
        return Math.floorMod(phase, 5L) != 0L;
    }

    public static boolean applyBarrierUpgrade(ServerPlayer player, ItemStack stack) {
        if (!(player.level() instanceof ServerLevel hub) || !ModDimensions.isRPGHub(hub)) {
            player.sendSystemMessage(Component.literal("結界升級核心只能在空島使用。").withStyle(ChatFormatting.GRAY));
            return false;
        }
        HubRaidSavedData data = HubRaidSavedData.get(hub.getServer());
        if (data.shieldUpgradeLevel >= MAX_SHIELD_UPGRADE_LEVEL) {
            player.sendSystemMessage(Component.literal("公會大廳結界已達最高等級。").withStyle(ChatFormatting.YELLOW));
            return false;
        }
        data.shieldUpgradeLevel++;
        if (data.active) {
            int bonus = Math.max(180, data.shieldMax * SHIELD_UPGRADE_BONUS_PERCENT / 100);
            data.shieldMax += bonus;
            data.shieldHealth = Math.min(data.effectiveShieldMax(), data.shieldHealth + bonus);
        }
        data.setDirty();
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        player.sendSystemMessage(Component.literal("公會大廳結界升級至 Lv." + data.shieldUpgradeLevel + "。").withStyle(ChatFormatting.AQUA));
        syncAll(hub.getServer(), data, hub);
        return true;
    }

    public static boolean useBarrierRepairCharm(ServerPlayer player, ItemStack stack) {
        if (!(player.level() instanceof ServerLevel hub) || !ModDimensions.isRPGHubLike(hub)) {
            player.sendSystemMessage(Component.literal("結界修復符只能在空島突襲中使用。").withStyle(ChatFormatting.GRAY));
            return false;
        }
        HubRaidSavedData data = HubRaidSavedData.get(hub.getServer());
        if (!data.active || data.warning || data.paused) {
            player.sendSystemMessage(Component.literal("目前沒有可修復的戰鬥結界。").withStyle(ChatFormatting.GRAY));
            return false;
        }
        if (data.coreExposed) {
            if (data.coreHealth >= data.coreMax) {
                player.sendSystemMessage(Component.literal("倒影核心目前狀態穩定，不需要修復。").withStyle(ChatFormatting.GRAY));
                return false;
            }
            int repair = Math.max(120, data.coreMax * 18 / 100);
            data.coreHealth = Math.min(data.coreMax, data.coreHealth + repair);
            data.setDirty();
            if (!player.isCreative()) {
                stack.shrink(1);
            }
            hub.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.85F, 1.42F);
            hub.sendParticles(RAID_CORE_INNER_DUST, player.getX(), player.getY() + 1.0D, player.getZ(),
                    30, 0.65D, 0.8D, 0.65D, 0.02D);
            player.sendSystemMessage(Component.literal("結界修復符已穩定倒影核心。").withStyle(ChatFormatting.AQUA));
            syncAll(hub.getServer(), data, hub);
            return true;
        }
        int effectiveMax = data.effectiveShieldMax();
        if (data.shieldHealth >= effectiveMax && data.shieldCrack <= 0) {
            player.sendSystemMessage(Component.literal("結界目前狀態穩定，不需要修復。").withStyle(ChatFormatting.GRAY));
            return false;
        }
        int repair = Math.max(160, effectiveMax * 18 / 100);
        int crackRepair = Math.max(0, data.shieldMax * 4 / 100);
        data.shieldCrack = Math.max(0, data.shieldCrack - crackRepair);
        data.shieldHealth = Math.min(data.effectiveShieldMax(), data.shieldHealth + repair);
        data.setDirty();
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        hub.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.85F, 1.35F);
        hub.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(),
                24, 0.65D, 0.8D, 0.65D, 0.025D);
        player.sendSystemMessage(Component.literal("結界修復符已修復護罩。").withStyle(ChatFormatting.AQUA));
        syncAll(hub.getServer(), data, hub);
        return true;
    }

    public static boolean useIslandGuardMedal(ServerPlayer player, ItemStack stack, boolean summonGuard) {
        if (!(player.level() instanceof ServerLevel hub) || !ModDimensions.isRPGHubMirror(hub)) {
            player.sendSystemMessage(Component.literal("守島勳印的戰場功能只能在空島倒影中使用。")
                    .withStyle(ChatFormatting.GRAY));
            return false;
        }
        HubRaidSavedData data = HubRaidSavedData.get(hub.getServer());
        if (!data.active || data.warning || data.paused) {
            player.sendSystemMessage(Component.literal("目前不是可使用守島勳印的突襲戰鬥階段。")
                    .withStyle(ChatFormatting.GRAY));
            return false;
        }
        if (summonGuard) {
            return summonTemporaryGuardSquad(hub, data, player, stack);
        }
        if (data.coreExposed) {
            player.sendSystemMessage(Component.literal("結界已經破裂，守島勳印無法修復公會靈脈核心。")
                    .withStyle(ChatFormatting.YELLOW));
            return false;
        }
        if (data.medalBarrierRepairUses >= MEDAL_BARRIER_REPAIR_MAX_USES) {
            player.sendSystemMessage(Component.literal("本場突襲的勳印結界修復次數已達上限 5 次。")
                    .withStyle(ChatFormatting.YELLOW));
            return false;
        }
        int effectiveMax = data.effectiveShieldMax();
        if (data.shieldHealth >= effectiveMax) {
            player.sendSystemMessage(Component.literal("結界耐久已滿，無需消耗守島勳印。")
                    .withStyle(ChatFormatting.GRAY));
            return false;
        }
        if (!player.isCreative() && stack.getCount() < 1) {
            return false;
        }

        int repair = Math.max(1, (effectiveMax * MEDAL_BARRIER_REPAIR_PERCENT + 99) / 100);
        data.shieldHealth = Math.min(effectiveMax, data.shieldHealth + repair);
        data.medalBarrierRepairUses++;
        data.setDirty();
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        hub.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.35F);
        hub.sendParticles(SHIELD_CORE_DUST, player.getX(), player.getY() + 1.0D, player.getZ(),
                36, 0.8D, 1.0D, 0.8D, 0.025D);
        player.sendSystemMessage(Component.literal("守島勳印發動：結界恢復 10% 耐久，本場已使用 "
                + data.medalBarrierRepairUses + "/" + MEDAL_BARRIER_REPAIR_MAX_USES + " 次。").withStyle(ChatFormatting.AQUA));
        syncAll(hub.getServer(), data, hub);
        return true;
    }

    private static boolean summonTemporaryGuardSquad(ServerLevel hub, HubRaidSavedData data,
            ServerPlayer player, ItemStack stack) {
        if (!player.isCreative() && stack.getCount() < TEMPORARY_GUARD_MEDAL_COST) {
            player.sendSystemMessage(Component.literal("召喚臨時公會守衛小隊需要 15 枚守島勳印。")
                    .withStyle(ChatFormatting.RED));
            return false;
        }

        int livingGuardCount = 0;
        for (Entity entity : hub.getAllEntities()) {
            if (entity instanceof HubRaidGuardEntity guard && guard.isAlive()) {
                livingGuardCount++;
            }
        }

        HubRaidGuardEntity.Role[] roles = HubRaidGuardEntity.Role.values();
        int totalGuardCount = livingGuardCount + roles.length;
        List<HubRaidGuardEntity> summoned = new ArrayList<>(roles.length);
        List<BlockPos> spawnPositions = new ArrayList<>(roles.length);
        int guardLevel = raidLevel(hub);
        for (int i = 0; i < roles.length; i++) {
            HubRaidGuardEntity guard = ModEntities.HUB_RAID_GUARD.get().create(hub, EntitySpawnReason.EVENT);
            if (guard == null) {
                summoned.forEach(Entity::discard);
                return false;
            }
            int index = livingGuardCount + i;
            BlockPos spawn = findGuardSpawnPos(hub, index, totalGuardCount);
            BlockPos post = findGuardDefensePost(hub, data.raidDirection, index, totalGuardCount);
            guard.configureGuard(roles[i], guardLevel, post);
            guard.getPersistentData().putBoolean(TEMPORARY_GUARD_TAG, true);
            guard.getPersistentData().putLong(RAID_INSTANCE_TAG, data.raidInstanceId);
            guard.snapTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D,
                    180.0F + RANDOM.nextFloat() * 40.0F - 20.0F, 0.0F);
            if (!hub.addFreshEntity(guard)) {
                guard.discard();
                summoned.forEach(Entity::discard);
                return false;
            }
            summoned.add(guard);
            spawnPositions.add(spawn);
        }
        if (!player.isCreative()) {
            stack.shrink(TEMPORARY_GUARD_MEDAL_COST);
        }
        for (BlockPos spawn : spawnPositions) {
            hub.sendParticles(ParticleTypes.END_ROD, spawn.getX() + 0.5D, spawn.getY() + 1.0D, spawn.getZ() + 0.5D,
                    24, 0.7D, 1.0D, 0.7D, 0.03D);
        }
        hub.playSound(null, raidCoreEntrancePos(), SoundEvents.TOTEM_USE, SoundSource.NEUTRAL, 1.0F, 1.05F);
        player.sendSystemMessage(Component.literal("已召喚一支完整的臨時公會守衛小隊："
                + "法術、槍械、弓手、戰士、刺客各一名。")
                .withStyle(ChatFormatting.GOLD));
        return true;
    }

    public static String status(MinecraftServer server) {
        ServerLevel hub = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        ServerLevel combat = raidCombatLevel(server);
        long now = hub == null ? server.overworld().getGameTime() : hub.getGameTime();
        HubRaidSavedData data = HubRaidSavedData.get(server);
        if (!data.pendingRaidReason.isEmpty()) {
            return "active=false, pending=正在確認空島防禦設備, reason=" + data.pendingRaidReason;
        }
        if (data.active) {
            return "active=" + true
                    + ", warning=" + data.warning
                    + ", challenge=" + (data.warning
                    ? Math.max(0L, data.warningEndTick - now) / 20L + "s"
                    : "combat")
                    + ", combatRemaining=" + (data.warning || data.raidEndTick <= 0L
                    ? "-"
                    : Math.max(0L, data.raidEndTick - now) / 20L + "s")
                    + ", workTime=x1.25"
                    + ", paused=" + data.paused
                    + ", wave=" + data.waveIndex + "/" + TOTAL_WAVES
                    + ", shield=" + data.shieldHealth + "/" + data.effectiveShieldMax()
                    + ", coreExposed=" + data.coreExposed
                    + ", core=" + data.coreHealth + "/" + data.coreMax
                    + ", crack=" + crackPercent(data) + "%"
                    + ", mobs=" + (combat == null ? 0 : countLivingRaidMobs(combat));
        }
        long cooldown = Math.max(0L, data.cooldownUntilTick - now) / 20L;
        long penalty = Math.max(0L, data.penaltyUntilTick - now) / 20L;
        return "enabled=" + data.enabled + ", cooldown=" + cooldown + "s, penalty=" + penalty + "s";
    }

    private static void tick(MinecraftServer server) {
        ensureRuntimeServer(server);
        ServerLevel hub = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        if (hub == null) {
            return;
        }
        ServerLevel combat = raidCombatLevel(server);
        if (combat == null) {
            return;
        }
        HubRaidSavedData data = HubRaidSavedData.get(server);
        long now = hub.getGameTime();
        boolean hasOnlinePlayers = server.getPlayerList().getPlayerCount() > 0;
        boolean occupied = !hub.players().isEmpty() || !combat.players().isEmpty();
        boolean entered = occupied && !occupiedLastTick;
        occupiedLastTick = occupied;
        verifyDefense(hub);
        // Placement/break hooks keep the index current while a periodic repair scan is suspended.
        if (hasOnlinePlayers && (data.active || occupied || !data.pendingRaidReason.isEmpty())) {
            ensureDefenseRegistry(hub, server.getLevel(ModDimensions.RPG_HUB_MIRROR_LEVEL));
            if (!data.pendingRaidReason.isEmpty() && defenseRegistryInitialized && defenseScan == null) {
                issueWarning(hub, data, data.pendingRaidForced, Component.literal(data.pendingRaidReason));
                return;
            }
        }

        if (data.active) {
            if (data.warning) {
                normalizeChallengeWindow(data, now);
                if (now >= data.warningEndTick) {
                    finishFailure(combat, data, "警戒發布後 12 小時內無人進入倒影戰場挑戰");
                    return;
                }
                if (!hasOnlinePlayers) {
                    return;
                }
                if (!combat.players().isEmpty()) {
                    if (!HubIslandGenerator.ensureIslandExists(combat)) {
                        maybeSync(server, hub, data, now);
                        return;
                    }
                    syncMirrorDefenseIfDue(hub, combat, now);
                    updateRaidCoreBlock(combat, data);
                    HubRaidShieldEffects.render(combat, data);
                    renderRaidCore(combat, data, false);
                }
                HubRaidRepairManager.closeForIncomingWarning(server, now, data.warningEndTick);
                maybeSync(server, hub, data, now);
                return;
            }
            if (!hasOnlinePlayers) {
                pauseRaid(combat, data);
                return;
            }
            if (data.paused) {
                resumeRaid(combat, data);
            }
            if (!HubIslandGenerator.ensureIslandExists(combat)) {
                maybeSync(server, hub, data, now);
                return;
            }
            syncMirrorDefenseIfDue(hub, combat, now);
            loadRaidActivityChunks(combat, data);
            tickRaidChunkPreload(combat);
            updateRaidCoreBlock(combat, data);
            tickCombat(combat, hub, data, now);
            if (data.active) maybeSync(server, combat, data, now);
            return;
        }

        // Finishing a raid and login already clear the HUD. An idle repair check never loads chunks.
        if (entered || (occupied && now % 100 == 0)) {
            clearLoadedInactiveCore(hub);
            if (combat != hub) clearLoadedInactiveCore(combat);
        }
        HubServiceUnsealManager.tick(hub, data, now);
        if (!data.enabled || !hasOnlinePlayers || !data.pendingRaidReason.isEmpty() || now < data.cooldownUntilTick) {
            return;
        }
        if (data.nextRandomCheckTick <= 0L) {
            data.nextRandomCheckTick = now + RANDOM_CHECK_INTERVAL_TICKS;
            data.setDirty();
            return;
        }
        if (now >= data.nextRandomCheckTick) {
            data.nextRandomCheckTick = now + RANDOM_CHECK_INTERVAL_TICKS;
            if (RANDOM.nextDouble() < RANDOM_TRIGGER_CHANCE) {
                startWarning(hub, false, Component.literal("空島外圍出現靈潮裂隙。"));
            } else {
                data.setDirty();
            }
        }
    }

    private static void normalizeChallengeWindow(HubRaidSavedData data, long now) {
        if (data.manualChallengeWindow) {
            return;
        }
        data.manualChallengeWindow = true;
        data.warningEndTick = now + CHALLENGE_WINDOW_TICKS;
        data.paused = false;
        data.pauseStartTick = 0L;
        data.setDirty();
    }

    private static void ensureRuntimeServer(MinecraftServer server) {
        if (runtimeServer == server) {
            return;
        }
        runtimeServer = server;
        occupiedLastTick = false;
        DEFENSE.clear();
        DIRTY_DEFENSE_POSITIONS.clear();
        DEFENSE_SCAN_FOUND_POSITIONS.clear();
        RAID_MOB_IDS.clear();
        pathBudgetTick = Long.MIN_VALUE;
        pathRequests = 0;
        defenseRegistryInitialized = false;
        defenseScan = mirrorScan = null;
        defenseRequest = new DefenseChunkProbe.Pending();
        mirrorRequest = new DefenseChunkProbe.Pending();
        VERIFY_DEFENSE.clear();
        nextDefenseRegistryReconcileTick = 0L;
        lastDefenseRegistryScanTick = Long.MIN_VALUE;
        nextRaidMobReconcileTick = 0L;
        clearRaidChunkQueue();
    }

    private static ServerLevel raidCombatLevel(MinecraftServer server) {
        if (server == null) {
            return null;
        }
        ServerLevel mirror = server.getLevel(ModDimensions.RPG_HUB_MIRROR_LEVEL);
        return mirror != null ? mirror : server.getLevel(ModDimensions.RPG_HUB_LEVEL);
    }

    private static ServerLevel realHubLevel(ServerLevel level) {
        if (level != null && ModDimensions.isRPGHub(level)) {
            return level;
        }
        MinecraftServer server = level == null ? null : level.getServer();
        ServerLevel hub = server == null ? null : server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        return hub == null ? level : hub;
    }

    private static void syncMirrorDefenseIfDue(ServerLevel hub, ServerLevel combat, long now) {
        int interval = !combat.players().isEmpty() && !DIRTY_DEFENSE_POSITIONS.isEmpty()
                ? 5 : MIRROR_DEFENSE_SYNC_INTERVAL_TICKS;
        if (!ModDimensions.isRPGHubMirror(combat) || now % interval != 0L) {
            return;
        }
        syncMirrorDefense(hub, combat);
    }

    private static void syncMirrorDefense(ServerLevel hub, ServerLevel mirror) {
        if (hub == null || mirror == null || !ModDimensions.isRPGHub(hub) || !ModDimensions.isRPGHubMirror(mirror)) {
            return;
        }
        ensureDefenseRegistry(hub, mirror);
        if (DIRTY_DEFENSE_POSITIONS.isEmpty()) return;
        // Only mirror confirmed block states. A missing home chunk is not evidence of removal.
        // Rotate cold positions behind other work; a cold prefix must never starve a visible chunk.
        int budget = Math.min(DIRTY_DEFENSE_POSITIONS.size(), 128);
        for (int i = 0; i < budget; i++) {
            BlockPos pos = DIRTY_DEFENSE_POSITIONS.removeFirst();
            BlockState realState = DEFENSE.get(pos);
            var chunk = mirror.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null || VERIFY_DEFENSE.contains(pos) || realState == null && !defenseRegistryInitialized) {
                DIRTY_DEFENSE_POSITIONS.add(pos);
                continue;
            }
            BlockState mirrorState = chunk.getBlockState(pos);
            if (realState != null) {
                if (mirrorState != realState) mirror.setBlock(pos, realState, 3);
            } else if (isMirrorDefenseBlock(mirrorState)) {
                mirror.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    /** Place/break events can still be cancelled. Inspect their final states on the next turn. */
    public static void checkDefenseAfterEvent(ServerLevel level, BlockPos pos) {
        if (!ModDimensions.isRPGHub(level) || !isInDefenseScanArea(pos)) return;
        ensureRuntimeServer(level.getServer());
        VERIFY_DEFENSE.add(pos.immutable());
    }

    private static void verifyDefense(ServerLevel hub) {
        if (VERIFY_DEFENSE.isEmpty()) return;
        for (BlockPos pos : VERIFY_DEFENSE) {
            var chunk = hub.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) {
                // No stale anchor bonus if a changed chunk was unloaded before verification.
                defenseRegistryInitialized = false;
                defenseScan = null;
            } else {
                onDefenseBlockChanged(hub, pos, chunk.getBlockState(pos));
            }
        }
        VERIFY_DEFENSE.clear();
    }

    public static void onDefenseBlockChanged(ServerLevel level, BlockPos pos, BlockState state) {
        if (level == null || !ModDimensions.isRPGHub(level) || !isInDefenseScanArea(pos)) {
            return;
        }
        ensureRuntimeServer(level.getServer());
        BlockPos immutable = pos.immutable();
        if (isMirrorDefenseBlock(state)) {
            DEFENSE.set(immutable, state);
            if (defenseScan != null) DEFENSE_SCAN_FOUND_POSITIONS.add(immutable);
        } else {
            if (DEFENSE.get(immutable) == null && !DEFENSE_SCAN_FOUND_POSITIONS.contains(immutable)) return;
            DEFENSE.remove(immutable);
            DEFENSE_SCAN_FOUND_POSITIONS.remove(immutable);
        }
        DIRTY_DEFENSE_POSITIONS.add(immutable);
    }

    private static void ensureDefenseRegistry(ServerLevel hub, ServerLevel mirror) {
        ensureRuntimeServer(hub.getServer());
        HubRaidSavedData data = HubRaidSavedData.get(hub.getServer());
        long now = hub.getGameTime();
        boolean needed = data.active || !data.pendingRaidReason.isEmpty();
        if (lastDefenseRegistryScanTick == now) return;
        if (defenseScan == null && (!defenseRegistryInitialized || now >= nextDefenseRegistryReconcileTick)) {
            defenseScan = new DefenseScan(shieldCenter(), HubIslandGenerator.TOP_Y);
            DEFENSE_SCAN_FOUND_POSITIONS.clear();
        }
        if (defenseScan != null) {
            lastDefenseRegistryScanTick = now;
            // Read only loaded chunks during peacetime. An accepted raid can load one at a time.
            var probe = new DefenseChunkProbe(hub, needed, defenseRequest, HubRaidManager::isMirrorDefenseBlock);
            if (!defenseScan.step(probe, pos -> {
                DEFENSE_SCAN_FOUND_POSITIONS.add(pos);
                DEFENSE.set(pos, probe.confirmedState(pos));
                DIRTY_DEFENSE_POSITIONS.add(pos);
            })) return;
            for (BlockPos stale : DEFENSE.positions()) {
                if (!DEFENSE_SCAN_FOUND_POSITIONS.contains(stale)) {
                    DEFENSE.remove(stale);
                    DIRTY_DEFENSE_POSITIONS.add(stale);
                }
            }
            defenseScan = null;
            defenseRegistryInitialized = true;
            nextDefenseRegistryReconcileTick = now + DEFENSE_REGISTRY_RECONCILE_TICKS;
            // Stale mirror-only blocks matter in combat, not while the mirror is empty.
            mirrorScan = new DefenseScan(shieldCenter(), HubIslandGenerator.TOP_Y);
            return;
        }
        if (data.active && mirrorScan != null && mirror != null) {
            lastDefenseRegistryScanTick = now;
            var probe = new DefenseChunkProbe(mirror, true, mirrorRequest, HubRaidManager::isMirrorDefenseBlock);
            if (mirrorScan.step(probe, DIRTY_DEFENSE_POSITIONS::add)) mirrorScan = null;
        }
    }

    private static List<BlockPos> defenseBlockPositions(ServerLevel hub, List<Mob> targets) {
        ensureDefenseRegistry(hub, hub.getServer().getLevel(ModDimensions.RPG_HUB_MIRROR_LEVEL));
        return DEFENSE.nearbyTurrets(targets, TURRET_RANGE_SQR);
    }

    private static boolean isMirrorDefenseBlock(BlockState state) {
        return state.is(ModBlocks.PSYNERGY_TURRET.get()) || state.is(ModBlocks.HUB_BARRIER_ANCHOR.get());
    }

    private static void updateRaidCoreBlock(ServerLevel hub, HubRaidSavedData data) {
        if (hub == null) {
            return;
        }
        if (data.active) {
            placeRaidCoreBlock(hub);
        } else {
            clearRaidCoreBlock(hub);
        }
    }

    private static void placeRaidCoreBlock(ServerLevel hub) {
        BlockPos pos = raidCorePos();
        BlockState state = hub.getBlockState(pos);
        if (state.is(ModBlocks.HUB_RAID_CORE.get())) {
            return;
        }
        if (!state.isAir()) {
            return;
        }
        hub.setBlock(pos, ModBlocks.HUB_RAID_CORE.get().defaultBlockState(), 3);
    }

    private static void clearLoadedInactiveCore(ServerLevel level) {
        BlockPos pos = raidCorePos();
        if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null) clearRaidCoreBlock(level);
    }

    private static void clearRaidCoreBlocks(MinecraftServer server) {
        if (server == null) {
            return;
        }
        clearRaidCoreBlock(server.getLevel(ModDimensions.RPG_HUB_LEVEL));
        clearRaidCoreBlock(server.getLevel(ModDimensions.RPG_HUB_MIRROR_LEVEL));
    }

    private static void clearRaidCoreBlock(ServerLevel hub) {
        if (hub == null) {
            return;
        }
        BlockPos pos = raidCorePos();
        if (hub.getBlockState(pos).is(ModBlocks.HUB_RAID_CORE.get())) {
            hub.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    private static void tickCombat(ServerLevel hub, ServerLevel defenseHub, HubRaidSavedData data, long now) {
        if (data.raidEndTick <= 0L) {
            data.raidEndTick = now + RAID_DURATION_TICKS;
            data.setDirty();
        }
        if (!data.coreExposed) {
            HubRaidShieldEffects.render(hub, data);
            renderRaidCore(hub, data, false);
            tickShieldRepair(hub, defenseHub, data, now);
            tickEmergencyShieldRepair(hub, defenseHub, data, now);
            maybeDamageBarrierAnchor(defenseHub, data, now);
        } else {
            renderRaidCore(hub, data, true);
        }
        tickRaidMobs(hub, data, now);
        tickPsynergyTurrets(hub, defenseHub, data, now);
        // Killing the boss in the volley synchronously settles and resets this raid.
        if (!data.active) return;

        if (!data.coreExposed && data.shieldHealth <= 0) {
            exposeRaidCore(hub, data, now);
            syncAll(hub.getServer(), data, hub);
            return;
        }
        if (data.coreExposed && data.coreHealth <= 0) {
            finishFailure(hub, data, "倒影核心破裂");
            return;
        }

        if (now >= data.raidEndTick) {
            finishSuccess(hub, data, "守住半小時");
            return;
        }
        if (data.batchesRemaining > 0 && data.nextBatchTick > now && data.nextBatchTick - now <= 12) {
            int count = batchSizeForWave(data.waveIndex, raidDefenderCount(hub));
            // An approximate upper bound suffices for prefetch only; the due tick rechecks the roster.
            if (RAID_MOB_IDS.size() + count <= maxLivingRaidMobs(hub)) {
                prepareBatch(data, data.waveIndex, count, false).prefetch(hub, now);
            }
        }
        if (data.nextBatchTick <= 0L || now >= data.nextBatchTick) {
            spawnNextBatchOrAdvance(hub, data, now);
        }
    }

    private static boolean startWarning(ServerLevel hub, boolean forced, Component reason) {
        HubRaidSavedData data = HubRaidSavedData.get(hub.getServer());
        if (data.active) {
            return false;
        }
        long now = hub.getGameTime();
        if (!forced && now < data.cooldownUntilTick) {
            return false;
        }
        if (!data.pendingRaidReason.isEmpty()) return false;
        ensureRuntimeServer(hub.getServer());
        data.pendingRaidReason = reason.getString();
        data.pendingRaidForced = forced;
        data.setDirty();
        if (!VERIFY_DEFENSE.isEmpty()) return true;
        ensureDefenseRegistry(hub, null);
        if (!defenseRegistryInitialized || defenseScan != null) return true;
        return issueWarning(hub, data, forced, reason);
    }

    public static boolean isWarningPending(MinecraftServer server) {
        return !HubRaidSavedData.get(server).pendingRaidReason.isEmpty();
    }

    public static boolean cancelPendingWarning(MinecraftServer server) {
        HubRaidSavedData data = HubRaidSavedData.get(server);
        if (data.active || data.pendingRaidReason.isEmpty()) return false;
        data.pendingRaidReason = "";
        data.pendingRaidForced = false;
        data.setDirty();
        return true;
    }

    private static boolean issueWarning(ServerLevel hub, HubRaidSavedData data, boolean forced, Component reason) {
        long now = hub.getGameTime();
        data.pendingRaidReason = "";
        data.pendingRaidForced = false;
        markHubEntered(hub.getServer());
        data.mirrorEntrants.clear();
        ServerLevel mirror = hub.getServer().getLevel(ModDimensions.RPG_HUB_MIRROR_LEVEL);
        if (mirror != null) {
            if (HubIslandGenerator.ensureIslandExists(mirror)) {
                syncMirrorDefense(hub, mirror);
            }
        }
        int poolLevel = Math.max(1, HubSpiritPoolSavedData.get(hub).level());
        data.active = true;
        data.warning = true;
        data.manualChallengeWindow = true;
        data.paused = false;
        data.forced = forced;
        data.bossSpawned = false;
        data.coreExposed = false;
        data.warningEndTick = now + CHALLENGE_WINDOW_TICKS;
        data.raidEndTick = 0L;
        data.nextBatchTick = 0L;
        data.lastRepairTick = now;
        data.shieldDamageWindowStartTick = now;
        data.shieldDamageWindowTaken = 0;
        data.coreDamageWindowStartTick = 0L;
        data.coreDamageWindowTaken = 0;
        data.nextEmergencyRepairTick = 0L;
        data.emergencyRepairPulsesRemaining = 0;
        data.emergencyRepairUses = 0;
        data.medalBarrierRepairUses = 0;
        data.nextAnchorDamageTick = 0L;
        data.anchorDamageBreaks = 0;
        data.waveIndex = 0;
        data.batchesRemaining = 0;
        data.raidInstanceId = data.raidInstanceId == Long.MAX_VALUE ? 1L : data.raidInstanceId + 1L;
        int baseShieldMax = 1_200 + poolLevel * 550;
        int anchorBonus = Math.min(MAX_ANCHOR_BONUS_PERCENT, DEFENSE.anchorCount() * ANCHOR_BONUS_PERCENT);
        int upgradeBonus = Math.max(0, data.shieldUpgradeLevel) * SHIELD_UPGRADE_BONUS_PERCENT;
        data.shieldMax = baseShieldMax * 3 / 2 * (100 + upgradeBonus + anchorBonus) / 100;
        data.shieldHealth = data.shieldMax;
        data.shieldCrack = 0;
        data.coreMax = Math.max(450, data.shieldMax * CORE_HEALTH_PERCENT_OF_SHIELD / 100);
        data.coreHealth = data.coreMax;
        data.spawnedTotal = 0;
        data.killedTotal = 0;
        data.raidDirection = RANDOM.nextInt(4);
        data.setDirty();
        clearRaidCoreBlocks(hub.getServer());
        ServerLevel combat = raidCombatLevel(hub.getServer());
        if (combat != null) {
            updateRaidCoreBlock(combat, data);
        }

        broadcast(hub.getServer(), Component.literal("空島突襲警報：").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(reason)
                .append(Component.literal(" 玩家可在 12 小時內自行進入倒影戰場；首次進入後將從"
                        + raidDirectionName(data.raidDirection)
                        + "發動 30 分鐘攻防戰。核心尚存且倒數未結束時可重複進入。警戒期間靈能工具耗時為 1.25 倍。")
                        .withStyle(ChatFormatting.YELLOW)));
        hub.playSound(null, shieldCenter(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 1.0F, 0.75F);
        broadcastPortalWarningHint(hub.getServer());
        syncAll(hub.getServer(), data, hub);
        return true;
    }

    private static void beginCombat(ServerLevel hub, HubRaidSavedData data, long now) {
        if (!data.active || !data.warning) {
            return;
        }
        HubRaidRepairManager.closeForRaidCombatStart(hub.getServer(), now);
        RAID_MOB_IDS.clear();
        nextRaidMobReconcileTick = now;
        data.warning = false;
        data.manualChallengeWindow = false;
        data.paused = false;
        data.warningEndTick = 0L;
        data.waveIndex = 1;
        data.batchesRemaining = batchesForWave(1);
        data.raidEndTick = now + RAID_DURATION_TICKS;
        data.nextBatchTick = now;
        data.lastRepairTick = now;
        data.shieldDamageWindowStartTick = now;
        data.shieldDamageWindowTaken = 0;
        data.coreDamageWindowStartTick = 0L;
        data.coreDamageWindowTaken = 0;
        data.nextEmergencyRepairTick = 0L;
        data.emergencyRepairPulsesRemaining = 0;
        data.nextAnchorDamageTick = now;
        data.resetGuardDeathsThisRaid();
        data.setDirty();
        spawnGuardSquad(hub, data);
        broadcast(hub.getServer(), Component.literal("靈潮守島戰開始！限時 30 分鐘，怪物正從"
                        + raidDirectionName(data.raidDirection)
                        + "逼近公會大廳結界；核心尚存且倒數未結束時可重複進入戰場。")
                .withStyle(ChatFormatting.RED));
        hub.playSound(null, shieldCenter(), SoundEvents.TRIAL_SPAWNER_SPAWN_MOB, SoundSource.HOSTILE, 1.0F, 0.85F);
        broadcastPortalCombatHint(hub.getServer());
    }

    private static void exposeRaidCore(ServerLevel hub, HubRaidSavedData data, long now) {
        data.coreExposed = true;
        data.shieldHealth = 0;
        data.coreMax = Math.max(data.coreMax, Math.max(450, data.shieldMax * CORE_HEALTH_PERCENT_OF_SHIELD / 100));
        data.coreHealth = Math.max(1, data.coreHealth <= 0 ? data.coreMax : Math.min(data.coreHealth, data.coreMax));
        data.coreDamageWindowStartTick = now;
        data.coreDamageWindowTaken = 0;
        data.nextEmergencyRepairTick = 0L;
        data.emergencyRepairPulsesRemaining = 0;
        data.setDirty();
        updateRaidCoreBlock(hub, data);

        Vec3 core = raidCoreAttackCenter();
        for (Mob mob : livingRaidMobs(hub)) {
            resetSacrificeTracking(mob);
            resetRallyTracking(mob);
            mob.setTarget(null);
            mob.getPersistentData().remove(NEXT_PATH_UPDATE_TICK_TAG);
            moveMobTowardRaidCore(hub, mob, core, now);
        }

        broadcast(hub.getServer(), Component.literal("公會大廳結界破裂，倒影核心暴露！守住核心才不會失敗。")
                .withStyle(ChatFormatting.RED));
        hub.playSound(null, shieldCenter(), SoundEvents.GLASS.breakSound().orElseThrow().value(), SoundSource.BLOCKS, 1.35F, 0.62F);
        hub.playSound(null, raidCorePos(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 1.0F, 0.58F);
        Vec3 shield = shieldVisualCenter();
        hub.sendParticles(ParticleTypes.REVERSE_PORTAL, shield.x, shield.y, shield.z,
                90, SHIELD_VISUAL_RADIUS * 0.48D, 9.0D, SHIELD_VISUAL_RADIUS * 0.48D, 0.08D);
        hub.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), core.x, core.y, core.z,
                42, 1.2D, 0.9D, 1.2D, 0.06D);
    }

    private static void pauseRaid(ServerLevel hub, HubRaidSavedData data) {
        if (!data.paused) {
            TURRETS.resetVolley();
            spawnPlan = null;
            data.paused = true;
            data.pauseStartTick = hub.getGameTime();
            freezeRaidMobs(hub, true);
            data.setDirty();
        }
    }

    private static void resumeRaid(ServerLevel hub, HubRaidSavedData data) {
        long pausedTicks = Math.max(0L, hub.getGameTime() - data.pauseStartTick);
        if (pausedTicks > 0L) {
            if (data.warningEndTick > 0L) {
                data.warningEndTick += pausedTicks;
            }
            if (data.raidEndTick > 0L) {
                data.raidEndTick += pausedTicks;
            }
            if (data.nextBatchTick > 0L) {
                data.nextBatchTick += pausedTicks;
            }
            if (data.lastRepairTick > 0L) {
                data.lastRepairTick += pausedTicks;
            }
            if (data.shieldDamageWindowStartTick > 0L) {
                data.shieldDamageWindowStartTick += pausedTicks;
            }
            if (data.coreDamageWindowStartTick > 0L) {
                data.coreDamageWindowStartTick += pausedTicks;
            }
            if (data.nextEmergencyRepairTick > 0L) {
                data.nextEmergencyRepairTick += pausedTicks;
            }
            if (data.nextAnchorDamageTick > 0L) {
                data.nextAnchorDamageTick += pausedTicks;
            }
        }
        data.paused = false;
        data.pauseStartTick = 0L;
        freezeRaidMobs(hub, false);
        data.setDirty();
        syncAll(hub.getServer(), data, hub);
    }

    private static void freezeRaidMobs(ServerLevel hub, boolean frozen) {
        List<Mob> affected = new ArrayList<>(livingRaidMobs(hub));
        for (Entity entity : hub.getAllEntities()) {
            if (entity instanceof Mob mob && HubRaidGuardEntity.isGuard(mob)) {
                affected.add(mob);
            }
        }
        for (Mob mob : affected) {
            mob.setNoAi(frozen);
            if (frozen) {
                mob.setTarget(null);
                mob.getNavigation().stop();
                mob.setDeltaMovement(Vec3.ZERO);
                mob.syncVelocity = true;
            }
        }
    }

    private static void tickShieldRepair(ServerLevel hub, ServerLevel defenseHub, HubRaidSavedData data, long now) {
        if (now - data.lastRepairTick < SHIELD_REPAIR_INTERVAL_TICKS) {
            return;
        }
        data.lastRepairTick = now;
        int effectiveMax = data.effectiveShieldMax();
        if (data.shieldHealth >= effectiveMax) {
            data.shieldHealth = effectiveMax;
            data.setDirty();
            return;
        }
        HubSpiritPoolSavedData pool = HubSpiritPoolSavedData.get(defenseHub);
        int poolLevel = Math.max(1, pool.level());
        int repair = Math.max(10, effectiveMax * (2 + Math.min(3, poolLevel)) / 100);
        int liquidCost = shieldRepairLiquidCost(poolLevel);
        int overheat = Math.min(70, Math.max(0, data.spawnedTotal / 8));
        repair = repair * Math.max(30, 100 - overheat) / 100;
        if (!pool.consumeLiquid(defenseHub, liquidCost)) {
            data.setDirty();
            return;
        }
        data.shieldHealth = Math.min(effectiveMax, data.shieldHealth + repair);
        hub.sendParticles(ParticleTypes.END_ROD, shieldCenter().getX() + 0.5D, shieldCenter().getY() + 5.0D,
                shieldCenter().getZ() + 0.5D, 16, 4.5D, 2.2D, 4.5D, 0.02D);
        data.setDirty();
    }

    private static void tickEmergencyShieldRepair(ServerLevel hub, ServerLevel defenseHub, HubRaidSavedData data, long now) {
        int effectiveMax = data.effectiveShieldMax();
        if (data.emergencyRepairPulsesRemaining <= 0 && data.emergencyRepairUses < EMERGENCY_REPAIR_MAX_USES
                && data.shieldHealth * 100 < effectiveMax * EMERGENCY_REPAIR_TRIGGER_PERCENT) {
            HubSpiritPoolSavedData pool = HubSpiritPoolSavedData.get(defenseHub);
            int poolLevel = Math.max(1, pool.level());
            int liquidCost = shieldRepairLiquidCost(poolLevel) * EMERGENCY_REPAIR_LIQUID_COST_MULTIPLIER;
            if (pool.consumeLiquid(defenseHub, liquidCost)) {
                data.emergencyRepairUses++;
                data.emergencyRepairPulsesRemaining = EMERGENCY_REPAIR_PULSES;
                data.nextEmergencyRepairTick = now;
                hub.playSound(null, shieldCenter(), SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 1.32F);
                hub.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, shieldCenter().getX() + 0.5D,
                        shieldCenter().getY() + 4.0D, shieldCenter().getZ() + 0.5D,
                        36, 6.0D, 3.0D, 6.0D, 0.04D);
            }
        }
        if (data.emergencyRepairPulsesRemaining <= 0 || now < data.nextEmergencyRepairTick) {
            return;
        }
        int repair = Math.max(1, effectiveMax * EMERGENCY_REPAIR_PERCENT_PER_PULSE / 100);
        data.shieldHealth = Math.min(effectiveMax, data.shieldHealth + repair);
        data.emergencyRepairPulsesRemaining--;
        data.nextEmergencyRepairTick = data.emergencyRepairPulsesRemaining > 0 ? now + EMERGENCY_REPAIR_INTERVAL_TICKS : 0L;
        hub.sendParticles(ParticleTypes.END_ROD, shieldCenter().getX() + 0.5D, shieldCenter().getY() + 5.0D,
                shieldCenter().getZ() + 0.5D, 28, 5.5D, 2.8D, 5.5D, 0.025D);
        hub.sendParticles(ParticleTypes.ELECTRIC_SPARK, shieldCenter().getX() + 0.5D, shieldCenter().getY() + 4.0D,
                shieldCenter().getZ() + 0.5D, 22, 5.0D, 2.2D, 5.0D, 0.02D);
        data.setDirty();
    }

    private static int shieldRepairLiquidCost(int poolLevel) {
        return Math.max(8, 4 + poolLevel * 6);
    }

    private static void rememberPlayerAggro(ServerLevel hub, Mob mob, ServerPlayer player) {
        mob.getPersistentData().putString(PLAYER_AGGRO_UUID_TAG, player.getUUID().toString());
        mob.getPersistentData().putLong(PLAYER_AGGRO_UNTIL_TAG, hub.getGameTime() + PLAYER_AGGRO_TICKS);
        mob.getPersistentData().remove(NEXT_PATH_UPDATE_TICK_TAG);
        resetSacrificeTracking(mob);
        resetRallyTracking(mob);
        mob.setTarget(player);
    }

    private static boolean tryPrioritizeAggroPlayer(ServerLevel hub, Mob mob, long now, boolean shieldIntact) {
        long until = mob.getPersistentData().getLongOr(PLAYER_AGGRO_UNTIL_TAG, 0L);
        if (until <= 0L) {
            return false;
        }
        if (now > until) {
            clearPlayerAggro(mob);
            return false;
        }
        ServerPlayer target = playerAggroTarget(hub, mob);
        if (target == null) {
            clearPlayerAggro(mob);
            return false;
        }
        if (shieldIntact && horizontalDistanceSqr(target.position(), Vec3.atCenterOf(shieldCenter())) < SHIELD_RADIUS_SQR) {
            if (mob.getTarget() == target) {
                mob.getPersistentData().remove(NEXT_PATH_UPDATE_TICK_TAG);
                mob.setTarget(null);
            }
            return false;
        }
        resetSacrificeTracking(mob);
        resetRallyTracking(mob);
        if (mob.getTarget() != target) {
            mob.getPersistentData().remove(NEXT_PATH_UPDATE_TICK_TAG);
            mob.setTarget(target);
        }
        if (shouldUpdateRaidPath(mob, now)) {
            mob.getNavigation().moveTo(target, mobSpeed(mob) * 1.04D);
        }
        return true;
    }

    private static ServerPlayer playerAggroTarget(ServerLevel hub, Mob mob) {
        String raw = mob.getPersistentData().getStringOr(PLAYER_AGGRO_UUID_TAG, "");
        if (raw.isBlank()) {
            return null;
        }
        UUID id;
        try {
            id = UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            return null;
        }
        ServerPlayer player = hub.getServer().getPlayerList().getPlayer(id);
        if (player == null
                || player.level() != hub
                || !player.isAlive()
                || player.isCreative()
                || player.isSpectator()
                || player.distanceToSqr(mob) > 56.0D * 56.0D) {
            return null;
        }
        return player;
    }

    private static void clearPlayerAggro(Mob mob) {
        mob.getPersistentData().remove(PLAYER_AGGRO_UUID_TAG);
        mob.getPersistentData().remove(PLAYER_AGGRO_UNTIL_TAG);
        mob.getPersistentData().remove(NEXT_PATH_UPDATE_TICK_TAG);
        if (mob.getTarget() instanceof ServerPlayer) {
            mob.setTarget(null);
        }
    }

    private static boolean shouldUpdateRaidPath(Mob mob, long now) {
        long next = mob.getPersistentData().getLongOr(NEXT_PATH_UPDATE_TICK_TAG, 0L);
        if (next > now) {
            return false;
        }
        // A terrain loading ticket alone cannot advance navigation. Leave the request due
        // so simulation resumption does not have to wait another full path interval.
        if (!(mob.level() instanceof ServerLevel level) || !level.isPositionEntityTicking(mob.blockPosition())) {
            return false;
        }
        if (pathBudgetTick != now) {
            pathBudgetTick = now;
            pathRequests = 0;
        }
        if (pathRequests >= MAX_PATH_REQUESTS_PER_TICK) return false;
        pathRequests++;
        int jitter = Math.floorMod(mob.getId(), PATH_UPDATE_JITTER_TICKS);
        mob.getPersistentData().putLong(NEXT_PATH_UPDATE_TICK_TAG, now + PATH_UPDATE_INTERVAL_TICKS + jitter);
        return true;
    }

    private static List<Mob> livingRaidMobs(ServerLevel hub) {
        List<Mob> result = new ArrayList<>();
        HubRaidSavedData data = HubRaidSavedData.get(hub.getServer());
        for (UUID uuid : List.copyOf(RAID_MOB_IDS)) {
            Entity entity = hub.getEntity(uuid);
            if (entity instanceof Mob mob && mob.isAlive() && belongsToActiveRaid(mob, data)) {
                result.add(mob);
            } else {
                RAID_MOB_IDS.remove(uuid);
                if (entity instanceof Mob staleMob && isRaidMob(staleMob)) {
                    staleMob.discard();
                }
            }
        }
        long now = hub.getGameTime();
        if (now >= nextRaidMobReconcileTick) {
            nextRaidMobReconcileTick = now + RAID_MOB_RECONCILE_TICKS;
            for (Entity entity : hub.getAllEntities()) {
                if (entity instanceof Mob mob && mob.isAlive() && isRaidMob(mob)) {
                    if (!belongsToActiveRaid(mob, data)) {
                        mob.discard();
                    } else if (RAID_MOB_IDS.add(mob.getUUID())) {
                        result.add(mob);
                    }
                }
            }
        }
        return result;
    }

    private static void tickRaidMobs(ServerLevel hub, HubRaidSavedData data, long now) {
        Vec3 center = data.coreExposed ? raidCoreAttackCenter() : Vec3.atCenterOf(shieldCenter());
        for (Mob mob : livingRaidMobs(hub)) {
            if (!data.coreExposed) {
                keepOutsideShield(mob, center);
            }
            if (tryPrioritizeAggroPlayer(hub, mob, now, !data.coreExposed)) {
                continue;
            }
            if (tryHitBlockingGuard(hub, mob, now)) {
                continue;
            }
            if (data.coreExposed) {
                if (tryDamageCore(hub, data, mob, center, now)) {
                    continue;
                }
                boolean routeViaEntrance = shouldRouteViaCoreEntrance(mob, center);
                mob.setTarget(null);
                if (routeViaEntrance) {
                    resetSacrificeTracking(mob);
                    resetRallyTracking(mob);
                    moveMobTowardRaidCore(hub, mob, center, now);
                    continue;
                }
                if (trySacrificeCore(hub, data, mob, center, now)) {
                    continue;
                }
                moveMobTowardRaidCore(hub, mob, center, now);
                continue;
            }
            if (tryDamageShield(hub, data, mob, center, now)) {
                continue;
            }
            mob.setTarget(null);
            if (trySacrificeShield(hub, data, mob, center, now)) {
                continue;
            }
            moveMobTowardShield(hub, mob, center, now);
        }
    }

    private static boolean tryHitBlockingGuard(ServerLevel hub, Mob mob, long now) {
        HubRaidGuardEntity guard = nearestBlockingGuard(hub, mob);
        if (guard == null) {
            return false;
        }
        mob.setTarget(guard);
        mob.getNavigation().stop();
        mob.getLookControl().setLookAt(guard, 30.0F, 30.0F);
        long lastHit = mob.getPersistentData().getLongOr(LAST_GUARD_HIT_TICK_TAG, 0L);
        if (now - lastHit < 20L) {
            return true;
        }
        mob.getPersistentData().putLong(LAST_GUARD_HIT_TICK_TAG, now);
        mob.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
        RpgDamageBridge.hurt(guard, RpgDamageBridge.mobAttack(mob), guardDamage(mob));
        hub.playSound(null, mob.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.HOSTILE, 0.45F, 0.82F);
        Vec3 impact = guard.position().add(0.0D, guard.getBbHeight() * 0.55D, 0.0D);
        hub.sendParticles(ParticleTypes.CRIT, impact.x, impact.y, impact.z,
                6, 0.22D, 0.24D, 0.22D, 0.02D);
        return true;
    }

    private static HubRaidGuardEntity nearestBlockingGuard(ServerLevel hub, Mob mob) {
        AABB area = mob.getBoundingBox().inflate(GUARD_BLOCK_RADIUS, 1.5D, GUARD_BLOCK_RADIUS);
        return hub.getEntitiesOfClass(HubRaidGuardEntity.class, area, guard ->
                        guard.isAlive() && horizontalDistanceSqr(guard.position(), mob.position()) <= GUARD_BLOCK_RADIUS_SQR)
                .stream()
                .min(Comparator.comparingDouble(guard -> guard.distanceToSqr(mob)))
                .orElse(null);
    }

    private static void keepOutsideShield(Mob mob, Vec3 center) {
        Vec3 delta = mob.position().subtract(center);
        double horizontalSqr = delta.x * delta.x + delta.z * delta.z;
        double wallRadius = shieldMobWallRadius(mob);
        if (horizontalSqr >= wallRadius * wallRadius) {
            return;
        }
        if (horizontalSqr < 0.001D) {
            double angle = Math.toRadians(mob.getYRot());
            delta = new Vec3(-Math.sin(angle), 0.0D, Math.cos(angle));
            horizontalSqr = 1.0D;
        }
        double distance = Math.sqrt(horizontalSqr);
        double scale = wallRadius / Math.max(0.1D, distance);
        double x = center.x + delta.x * scale;
        double z = center.z + delta.z * scale;
        mob.snapTo(x, mob.getY(), z, mob.getYRot(), mob.getXRot());
        mob.setDeltaMovement(0.0D, mob.getDeltaMovement().y, 0.0D);
        mob.getNavigation().stop();
    }

    private static boolean tryDamageShield(ServerLevel hub, HubRaidSavedData data, Mob mob, Vec3 center, long now) {
        double distanceSqr = horizontalDistanceSqr(mob.position(), center);
        if (distanceSqr > SHIELD_ATTACK_RADIUS * SHIELD_ATTACK_RADIUS) {
            return false;
        }
        keepOutsideShield(mob, center);
        mob.setTarget(null);
        mob.getNavigation().stop();
        long lastHit = mob.getPersistentData().getLongOr("yichederrpg:hub_raid_last_shield_hit", 0L);
        if (now - lastHit < 20L) {
            return true;
        }
        mob.getPersistentData().putLong("yichederrpg:hub_raid_last_shield_hit", now);
        applyShieldHitDamage(data, shieldDamage(mob), crackDamage(mob), now);
        data.setDirty();
        mob.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
        Vec3 impact = shieldImpactPoint(mob, center);
        hub.playSound(null, mob.blockPosition(), SoundEvents.GLASS.hitSound().orElseThrow().value(), SoundSource.HOSTILE, 0.34F, 0.86F);
        hub.sendParticles(ParticleTypes.END_ROD, impact.x, impact.y, impact.z,
                4, 0.10D, 0.18D, 0.10D, 0.01D);
        hub.sendParticles(ParticleTypes.ELECTRIC_SPARK, impact.x, impact.y, impact.z,
                3, 0.14D, 0.16D, 0.14D, 0.012D);
        if (now % 40L == 0L || mob.getPersistentData().getBooleanOr(BOSS_TAG, false)) {
            hub.sendParticles(ParticleTypes.REVERSE_PORTAL, impact.x, impact.y, impact.z,
                    7, 0.22D, 0.28D, 0.22D, 0.018D);
            if (mob.getPersistentData().getBooleanOr(BOSS_TAG, false)) {
                if (mob instanceof HubRaidBossEntity raidBoss) {
                    raidBoss.triggerAnim("main", "slam");
                }
                hub.sendParticles(ModParticles.RPG_SHOCKWAVE_RING.get(), mob.getX(), mob.getY() + 0.12D, mob.getZ(),
                        24, 1.8D, 0.05D, 1.8D, 0.018D);
                if (now % 40L == 0L) {
                    hub.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), center.x, center.y, center.z,
                            18, 2.4D, 1.2D, 2.4D, 0.04D);
                    hub.playSound(null, mob.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 0.55F, 0.78F);
                }
            }
        }
        return true;
    }

    private static boolean tryDamageCore(ServerLevel hub, HubRaidSavedData data, Mob mob, Vec3 center, long now) {
        double distanceSqr = horizontalDistanceSqr(mob.position(), center);
        if (distanceSqr > CORE_ATTACK_RADIUS * CORE_ATTACK_RADIUS) {
            return false;
        }
        mob.setTarget(null);
        mob.getNavigation().stop();
        long lastHit = mob.getPersistentData().getLongOr("yichederrpg:hub_raid_last_core_hit", 0L);
        if (now - lastHit < 20L) {
            return true;
        }
        mob.getPersistentData().putLong("yichederrpg:hub_raid_last_core_hit", now);
        applyCoreHitDamage(data, coreDamage(mob), now);
        data.setDirty();
        mob.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
        Vec3 impact = coreImpactPoint(mob, center);
        hub.playSound(null, mob.blockPosition(), SoundEvents.AMETHYST_BLOCK.hitSound().orElseThrow().value(), SoundSource.HOSTILE, 0.48F, 0.72F);
        hub.sendParticles(RAID_CORE_WOUNDED_DUST, impact.x, impact.y, impact.z,
                12, 0.22D, 0.28D, 0.22D, 0.018D);
        hub.sendParticles(ParticleTypes.ELECTRIC_SPARK, impact.x, impact.y, impact.z,
                8, 0.18D, 0.22D, 0.18D, 0.018D);
        if (mob.getPersistentData().getBooleanOr(BOSS_TAG, false)) {
            HubRaidRepairManager.damageObstruction(hub, mob, center, true);
            if (mob instanceof HubRaidBossEntity raidBoss) {
                raidBoss.triggerAnim("main", "slam");
            }
            hub.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), center.x, center.y, center.z,
                    22, 1.1D, 0.7D, 1.1D, 0.035D);
            hub.playSound(null, mob.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 0.55F, 0.62F);
        }
        return true;
    }

    private static boolean trySacrificeShield(ServerLevel hub, HubRaidSavedData data, Mob mob, Vec3 center, long now) {
        double distance = Math.sqrt(horizontalDistanceSqr(mob.position(), center));
        double remaining = Math.max(0.0D, distance - SHIELD_ATTACK_RADIUS);
        if (remaining <= 0.0D) {
            resetSacrificeTracking(mob);
            return false;
        }
        if (remaining > SACRIFICE_MAX_OUTER_DISTANCE) {
            return tryRallyFarStuck(hub, data, mob, center, remaining, now);
        }
        resetRallyTracking(mob);
        if (!isStuckForSacrifice(mob, remaining, now)) {
            mob.getPersistentData().putBoolean(SACRIFICING_TAG, false);
            mob.getPersistentData().remove(NEXT_SACRIFICE_TICK_TAG);
            return false;
        }

        mob.setTarget(null);
        mob.getNavigation().stop();
        mob.getLookControl().setLookAt(center.x, center.y, center.z);
        mob.getPersistentData().putBoolean(SACRIFICING_TAG, true);

        long nextPulse = mob.getPersistentData().getLongOr(NEXT_SACRIFICE_TICK_TAG, 0L);
        if (nextPulse <= 0L) {
            nextPulse = now + SACRIFICE_WINDUP_TICKS;
            mob.getPersistentData().putLong(NEXT_SACRIFICE_TICK_TAG, nextPulse);
            hub.playSound(null, mob.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.HOSTILE, 0.48F, 0.72F);
        }

        renderSacrificeChannel(hub, mob, center, now);
        if (now < nextPulse) {
            return true;
        }

        performSacrificePulse(hub, data, mob, center, now);
        int interval = mob.getPersistentData().getBooleanOr(BOSS_TAG, false)
                ? BOSS_RIFT_PULSE_INTERVAL_TICKS
                : SACRIFICE_PULSE_INTERVAL_TICKS;
        mob.getPersistentData().putLong(NEXT_SACRIFICE_TICK_TAG, now + interval);
        return true;
    }

    private static boolean trySacrificeCore(ServerLevel hub, HubRaidSavedData data, Mob mob, Vec3 center, long now) {
        double distance = Math.sqrt(horizontalDistanceSqr(mob.position(), center));
        double remaining = Math.max(0.0D, distance - CORE_ATTACK_RADIUS);
        if (remaining <= 0.0D) {
            resetSacrificeTracking(mob);
            return false;
        }
        if (remaining > SACRIFICE_MAX_OUTER_DISTANCE) {
            return tryRallyFarStuck(hub, data, mob, center, remaining, now);
        }
        resetRallyTracking(mob);
        if (!isStuckForSacrifice(mob, remaining, now)) {
            mob.getPersistentData().putBoolean(SACRIFICING_TAG, false);
            mob.getPersistentData().remove(NEXT_SACRIFICE_TICK_TAG);
            return false;
        }

        mob.setTarget(null);
        mob.getNavigation().stop();
        mob.getLookControl().setLookAt(center.x, center.y, center.z);
        mob.getPersistentData().putBoolean(SACRIFICING_TAG, true);

        long nextPulse = mob.getPersistentData().getLongOr(NEXT_SACRIFICE_TICK_TAG, 0L);
        if (nextPulse <= 0L) {
            nextPulse = now + SACRIFICE_WINDUP_TICKS;
            mob.getPersistentData().putLong(NEXT_SACRIFICE_TICK_TAG, nextPulse);
            hub.playSound(null, mob.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.HOSTILE, 0.5F, 0.58F);
        }

        renderCoreSacrificeChannel(hub, mob, center, now);
        if (now < nextPulse) {
            return true;
        }

        performCoreSacrificePulse(hub, data, mob, center, now);
        int interval = mob.getPersistentData().getBooleanOr(BOSS_TAG, false)
                ? BOSS_RIFT_PULSE_INTERVAL_TICKS
                : SACRIFICE_PULSE_INTERVAL_TICKS;
        mob.getPersistentData().putLong(NEXT_SACRIFICE_TICK_TAG, now + interval);
        return true;
    }

    private static boolean tryRallyFarStuck(ServerLevel hub, HubRaidSavedData data, Mob mob, Vec3 center,
                                            double remainingDistance, long now) {
        long nextRally = mob.getPersistentData().getLongOr(NEXT_RALLY_TICK_TAG, 0L);
        if (now < nextRally || !isStuckForRally(mob, remainingDistance, now)) {
            return false;
        }

        mob.getPersistentData().putLong(NEXT_RALLY_TICK_TAG, now + RALLY_COOLDOWN_TICKS);
        BlockPos rallyPos = findRallyPos(hub, data, mob, center);
        if (rallyPos == null) {
            sampleRallyDistance(mob, remainingDistance, now);
            return false;
        }

        Vec3 before = mob.position();
        hub.sendParticles(ParticleTypes.PORTAL, before.x, before.y + mob.getBbHeight() * 0.5D, before.z,
                18, 0.35D, 0.42D, 0.35D, 0.08D);
        mob.snapTo(rallyPos.getX() + 0.5D, rallyPos.getY(), rallyPos.getZ() + 0.5D, mob.getYRot(), mob.getXRot());
        mob.setDeltaMovement(0.0D, 0.0D, 0.0D);
        mob.getNavigation().stop();
        mob.setTarget(null);

        double newRemaining = Math.max(0.0D, Math.sqrt(horizontalDistanceSqr(mob.position(), center)) - SHIELD_ATTACK_RADIUS);
        sampleRallyDistance(mob, newRemaining, now);
        resetSacrificeTracking(mob);
        hub.playSound(null, rallyPos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.55F, 0.8F);
        hub.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), mob.getX(), mob.getY() + mob.getBbHeight() * 0.58D, mob.getZ(),
                12, 0.32D, 0.36D, 0.32D, 0.025D);
        return true;
    }

    private static boolean isStuckForSacrifice(Mob mob, double remainingDistance, long now) {
        long sampleTick = mob.getPersistentData().getLongOr(SACRIFICE_SAMPLE_TICK_TAG, 0L);
        double sampleDistance = mob.getPersistentData().getDoubleOr(SACRIFICE_SAMPLE_DISTANCE_TAG, remainingDistance);
        if (sampleTick <= 0L || remainingDistance > sampleDistance + 2.0D) {
            sampleSacrificeDistance(mob, remainingDistance, now);
            return false;
        }
        if (now - sampleTick < SACRIFICE_STUCK_TICKS) {
            return false;
        }
        double progress = sampleDistance - remainingDistance;
        if (progress >= SACRIFICE_REQUIRED_PROGRESS) {
            sampleSacrificeDistance(mob, remainingDistance, now);
            return false;
        }
        return true;
    }

    private static boolean isStuckForRally(Mob mob, double remainingDistance, long now) {
        long sampleTick = mob.getPersistentData().getLongOr(RALLY_SAMPLE_TICK_TAG, 0L);
        double sampleDistance = mob.getPersistentData().getDoubleOr(RALLY_SAMPLE_DISTANCE_TAG, remainingDistance);
        if (sampleTick <= 0L || remainingDistance > sampleDistance + 2.0D) {
            sampleRallyDistance(mob, remainingDistance, now);
            return false;
        }
        if (now - sampleTick < RALLY_STUCK_TICKS) {
            return false;
        }
        double progress = sampleDistance - remainingDistance;
        if (progress >= RALLY_REQUIRED_PROGRESS) {
            sampleRallyDistance(mob, remainingDistance, now);
            return false;
        }
        return true;
    }

    private static void sampleSacrificeDistance(Mob mob, double remainingDistance, long now) {
        mob.getPersistentData().putLong(SACRIFICE_SAMPLE_TICK_TAG, now);
        mob.getPersistentData().putDouble(SACRIFICE_SAMPLE_DISTANCE_TAG, remainingDistance);
        mob.getPersistentData().putBoolean(SACRIFICING_TAG, false);
        mob.getPersistentData().remove(NEXT_SACRIFICE_TICK_TAG);
    }

    private static void sampleRallyDistance(Mob mob, double remainingDistance, long now) {
        mob.getPersistentData().putLong(RALLY_SAMPLE_TICK_TAG, now);
        mob.getPersistentData().putDouble(RALLY_SAMPLE_DISTANCE_TAG, remainingDistance);
    }

    private static void resetSacrificeTracking(Mob mob) {
        mob.getPersistentData().putBoolean(SACRIFICING_TAG, false);
        mob.getPersistentData().remove(SACRIFICE_SAMPLE_TICK_TAG);
        mob.getPersistentData().remove(SACRIFICE_SAMPLE_DISTANCE_TAG);
        mob.getPersistentData().remove(NEXT_SACRIFICE_TICK_TAG);
    }

    private static void resetRallyTracking(Mob mob) {
        mob.getPersistentData().remove(RALLY_SAMPLE_TICK_TAG);
        mob.getPersistentData().remove(RALLY_SAMPLE_DISTANCE_TAG);
        mob.getPersistentData().remove(NEXT_RALLY_TICK_TAG);
    }

    private static BlockPos findRallyPos(ServerLevel hub, HubRaidSavedData data, Mob mob, Vec3 center) {
        double angle = rallyAngle(data, mob, center);
        double targetRadius = SHIELD_ATTACK_RADIUS + RALLY_TARGET_OUTER_DISTANCE;
        double baseX = center.x + Math.cos(angle) * targetRadius;
        double baseZ = center.z + Math.sin(angle) * targetRadius;
        for (int radius = 0; radius <= RALLY_SEARCH_RADIUS; radius += 2) {
            int points = radius == 0 ? 1 : Math.max(8, radius * 4);
            for (int i = 0; i < points; i++) {
                double offsetAngle = i * Math.PI * 2.0D / points;
                int x = (int) Math.round(baseX + Math.cos(offsetAngle) * radius);
                int z = (int) Math.round(baseZ + Math.sin(offsetAngle) * radius);
                for (int y = HubIslandGenerator.TOP_Y + 12; y >= HubIslandGenerator.TOP_Y - 8; y--) {
                    BlockPos candidate = new BlockPos(x, y, z);
                    if (canStandAt(hub, candidate)) {
                        return candidate;
                    }
                }
            }
        }
        return null;
    }

    private static double rallyAngle(HubRaidSavedData data, Mob mob, Vec3 center) {
        Vec3 delta = mob.position().subtract(center);
        double horizontalSqr = delta.x * delta.x + delta.z * delta.z;
        if (horizontalSqr > 16.0D) {
            return Math.atan2(delta.z, delta.x);
        }
        int direction = data.raidDirection < 0 || data.raidDirection > 3 ? 0 : data.raidDirection;
        return direction * Math.PI * 0.5D;
    }

    private static void renderSacrificeChannel(ServerLevel hub, Mob mob, Vec3 center, long now) {
        if (now % 10L != 0L) {
            return;
        }
        Vec3 impact = shieldImpactPoint(mob, center);
        hub.sendParticles(ParticleTypes.REVERSE_PORTAL, mob.getX(), mob.getY() + mob.getBbHeight() * 0.55D, mob.getZ(),
                8, 0.28D, 0.34D, 0.28D, 0.018D);
        hub.sendParticles(SHIELD_CRACK_DUST, mob.getX(), mob.getY() + mob.getBbHeight() * 0.62D, mob.getZ(),
                7, 0.24D, 0.32D, 0.24D, 0.01D);
        hub.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), impact.x, impact.y, impact.z,
                5, 0.18D, 0.22D, 0.18D, 0.012D);
    }

    private static void renderCoreSacrificeChannel(ServerLevel hub, Mob mob, Vec3 center, long now) {
        if (now % 10L != 0L) {
            return;
        }
        Vec3 impact = coreImpactPoint(mob, center);
        hub.sendParticles(ParticleTypes.REVERSE_PORTAL, mob.getX(), mob.getY() + mob.getBbHeight() * 0.55D, mob.getZ(),
                9, 0.30D, 0.36D, 0.30D, 0.02D);
        hub.sendParticles(RAID_CORE_WOUNDED_DUST, mob.getX(), mob.getY() + mob.getBbHeight() * 0.62D, mob.getZ(),
                8, 0.26D, 0.34D, 0.26D, 0.012D);
        hub.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), impact.x, impact.y, impact.z,
                7, 0.22D, 0.26D, 0.22D, 0.014D);
    }

    private static void performSacrificePulse(ServerLevel hub, HubRaidSavedData data, Mob mob, Vec3 center, long now) {
        boolean boss = mob.getPersistentData().getBooleanOr(BOSS_TAG, false);
        HubRaidRepairManager.damageObstruction(hub, mob, center, boss);
        double shieldRatio = sacrificeShieldRatio(mob);
        int damage = Math.max(1, (int) Math.round(shieldDamage(mob) * shieldRatio));
        int crack = Math.max(1, (int) Math.round(crackDamage(mob) * shieldRatio));
        applyShieldHitDamage(data, damage, crack, now);
        data.setDirty();

        Vec3 impact = shieldImpactPoint(mob, center);
        if (boss) {
            hub.playSound(null, mob.blockPosition(), SoundEvents.BEACON_DEACTIVATE,
                    SoundSource.HOSTILE, 0.55F, 0.78F);
        } else {
            hub.playSound(null, mob.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(),
                    SoundSource.HOSTILE, 0.42F, 0.92F);
        }
        hub.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), mob.getX(), mob.getY() + mob.getBbHeight() * 0.58D, mob.getZ(),
                boss ? 22 : 14, boss ? 0.55D : 0.36D, boss ? 0.48D : 0.32D, boss ? 0.55D : 0.36D, 0.035D);
        hub.sendParticles(ParticleTypes.ELECTRIC_SPARK, impact.x, impact.y, impact.z,
                boss ? 16 : 10, 0.24D, 0.28D, 0.24D, 0.024D);
        hub.sendParticles(SHIELD_CRACK_DUST, impact.x, impact.y, impact.z,
                boss ? 18 : 12, 0.34D, 0.38D, 0.34D, 0.018D);

        if (boss) {
            if (mob instanceof HubRaidBossEntity raidBoss) {
                raidBoss.triggerAnim("main", "slam");
            }
            return;
        }

        float sacrifice = (float) Math.max(1.0D, mob.getMaxHealth() * sacrificeHealthRatio(mob));
        if (mob.getHealth() <= sacrifice + 0.5F) {
            mob.getPersistentData().putBoolean(SACRIFICE_DEATH_TAG, true);
        }
        mob.setInvulnerableTime(0);
        RpgDamageBridge.hurt(mob, RpgDamageBridge.magic(hub, mob), sacrifice);
    }

    private static void performCoreSacrificePulse(ServerLevel hub, HubRaidSavedData data, Mob mob, Vec3 center, long now) {
        boolean boss = mob.getPersistentData().getBooleanOr(BOSS_TAG, false);
        HubRaidRepairManager.damageObstruction(hub, mob, center, boss);
        int damage = Math.max(1, (int) Math.round(coreDamage(mob) * sacrificeShieldRatio(mob)));
        applyCoreHitDamage(data, damage, now);
        data.setDirty();

        Vec3 impact = coreImpactPoint(mob, center);
        hub.playSound(null, mob.blockPosition(), boss ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(),
                SoundSource.HOSTILE, boss ? 0.58F : 0.44F, boss ? 0.64F : 0.86F);
        hub.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), mob.getX(), mob.getY() + mob.getBbHeight() * 0.58D, mob.getZ(),
                boss ? 24 : 16, boss ? 0.58D : 0.38D, boss ? 0.50D : 0.34D, boss ? 0.58D : 0.38D, 0.036D);
        hub.sendParticles(RAID_CORE_WOUNDED_DUST, impact.x, impact.y, impact.z,
                boss ? 24 : 16, 0.42D, 0.46D, 0.42D, 0.02D);
        hub.sendParticles(ParticleTypes.ELECTRIC_SPARK, impact.x, impact.y, impact.z,
                boss ? 18 : 12, 0.28D, 0.32D, 0.28D, 0.026D);

        if (boss) {
            if (mob instanceof HubRaidBossEntity raidBoss) {
                raidBoss.triggerAnim("main", "slam");
            }
            return;
        }

        float sacrifice = (float) Math.max(1.0D, mob.getMaxHealth() * sacrificeHealthRatio(mob));
        if (mob.getHealth() <= sacrifice + 0.5F) {
            mob.getPersistentData().putBoolean(SACRIFICE_DEATH_TAG, true);
        }
        mob.setInvulnerableTime(0);
        RpgDamageBridge.hurt(mob, RpgDamageBridge.magic(hub, mob), sacrifice);
    }

    private static double sacrificeHealthRatio(Mob mob) {
        return mob.getPersistentData().getBooleanOr(BREAKER_TAG, false)
                ? BREAKER_SACRIFICE_HEALTH_RATIO
                : NORMAL_SACRIFICE_HEALTH_RATIO;
    }

    private static double sacrificeShieldRatio(Mob mob) {
        if (mob.getPersistentData().getBooleanOr(BOSS_TAG, false)) {
            return BOSS_RIFT_SHIELD_RATIO;
        }
        return mob.getPersistentData().getBooleanOr(BREAKER_TAG, false)
                ? BREAKER_SACRIFICE_SHIELD_RATIO
                : NORMAL_SACRIFICE_SHIELD_RATIO;
    }

    private static void applyShieldHitDamage(HubRaidSavedData data, int requestedDamage, int requestedCrack, long now) {
        resetShieldDamageWindow(data, now);
        int remainingWindowDamage = Math.max(0, shieldDamageCap(data) - data.shieldDamageWindowTaken);
        int beforeHealth = data.shieldHealth;
        int damage = Math.min(Math.max(0, requestedDamage), remainingWindowDamage);
        int afterDamageHealth = Math.max(0, beforeHealth - damage);
        int remainingAfterDamage = Math.max(0, remainingWindowDamage - damage);
        int crackLimit = data.shieldMax * MAX_CRACK_PERCENT / 100;
        int newCrack = Math.min(crackLimit, data.shieldCrack + Math.max(0, requestedCrack));
        int minAllowedHealth = Math.max(0, afterDamageHealth - remainingAfterDamage);
        int maxCrackAllowedByWindow = Math.max(data.shieldCrack, data.shieldMax - minAllowedHealth);
        data.shieldCrack = Math.min(newCrack, maxCrackAllowedByWindow);
        data.shieldHealth = Math.max(0, Math.min(afterDamageHealth, data.effectiveShieldMax()));
        data.shieldDamageWindowTaken += Math.max(0, beforeHealth - data.shieldHealth);
    }

    private static void applyCoreHitDamage(HubRaidSavedData data, int requestedDamage, long now) {
        resetCoreDamageWindow(data, now);
        int remainingWindowDamage = Math.max(0, coreDamageCap(data) - data.coreDamageWindowTaken);
        int beforeHealth = data.coreHealth;
        int damage = Math.min(Math.max(0, requestedDamage), remainingWindowDamage);
        data.coreHealth = Math.max(0, beforeHealth - damage);
        data.coreDamageWindowTaken += Math.max(0, beforeHealth - data.coreHealth);
    }

    private static void resetShieldDamageWindow(HubRaidSavedData data, long now) {
        if (data.shieldDamageWindowStartTick <= 0L
                || now - data.shieldDamageWindowStartTick >= SHIELD_DAMAGE_CAP_INTERVAL_TICKS) {
            data.shieldDamageWindowStartTick = now;
            data.shieldDamageWindowTaken = 0;
        }
    }

    private static void resetCoreDamageWindow(HubRaidSavedData data, long now) {
        if (data.coreDamageWindowStartTick <= 0L
                || now - data.coreDamageWindowStartTick >= CORE_DAMAGE_CAP_INTERVAL_TICKS) {
            data.coreDamageWindowStartTick = now;
            data.coreDamageWindowTaken = 0;
        }
    }

    private static int shieldDamageCap(HubRaidSavedData data) {
        return Math.max(1, data.effectiveShieldMax() * SHIELD_DAMAGE_CAP_PERCENT / 100);
    }

    private static int coreDamageCap(HubRaidSavedData data) {
        return Math.max(1, Math.max(1, data.coreMax) * CORE_DAMAGE_CAP_PERCENT / 100);
    }

    private static double shieldMobWallRadius(Mob mob) {
        return SHIELD_RADIUS + Math.min(2.4D, Math.max(1.35D, mob.getBbWidth() * 0.75D + 0.8D));
    }

    private static Vec3 shieldImpactPoint(Mob mob, Vec3 center) {
        Vec3 delta = mob.position().subtract(center);
        double horizontalSqr = delta.x * delta.x + delta.z * delta.z;
        if (horizontalSqr < 0.001D) {
            double angle = Math.toRadians(mob.getYRot());
            delta = new Vec3(-Math.sin(angle), 0.0D, Math.cos(angle));
            horizontalSqr = 1.0D;
        }
        double scale = SHIELD_VISUAL_RADIUS / Math.sqrt(horizontalSqr);
        return new Vec3(
                center.x + delta.x * scale,
                mob.getY() + mob.getBbHeight() * 0.62D,
                center.z + delta.z * scale
        );
    }

    private static Vec3 coreImpactPoint(Mob mob, Vec3 center) {
        Vec3 delta = mob.position().subtract(center);
        double horizontalSqr = delta.x * delta.x + delta.z * delta.z;
        if (horizontalSqr < 0.001D) {
            double angle = Math.toRadians(mob.getYRot());
            delta = new Vec3(-Math.sin(angle), 0.0D, Math.cos(angle));
            horizontalSqr = 1.0D;
        }
        double scale = Math.min(CORE_ATTACK_RADIUS, Math.max(0.8D, Math.sqrt(horizontalSqr))) / Math.sqrt(horizontalSqr);
        return new Vec3(
                center.x + delta.x * scale,
                center.y,
                center.z + delta.z * scale
        );
    }

    private static int raidDirection(HubRaidSavedData data) {
        if (data.raidDirection < 0 || data.raidDirection > 3) {
            data.raidDirection = RANDOM.nextInt(4);
            data.setDirty();
        }
        return data.raidDirection;
    }

    private static RaidSpawnPlan prepareBatch(HubRaidSavedData data, int wave, int count, boolean boss) {
        int direction = raidDirection(data);
        if (spawnPlan == null || spawnPlan.wave != wave || spawnPlan.direction != direction
                || spawnPlan.count != count || spawnPlan.boss != boss) {
            spawnPlan = new RaidSpawnPlan(wave, direction, count, boss, RANDOM);
        }
        return spawnPlan;
    }

    private static void spawnNextBatchOrAdvance(ServerLevel hub, HubRaidSavedData data, long now) {
        if (data.waveIndex <= 0) {
            data.waveIndex = 1;
            data.batchesRemaining = batchesForWave(1);
        }
        boolean advance = data.batchesRemaining <= 0;
        if (advance && data.waveIndex >= TOTAL_WAVES) {
            data.nextBatchTick = now + FINAL_BATCH_INTERVAL_TICKS;
            data.setDirty();
            return;
        }
        int living = countLivingRaidMobs(hub);
        int wave = advance ? data.waveIndex + 1 : data.waveIndex;
        int planned = batchSizeForWave(wave, raidDefenderCount(hub));
        if ((advance && living > 0) || living + planned > maxLivingRaidMobs(hub)) {
            data.nextBatchTick = now + 40L;
            data.setDirty();
            spawnPlan = null;
            return;
        }
        boolean boss = advance && wave == TOTAL_WAVES && !data.bossSpawned;
        RaidSpawnPlan plan = prepareBatch(data, wave, planned, boss);
        BlockPos[] positions = new BlockPos[planned + (boss ? 1 : 0)];
        boolean ready = true;
        for (int i = 0; i < positions.length; i++) {
            positions[i] = findSpawnPos(hub, plan.columns(i), plan);
            if (positions[i] == null) ready = false;
        }
        if (!ready) return;
        // Commit the wave only when all destinations are ready, so no retries duplicate a boss.
        spawnPlan = null;
        if (advance) {
            data.waveIndex = wave;
            data.batchesRemaining = batchesForWave(wave);
            if (boss) spawnBoss(hub, data, true, positions[planned]);
        }
        spawnBatch(hub, data, planned, positions);
        data.batchesRemaining--;
        data.nextBatchTick = now + (wave >= TOTAL_WAVES ? FINAL_BATCH_INTERVAL_TICKS : NORMAL_BATCH_INTERVAL_TICKS);
        data.setDirty();
    }

    private static void spawnBatch(ServerLevel hub, HubRaidSavedData data, int count, BlockPos[] positions) {
        int mobLevel = raidLevel(hub);
        for (int i = 0; i < count; i++) {
            boolean breaker = data.waveIndex >= 3 && (i % 5 == 0 || RANDOM.nextDouble() < 0.18D);
            Mob mob = createRaidMob(hub, mobLevel, data.waveIndex, breaker);
            if (mob == null) {
                continue;
            }
            BlockPos spawn = positions[i];
            mob.snapTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D, RANDOM.nextFloat() * 360.0F, 0.0F);
            tagMob(mob, breaker, false);
            if (hub.addFreshEntity(mob)) {
                RAID_MOB_IDS.add(mob.getUUID());
                data.spawnedTotal++;
            }
        }
        hub.playSound(null, shieldCenter(), SoundEvents.TRIAL_SPAWNER_SPAWN_MOB, SoundSource.HOSTILE, 0.85F, 0.9F);
        data.setDirty();
    }

    private static void spawnGuardSquad(ServerLevel hub, HubRaidSavedData data) {
        cleanupRaidGuards(hub);
        int available = 0;
        for (HubRaidGuardEntity.Role role : HubRaidGuardEntity.Role.values()) {
            if (!data.hasPendingGuardRecruitment(role)) {
                available++;
            }
        }
        if (available <= 0) {
            broadcast(hub.getServer(), Component.literal("\u516c\u6703\u5b88\u885b\u968a\u5c1a\u672a\u88dc\u9f4a\uff0c\u672c\u5834\u7a81\u8972\u6c92\u6709\u5b88\u885b\u53ef\u4ee5\u652f\u63f4\u3002")
                    .withStyle(ChatFormatting.YELLOW));
            return;
        }
        int guardLevel = raidLevel(hub);
        HubRaidGuardEntity.Role[] roles = HubRaidGuardEntity.Role.values();
        BlockPos assembly = raidCoreEntrancePos();
        int spawnIndex = 0;
        for (HubRaidGuardEntity.Role role : roles) {
            if (data.hasPendingGuardRecruitment(role)) {
                continue;
            }
            HubRaidGuardEntity guard = ModEntities.HUB_RAID_GUARD.get().create(hub, EntitySpawnReason.EVENT);
            if (guard == null) {
                continue;
            }
            BlockPos spawn = findGuardSpawnPos(hub, spawnIndex, available);
            BlockPos post = findGuardDefensePost(hub, data.raidDirection, spawnIndex, available);
            guard.configureGuard(role, guardLevel, post);
            guard.snapTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D,
                    180.0F + RANDOM.nextFloat() * 40.0F - 20.0F, 0.0F);
            hub.addFreshEntity(guard);
            spawnIndex++;
        }
        hub.playSound(null, assembly, SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 0.85F, 1.05F);
        broadcast(hub.getServer(), Component.literal("\u516c\u6703\u5b88\u885b\u968a\u5df2\u9032\u5165\u5012\u5f71\u6230\u5834\uff1a"
                + available + "/" + GUARD_SQUAD_SIZE + " \u540d\u5b88\u885b\u53c3\u6230\u3002").withStyle(ChatFormatting.AQUA));
    }

    private static BlockPos findGuardSpawnPos(ServerLevel hub, int index, int count) {
        BlockPos center = raidCoreEntrancePos();
        double angle = -Math.PI * 0.5D + (index - (count - 1) / 2.0D) * 0.42D;
        for (double radius = 3.0D; radius <= 7.0D; radius += 1.0D) {
            int x = center.getX() + (int) Math.round(Math.cos(angle) * radius);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * radius);
            for (int y = center.getY() + 4; y >= center.getY() - 3; y--) {
                BlockPos candidate = new BlockPos(x, y, z);
                if (canStandAt(hub, candidate)) {
                    return candidate;
                }
            }
        }
        return center;
    }

    private static BlockPos findGuardDefensePost(ServerLevel hub, int raidDirection, int index, int count) {
        int direction = raidDirection < 0 || raidDirection > 3 ? 0 : raidDirection;
        double angle = direction * Math.PI * 0.5D;
        double lateral = (index - (count - 1) / 2.0D) * 2.4D;
        double radius = SHIELD_RADIUS + 8.0D;
        BlockPos shield = shieldCenter();
        int x = shield.getX() + (int) Math.round(Math.cos(angle) * radius - Math.sin(angle) * lateral);
        int z = shield.getZ() + (int) Math.round(Math.sin(angle) * radius + Math.cos(angle) * lateral);
        for (int spread = 0; spread <= 4; spread++) {
            for (int offset = -spread; offset <= spread; offset++) {
                BlockPos candidateBase = new BlockPos(
                        x + (int) Math.round(-Math.sin(angle) * offset),
                        HubIslandGenerator.TOP_Y + 12,
                        z + (int) Math.round(Math.cos(angle) * offset)
                );
                for (int y = HubIslandGenerator.TOP_Y + 12; y >= HubIslandGenerator.TOP_Y - 8; y--) {
                    BlockPos candidate = new BlockPos(candidateBase.getX(), y, candidateBase.getZ());
                    if (canStandAt(hub, candidate)) {
                        return candidate;
                    }
                }
            }
        }
        return new BlockPos(x, HubIslandGenerator.TOP_Y + 1, z);
    }

    private static int raidDefenderCount(ServerLevel hub) {
        return Math.max(1, Math.min(6, hub.players().size()));
    }

    private static int batchSizeForWave(int wave, int defenders) {
        return switch (wave) {
            case 1 -> 6 + defenders * 2;
            case 2 -> 8 + defenders * 2;
            case 3 -> 10 + defenders * 2;
            default -> 8 + defenders * 2;
        };
    }

    private static int maxLivingRaidMobs(ServerLevel hub) {
        return MAX_LIVING_RAID_MOBS_BASE + raidDefenderCount(hub) * MAX_LIVING_RAID_MOBS_PER_DEFENDER;
    }

    private static Mob createRaidMob(ServerLevel hub, int mobLevel, int wave, boolean breaker) {
        EntityType<? extends Mob> type = breaker ? breakerPool()[RANDOM.nextInt(breakerPool().length)]
                : mobPool(wave)[RANDOM.nextInt(mobPool(wave).length)];
        Mob mob = type.create(hub, EntitySpawnReason.EVENT);
        if (mob == null) {
            return null;
        }
        mob.setPersistenceRequired();
        Rarity rarity = breaker ? Rarity.RARE : (wave >= 3 && RANDOM.nextDouble() < 0.20D ? Rarity.RARE : Rarity.UNCOMMON);
        RPGSystemAPI.getMonsterAPI().ifPresent(api -> api.initializeMonster(mob, mobLevel, rarity));
        if (breaker) {
            mob.setCustomName(Component.literal("破盾靈潮").withStyle(ChatFormatting.DARK_PURPLE));
            mob.setCustomNameVisible(true);
            scaleAttribute(mob, Attributes.MAX_HEALTH, 1.65D, true);
            scaleAttribute(mob, Attributes.ATTACK_DAMAGE, 1.25D, false);
            var scale = mob.getAttribute(Attributes.SCALE);
            if (scale != null) {
                scale.setBaseValue(Math.max(scale.getBaseValue(), 1.18D));
            }
        }
        return mob;
    }

    // An explicit one-shot GM command still resolves immediately. Scheduled waves use a nonblocking plan.
    private static boolean spawnBoss(ServerLevel hub, HubRaidSavedData data, boolean countForRaid) {
        var tries = RaidSpawnPlan.candidates(raidDirection(data), 0, 1, RANDOM);
        return spawnBoss(hub, data, countForRaid, findSpawnPos(hub, tries, null));
    }

    private static boolean spawnBoss(ServerLevel hub, HubRaidSavedData data, boolean countForRaid, BlockPos spawn) {
        Mob boss = ModEntities.HUB_RAID_BOSS.get().create(hub, EntitySpawnReason.EVENT);
        if (boss == null) {
            return false;
        }
        int mobLevel = raidBossLevel(hub);
        boss.setPersistenceRequired();
        RPGSystemAPI.getMonsterAPI().ifPresent(api -> api.initializeMonster(boss, mobLevel, Rarity.LEGENDARY));
        if (boss instanceof HubRaidBossEntity raidBoss) {
            raidBoss.configureRaidBoss(mobLevel);
        } else {
            boss.setCustomName(HubRaidBossEntity.displayName(mobLevel));
            boss.setCustomNameVisible(true);
        }
        // configureRaidBoss applies the complete boss budget; do not multiply rarity twice.
        var knockback = boss.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (knockback != null) {
            knockback.setBaseValue(Math.max(knockback.getBaseValue(), 0.95D));
        }
        var scale = boss.getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(1.25D);
            boss.refreshDimensions();
        }
        boss.snapTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D, RANDOM.nextFloat() * 360.0F, 0.0F);
        tagMob(boss, true, true);
        if (!hub.addFreshEntity(boss)) {
            return false;
        }
        RAID_MOB_IDS.add(boss.getUUID());
        if (countForRaid) {
            data.bossSpawned = true;
            data.spawnedTotal++;
            data.setDirty();
        }
        broadcast(hub.getServer(), Component.literal("靈潮破界者現身！擊敗它即可結束空島突襲。").withStyle(ChatFormatting.LIGHT_PURPLE));
        hub.playSound(null, spawn, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.4F, 0.72F);
        return true;
    }

    private static void tagMob(Mob mob, boolean breaker, boolean boss) {
        mob.getPersistentData().putBoolean(EVENT_MOB_TAG, true);
        if (mob.level() instanceof ServerLevel level) {
            mob.getPersistentData().putLong(RAID_INSTANCE_TAG, HubRaidSavedData.get(level.getServer()).raidInstanceId);
        }
        mob.getPersistentData().putBoolean("yichederrpg:silent_despawn", true);
        if (breaker) {
            mob.getPersistentData().putBoolean(BREAKER_TAG, true);
        }
        if (boss) {
            mob.getPersistentData().putBoolean(BOSS_TAG, true);
        }
    }

    private static void finishSuccess(ServerLevel hub, HubRaidSavedData data, String reason) {
        long now = hub.getGameTime();
        cleanupRaidMobs(hub);
        clearRaidChunkQueue();
        clearRaidCoreBlocks(hub.getServer());
        rewardDefendersToLootChest(hub, data);
        openRepairProjectAfterRaid(hub, data);
        openGuardRecruitmentAfterRaid(hub, data);
        data.resetRaidState();
        data.penaltyUntilTick = 0L;
        data.cooldownUntilTick = now + COOLDOWN_TICKS;
        data.nextRandomCheckTick = data.cooldownUntilTick + RANDOM_CHECK_INTERVAL_TICKS;
        data.setDirty();
        broadcast(hub.getServer(), Component.literal("空島突襲成功：").withStyle(ChatFormatting.GREEN)
                .append(Component.literal(reason).withStyle(ChatFormatting.GOLD))
                .append(Component.literal("，公會大廳結界守住了。").withStyle(ChatFormatting.GREEN)));
        syncInactive(hub.getServer());
    }

    private static void finishFailure(ServerLevel hub, HubRaidSavedData data, String reason) {
        long now = hub.getGameTime();
        cleanupRaidMobs(hub);
        clearRaidChunkQueue();
        clearRaidCoreBlocks(hub.getServer());
        openRepairProjectAfterRaid(hub, data);
        openGuardRecruitmentAfterRaid(hub, data);
        data.resetRaidState();
        data.cooldownUntilTick = now + COOLDOWN_TICKS;
        data.nextRandomCheckTick = data.cooldownUntilTick + RANDOM_CHECK_INTERVAL_TICKS;
        data.penaltyUntilTick = now + PENALTY_TICKS;
        data.serviceUnsealProgress = 0;
        data.setDirty();
        broadcast(hub.getServer(), Component.literal("空島突襲失敗：").withStyle(ChatFormatting.RED)
                .append(Component.literal(reason).withStyle(ChatFormatting.YELLOW))
                .append(Component.literal("。NPC 功能維持開放；接下來 1 小時，空島靈能工具工作耗時為 1.5 倍，聚靈池效率降為三分之一。")
                        .withStyle(ChatFormatting.RED)));
        syncInactive(hub.getServer());
    }

    private static void openRepairProjectAfterRaid(ServerLevel combatLevel, HubRaidSavedData data) {
        if (combatLevel == null) {
            return;
        }
        ServerLevel mirror = ModDimensions.isRPGHubMirror(combatLevel)
                ? combatLevel
                : combatLevel.getServer().getLevel(ModDimensions.RPG_HUB_MIRROR_LEVEL);
        if (mirror == null || !HubIslandGenerator.ensureIslandExists(mirror)) {
            return;
        }
        HubRaidRepairManager.openProjectAfterRaid(mirror, data.mirrorEntrants.size());
    }

    private static void openGuardRecruitmentAfterRaid(ServerLevel combatLevel, HubRaidSavedData data) {
        if (combatLevel == null || data.guardDeathsThisRaid <= 0) {
            return;
        }
        int opened = data.openGuardRecruitmentsFromDeaths();
        if (opened > 0) {
            broadcast(combatLevel.getServer(), Component.literal("\u4efb\u52d9\u7ba1\u7406\u54e1\u5df2\u767c\u5e03\u300c\u62db\u52df\u5b88\u885b\u968a\u300d\uff1a\u9700\u88dc\u5145 "
                    + data.pendingGuardRecruitments + " \u540d\u516c\u6703\u5b88\u885b\uff08"
                    + guardRecruitmentSummary(data) + "\uff09\u3002").withStyle(ChatFormatting.GOLD));
        }
    }

    private static String guardRecruitmentSummary(HubRaidSavedData data) {
        StringBuilder builder = new StringBuilder();
        for (HubRaidGuardEntity.Role role : HubRaidGuardEntity.Role.values()) {
            int pending = data.pendingGuardRecruitmentFor(role);
            if (pending <= 0) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append("\u3001");
            }
            builder.append(role.displayName()).append(" x").append(pending);
        }
        return builder.isEmpty() ? "\u7121" : builder.toString();
    }

    private static int defenseRating(HubRaidSavedData data) {
        if (data.coreExposed && data.coreMax > 0) {
            int coreRating = data.coreHealth * 100 / Math.max(1, data.coreMax);
            return Math.max(15, Math.min(70, coreRating * 70 / 100));
        }
        return data.shieldMax <= 0 ? 0 : data.shieldHealth * 100 / Math.max(1, data.effectiveShieldMax());
    }

    private static void rewardDefendersToLootChest(ServerLevel hub, HubRaidSavedData data) {
        int rating = defenseRating(data);
        for (ServerPlayer player : hub.players()) {
            if (!isEligibleDefender(player, shieldCenter())) {
                continue;
            }
            addHubLoot(hub, player, new ItemStack(ModItems.HIGH_SPIRIT_STONE.get(), rating >= 70 ? 3 : rating >= 40 ? 2 : 1));
            addHubLoot(hub, player, new ItemStack(ModItems.SPACE_STONE.get(), rating >= 70 ? 2 : 1));
            addHubLoot(hub, player, new ItemStack(ModItems.SPIRIT_STONE_POWDER.get(), 16 + Math.max(0, rating / 5)));
            addHubLoot(hub, player, new ItemStack(ModItems.ISLAND_GUARD_MEDAL.get(), rating >= 70 ? 5 : rating >= 40 ? 3 : 2));
            addHubLoot(hub, player, new ItemStack(ModItems.BARRIER_DEW.get(), rating >= 70 ? 3 : 1));
            if (data.bossSpawned) {
                addHubLoot(hub, player, new ItemStack(ModItems.RIFT_CORE_FRAGMENT.get(), 1));
            }
            if (data.bossSpawned || rating >= 70) {
                addHubLoot(hub, player, new ItemStack(ModItems.UNIDENTIFIED_FIVE_DOMAIN_RUNE.get(), 1));
            }
            player.sendSystemMessage(Component.literal("空島突襲獎勵已送入戰利品箱，護罩保存率：" + rating + "%。").withStyle(ChatFormatting.GOLD));
        }
    }

    private static void rewardDefenders(ServerLevel hub, HubRaidSavedData data) {
        int rating = defenseRating(data);
        for (ServerPlayer player : hub.players()) {
            give(player, new ItemStack(ModItems.HIGH_SPIRIT_STONE.get(), rating >= 70 ? 3 : rating >= 40 ? 2 : 1));
            give(player, new ItemStack(ModItems.SPACE_STONE.get(), rating >= 70 ? 2 : 1));
            give(player, new ItemStack(ModItems.SPIRIT_STONE_POWDER.get(), 16 + Math.max(0, rating / 5)));
            if (data.bossSpawned || rating >= 70) {
                give(player, new ItemStack(ModItems.UNIDENTIFIED_FIVE_DOMAIN_RUNE.get(), 1));
            }
            player.sendSystemMessage(Component.literal("守島獎勵已發放。護罩剩餘 " + rating + "%。").withStyle(ChatFormatting.GOLD));
        }
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack) && !stack.isEmpty()) {
            player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
    }

    private static void distributeRaidMobLoot(LivingDropsEvent event, ServerLevel hub, LivingEntity entity) {
        boolean boss = entity.getPersistentData().getBooleanOr(BOSS_TAG, false);
        boolean breaker = entity.getPersistentData().getBooleanOr(BREAKER_TAG, false);
        List<ServerPlayer> recipients = raidLootRecipients(event, hub, entity, boss, breaker);
        if (recipients.isEmpty()) {
            return;
        }
        for (ServerPlayer player : recipients) {
            if (boss) {
                addHubLoot(hub, player, new ItemStack(ModItems.SPIRIT_TIDE_SHARD.get(), 18 + RANDOM.nextInt(7)));
                addHubLoot(hub, player, new ItemStack(ModItems.BARRIER_DEW.get(), 4 + RANDOM.nextInt(3)));
                addHubLoot(hub, player, new ItemStack(ModItems.RIFT_CORE_FRAGMENT.get(), 1));
                addHubLoot(hub, player, new ItemStack(ModItems.ISLAND_GUARD_MEDAL.get(), 6));
            } else if (breaker) {
                addHubLoot(hub, player, new ItemStack(ModItems.SPIRIT_TIDE_SHARD.get(), 2 + RANDOM.nextInt(3)));
                if (RANDOM.nextDouble() < 0.45D) {
                    addHubLoot(hub, player, new ItemStack(ModItems.BARRIER_DEW.get(), 1));
                }
                if (RANDOM.nextDouble() < 0.25D) {
                    addHubLoot(hub, player, new ItemStack(ModItems.ISLAND_GUARD_MEDAL.get(), 1));
                }
            } else if (RANDOM.nextDouble() < 0.38D) {
                addHubLoot(hub, player, new ItemStack(ModItems.SPIRIT_TIDE_SHARD.get(), 1));
            }
        }
    }

    private static List<ServerPlayer> raidLootRecipients(LivingDropsEvent event, ServerLevel hub, LivingEntity entity,
                                                        boolean boss, boolean breaker) {
        Set<ServerPlayer> recipients = new LinkedHashSet<>();
        if (event.getSource().getEntity() instanceof ServerPlayer sourcePlayer && isEligibleRaidLootRecipient(sourcePlayer, entity.blockPosition())) {
            recipients.add(sourcePlayer);
        }
        if (entity.getLastHurtByMob() instanceof ServerPlayer lastHurt && isEligibleRaidLootRecipient(lastHurt, entity.blockPosition())) {
            recipients.add(lastHurt);
        }
        if (entity.getKillCredit() instanceof ServerPlayer killCredit && isEligibleRaidLootRecipient(killCredit, entity.blockPosition())) {
            recipients.add(killCredit);
        }
        if (boss || breaker) {
            for (ServerPlayer player : hub.players()) {
                if (isEligibleRaidLootRecipient(player, boss ? shieldCenter() : entity.blockPosition())
                        && (boss || player.distanceToSqr(entity) <= 48.0D * 48.0D)) {
                    recipients.add(player);
                }
            }
        }
        if (recipients.isEmpty()) {
            nearestEligibleRaidLootRecipient(hub, entity.blockPosition()).ifPresent(recipients::add);
        }
        return List.copyOf(recipients);
    }

    private static void addHubLoot(ServerLevel hub, ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        DungeonAPI.get().addReward(realHubLevel(hub), player.getUUID(), stack);
    }

    private static boolean isEligibleRaidLootRecipient(ServerPlayer player, BlockPos origin) {
        return player != null
                && player.isAlive()
                && !player.isSpectator()
                && ModDimensions.isRPGHubLike(player.level())
                && player.distanceToSqr(Vec3.atCenterOf(origin)) <= 96.0D * 96.0D;
    }

    private static boolean isEligibleDefender(ServerPlayer player, BlockPos origin) {
        return player != null
                && player.isAlive()
                && !player.isCreative()
                && !player.isSpectator()
                && ModDimensions.isRPGHubLike(player.level())
                && player.distanceToSqr(Vec3.atCenterOf(origin)) <= 96.0D * 96.0D;
    }

    private static ServerPlayer extractServerPlayer(DamageSource source) {
        Player player = extractPlayer(source.getEntity());
        if (player == null) {
            player = extractPlayer(source.getDirectEntity());
        }
        return player instanceof ServerPlayer serverPlayer ? serverPlayer : null;
    }

    private static Player extractPlayer(Entity entity) {
        if (entity instanceof Player player) {
            return player;
        }
        if (entity instanceof Projectile projectile) {
            return extractPlayer(projectile.getOwner());
        }
        if (entity instanceof OwnableEntity ownable && ownable.getOwner() instanceof Player owner) {
            return owner;
        }
        return null;
    }

    private static java.util.Optional<ServerPlayer> nearestEligibleDefender(ServerLevel hub, BlockPos origin) {
        Vec3 center = Vec3.atCenterOf(origin);
        return hub.players().stream()
                .filter(player -> isEligibleDefender(player, origin))
                .min(Comparator.comparingDouble(player -> player.distanceToSqr(center)));
    }

    private static java.util.Optional<ServerPlayer> nearestEligibleRaidLootRecipient(ServerLevel hub, BlockPos origin) {
        Vec3 center = Vec3.atCenterOf(origin);
        return hub.players().stream()
                .filter(player -> isEligibleRaidLootRecipient(player, origin))
                .min(Comparator.comparingDouble(player -> player.distanceToSqr(center)));
    }

    private static void cleanupRaidMobs(ServerLevel hub) {
        List<Mob> mobsToRemove = new ArrayList<>();
        for (Entity entity : hub.getAllEntities()) {
            if (entity instanceof Mob mob && isRaidMob(mob)) {
                mobsToRemove.add(mob);
            }
        }
        mobsToRemove.forEach(Mob::discard);
        RAID_MOB_IDS.clear();
        cleanupRaidGuards(hub);
    }

    private static boolean belongsToActiveRaid(LivingEntity entity, HubRaidSavedData data) {
        return data.active
                && entity.getPersistentData().getLongOr(RAID_INSTANCE_TAG, 0L) == data.raidInstanceId;
    }

    private static void cleanupRaidGuards(ServerLevel hub) {
        List<Mob> guards = new ArrayList<>();
        for (Entity entity : hub.getAllEntities()) {
            if (entity instanceof Mob mob && HubRaidGuardEntity.isGuard(mob)) {
                guards.add(mob);
            }
        }
        guards.forEach(Mob::discard);
    }

    public static BarrierAnchorStatus barrierAnchorStatus(ServerLevel hub, BlockPos pos) {
        ensureDefenseRegistry(hub, null);
        int anchors = DEFENSE.anchorCount();
        int effectiveAnchors = Math.min(maxEffectiveBarrierAnchors(), anchors);
        int bonusPercent = Math.min(MAX_ANCHOR_BONUS_PERCENT, anchors * ANCHOR_BONUS_PERCENT);
        RPGConfig config = RPGConfig.INSTANCE;
        return new BarrierAnchorStatus(
                isInDefenseScanArea(pos),
                anchors,
                effectiveAnchors,
                maxEffectiveBarrierAnchors(),
                bonusPercent,
                MAX_ANCHOR_BONUS_PERCENT,
                config.hubRaidAnchorDamageEnabled.get(),
                config.hubRaidAnchorDamageCrackThresholdPercent.get(),
                config.hubRaidAnchorDamageChance.get(),
                config.hubRaidAnchorDamageCooldownSeconds.get(),
                config.hubRaidAnchorDamageMaxBreaksPerRaid.get()
        );
    }

    public static int barrierAnchorBonusPercent() {
        return ANCHOR_BONUS_PERCENT;
    }

    public static int maxBarrierAnchorBonusPercent() {
        return MAX_ANCHOR_BONUS_PERCENT;
    }

    private static void maybeDamageBarrierAnchor(ServerLevel hub, HubRaidSavedData data, long now) {
        RPGConfig config = RPGConfig.INSTANCE;
        if (!config.hubRaidAnchorDamageEnabled.get() || data.anchorDamageBreaks >= config.hubRaidAnchorDamageMaxBreaksPerRaid.get()) {
            return;
        }
        if (crackPercent(data) < config.hubRaidAnchorDamageCrackThresholdPercent.get() || now < data.nextAnchorDamageTick) {
            return;
        }
        data.nextAnchorDamageTick = now + Math.max(1, config.hubRaidAnchorDamageCooldownSeconds.get()) * 20L;
        data.setDirty();
        if (RANDOM.nextDouble() >= config.hubRaidAnchorDamageChance.get()) {
            return;
        }
        List<BlockPos> anchors = barrierAnchorPositions(hub);
        if (anchors.isEmpty()) {
            return;
        }
        BlockPos target = anchors.get(RANDOM.nextInt(anchors.size()));
        if (!hub.getBlockState(target).is(ModBlocks.HUB_BARRIER_ANCHOR.get())) {
            onDefenseBlockChanged(hub, target, hub.getBlockState(target));
            return;
        }
        if (!hub.destroyBlock(target, false)) return;
        onDefenseBlockChanged(hub, target, hub.getBlockState(target));
        data.anchorDamageBreaks++;
        data.setDirty();
        hub.playSound(null, target, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 1.0F, 0.62F);
        hub.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX() + 0.5D, target.getY() + 0.8D, target.getZ() + 0.5D,
                32, 0.35D, 0.42D, 0.35D, 0.04D);
        hub.sendParticles(ParticleTypes.SMOKE, target.getX() + 0.5D, target.getY() + 0.65D, target.getZ() + 0.5D,
                16, 0.25D, 0.28D, 0.25D, 0.025D);
        broadcast(hub.getServer(), Component.literal("大廳結界裂痕擴散，1 個結界錨樁已毀損。")
                .withStyle(ChatFormatting.RED));
    }

    private static List<BlockPos> barrierAnchorPositions(ServerLevel hub) {
        ensureDefenseRegistry(hub, null);
        return DEFENSE.anchors();
    }

    public static int maxEffectiveBarrierAnchors() {
        return Math.max(1, MAX_ANCHOR_BONUS_PERCENT / ANCHOR_BONUS_PERCENT);
    }

    private static void tickPsynergyTurrets(ServerLevel hub, ServerLevel defenseHub, HubRaidSavedData data, long now) {
        // Re-evaluate targets for late loads; a deferred shot never survives its volley or raid.
        boolean scan = now % TURRET_SCAN_INTERVAL_TICKS == 0;
        if (scan) TURRETS.resetVolley();
        boolean prepare = now % TURRET_SCAN_INTERVAL_TICKS == TURRET_SCAN_INTERVAL_TICKS - 5;
        if (!scan && !prepare && TURRETS.pending.isEmpty()) return;
        List<Mob> mobs = livingRaidMobs(hub);
        if (mobs.isEmpty()) {
            TURRETS.resetVolley();
            return;
        }
        TURRETS.beginTick(now);
        var pool = HubSpiritPoolSavedData.get(defenseHub);
        if (scan || prepare) {
            int candidates = 0;
            for (BlockPos pos : defenseBlockPositions(defenseHub, mobs)) {
                if (turretTarget(mobs, pos, Set.of()) == null) continue;
                if (!DEFENSE.mayHaveFuel(defenseHub, pos, TURRET_ENERGY_COST - pool.liquid())) continue;
                if (scan) TURRETS.pending.addLast(pos);
                else TURRETS.prepare(defenseHub, pos);
                if (++candidates >= MAX_ACTIVE_TURRETS || (!scan && TURRETS.budgetSpent())) break;
            }
        }
        if (TURRETS.pending.isEmpty()) return;
        double base = Math.max(10.0D, 12.0D + data.waveIndex * 2.5D + data.shieldUpgradeLevel * 1.5D
                + raidLevel(hub) * TURRET_LEVEL_DAMAGE_SCALE);
        for (int i = TURRETS.pending.size(); i > 0 && data.active; i--) {
            BlockPos pos = TURRETS.pending.removeFirst();
            if (!DEFENSE.isTurret(pos)
                    || !DEFENSE.mayHaveFuel(defenseHub, pos, TURRET_ENERGY_COST - pool.liquid())) continue;
            Mob target = turretTarget(mobs, pos, TURRETS.hit);
            if (target == null) continue;
            var chunk = TURRETS.prepare(defenseHub, pos);
            if (chunk == null) {
                TURRETS.pending.addLast(pos);
                continue;
            }
            var state = chunk.getBlockState(pos);
            if (!state.is(ModBlocks.PSYNERGY_TURRET.get())) {
                onDefenseBlockChanged(defenseHub, pos, state);
                continue;
            }
            // The real inventory, not the mirror copy, owns both stored fuel and the pool fallback.
            if (!(chunk.getBlockEntity(pos) instanceof PsynergyTurretBlockEntity turret)
                    || !target.isAlive() || !turret.consumeEnergy(defenseHub, TURRET_ENERGY_COST)) continue;
            TURRETS.hit.add(target.getUUID());
            double damage = target.getPersistentData().getBooleanOr(BOSS_TAG, false) ? base * 0.45D : base;
            RpgDamageBridge.hurt(target, RpgDamageBridge.turretShot(hub), (float) damage);
            renderTurretShot(hub, pos, target);
        }
    }

    private static Mob turretTarget(List<Mob> candidates, BlockPos pos, Set<UUID> hit) {
        Vec3 origin = Vec3.atCenterOf(pos).add(0.0D, 0.75D, 0.0D);
        Mob best = null;
        boolean bestUsed = true;
        double distance = Double.MAX_VALUE;
        for (Mob mob : candidates) {
            if (!mob.isAlive()) continue;
            double d = mob.distanceToSqr(origin);
            if (d > TURRET_RANGE_SQR) continue;
            boolean used = hit.contains(mob.getUUID());
            if (best == null || (bestUsed && !used) || (bestUsed == used && d < distance)) {
                best = mob;
                bestUsed = used;
                distance = d;
            }
        }
        return best;
    }

    private static void renderTurretShot(ServerLevel hub, BlockPos turretPos, Mob target) {
        Vec3 from = Vec3.atCenterOf(turretPos).add(0.0D, 0.95D, 0.0D);
        Vec3 to = target.position().add(0.0D, target.getBbHeight() * 0.65D, 0.0D);
        com.yichede.yichederrpg.effect.CombatVisuals.turret(hub, from, to, target.getY() + 0.12D);
        hub.playSound(null, turretPos, SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 0.75F, 1.65F);
        hub.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 0.42F, 1.55F);
    }

    private static boolean isInDefenseScanArea(BlockPos pos) {
        BlockPos center = shieldCenter();
        int radius = DefenseScan.RADIUS;
        return pos.getX() >= center.getX() - radius && pos.getX() <= center.getX() + radius
                && pos.getZ() >= center.getZ() - radius && pos.getZ() <= center.getZ() + radius
                && pos.getY() >= HubIslandGenerator.TOP_Y - 4 && pos.getY() <= HubIslandGenerator.TOP_Y + 36;
    }

    public record BarrierAnchorStatus(
            boolean inDefenseRange,
            int totalAnchors,
            int effectiveAnchors,
            int maxEffectiveAnchors,
            int bonusPercent,
            int maxBonusPercent,
            boolean anchorDamageEnabled,
            int anchorDamageCrackThresholdPercent,
            double anchorDamageChance,
            int anchorDamageCooldownSeconds,
            int anchorDamageMaxBreaksPerRaid
    ) {
    }

    static Vec3 shieldVisualCenter() {
        return Vec3.atCenterOf(shieldCenter()).add(0.0D, 15.0D, 0.0D);
    }

    private static void renderRaidCore(ServerLevel hub, HubRaidSavedData data, boolean exposed) {
        long time = hub.getGameTime();
        if (time % 10L != 0L) {
            return;
        }
        Vec3 center = raidCoreAttackCenter();
        double healthRatio = data.coreMax <= 0 ? 1.0D : Math.max(0.0D, Math.min(1.0D, data.coreHealth / (double) data.coreMax));
        double stress = exposed ? 1.0D - healthRatio : 0.0D;
        int ringPoints = exposed ? 18 : 14;
        double pulse = Math.sin(time * 0.12D) * 0.12D;
        for (int i = 0; i < ringPoints; i++) {
            double angle = time * 0.035D + i * Math.PI * 2.0D / ringPoints;
            double radius = 1.15D + pulse + stress * 0.45D;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            hub.sendParticles(exposed && i % 3 == 0 ? RAID_CORE_WOUNDED_DUST : RAID_CORE_DUST,
                    x, center.y, z, 1, 0.012D, 0.024D, 0.012D, 0.0D);
            if (i % 9 == 0) {
                hub.sendParticles(exposed ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.GLOW,
                        x, center.y, z, 1, 0.035D, 0.04D, 0.035D, 0.0D);
            }
        }
        for (int i = 0; i < 9; i++) {
            double t = i / 8.0D;
            double y = center.y - 1.05D + t * 2.1D;
            double angle = time * 0.08D + i * 0.7D;
            double radius = 0.22D + Math.sin(t * Math.PI) * (0.75D + stress * 0.3D);
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            hub.sendParticles(i % 2 == 0 ? RAID_CORE_INNER_DUST : RAID_CORE_DUST,
                    x, y, z, 1, 0.01D, 0.014D, 0.01D, 0.0D);
        }
        hub.sendParticles(exposed ? ModParticles.RPG_SPATIAL_RIFT.get() : ParticleTypes.PORTAL,
                center.x, center.y, center.z, exposed ? 6 : 4,
                0.28D + stress * 0.28D, 0.42D + stress * 0.34D, 0.28D + stress * 0.28D, exposed ? 0.018D : 0.012D);
        if (exposed && healthRatio < 0.35D && time % 8L == 0L) {
            hub.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z,
                    18, 0.9D, 0.65D, 0.9D, 0.035D);
            hub.playSound(null, raidCorePos(), SoundEvents.RESPAWN_ANCHOR_AMBIENT, SoundSource.BLOCKS, 0.32F, 0.68F);
        }
    }

    private static void maybeSync(MinecraftServer server, ServerLevel hub, HubRaidSavedData data, long now) {
        if (now - data.lastSyncTick < 20L) {
            return;
        }
        data.lastSyncTick = now;
        data.setDirty();
        syncAll(server, data, hub);
    }

    private static void syncAll(MinecraftServer server, HubRaidSavedData data, ServerLevel hub) {
        SyncHubRaidEventPacket packet = packetFor(data, hub);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            RpgNetworkBridge.sendToPlayer(player, packet);
        }
    }

    private static void syncTo(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        ServerLevel hub = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        HubRaidSavedData data = HubRaidSavedData.get(server);
        if (hub == null || !data.active) {
            RpgNetworkBridge.sendToPlayer(player, SyncHubRaidEventPacket.inactive());
            return;
        }
        RpgNetworkBridge.sendToPlayer(player, packetFor(data, hub));
    }

    private static void syncInactive(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            RpgNetworkBridge.sendToPlayer(player, SyncHubRaidEventPacket.inactive());
        }
    }

    private static SyncHubRaidEventPacket packetFor(HubRaidSavedData data, ServerLevel hub) {
        if (!data.active) {
            return SyncHubRaidEventPacket.inactive();
        }
        long now = hub.getGameTime();
        ServerLevel combat = raidCombatLevel(hub.getServer());
        ServerLevel defenseHub = realHubLevel(hub);
        int living = combat == null ? countLivingRaidMobs(hub) : countLivingRaidMobs(combat);
        String title = "空島突襲：靈潮守島戰";
        String objective;
        String line1;
        if (data.paused) {
            objective = "暫停中：等待玩家上線";
            line1 = "波次暫停 | 怪物 " + living;
        } else if (data.warning) {
            objective = "等待挑戰：剩餘 " + formatDurationSeconds(seconds(data.warningEndTick - now));
            line1 = "首次進入即開戰 | 開戰後 30 分鐘內可重複進入";
        } else {
            objective = (data.waveIndex >= TOTAL_WAVES
                    ? "最終波：擊敗靈潮破界者"
                    : "第 " + data.waveIndex + " / " + TOTAL_WAVES + " 波")
                    + " | 戰鬥 " + formatCombatClock(data.raidEndTick - now);
            line1 = "怪物 " + living + " | 剩餘批次 " + data.batchesRemaining
                    + " | 下一批 " + seconds(data.nextBatchTick - now) + " 秒";
        }
        if (data.coreExposed && !data.paused && !data.warning) {
            objective = "核心暴露：守住倒影核心 | 戰鬥 " + formatCombatClock(data.raidEndTick - now);
            line1 = "怪物 " + living + " | 剩餘批次 " + data.batchesRemaining
                    + " | 下一批 " + seconds(data.nextBatchTick - now) + " 秒";
        }
        if (data.coreExposed) {
            String supply = HubSpiritPoolSavedData.get(defenseHub).liquid() > 0 ? "正常" : "不足";
            String line2 = "核心 " + data.coreHealth + "/" + Math.max(1, data.coreMax)
                    + " | 護罩已破裂"
                    + " | 供能 " + supply;
            float progress = data.coreMax <= 0 ? 0.0F : (float) data.coreHealth / data.coreMax;
            float crackProgress = 1.0F - progress;
            return SyncHubRaidEventPacket.active(title, objective, line1, line2, progress, crackProgress);
        }
        String supply = data.warning
                ? "警戒：工具耗時 x1.25"
                : HubSpiritPoolSavedData.get(defenseHub).liquid() > 0 ? "正常" : "不足";
        String line2 = "護罩 " + data.shieldHealth + "/" + data.effectiveShieldMax()
                + " | 裂痕 " + crackPercent(data) + "%"
                + " | 供能 " + supply;
        float progress = data.effectiveShieldMax() <= 0 ? 0.0F : (float) data.shieldHealth / data.effectiveShieldMax();
        float crackProgress = data.shieldMax <= 0 ? 0.0F : (float) data.shieldCrack / (data.shieldMax * MAX_CRACK_PERCENT / 100.0F);
        return SyncHubRaidEventPacket.active(title, objective, line1, line2, progress, crackProgress);
    }

    private static void broadcastPortalWarningHint(MinecraftServer server) {
        broadcast(server, Component.literal("提示：空島已進入警戒。可在 12 小時內自行決定何時穿越聚靈池旁的倒影傳送門；首次進入後開始 30 分鐘戰鬥。")
                .withStyle(ChatFormatting.AQUA));
    }

    private static void broadcastPortalCombatHint(MinecraftServer server) {
        broadcast(server, Component.literal("提示：空島突襲已開始。核心尚存且 30 分鐘倒數未結束時，玩家可重複穿越倒影傳送門增援；戰鬥結束前靈能工具工作耗時維持 1.25 倍。")
                .withStyle(ChatFormatting.GOLD));
    }

    private static void broadcast(MinecraftServer server, Component message) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.sendSystemMessage(message);
        }
    }

    private static BlockPos shieldCenter() {
        return new BlockPos(HubIslandGenerator.CENTER_X, HubIslandGenerator.TOP_Y + 8, HubIslandGenerator.CENTER_Z - 34);
    }

    private static BlockPos raidCorePos() {
        return new BlockPos(HubIslandGenerator.CENTER_X, HubIslandGenerator.TOP_Y + 1, HubIslandGenerator.CENTER_Z - 26);
    }

    public static BlockPos getRaidCorePlayerEntryPos() {
        return raidCorePos().south(2);
    }

    private static Vec3 raidCoreAttackCenter() {
        return Vec3.atCenterOf(raidCorePos()).add(0.0D, 0.45D, 0.0D);
    }

    private static BlockPos raidCoreEntrancePos() {
        return new BlockPos(HubIslandGenerator.CENTER_X, HubIslandGenerator.TOP_Y + 1, HubIslandGenerator.CENTER_Z - 20);
    }

    private static Vec3 raidCoreEntranceCenter() {
        return Vec3.atCenterOf(raidCoreEntrancePos());
    }

    private static boolean shouldRouteViaCoreEntrance(Mob mob, Vec3 core) {
        Vec3 entrance = raidCoreEntranceCenter();
        if (horizontalDistanceSqr(mob.position(), entrance) <= CORE_ENTRY_REACHED_RADIUS * CORE_ENTRY_REACHED_RADIUS) {
            return false;
        }
        boolean outsideBackWall = mob.getZ() < HubIslandGenerator.CENTER_Z - 40.0D;
        boolean farFromCore = horizontalDistanceSqr(mob.position(), core)
                > CORE_DIRECT_ROUTE_RADIUS * CORE_DIRECT_ROUTE_RADIUS;
        return outsideBackWall || farFromCore;
    }

    private static void moveMobTowardShield(ServerLevel hub, Mob mob, Vec3 center, long now) {
        moveMobTowardPosition(hub, mob, center, shieldCenter(), now);
    }

    private static void moveMobTowardRaidCore(ServerLevel hub, Mob mob, Vec3 core, long now) {
        BlockPos targetPos = shouldRouteViaCoreEntrance(mob, core) ? raidCoreEntrancePos() : raidCorePos();
        Vec3 target = targetPos.equals(raidCorePos()) ? core : Vec3.atCenterOf(targetPos);
        moveMobTowardPosition(hub, mob, target, targetPos, now);
    }

    private static void moveMobTowardPosition(ServerLevel hub, Mob mob, Vec3 target, BlockPos groundPos, long now) {
        if (!shouldUpdateRaidPath(mob, now)) {
            return;
        }
        mob.getNavigation().moveTo(target.x, groundYFor(hub, groundPos), target.z, mobSpeed(mob));
    }

    private static int groundYFor(ServerLevel hub, BlockPos pos) {
        for (int y = HubIslandGenerator.TOP_Y + 12; y >= HubIslandGenerator.TOP_Y - 8; y--) {
            BlockPos candidate = new BlockPos(pos.getX(), y, pos.getZ());
            if (canStandAt(hub, candidate)) {
                return y;
            }
        }
        return HubIslandGenerator.TOP_Y + 1;
    }

    private static BlockPos findSpawnPos(ServerLevel hub, BlockPos[] columns, RaidSpawnPlan plan) {
        for (int attempt = 0; attempt < columns.length; attempt++) {
            BlockPos base = columns[attempt];
            if (plan != null && !plan.ready(hub, base, hub.getGameTime())) return null;
            if (attempt == columns.length - 1) return base;
            for (int y = HubIslandGenerator.TOP_Y + 12; y >= HubIslandGenerator.TOP_Y - 8; y--) {
                BlockPos candidate = new BlockPos(base.getX(), y, base.getZ());
                if (canStandAt(hub, candidate)) return candidate;
            }
        }
        throw new IllegalStateException("Missing raid spawn fallback");
    }

    private static String raidDirectionName(int direction) {
        return switch (direction) {
            case 1 -> "南側";
            case 2 -> "西側";
            case 3 -> "北側";
            default -> "東側";
        };
    }

    private static void loadRaidActivityChunks(ServerLevel hub, HubRaidSavedData data) {
        if (hub.getGameTime() % RAID_ACTIVITY_CHUNK_INTERVAL_TICKS != 0L) {
            return;
        }
        BlockPos center = shieldCenter();
        loadChunkAround(hub, center, 2);
        int direction = data.raidDirection < 0 || data.raidDirection > 3 ? 0 : data.raidDirection;
        double angle = direction * Math.PI * 0.5D;
        for (int radius = 32; radius <= 112; radius += 16) {
            BlockPos pos = new BlockPos(
                    HubIslandGenerator.CENTER_X + (int) Math.round(Math.cos(angle) * radius),
                    HubIslandGenerator.TOP_Y + 1,
                    HubIslandGenerator.CENTER_Z + (int) Math.round(Math.sin(angle) * radius)
            );
            loadChunkAround(hub, pos, 1);
        }
    }

    private static void loadChunkAround(ServerLevel hub, BlockPos center, int radiusChunks) {
        int centerChunkX = center.getX() >> 4;
        int centerChunkZ = center.getZ() >> 4;
        for (int dx = -radiusChunks; dx <= radiusChunks; dx++) {
            for (int dz = -radiusChunks; dz <= radiusChunks; dz++) {
                int chunkX = centerChunkX + dx;
                int chunkZ = centerChunkZ + dz;
                if (hub.getChunkSource().getChunkNow(chunkX, chunkZ) != null) {
                    continue;
                }
                long key = packChunk(chunkX, chunkZ);
                if (QUEUED_RAID_CHUNKS.add(key)) {
                    PENDING_RAID_CHUNKS.addLast(key);
                }
            }
        }
    }

    private static void tickRaidChunkPreload(ServerLevel hub) {
        if (raidChunkFuture != null) {
            if (!raidChunkFuture.isDone()) {
                return;
            }
            if (com.yichede.yichederrpg.platform.TerrainChunkBridge.failed(raidChunkFuture)) {
                YiCheDeRPG.LOGGER.warn("Hub raid preload failed; dropping request {}", raidChunkInFlight);
            }
            QUEUED_RAID_CHUNKS.remove(raidChunkInFlight);
            raidChunkFuture = null;
            raidChunkInFlight = Long.MIN_VALUE;
        }
        while (!PENDING_RAID_CHUNKS.isEmpty()) {
            long key = PENDING_RAID_CHUNKS.removeFirst();
            int chunkX = unpackChunkX(key);
            int chunkZ = unpackChunkZ(key);
            if (hub.getChunkSource().getChunkNow(chunkX, chunkZ) != null) {
                QUEUED_RAID_CHUNKS.remove(key);
                continue;
            }
            raidChunkInFlight = key;
            raidChunkFuture = com.yichede.yichederrpg.platform.TerrainChunkBridge.preload(hub, chunkX, chunkZ);
            return;
        }
    }

    private static void clearRaidChunkQueue() {
        spawnPlan = null;
        TURRETS.resetVolley();
        PENDING_RAID_CHUNKS.clear();
        QUEUED_RAID_CHUNKS.clear();
        raidChunkFuture = null;
        raidChunkInFlight = Long.MIN_VALUE;
    }

    private static long packChunk(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    private static int unpackChunkX(long packed) {
        return (int) (packed >> 32);
    }

    private static int unpackChunkZ(long packed) {
        return (int) packed;
    }

    private static boolean canStandAt(ServerLevel hub, BlockPos pos) {
        BlockState below = hub.getBlockState(pos.below());
        return !below.getCollisionShape(hub, pos.below()).isEmpty()
                && hub.getBlockState(pos).getCollisionShape(hub, pos).isEmpty()
                && hub.getBlockState(pos.above()).getCollisionShape(hub, pos.above()).isEmpty();
    }

    private static ServerPlayer nearestDefender(ServerLevel hub, Mob mob) {
        AABB area = mob.getBoundingBox().inflate(10.0D, 4.0D, 10.0D);
        return hub.getEntitiesOfClass(ServerPlayer.class, area,
                        player -> player.isAlive() && !player.isCreative() && !player.isSpectator())
                .stream()
                .min(Comparator.comparingDouble(player -> player.distanceToSqr(mob)))
                .orElse(null);
    }

    private static int raidLevel(ServerLevel hub) {
        List<ServerPlayer> players = hub.players().stream()
                .filter(player -> !player.isSpectator())
                .toList();
        int base = PlayerEffectiveLevel.averageForDungeonScaling(players);
        ServerLevel defenseHub = realHubLevel(hub);
        int poolLevel = Math.max(1, HubSpiritPoolSavedData.get(defenseHub).level());
        int poolPressure = Math.min(Math.max(0, base / 8), Math.max(0, poolLevel - 1) * 2);
        return Math.max(1, base + poolPressure);
    }

    private static int raidBossLevel(ServerLevel hub) {
        int level = raidLevel(hub);
        int bonus = Math.max(3, Math.min(12, level / 10 + 2));
        return com.yichede.yichederrpg.boss.BossBalance.level(level + bonus);
    }

    private static int batchesForWave(int wave) {
        return switch (wave) {
            case 1 -> 4;
            case 2 -> 5;
            case 3 -> 6;
            default -> 5;
        };
    }

    private static int shieldDamage(Mob mob) {
        if (mob.getPersistentData().getBooleanOr(BOSS_TAG, false)) {
            return 95;
        }
        if (mob.getPersistentData().getBooleanOr(BREAKER_TAG, false)) {
            return 45;
        }
        return mob instanceof Ravager ? 38 : 18;
    }

    private static int coreDamage(Mob mob) {
        if (mob.getPersistentData().getBooleanOr(BOSS_TAG, false)) {
            return 110;
        }
        if (mob.getPersistentData().getBooleanOr(BREAKER_TAG, false)) {
            return 52;
        }
        return mob instanceof Ravager ? 44 : 22;
    }

    private static int crackDamage(Mob mob) {
        if (mob.getPersistentData().getBooleanOr(BOSS_TAG, false)) {
            return 12;
        }
        if (mob.getPersistentData().getBooleanOr(BREAKER_TAG, false)) {
            return 7;
        }
        return 2;
    }

    private static float guardDamage(Mob mob) {
        var attack = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        double base = attack == null ? 6.0D : attack.getValue();
        double multiplier = mob.getPersistentData().getBooleanOr(BOSS_TAG, false) ? 0.70D
                : mob.getPersistentData().getBooleanOr(BREAKER_TAG, false) ? 0.55D : 0.42D;
        return Math.max(2.0F, (float) (base * multiplier));
    }

    private static double mobSpeed(Mob mob) {
        if (mob.getPersistentData().getBooleanOr(BOSS_TAG, false)) {
            return 1.05D;
        }
        if (mob.getPersistentData().getBooleanOr(BREAKER_TAG, false)) {
            return 1.15D;
        }
        return 1.25D;
    }

    private static int countLivingRaidMobs(ServerLevel hub) {
        return livingRaidMobs(hub).size();
    }

    static int crackPercent(HubRaidSavedData data) {
        return data.shieldMax <= 0 ? 0 : Math.min(100, data.shieldCrack * 100 / data.shieldMax);
    }

    private static long seconds(long ticks) {
        return Math.max(0L, (ticks + 19L) / 20L);
    }

    private static String formatDurationSeconds(long totalSeconds) {
        if (totalSeconds <= 0L) {
            return "即將解除";
        }
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        if (hours > 0L) {
            return minutes > 0L ? hours + " 小時 " + minutes + " 分" : hours + " 小時";
        }
        if (minutes > 0L) {
            return seconds > 0L ? minutes + " 分 " + seconds + " 秒" : minutes + " 分";
        }
        return seconds + " 秒";
    }

    private static String formatCombatClock(long ticks) {
        long totalSeconds = seconds(ticks);
        long minutes = totalSeconds / 60L;
        long remainingSeconds = totalSeconds % 60L;
        return minutes + ":" + (remainingSeconds < 10L ? "0" : "") + remainingSeconds;
    }

    private static double horizontalDistanceSqr(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return dx * dx + dz * dz;
    }

    private static void scaleAttribute(Mob mob, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                       double multiplier, boolean healToFull) {
        var instance = mob.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.setBaseValue(Math.max(1.0D, instance.getBaseValue() * multiplier));
        if (healToFull) {
            mob.setHealth((float) instance.getBaseValue());
        }
    }

    @SuppressWarnings("unchecked")
    private static EntityType<? extends Mob>[] mobPool(int wave) {
        if (wave >= 3) {
            return new EntityType[]{EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.WITCH, EntityTypes.ENDERMAN};
        }
        if (wave == 2) {
            return new EntityType[]{EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.WITCH};
        }
        return new EntityType[]{EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER};
    }

    @SuppressWarnings("unchecked")
    private static EntityType<? extends Mob>[] breakerPool() {
        return new EntityType[]{EntityTypes.RAVAGER, EntityTypes.VINDICATOR, EntityTypes.HUSK};
    }
}
