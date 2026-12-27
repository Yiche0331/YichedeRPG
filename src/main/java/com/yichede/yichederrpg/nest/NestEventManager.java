package com.yichede.yichederrpg.nest;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.quest.QuestDifficulty;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.entity.NestCoreEntity;
import com.yichede.yichederrpg.entity.NestEliteEntity;
import com.yichede.yichederrpg.entity.NestRiftEntity;
import com.yichede.yichederrpg.experience.ExperienceBalance;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.network.packet.SyncNestEventPacket;
import com.yichede.yichederrpg.network.packet.SyncNestRiftMarkersPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.registry.ModEntities;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.PowerParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class NestEventManager {
    public static final String INSTANCE_TAG = "yichederrpg:nest_instance";
    public static final String EVENT_MOB_TAG = "yichederrpg:nest_event_mob";
    public static final String OUTER_GUARD_TAG = "yichederrpg:nest_outer_guard";
    public static final String ARENA_MOB_TAG = "yichederrpg:nest_arena_mob";
    public static final String ELITE_TAG = "yichederrpg:nest_elite";

    private static final String NEST_INSTANCE_DIMENSIONS_DIR = "dimensions/" + YiCheDeRPG.MOD_ID;
    private static final String NEST_INSTANCE_FOLDER_PREFIX = "nest_instance_";
    private static final int ARENA_Y = 80;
    private static final int ARENA_WALL_HEIGHT = 12;
    private static final double ARENA_BOUNDARY_GRACE = 0.08D;
    private static final double OUTER_GUARD_PATROL_RADIUS = 18.0D;
    private static final double OUTER_GUARD_ENGAGE_RADIUS = 24.0D;
    private static final double OUTER_GUARD_HARD_LEASH_RADIUS = 38.0D;
    private static final double OUTER_GUARD_PATROL_RADIUS_SQR = OUTER_GUARD_PATROL_RADIUS * OUTER_GUARD_PATROL_RADIUS;
    private static final double OUTER_GUARD_ENGAGE_RADIUS_SQR = OUTER_GUARD_ENGAGE_RADIUS * OUTER_GUARD_ENGAGE_RADIUS;
    private static final double OUTER_GUARD_HARD_LEASH_RADIUS_SQR = OUTER_GUARD_HARD_LEASH_RADIUS * OUTER_GUARD_HARD_LEASH_RADIUS;
    private static final double ENTRY_HUD_RANGE = 96.0D;
    private static final int LOCKED_RIFT_BEAM_COLOR = 0xA85CFF;
    private static final int UNLOCKED_RIFT_BEAM_COLOR = 0x55F0FF;
    private static final DustParticleOptions LOCKED_RIFT_DUST =
            new DustParticleOptions(LOCKED_RIFT_BEAM_COLOR, 1.12F);
    private static final DustParticleOptions UNLOCKED_RIFT_DUST =
            new DustParticleOptions(UNLOCKED_RIFT_BEAM_COLOR, 0.98F);
    private static final double ELITE_HEALTH_MULTIPLIER = 1.6D;
    private static final double ELITE_ATTACK_MULTIPLIER = 1.0D;
    private static final int ARENA_EMERGENCY_CAP_BUFFER = 8;
    private static final int MOB_SET_CLEANUP_INTERVAL_TICKS = 10;
    private static final int ARENA_RECONCILE_INTERVAL_TICKS = 100;
    private static final int ARENA_CONTAINMENT_INTERVAL_TICKS = 5;
    private static final Random RANDOM = new Random();
    private static final Map<String, NestInstance> INSTANCES = new ConcurrentHashMap<>();
    private static final Map<UUID, ReturnPoint> PLAYER_RETURN_POINTS = new ConcurrentHashMap<>();
    private static final Set<UUID> PLAYERS_WITH_HUD = ConcurrentHashMap.newKeySet();
    private static boolean staleWorldCleanupDone = false;

    private NestEventManager() {
    }

    public static void clear() {
        INSTANCES.clear();
        PLAYER_RETURN_POINTS.clear();
        PLAYERS_WITH_HUD.clear();
        staleWorldCleanupDone = false;
    }

    public static void onServerStopping(MinecraftServer server) {
        returnPlayersFromNestInstances(server);
        clear();
    }

    public static void cleanupNestInstanceDimensionFolders(MinecraftServer server, String phase) {
        Path dimensionsPath = server.getWorldPath(LevelResource.ROOT).resolve(NEST_INSTANCE_DIMENSIONS_DIR);
        File folder = dimensionsPath.toFile();
        int deleted = 0;
        if (folder.exists()) {
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (!isDisposableNestInstanceFolder(file, dimensionsPath)) {
                        continue;
                    }
                    try {
                        FileUtils.deleteDirectory(file);
                        deleted++;
                    } catch (IOException e) {
                        YiCheDeRPG.LOGGER.warn("[Nest] Failed to delete nest instance dimension folder {} during {}", file.getName(), phase, e);
                    }
                }
            }
        }
        if (deleted > 0) {
            YiCheDeRPG.LOGGER.info("[Nest] Deleted {} nest instance dimension folders during {}", deleted, phase);
        }
    }

    private static boolean isDisposableNestInstanceFolder(File file, Path dimensionsPath) {
        if (!file.isDirectory()) {
            return false;
        }
        Path root = dimensionsPath.toAbsolutePath().normalize();
        Path target = file.toPath().toAbsolutePath().normalize();
        if (!root.equals(target.getParent())) {
            return false;
        }
        String name = file.getName();
        if (!name.startsWith(NEST_INSTANCE_FOLDER_PREFIX)) {
            return false;
        }
        if (name.length() != NEST_INSTANCE_FOLDER_PREFIX.length() + 2) {
            return false;
        }
        try {
            int index = Integer.parseInt(name.substring(NEST_INSTANCE_FOLDER_PREFIX.length()));
            return index >= 1 && index <= ModDimensions.NEST_INSTANCE_POOL_SIZE;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static void tick(MinecraftServer server) {
        if (!staleWorldCleanupDone) {
            cleanupStaleWorldEntities(server);
            staleWorldCleanupDone = true;
        }

        if (!RPGConfig.INSTANCE.enableMonsterNests.get()) {
            return;
        }

        int tick = server.getTickCount();
        if (tick % Math.max(20, RPGConfig.INSTANCE.nestSpawnCheckIntervalSeconds.get() * 20) == 0) {
            trySpawnRifts(server);
        }

        for (NestInstance instance : new ArrayList<>(INSTANCES.values())) {
            tickInstance(server, instance);
        }

        if (tick % 20 == 0) {
            syncHud(server);
            syncRiftMarkers(server);
        }
    }

    public static void tickRiftEntity(NestRiftEntity rift) {
        if (!(rift.level() instanceof ServerLevel level)) {
            return;
        }
        NestInstance instance = INSTANCES.get(rift.getInstanceId());
        if (instance == null) {
            rift.discard();
            return;
        }

        if (rift.getMode() == NestRiftEntity.MODE_ENTRANCE && level.getGameTime() % 5 == 0) {
            renderEntranceBeam(level, rift);
        }
    }

    public static void tickCoreEntity(NestCoreEntity core) {
        NestInstance instance = INSTANCES.get(core.getInstanceId());
        if (instance == null) {
            core.discard();
            return;
        }
        instance.coreUuid = core.getUUID();
        instance.coreHealth = core.getHealthValue();
        instance.coreMaxHealth = core.getMaxHealthValue();
    }

    public static void handleRiftInteract(ServerPlayer player, NestRiftEntity rift) {
        NestInstance instance = INSTANCES.get(rift.getInstanceId());
        if (instance == null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("這道裂縫已經失去穩定性。"), false);
            rift.discard();
            return;
        }
        if (!rift.isUnlocked()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("裂縫仍被怪物守衛封印，先清除周圍守衛。"), false);
            return;
        }
        enterArena(player, instance);
    }

    public static void leaveArena(ServerPlayer player, String instanceId) {
        NestInstance instance = INSTANCES.get(instanceId);
        if (instance == null) {
            instance = findInstanceAtArena(player.level(), player.blockPosition()).orElse(null);
        }
        UUID playerId = player.getUUID();
        ReturnPoint returnPoint = instance != null ? instance.returnPoints.remove(playerId) : null;
        if (returnPoint == null) {
            returnPoint = PLAYER_RETURN_POINTS.remove(playerId);
        } else {
            PLAYER_RETURN_POINTS.remove(playerId);
        }
        if (returnPoint != null) {
            ServerLevel returnLevel = player.level().getServer().getLevel(returnPoint.dimension());
            if (returnLevel != null) {
                Vec3 pos = returnPoint.position();
                player.teleportTo(returnLevel, pos.x, pos.y, pos.z, Set.<Relative>of(), returnPoint.yRot(), returnPoint.xRot(), false);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("已離開怪物巢穴，返回進入前的位置。"), false);
                return;
            }
        }
        ServerLevel overworld = player.level().getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }
        BlockPos exitPos = instance != null ? safeReturnPos(overworld, instance.entryPos) : overworld.getRespawnData().pos();
        player.teleportTo(overworld, exitPos.getX() + 0.5D, exitPos.getY(), exitPos.getZ() + 0.5D, Set.<Relative>of(), player.getYRot(), player.getXRot(), false);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("你離開了怪物巢穴。"), false);
    }

    public static boolean handleCoreHit(ServerPlayer attacker, NestCoreEntity core) {
        NestInstance instance = INSTANCES.get(core.getInstanceId());
        if (instance == null || instance.completed) {
            core.discard();
            return false;
        }
        if (attacker != null) {
            instance.participants.add(attacker.getUUID());
        }
        if (!core.isVulnerable()) {
            if (attacker != null && attacker.level().getGameTime() % 10 == 0) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(attacker, Component.literal("巢穴核心仍被怪物保護。"), true);
            }
            return false;
        }

        int health = Math.max(0, core.getHealthValue() - 1);
        core.setHealthValue(health);
        instance.coreHealth = health;
        playCoreHitEffects(core);
        if (health <= 0) {
            if (instance.mode == NestMode.CLEAR) {
                if (core.level() instanceof ServerLevel level) {
                    complete(instance, level.getServer());
                }
            } else {
                core.discard();
                instance.phase = NestPhase.ELITE;
                instance.coreDestroyed = true;
                if (core.level() instanceof ServerLevel level) {
                    spawnElite(level, instance);
                    broadcastToParticipants(level, instance, Component.literal("巢穴核心已破壞，史詩級巢穴精英出現了！"));
                }
            }
        }
        return true;
    }

    public static void onMobDeath(Mob mob, ServerPlayer killer) {
        String id = mob.getPersistentData().getStringOr(INSTANCE_TAG, "");
        if (id.isBlank()) {
            return;
        }
        NestInstance instance = INSTANCES.get(id);
        if (instance == null) {
            return;
        }
        if (killer != null) {
            instance.participants.add(killer.getUUID());
        }
        UUID mobUuid = mob.getUUID();
        instance.mobUuids.remove(mobUuid);

        if (mob.getPersistentData().getBooleanOr(OUTER_GUARD_TAG, false)) {
            instance.outerGuardUuids.remove(mobUuid);
            instance.outerRemaining = Math.max(0, instance.outerGuardUuids.size());
            if (instance.outerRemaining <= 0) {
                if (mob.level() instanceof ServerLevel level) {
                    unlockEntrance(level, instance);
                }
            }
            return;
        }

        if (mob.getPersistentData().getBooleanOr(ELITE_TAG, false)) {
            if (mob.level() instanceof ServerLevel level) {
                complete(instance, level.getServer());
            }
            return;
        }

        if (instance.mode == NestMode.CLEAR && mob.getPersistentData().getBooleanOr(ARENA_MOB_TAG, false)) {
            instance.clearRemaining = Math.max(0, instance.clearRemaining - 1);
            if (instance.clearRemaining <= 0) {
                if (mob.level() instanceof ServerLevel level) {
                    makeCoreVulnerable(level, instance);
                }
            }
        }
    }

    public static void onPlayerLogin(ServerPlayer player) {
        RpgNetworkBridge.sendToPlayer(player, SyncNestEventPacket.inactive());
        if (player.level() instanceof ServerLevel level
                && ModDimensions.isNestInstanceDimension(level.dimension())
                && findInstanceAtArena(level, player.blockPosition()).isEmpty()) {
            teleportToFallbackReturn(player, null, true);
        }
    }

    public static void onPlayerLogout(ServerPlayer player) {
        PLAYERS_WITH_HUD.remove(player.getUUID());
    }

    public static boolean isNestEventMob(Mob mob) {
        return mob.getPersistentData().getBooleanOr(EVENT_MOB_TAG, false);
    }

    private static void trySpawnRifts(MinecraftServer server) {
        int active = (int) INSTANCES.values().stream().filter(instance -> !instance.completed).count();
        int max = Math.max(0, RPGConfig.INSTANCE.nestMaxActiveRifts.get());
        if (active >= max) {
            return;
        }

        List<ServerPlayer> players = server.getPlayerList().getPlayers().stream()
                .filter(player -> player.level().dimension() == Level.OVERWORLD)
                .filter(player -> !player.isSpectator())
                .toList();
        if (players.isEmpty()) {
            return;
        }

        for (ServerPlayer player : players) {
            if (INSTANCES.size() >= max) {
                return;
            }
            if (RANDOM.nextDouble() > RPGConfig.INSTANCE.nestSpawnChance.get()) {
                continue;
            }
            if (spawnRiftNear(player)) {
                return;
            }
        }
    }

    private static void renderEntranceBeam(ServerLevel level, NestRiftEntity rift) {
        double x = rift.getX();
        double y = rift.getY() + 1.0D;
        double z = rift.getZ();
        DustParticleOptions riftDust = rift.isUnlocked() ? UNLOCKED_RIFT_DUST : LOCKED_RIFT_DUST;

        level.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), x, y, z, 8, 0.52D, 0.75D, 0.52D, 0.025D);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y, z, 8, 0.58D, 0.8D, 0.58D, 0.035D);
        level.sendParticles(ParticleTypes.PORTAL, x, y + 0.2D, z, 8, 0.42D, 0.65D, 0.42D, 0.075D);

        for (int i = 0; i < 10; i++) {
            double angle = level.getGameTime() * 0.12D + i * (Math.PI * 2.0D / 10.0D);
            double radius = 0.72D + Math.sin(level.getGameTime() * 0.05D + i) * 0.04D;
            level.sendParticles(riftDust,
                    x + Math.cos(angle) * radius,
                    y + 0.12D + (i % 3) * 0.10D,
                    z + Math.sin(angle) * radius,
                    1, 0.015D, 0.015D, 0.015D, 0.0D);
            if (i % 3 == 0) {
                level.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(),
                        x + Math.cos(angle + 0.35D) * (radius * 0.82D),
                        y + 0.2D,
                        z + Math.sin(angle + 0.35D) * (radius * 0.82D),
                        1, 0.02D, 0.02D, 0.02D, 0.002D);
            }
        }
    }

    private static boolean spawnRiftNear(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }

        for (int attempt = 0; attempt < 20; attempt++) {
            BlockPos pos = randomSurfacePos(level, player.blockPosition());
            if (pos == null || tooCloseToExisting(pos)) {
                continue;
            }
            String id = UUID.randomUUID().toString();
            NestRiftEntity rift = new NestRiftEntity(level, Vec3.atBottomCenterOf(pos).add(0.0D, 0.05D, 0.0D),
                    id, NestRiftEntity.MODE_ENTRANCE, false);
            rift.setCustomName(Component.literal("怪物巢穴裂縫"));
            rift.setCustomNameVisible(true);
            rift.setGlowingTag(true);
            level.addFreshEntity(rift);

            NestInstance instance = new NestInstance(id, pos, rift.getUUID(), PlayerEffectiveLevel.forDungeonScaling(player), level.getGameTime());
            INSTANCES.put(id, instance);
            spawnOuterGuards(level, instance);
            level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.HOSTILE, 1.2F, 0.55F);
            broadcastNearby(level, pos, Component.literal("附近出現了怪物巢穴裂縫，清除守衛後可以進入。"), 128.0D);
            return true;
        }
        return false;
    }

    public static Optional<BlockPos> summonEntranceRift(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return Optional.empty();
        }

        Optional<BlockPos> spawnPos = directRiftSpawnPos(level, player.blockPosition());
        if (spawnPos.isEmpty()) {
            return Optional.empty();
        }

        BlockPos pos = spawnPos.get();
        String id = UUID.randomUUID().toString();
        NestRiftEntity rift = new NestRiftEntity(level, Vec3.atBottomCenterOf(pos).add(0.0D, 0.05D, 0.0D),
                id, NestRiftEntity.MODE_ENTRANCE, false);
        rift.setCustomName(Component.literal("怪物巢穴裂縫"));
        rift.setCustomNameVisible(true);
        rift.setGlowingTag(true);
        level.addFreshEntity(rift);

        NestInstance instance = new NestInstance(id, pos, rift.getUUID(), PlayerEffectiveLevel.forDungeonScaling(player), level.getGameTime());
        INSTANCES.put(id, instance);
        spawnOuterGuards(level, instance);
        level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.HOSTILE, 1.2F, 0.55F);
        broadcastNearby(level, pos, Component.literal("怪物巢穴裂縫已被呼叫，清除守衛後可以進入。"), 128.0D);
        return Optional.of(pos);
    }

    private static Optional<BlockPos> directRiftSpawnPos(ServerLevel level, BlockPos origin) {
        for (int radius = 0; radius <= 8; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }

                    int x = origin.getX() + dx;
                    int z = origin.getZ() + dz;
                    BlockPos sameY = new BlockPos(x, origin.getY(), z);
                    if (isValidNestGround(level, sameY)) {
                        return Optional.of(sameY);
                    }

                    int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    BlockPos surface = new BlockPos(x, surfaceY, z);
                    if (isValidNestGround(level, surface)) {
                        return Optional.of(surface);
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static BlockPos randomSurfacePos(ServerLevel level, BlockPos origin) {
        int min = Math.max(24, RPGConfig.INSTANCE.nestSpawnMinDistance.get());
        int max = Math.max(min + 1, RPGConfig.INSTANCE.nestSpawnMaxDistance.get());
        double angle = RANDOM.nextDouble() * Math.PI * 2.0D;
        int distance = min + RANDOM.nextInt(max - min + 1);
        int x = origin.getX() + Mth.floor(Math.cos(angle) * distance);
        int z = origin.getZ() + Mth.floor(Math.sin(angle) * distance);
        if (!level.hasChunk(x >> 4, z >> 4)) {
            return null;
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= level.getMinY() || y >= level.getMaxY() - 4) {
            return null;
        }
        BlockPos pos = new BlockPos(x, y, z);
        if (!isValidNestGround(level, pos)) {
            return null;
        }
        return pos;
    }

    private static boolean tooCloseToExisting(BlockPos pos) {
        for (NestInstance instance : INSTANCES.values()) {
            if (instance.entryPos.distSqr(pos) < 160.0D * 160.0D) {
                return true;
            }
        }
        return false;
    }

    private static void spawnOuterGuards(ServerLevel level, NestInstance instance) {
        int min = Math.max(0, RPGConfig.INSTANCE.nestOuterGuardMin.get());
        int max = Math.max(min, RPGConfig.INSTANCE.nestOuterGuardMax.get());
        int count = min + (max > min ? RANDOM.nextInt(max - min + 1) : 0);
        for (int i = 0; i < count; i++) {
            BlockPos spawnPos = randomGroundNear(level, instance.entryPos, 5, 12);
            Mob mob = createNestMob(level, instance.level, rollOuterRarity(), false);
            if (mob == null) {
                continue;
            }
            mob.snapTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, RANDOM.nextFloat() * 360.0F, 0.0F);
            tagMob(mob, instance.id, OUTER_GUARD_TAG);
            level.addFreshEntity(mob);
            instance.outerGuardUuids.add(mob.getUUID());
        }
        instance.outerRemaining = instance.outerGuardUuids.size();
        if (instance.outerRemaining <= 0) {
            unlockEntrance(level, instance);
        }
    }

    private static void enterArena(ServerPlayer player, NestInstance instance) {
        MinecraftServer server = player.level().getServer();
        ServerLevel arenaLevel = arenaLevelForEntry(server, instance);
        if (arenaLevel == null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("巢穴異空間尚未載入。"), false);
            return;
        }
        if (!instance.arenaBuilt) {
            setupArena(arenaLevel, instance);
        }
        instance.participants.add(player.getUUID());
        ReturnPoint returnPoint = captureReturnPoint(player);
        instance.returnPoints.put(player.getUUID(), returnPoint);
        PLAYER_RETURN_POINTS.put(player.getUUID(), returnPoint);
        BlockPos spawn = instance.arenaCenter.offset(0, 1, 13);
        player.teleportTo(arenaLevel, spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D, Set.<Relative>of(), 180.0F, 0.0F, false);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("你踏入了怪物巢穴異空間。"), false);
        RpgNetworkBridge.sendToPlayer(player, hudPacketFor(player, instance));
    }

    private static void setupArena(ServerLevel level, NestInstance instance) {
        instance.arenaIndex = 0;
        instance.arenaCenter = new BlockPos(0, ARENA_Y, 0);
        discardArenaOverlapEntities(level, instance.arenaCenter, arenaSize());
        buildBedrockArena(level, instance.arenaCenter, arenaSize());
        instance.mode = RANDOM.nextBoolean() ? NestMode.CLEAR : NestMode.SPAWNER;
        instance.phase = NestPhase.FIGHTING;
        instance.arenaBuilt = true;
        instance.lastActiveGameTime = level.getGameTime();

        int maxHealth = instance.mode == NestMode.CLEAR
                ? RPGConfig.INSTANCE.nestClearCoreHealth.get()
                : RPGConfig.INSTANCE.nestSpawnerCoreHealth.get();
        NestCoreEntity core = new NestCoreEntity(level, Vec3.atBottomCenterOf(instance.arenaCenter).add(0.0D, 1.0D, 0.0D),
                instance.id, maxHealth, instance.mode == NestMode.SPAWNER);
        core.setCustomName(Component.literal("巢穴核心"));
        core.setCustomNameVisible(true);
        level.addFreshEntity(core);
        instance.coreUuid = core.getUUID();
        instance.coreHealth = maxHealth;
        instance.coreMaxHealth = maxHealth;

        NestRiftEntity exit = new NestRiftEntity(level, Vec3.atBottomCenterOf(instance.arenaCenter.offset(0, 1, 16)),
                instance.id, NestRiftEntity.MODE_EXIT, true);
        exit.setCustomName(Component.literal("離開巢穴"));
        exit.setCustomNameVisible(true);
        level.addFreshEntity(exit);
        instance.exitUuid = exit.getUUID();

        if (instance.mode == NestMode.CLEAR) {
            int min = Math.max(1, RPGConfig.INSTANCE.nestClearMonsterMin.get());
            int max = Math.max(min, RPGConfig.INSTANCE.nestClearMonsterMax.get());
            instance.clearTarget = min + RANDOM.nextInt(max - min + 1);
            instance.clearRemaining = instance.clearTarget;
            instance.rewardMultiplier = 1.0D + (instance.clearTarget - min) / (double) Math.max(1, max - min);
            spawnArenaMobs(level, instance, instance.clearTarget, false);
        } else {
            instance.rewardMultiplier = 1.45D;
            spawnSpawnerWave(level, instance);
            instance.nextWaveTicks = waveIntervalTicks();
        }

        level.playSound(null, instance.arenaCenter, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 0.85F, 0.82F);
    }

    private static ServerLevel arenaLevelForEntry(MinecraftServer server, NestInstance instance) {
        if (instance.arenaLevelKey == null) {
            Optional<ResourceKey<Level>> levelKey = findAvailableArenaLevel(server);
            if (levelKey.isEmpty()) {
                return null;
            }
            instance.arenaLevelKey = levelKey.get();
        }
        return arenaLevel(server, instance);
    }

    private static ServerLevel arenaLevel(MinecraftServer server, NestInstance instance) {
        if (instance.arenaLevelKey == null) {
            return null;
        }
        return server.getLevel(instance.arenaLevelKey);
    }

    private static Optional<ResourceKey<Level>> findAvailableArenaLevel(MinecraftServer server) {
        Set<ResourceKey<Level>> used = new HashSet<>();
        for (NestInstance instance : INSTANCES.values()) {
            if (instance.arenaBuilt && instance.arenaLevelKey != null) {
                used.add(instance.arenaLevelKey);
            }
        }
        for (ResourceKey<Level> levelKey : ModDimensions.nestInstanceLevels()) {
            if (!used.contains(levelKey) && server.getLevel(levelKey) != null) {
                return Optional.of(levelKey);
            }
        }
        return Optional.empty();
    }

    private static boolean isInstanceArenaLevel(ServerLevel level, NestInstance instance) {
        return instance.arenaBuilt
                && instance.arenaLevelKey != null
                && level.dimension().equals(instance.arenaLevelKey);
    }

    private static void buildBedrockArena(ServerLevel level, BlockPos center, int size) {
        int half = size / 2;
        int minX = center.getX() - half;
        int maxX = minX + size - 1;
        int minZ = center.getZ() - half;
        int maxZ = minZ + size - 1;
        int floorY = center.getY();
        int wallMinX = minX - 1;
        int wallMaxX = maxX + 1;
        int wallMinZ = minZ - 1;
        int wallMaxZ = maxZ + 1;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = floorY; y <= floorY + ARENA_WALL_HEIGHT; y++) {
            for (int x = wallMinX; x <= wallMaxX; x++) {
                for (int z = wallMinZ; z <= wallMaxZ; z++) {
                    boolean floor = y == floorY;
                    boolean wall = x == wallMinX || x == wallMaxX || z == wallMinZ || z == wallMaxZ;
                    pos.set(x, y, z);
                    level.setBlock(pos, floor || wall ? Blocks.BEDROCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    private static void tickInstance(MinecraftServer server, NestInstance instance) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        ServerLevel arena = instance.arenaBuilt ? arenaLevel(server, instance) : null;
        ServerLevel level = instance.arenaBuilt ? arena : overworld;
        if (level == null) {
            return;
        }

        long now = level.getGameTime();
        if (now % MOB_SET_CLEANUP_INTERVAL_TICKS == 0L) {
            if (overworld != null) {
                refreshOuterGuardState(overworld, instance);
                keepOuterGuardsNearEntrance(overworld, instance);
            }
            if (arena != null) {
                cleanupArenaMobSet(arena, instance);
            }
        }
        List<ServerPlayer> arenaPlayers = instance.arenaBuilt ? playersInArena(level, instance) : List.of();
        if (!arenaPlayers.isEmpty()) {
            instance.lastActiveGameTime = now;
        }
        if (isInstanceArenaLevel(level, instance)) {
            if (now % ARENA_RECONCILE_INTERVAL_TICKS == 0L) {
                reconcileArenaMobs(level, instance);
            }
            if (now % ARENA_CONTAINMENT_INTERVAL_TICKS == 0L) {
                keepArenaMobsInside(level, instance);
            }
        }

        if (instance.completed) {
            if (arenaPlayers.isEmpty() && now - instance.completedGameTime > 20 * 30) {
                cleanupInstance(server, instance);
            }
            return;
        }

        if (!instance.arenaBuilt && now - instance.createdGameTime > RPGConfig.INSTANCE.nestRiftLifetimeSeconds.get() * 20L) {
            cleanupInstance(server, instance);
            return;
        }

        if (instance.arenaBuilt && now - instance.lastActiveGameTime > RPGConfig.INSTANCE.nestArenaTimeoutSeconds.get() * 20L) {
            broadcastToParticipants(level, instance, Component.literal("怪物巢穴因長時間無人挑戰而崩解。"));
            cleanupInstance(server, instance);
            return;
        }

        if (instance.arenaBuilt && instance.mode == NestMode.SPAWNER && instance.phase == NestPhase.FIGHTING && !instance.coreDestroyed) {
            tickSpawnerMode(level, instance);
        }
    }

    private static void tickSpawnerMode(ServerLevel level, NestInstance instance) {
        int cap = spawnerMonsterCap(level, instance);
        int living = countLivingArenaMobs(level, instance);
        if (living >= cap) {
            instance.waveBlockedByCap = true;
            instance.nextWaveTicks = Math.min(instance.nextWaveTicks, 20);
            return;
        }

        instance.waveBlockedByCap = false;
        instance.nextWaveTicks--;
        if (instance.nextWaveTicks <= 0) {
            spawnSpawnerWave(level, instance);
            instance.nextWaveTicks = waveIntervalTicks();
        }
    }

    private static void spawnSpawnerWave(ServerLevel level, NestInstance instance) {
        int cap = spawnerMonsterCap(level, instance);
        int living = countLivingArenaMobs(level, instance);
        if (living >= cap) {
            instance.waveBlockedByCap = true;
            return;
        }
        int min = Math.max(1, RPGConfig.INSTANCE.nestSpawnerWaveMonsterMin.get());
        int max = Math.max(min, RPGConfig.INSTANCE.nestSpawnerWaveMonsterMax.get());
        int count = min + RANDOM.nextInt(max - min + 1);
        count = Math.min(count, cap - living);
        spawnArenaMobs(level, instance, count, false);
        level.playSound(null, instance.arenaCenter, SoundEvents.TRIAL_SPAWNER_SPAWN_MOB, SoundSource.HOSTILE, 1.0F, 0.85F);
    }

    private static void spawnArenaMobs(ServerLevel level, NestInstance instance, int count, boolean elite) {
        for (int i = 0; i < count; i++) {
            Mob mob = createNestMob(level, instance.level, elite ? Rarity.EPIC : rollArenaRarity(), elite);
            if (mob == null) {
                continue;
            }
            BlockPos spawnPos = randomArenaSpawn(instance);
            placeArenaMob(mob, spawnPos);
            tagMob(mob, instance.id, elite ? ELITE_TAG : ARENA_MOB_TAG);
            mob.setTarget(nearestArenaPlayer(level, instance, spawnPos).orElse(null));
            level.addFreshEntity(mob);
            instance.mobUuids.add(mob.getUUID());
        }
    }

    private static void spawnElite(ServerLevel level, NestInstance instance) {
        spawnArenaMobs(level, instance, 1, true);
        LightningBolt lightning = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
        if (lightning != null) {
            lightning.setVisualOnly(true);
            lightning.snapTo(Vec3.atBottomCenterOf(instance.arenaCenter).add(0.0D, 1.0D, 0.0D));
            level.addFreshEntity(lightning);
        }
    }

    private static Mob createNestMob(ServerLevel level, int mobLevel, Rarity rarity, boolean elite) {
        Mob mob;
        if (elite) {
            int variant = RANDOM.nextInt(4);
            NestEliteEntity nestElite = ModEntities.nestEliteType(variant).create(level, EntitySpawnReason.EVENT);
            if (nestElite == null) {
                return null;
            }
            nestElite.setVariant(variant);
            mob = nestElite;
        } else {
            EntityType<? extends Mob> type = mobPool()[RANDOM.nextInt(mobPool().length)];
            mob = type.create(level, EntitySpawnReason.EVENT);
        }
        if (mob == null) {
            return null;
        }
        mob.setPersistenceRequired();
        RPGSystemAPI.getMonsterAPI().ifPresent(api -> api.initializeMonster(mob, mobLevel, rarity));
        if (elite) {
            Component name = mob instanceof NestEliteEntity nestElite
                    ? nestElite.variantNameComponent()
                    : Component.translatable("entity.yichederrpg.nest_elite");
            mob.setCustomName(Component.empty()
                    .append(Component.literal("["))
                    .append(Rarity.EPIC.getDisplayComponent())
                    .append(Component.literal("] "))
                    .append(name));
            mob.setCustomNameVisible(true);
            var health = mob.getAttribute(Attributes.MAX_HEALTH);
            if (health != null) {
                health.setBaseValue(health.getBaseValue() * ELITE_HEALTH_MULTIPLIER);
                mob.setHealth((float) health.getBaseValue());
            }
            var attack = mob.getAttribute(Attributes.ATTACK_DAMAGE);
            if (attack != null) {
                attack.setBaseValue(attack.getBaseValue() * ELITE_ATTACK_MULTIPLIER);
            }
        }
        return mob;
    }

    private static void tagMob(Mob mob, String instanceId, String roleTag) {
        mob.getPersistentData().putString(INSTANCE_TAG, instanceId);
        mob.getPersistentData().putBoolean(EVENT_MOB_TAG, true);
        mob.getPersistentData().putBoolean(roleTag, true);
        mob.getPersistentData().putBoolean("yichederrpg:silent_despawn", true);
        applyNestMobMarker(mob);
    }

    private static void applyNestMobMarker(Mob mob) {
        mob.setGlowingTag(true);
    }

    private static void unlockEntrance(ServerLevel level, NestInstance instance) {
        Entity entity = level.getEntity(instance.entryRiftUuid);
        if (entity instanceof NestRiftEntity rift) {
            rift.setUnlocked(true);
        }
        instance.outerRemaining = 0;
        broadcastNearby(level, instance.entryPos, Component.literal("怪物巢穴裂縫的封印已解除，右鍵可以進入。"), 128.0D);
        level.playSound(null, instance.entryPos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 0.75F);
    }

    private static void makeCoreVulnerable(ServerLevel level, NestInstance instance) {
        Entity entity = level.getEntity(instance.coreUuid);
        if (entity instanceof NestCoreEntity core) {
            core.setVulnerable(true);
        }
        broadcastToParticipants(level, instance, Component.literal("怪物已清除，巢穴核心可以被攻擊了。"));
        level.playSound(null, instance.arenaCenter, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 1.0F, 0.75F);
    }

    private static void complete(NestInstance instance, MinecraftServer server) {
        if (server == null || instance.completed) {
            return;
        }
        ServerLevel arenaLevel = arenaLevel(server, instance);
        if (arenaLevel == null) {
            return;
        }
        instance.completed = true;
        instance.completedGameTime = arenaLevel.getGameTime();
        giveRewards(server, instance);
        cleanupEventMobs(arenaLevel, instance);
        Entity core = arenaLevel.getEntity(instance.coreUuid);
        if (core != null) {
            core.discard();
        }
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld != null) {
            Entity rift = overworld.getEntity(instance.entryRiftUuid);
            if (rift != null) {
                rift.discard();
            }
        }
        broadcastToParticipants(arenaLevel, instance, Component.literal("怪物巢穴已通關，獎勵已發放。右鍵離開點可返回主世界。"));
        arenaLevel.playSound(null, instance.arenaCenter, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void giveRewards(MinecraftServer server, NestInstance instance) {
        int level = Math.max(1, instance.level);
        double multiplier = Math.max(1.0D, Math.min(2.0D, instance.rewardMultiplier));
        int xp = (int) Math.round((180 + level * 7) * multiplier);
        int ticketCount = Math.max(1, (int) Math.floor(multiplier));
        for (UUID uuid : instance.participants) {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player == null) {
                continue;
            }
            int balancedXp = ExperienceBalance.applyDynamicQuestReward(
                    xp,
                    QuestDifficulty.HARD,
                    ExperienceBalance.QuestRewardKind.DUNGEON_EVENT,
                    player
            );
            com.yichede.yichederrpg.experience.ExperienceBalance.grantExperienceAndGetActual(player, balancedXp);
            giveOrDrop(player, new ItemStack(ModItems.ENHANCEMENT_TICKET.get(), ticketCount));
            giveOrDrop(player, new ItemStack(ModItems.SUPPLY_TICKET.get(), ticketCount));
            if (RANDOM.nextDouble() < 0.55D * multiplier) {
                giveOrDrop(player, new ItemStack(ModItems.REFINE_STONE_NORMAL.get(), 1 + RANDOM.nextInt(2)));
            }
            if (RANDOM.nextDouble() < 0.18D * multiplier) {
                giveOrDrop(player, new ItemStack(ModItems.REFINE_STONE_ADVANCED.get(), 1));
            }
            com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager.recordNestCompleted(player);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("怪物巢穴獎勵：EXP +" + balancedXp + "，票券 x" + ticketCount), false);
        }
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.addItem(stack)) {
            player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
    }

    private static void cleanupInstance(MinecraftServer server, NestInstance instance) {
        for (Map.Entry<UUID, ReturnPoint> entry : instance.returnPoints.entrySet()) {
            PLAYER_RETURN_POINTS.remove(entry.getKey(), entry.getValue());
        }
        instance.returnPoints.clear();

        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        ServerLevel arena = arenaLevel(server, instance);
        if (overworld != null) {
            Entity rift = overworld.getEntity(instance.entryRiftUuid);
            if (rift != null) {
                rift.discard();
            }
            discardTaggedMobs(overworld, instance.id);
        }
        if (arena != null) {
            Entity core = arena.getEntity(instance.coreUuid);
            if (core != null) {
                core.discard();
            }
            Entity exit = arena.getEntity(instance.exitUuid);
            if (exit != null) {
                exit.discard();
            }
            discardTaggedMobs(arena, instance.id);
            discardArenaItems(arena, instance);
        }
        INSTANCES.remove(instance.id);
    }

    private static void cleanupStaleWorldEntities(MinecraftServer server) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld != null) {
            discardStaleNestEntities(overworld);
        }

        ServerLevel sharedArena = server.getLevel(ModDimensions.NEST_SPACE_LEVEL);
        if (sharedArena != null) {
            discardStaleNestEntities(sharedArena);
        }

        for (ResourceKey<Level> levelKey : ModDimensions.nestInstanceLevels()) {
            ServerLevel arena = server.getLevel(levelKey);
            if (arena != null) {
                discardStaleNestEntities(arena);
            }
        }
    }

    private static void discardStaleNestEntities(ServerLevel level) {
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof ServerPlayer) {
                continue;
            }
            if (isNestCleanupEntity(entity)) {
                entity.discard();
            }
        }
    }

    private static void discardArenaOverlapEntities(ServerLevel level, BlockPos center, int size) {
        AABB bounds = arenaBounds(center, size).inflate(2.0D);
        loadChunksForBounds(level, bounds);
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof ServerPlayer) {
                continue;
            }
            if (!bounds.intersects(entity.getBoundingBox()) && !bounds.contains(entity.position())) {
                continue;
            }
            if (isNestCleanupEntity(entity) || entity instanceof Mob || entity instanceof ItemEntity) {
                entity.discard();
            }
        }
    }

    private static void discardArenaItems(ServerLevel level, NestInstance instance) {
        loadChunksForBounds(level, arenaBounds(instance).inflate(2.0D));
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof ItemEntity item) {
                item.discard();
            }
        }
    }

    private static boolean isNestCleanupEntity(Entity entity) {
        if (entity instanceof NestRiftEntity || entity instanceof NestCoreEntity) {
            return true;
        }
        return entity instanceof Mob mob && isTaggedNestMob(mob);
    }

    private static void loadChunksForBounds(ServerLevel level, AABB bounds) {
        int minChunkX = Mth.floor(bounds.minX) >> 4;
        int maxChunkX = Mth.floor(bounds.maxX) >> 4;
        int minChunkZ = Mth.floor(bounds.minZ) >> 4;
        int maxChunkZ = Mth.floor(bounds.maxZ) >> 4;
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                level.getChunk(chunkX, chunkZ);
            }
        }
    }

    private static boolean isTaggedNestMob(Mob mob) {
        return mob.getPersistentData().getBooleanOr(EVENT_MOB_TAG, false)
                || mob.getPersistentData().getBooleanOr(OUTER_GUARD_TAG, false)
                || mob.getPersistentData().getBooleanOr(ARENA_MOB_TAG, false)
                || mob.getPersistentData().getBooleanOr(ELITE_TAG, false)
                || !mob.getPersistentData().getStringOr(INSTANCE_TAG, "").isBlank();
    }

    private static void cleanupEventMobs(ServerLevel level, NestInstance instance) {
        discardTaggedMobs(level, instance.id);
        instance.mobUuids.clear();
    }

    private static void discardTaggedMobs(ServerLevel level, String instanceId) {
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Mob mob && instanceId.equals(mob.getPersistentData().getStringOr(INSTANCE_TAG, ""))) {
                mob.discard();
            }
        }
    }

    private static void refreshOuterGuardState(ServerLevel level, NestInstance instance) {
        int previousRemaining = instance.outerRemaining;
        instance.outerGuardUuids.removeIf(uuid -> {
            Entity entity = level.getEntity(uuid);
            if (entity == null) {
                // An unloaded guard is not dead. Its death event remains the authoritative removal path.
                return false;
            }
            return !(entity instanceof Mob mob)
                    || !mob.isAlive()
                    || !instance.id.equals(mob.getPersistentData().getStringOr(INSTANCE_TAG, ""))
                    || !mob.getPersistentData().getBooleanOr(OUTER_GUARD_TAG, false);
        });
        instance.outerRemaining = Math.max(0, instance.outerGuardUuids.size());
        if (instance.outerRemaining > 0) {
            Entity entity = level.getEntity(instance.entryRiftUuid);
            if (entity instanceof NestRiftEntity rift && rift.isUnlocked()) {
                rift.setUnlocked(false);
            }
        } else if (previousRemaining > 0) {
            unlockEntrance(level, instance);
        }
    }

    private static void cleanupArenaMobSet(ServerLevel level, NestInstance instance) {
        instance.mobUuids.removeIf(uuid -> !(level.getEntity(uuid) instanceof Mob mob) || !mob.isAlive());
    }

    private static void keepOuterGuardsNearEntrance(ServerLevel level, NestInstance instance) {
        if (instance.outerGuardUuids.isEmpty()) {
            return;
        }

        for (UUID uuid : List.copyOf(instance.outerGuardUuids)) {
            Entity entity = level.getEntity(uuid);
            if (!(entity instanceof Mob mob) || !mob.isAlive()) {
                continue;
            }

            if (!shouldKeepOuterGuardTarget(instance, mob.getTarget())) {
                mob.setTarget(null);
            }

            double distanceToEntrance = horizontalDistanceSqr(mob, instance.entryPos);
            if (distanceToEntrance > OUTER_GUARD_HARD_LEASH_RADIUS_SQR) {
                BlockPos returnPos = randomGroundNear(level, instance.entryPos, 5, 12);
                mob.setTarget(null);
                mob.getNavigation().stop();
                mob.setDeltaMovement(Vec3.ZERO);
                mob.snapTo(returnPos.getX() + 0.5D, returnPos.getY(), returnPos.getZ() + 0.5D,
                        RANDOM.nextFloat() * 360.0F, 0.0F);
                continue;
            }

            if (distanceToEntrance > OUTER_GUARD_PATROL_RADIUS_SQR) {
                mob.setTarget(null);
                mob.getNavigation().moveTo(
                        instance.entryPos.getX() + 0.5D,
                        instance.entryPos.getY(),
                        instance.entryPos.getZ() + 0.5D,
                        1.15D);
                continue;
            }

            if (mob.getTarget() == null) {
                nearestOuterGuardTarget(level, instance, mob).ifPresent(mob::setTarget);
            }
        }
    }

    private static boolean shouldKeepOuterGuardTarget(NestInstance instance, Entity target) {
        if (target == null || !target.isAlive()) {
            return false;
        }
        if (target instanceof ServerPlayer player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        return horizontalDistanceSqr(target, instance.entryPos) <= OUTER_GUARD_ENGAGE_RADIUS_SQR;
    }

    private static Optional<ServerPlayer> nearestOuterGuardTarget(ServerLevel level, NestInstance instance, Mob mob) {
        ServerPlayer nearest = null;
        double best = OUTER_GUARD_ENGAGE_RADIUS_SQR;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isCreative() || player.isSpectator()) {
                continue;
            }
            if (horizontalDistanceSqr(player, instance.entryPos) > OUTER_GUARD_ENGAGE_RADIUS_SQR) {
                continue;
            }

            double distance = player.distanceToSqr(mob);
            if (distance < best) {
                nearest = player;
                best = distance;
            }
        }
        return Optional.ofNullable(nearest);
    }

    private static double horizontalDistanceSqr(Entity entity, BlockPos pos) {
        double dx = entity.getX() - (pos.getX() + 0.5D);
        double dz = entity.getZ() - (pos.getZ() + 0.5D);
        return dx * dx + dz * dz;
    }

    private static void reconcileArenaMobs(ServerLevel level, NestInstance instance) {
        if (!isInstanceArenaLevel(level, instance)) {
            return;
        }

        AABB bounds = arenaBounds(instance).inflate(2.0D);
        List<Mob> active = new ArrayList<>();
        List<Mob> stale = new ArrayList<>();
        int clearRemaining = 0;

        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof Mob mob) || !mob.isAlive()) {
                continue;
            }
            if (!bounds.intersects(mob.getBoundingBox()) && !bounds.contains(mob.position())) {
                continue;
            }

            String mobInstanceId = mob.getPersistentData().getStringOr(INSTANCE_TAG, "");
            if (mob instanceof NestEliteEntity && !isTaggedNestMob(mob)) {
                // Spawn-egg elites are admin test entities, not stale members of this arena instance.
                continue;
            }
            if (instance.id.equals(mobInstanceId)) {
                active.add(mob);
                instance.mobUuids.add(mob.getUUID());
                if (mob.getPersistentData().getBooleanOr(ARENA_MOB_TAG, false)) {
                    clearRemaining++;
                }
            } else {
                stale.add(mob);
            }
        }

        for (Mob mob : stale) {
            mob.discard();
        }

        int cap = arenaEmergencyMobCap(level, instance);
        int activeCount = active.size();
        if (activeCount > cap) {
            for (Mob mob : active) {
                if (activeCount <= cap) {
                    break;
                }
                if (mob.getPersistentData().getBooleanOr(ELITE_TAG, false)) {
                    continue;
                }
                mob.discard();
                instance.mobUuids.remove(mob.getUUID());
                activeCount--;
                if (instance.mode == NestMode.CLEAR && mob.getPersistentData().getBooleanOr(ARENA_MOB_TAG, false)) {
                    clearRemaining = Math.max(0, clearRemaining - 1);
                }
            }
        }
        if (activeCount > cap) {
            for (Mob mob : active) {
                if (activeCount <= cap) {
                    break;
                }
                if (mob.isRemoved()) {
                    continue;
                }
                mob.discard();
                instance.mobUuids.remove(mob.getUUID());
                activeCount--;
            }
        }

        cleanupArenaMobSet(level, instance);
        if (instance.mode == NestMode.CLEAR && instance.phase == NestPhase.FIGHTING) {
            int previousRemaining = instance.clearRemaining;
            instance.clearRemaining = Math.min(instance.clearRemaining, clearRemaining);
            if (previousRemaining > 0 && instance.clearRemaining <= 0) {
                makeCoreVulnerable(level, instance);
            }
        }
    }

    private static int arenaEmergencyMobCap(ServerLevel level, NestInstance instance) {
        if (instance.mode == NestMode.CLEAR) {
            int target = instance.clearTarget > 0 ? instance.clearTarget : RPGConfig.INSTANCE.nestClearMonsterMax.get();
            return Math.max(8, target + ARENA_EMERGENCY_CAP_BUFFER);
        }
        return Math.max(8, spawnerMonsterCap(level, instance) + ARENA_EMERGENCY_CAP_BUFFER);
    }

    private static void keepArenaMobsInside(ServerLevel level, NestInstance instance) {
        for (UUID uuid : List.copyOf(instance.mobUuids)) {
            Entity entity = level.getEntity(uuid);
            if (!(entity instanceof Mob mob) || !mob.isAlive()) {
                continue;
            }
            if (isInsideArenaFightArea(mob, instance)) {
                continue;
            }

            BlockPos spawnPos = randomArenaSpawn(instance);
            placeArenaMob(mob, spawnPos);
            mob.setTarget(nearestArenaPlayer(level, instance, spawnPos).orElse(null));
        }
    }

    private static boolean isInsideArenaFightArea(Mob mob, NestInstance instance) {
        AABB bounds = arenaFightAreaBounds(instance);
        AABB mobBox = mob.getBoundingBox();
        if (mobBox.minX < bounds.minX || mobBox.maxX > bounds.maxX
                || mobBox.minZ < bounds.minZ || mobBox.maxZ > bounds.maxZ) {
            return false;
        }

        double floorY = instance.arenaCenter.getY() + 1.0D;
        double topLimitY = instance.arenaCenter.getY() + ARENA_WALL_HEIGHT - 1.0D;
        return mob.getY() >= floorY - 0.75D && mob.getY() < topLimitY;
    }

    private static AABB arenaFightAreaBounds(NestInstance instance) {
        int size = arenaSize();
        int half = size / 2;
        int minX = instance.arenaCenter.getX() - half;
        int maxX = minX + size;
        int minZ = instance.arenaCenter.getZ() - half;
        int maxZ = minZ + size;
        return new AABB(
                minX - ARENA_BOUNDARY_GRACE,
                instance.arenaCenter.getY(),
                minZ - ARENA_BOUNDARY_GRACE,
                maxX + ARENA_BOUNDARY_GRACE,
                instance.arenaCenter.getY() + ARENA_WALL_HEIGHT,
                maxZ + ARENA_BOUNDARY_GRACE
        );
    }

    private static void placeArenaMob(Mob mob, BlockPos spawnPos) {
        mob.stopUsingItem();
        mob.getNavigation().stop();
        mob.setDeltaMovement(Vec3.ZERO);
        mob.fallDistance = 0.0F;
        mob.snapTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D,
                RANDOM.nextFloat() * 360.0F, 0.0F);
    }

    private static int countLivingArenaMobs(ServerLevel level, NestInstance instance) {
        return instance.mobUuids.size();
    }

    private static int spawnerMonsterCap(ServerLevel level, NestInstance instance) {
        int players = Math.max(1, playersInArena(level, instance).size());
        int cap = RPGConfig.INSTANCE.nestSpawnerMonsterCapBase.get()
                + Math.max(0, players - 1) * RPGConfig.INSTANCE.nestSpawnerMonsterCapPerPlayer.get();
        return Math.min(Math.max(1, cap), Math.max(1, RPGConfig.INSTANCE.nestSpawnerMonsterCapMax.get()));
    }

    private static List<ServerPlayer> playersInArena(ServerLevel level, NestInstance instance) {
        if (!isInstanceArenaLevel(level, instance)) {
            return List.of();
        }
        AABB bounds = arenaBounds(instance).inflate(2.0D);
        return level.getEntitiesOfClass(ServerPlayer.class, bounds);
    }

    private static Optional<NestInstance> findInstanceAtArena(ServerLevel level, BlockPos pos) {
        if (!ModDimensions.isNestSpace(level)) {
            return Optional.empty();
        }
        return INSTANCES.values().stream()
                .filter(instance -> isInstanceArenaLevel(level, instance)
                        && arenaBounds(instance).inflate(2.0D).contains(Vec3.atCenterOf(pos)))
                .findFirst();
    }

    private static AABB arenaBounds(NestInstance instance) {
        return arenaBounds(instance.arenaCenter, arenaSize());
    }

    private static AABB arenaBounds(BlockPos center, int size) {
        int half = size / 2 + 1;
        return new AABB(
                center.getX() - half,
                center.getY(),
                center.getZ() - half,
                center.getX() + half,
                center.getY() + ARENA_WALL_HEIGHT + 2,
                center.getZ() + half
        );
    }

    private static void syncHud(MinecraftServer server) {
        Set<UUID> stillActive = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            NestInstance instance = findHudInstance(player).orElse(null);
            if (instance != null) {
                RpgNetworkBridge.sendToPlayer(player, hudPacketFor(player, instance));
                stillActive.add(player.getUUID());
                PLAYERS_WITH_HUD.add(player.getUUID());
            } else if (PLAYERS_WITH_HUD.contains(player.getUUID())) {
                RpgNetworkBridge.sendToPlayer(player, SyncNestEventPacket.inactive());
            }
        }
        PLAYERS_WITH_HUD.retainAll(stillActive);
    }

    private static void syncRiftMarkers(MinecraftServer server) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        List<SyncNestRiftMarkersPacket.Marker> markers = new ArrayList<>();
        if (overworld != null) {
            for (NestInstance instance : INSTANCES.values()) {
                if (instance.completed || instance.arenaBuilt) {
                    continue;
                }
                boolean unlocked = instance.outerRemaining <= 0;
                Entity entity = overworld.getEntity(instance.entryRiftUuid);
                if (entity instanceof NestRiftEntity rift) {
                    unlocked = rift.isUnlocked();
                    rift.setGlowingTag(true);
                }
                markers.add(new SyncNestRiftMarkersPacket.Marker(
                        instance.id,
                        instance.entryPos.above(),
                        unlocked ? UNLOCKED_RIFT_BEAM_COLOR : LOCKED_RIFT_BEAM_COLOR
                ));
            }
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            String dimensionId = player.level().dimension().identifier().toString();
            List<SyncNestRiftMarkersPacket.Marker> visibleMarkers =
                    player.level().dimension() == Level.OVERWORLD ? markers : List.of();
            RpgNetworkBridge.sendToPlayer(player, new SyncNestRiftMarkersPacket(dimensionId, visibleMarkers));
        }
    }

    private static Optional<NestInstance> findHudInstance(ServerPlayer player) {
        if (player.level() instanceof ServerLevel level && ModDimensions.isNestSpace(level)) {
            return findInstanceAtArena(level, player.blockPosition());
        }
        if (player.level().dimension() == Level.OVERWORLD) {
            for (NestInstance instance : INSTANCES.values()) {
                if (instance.completed) {
                    continue;
                }
                if (player.blockPosition().distSqr(instance.entryPos) <= ENTRY_HUD_RANGE * ENTRY_HUD_RANGE) {
                    return Optional.of(instance);
                }
            }
        }
        return Optional.empty();
    }

    private static SyncNestEventPacket hudPacketFor(ServerPlayer player, NestInstance instance) {
        if (!instance.arenaBuilt || player.level().dimension() == Level.OVERWORLD) {
            return SyncNestEventPacket.active(
                    "怪物巢穴裂縫",
                    instance.outerRemaining > 0 ? "目標：清除外圍守衛" : "目標：右鍵進入裂縫",
                    "外圍守衛：" + Math.max(0, instance.outerRemaining),
                    instance.outerRemaining > 0 ? "裂縫狀態：封印中" : "裂縫狀態：可進入",
                    instance.outerRemaining <= 0 ? 1.0F : 0.0F
            );
        }
        if (instance.completed) {
            return SyncNestEventPacket.active("怪物巢穴", "已通關", "右鍵離開點返回主世界", "", 1.0F);
        }
        if (instance.mode == NestMode.CLEAR) {
            if (instance.clearRemaining > 0) {
                int done = Math.max(0, instance.clearTarget - instance.clearRemaining);
                return SyncNestEventPacket.active(
                        "怪物巢穴",
                        "目標：清除所有怪物",
                        "剩餘怪物：" + instance.clearRemaining,
                        "核心狀態：無敵",
                        instance.clearTarget <= 0 ? 0.0F : done / (float) instance.clearTarget
                );
            }
            return SyncNestEventPacket.active(
                    "怪物巢穴",
                    "目標：破壞巢穴核心",
                    "核心血量：" + instance.coreHealth + " / " + instance.coreMaxHealth,
                    "核心狀態：可攻擊",
                    instance.coreMaxHealth <= 0 ? 0.0F : 1.0F - instance.coreHealth / (float) instance.coreMaxHealth
            );
        }
        if (instance.phase == NestPhase.ELITE) {
            return SyncNestEventPacket.active("怪物巢穴", "目標：擊敗巢穴精英", "小怪湧出已停止", "巢穴精英：存活", 0.85F);
        }
        int cap = player.level() instanceof ServerLevel level ? spawnerMonsterCap(level, instance) : RPGConfig.INSTANCE.nestSpawnerMonsterCapBase.get();
        String waveLine = instance.waveBlockedByCap
                ? "下一波怪物：場內怪物過多"
                : "下一波怪物：" + Math.max(1, Mth.ceil(instance.nextWaveTicks / 20.0F)) + " 秒";
        return SyncNestEventPacket.active(
                "怪物巢穴",
                "目標：破壞巢穴核心",
                "核心血量：" + instance.coreHealth + " / " + instance.coreMaxHealth,
                waveLine + "  場內：" + countLivingArenaMobs((ServerLevel) player.level(), instance) + " / " + cap,
                instance.coreMaxHealth <= 0 ? 0.0F : 1.0F - instance.coreHealth / (float) instance.coreMaxHealth
        );
    }

    private static void broadcastNearby(ServerLevel level, BlockPos pos, Component message, double range) {
        double rangeSqr = range * range;
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().distSqr(pos) <= rangeSqr) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, message, false);
            }
        }
    }

    private static void broadcastToParticipants(ServerLevel level, NestInstance instance, Component message) {
        for (ServerPlayer player : playersInArena(level, instance)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, message, false);
        }
    }

    private static void playCoreHitEffects(NestCoreEntity core) {
        if (!(core.level() instanceof ServerLevel level)) {
            return;
        }
        level.sendParticles(PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F), core.getX(), core.getY() + 1.0D, core.getZ(),
                12, 0.45D, 0.65D, 0.45D, 0.02D);
        level.playSound(null, core.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.HOSTILE, 0.65F, 0.75F);
    }

    private static BlockPos randomGroundNear(ServerLevel level, BlockPos center, int minRadius, int maxRadius) {
        for (int i = 0; i < 12; i++) {
            int dx = RANDOM.nextInt(maxRadius * 2 + 1) - maxRadius;
            int dz = RANDOM.nextInt(maxRadius * 2 + 1) - maxRadius;
            if (Math.max(Math.abs(dx), Math.abs(dz)) < minRadius) {
                continue;
            }
            int x = center.getX() + dx;
            int z = center.getZ() + dz;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (isValidNestGround(level, pos)) {
                return pos;
            }
        }
        return center;
    }

    private static BlockPos randomArenaSpawn(NestInstance instance) {
        int half = arenaSize() / 2 - 4;
        int x = instance.arenaCenter.getX() + RANDOM.nextInt(half * 2 + 1) - half;
        int z = instance.arenaCenter.getZ() + RANDOM.nextInt(half * 2 + 1) - half;
        return new BlockPos(x, instance.arenaCenter.getY() + 1, z);
    }

    private static Optional<ServerPlayer> nearestArenaPlayer(ServerLevel level, NestInstance instance, BlockPos pos) {
        ServerPlayer nearest = null;
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : playersInArena(level, instance)) {
            double distance = player.blockPosition().distSqr(pos);
            if (distance < best) {
                best = distance;
                nearest = player;
            }
        }
        return Optional.ofNullable(nearest);
    }

    private static ReturnPoint captureReturnPoint(ServerPlayer player) {
        return new ReturnPoint(player.level().dimension(), player.position(), player.getYRot(), player.getXRot());
    }

    private static void returnPlayersFromNestInstances(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!(player.level() instanceof ServerLevel level) || !ModDimensions.isNestInstanceDimension(level.dimension())) {
                continue;
            }

            NestInstance instance = findInstanceAtArena(level, player.blockPosition()).orElse(null);
            UUID playerId = player.getUUID();
            ReturnPoint returnPoint = PLAYER_RETURN_POINTS.remove(playerId);
            if (instance != null) {
                ReturnPoint instanceReturnPoint = instance.returnPoints.remove(playerId);
                if (returnPoint == null) {
                    returnPoint = instanceReturnPoint;
                }
            }

            if (returnPoint != null && teleportToReturnPoint(player, returnPoint)) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("巢穴副本已結束，已返回進入前位置。"), false);
                continue;
            }
            teleportToFallbackReturn(player, instance, true);
        }
    }

    private static boolean teleportToReturnPoint(ServerPlayer player, ReturnPoint returnPoint) {
        MinecraftServer server = player.level().getServer();
        ServerLevel returnLevel = server.getLevel(returnPoint.dimension());
        if (returnLevel == null) {
            return false;
        }
        Vec3 pos = returnPoint.position();
        player.teleportTo(returnLevel, pos.x, pos.y, pos.z, Set.<Relative>of(), returnPoint.yRot(), returnPoint.xRot(), false);
        return true;
    }

    private static void teleportToFallbackReturn(ServerPlayer player, NestInstance instance, boolean notify) {
        MinecraftServer server = player.level().getServer();
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }
        BlockPos exitPos = instance != null ? safeReturnPos(overworld, instance.entryPos) : overworld.getRespawnData().pos();
        player.teleportTo(overworld, exitPos.getX() + 0.5D, exitPos.getY(), exitPos.getZ() + 0.5D,
                Set.<Relative>of(), player.getYRot(), player.getXRot(), false);
        if (notify) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("巢穴副本已結束，已返回主世界。"), false);
        }
    }

    private static BlockPos safeReturnPos(ServerLevel level, BlockPos entryPos) {
        for (BlockPos candidate : List.of(entryPos.offset(2, 0, 0), entryPos.offset(-2, 0, 0), entryPos.offset(0, 0, 2), entryPos.offset(0, 0, -2), entryPos)) {
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, candidate.getX(), candidate.getZ());
            BlockPos pos = new BlockPos(candidate.getX(), y, candidate.getZ());
            if (isValidNestGround(level, pos)) {
                return pos;
            }
        }
        return entryPos;
    }

    private static boolean isValidNestGround(ServerLevel level, BlockPos pos) {
        BlockPos belowPos = pos.below();
        BlockState below = level.getBlockState(belowPos);
        if (below.isAir()
                || below.is(BlockTags.LOGS)
                || below.is(BlockTags.LEAVES)
                || !below.isFaceSturdy(level, belowPos, Direction.UP)) {
            return false;
        }

        BlockState feet = level.getBlockState(pos);
        BlockState head = level.getBlockState(pos.above());
        if (feet.is(BlockTags.LOGS) || feet.is(BlockTags.LEAVES)
                || head.is(BlockTags.LOGS) || head.is(BlockTags.LEAVES)) {
            return false;
        }

        return level.getFluidState(pos).isEmpty()
                && level.getFluidState(pos.above()).isEmpty()
                && level.noCollision(new AABB(pos))
                && level.noCollision(new AABB(pos.above()));
    }

    private record ReturnPoint(ResourceKey<Level> dimension, Vec3 position, float yRot, float xRot) {
    }

    private static int arenaSize() {
        return Math.max(18, RPGConfig.INSTANCE.nestArenaSize.get());
    }

    private static int waveIntervalTicks() {
        return Math.max(1, RPGConfig.INSTANCE.nestSpawnerWaveIntervalSeconds.get()) * 20;
    }

    private static Rarity rollOuterRarity() {
        double roll = RANDOM.nextDouble();
        if (roll < 0.08D) {
            return Rarity.RARE;
        }
        if (roll < 0.32D) {
            return Rarity.UNCOMMON;
        }
        return Rarity.COMMON;
    }

    private static Rarity rollArenaRarity() {
        double roll = RANDOM.nextDouble();
        if (roll < 0.05D) {
            return Rarity.EPIC;
        }
        if (roll < 0.20D) {
            return Rarity.RARE;
        }
        if (roll < 0.48D) {
            return Rarity.UNCOMMON;
        }
        return Rarity.COMMON;
    }

    @SuppressWarnings("unchecked")
    private static EntityType<? extends Mob>[] mobPool() {
        return new EntityType[]{
                EntityTypes.ZOMBIE,
                EntityTypes.HUSK,
                EntityTypes.SKELETON,
                EntityTypes.SPIDER,
                EntityTypes.DROWNED,
                EntityTypes.WITCH
        };
    }

    private enum NestMode {
        CLEAR,
        SPAWNER
    }

    private enum NestPhase {
        OUTER,
        FIGHTING,
        ELITE
    }

    private static final class NestInstance {
        final String id;
        final BlockPos entryPos;
        final UUID entryRiftUuid;
        final int level;
        final long createdGameTime;
        final Set<UUID> outerGuardUuids = ConcurrentHashMap.newKeySet();
        final Set<UUID> mobUuids = ConcurrentHashMap.newKeySet();
        final Set<UUID> participants = ConcurrentHashMap.newKeySet();
        final Map<UUID, ReturnPoint> returnPoints = new ConcurrentHashMap<>();
        UUID coreUuid = new UUID(0L, 0L);
        UUID exitUuid = new UUID(0L, 0L);
        ResourceKey<Level> arenaLevelKey;
        BlockPos arenaCenter = BlockPos.ZERO;
        NestMode mode = NestMode.CLEAR;
        NestPhase phase = NestPhase.OUTER;
        boolean arenaBuilt = false;
        boolean completed = false;
        boolean coreDestroyed = false;
        boolean waveBlockedByCap = false;
        int arenaIndex = 0;
        int outerRemaining = 0;
        int clearTarget = 0;
        int clearRemaining = 0;
        int coreHealth = 0;
        int coreMaxHealth = 0;
        int nextWaveTicks = 0;
        double rewardMultiplier = 1.0D;
        long lastActiveGameTime;
        long completedGameTime = 0L;

        NestInstance(String id, BlockPos entryPos, UUID entryRiftUuid, int level, long createdGameTime) {
            this.id = id;
            this.entryPos = entryPos;
            this.entryRiftUuid = entryRiftUuid;
            this.level = level;
            this.createdGameTime = createdGameTime;
            this.lastActiveGameTime = createdGameTime;
        }
    }
}
