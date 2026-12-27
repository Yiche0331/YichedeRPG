package com.yichede.yichederrpg.fivedomain;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.quest.QuestDifficulty;
import com.yichede.yichederrpg.blockentity.FiveDomainAltarBlockEntity;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.entity.FiveDomainGuardianEntity;
import com.yichede.yichederrpg.entity.FiveDomainPortalEntity;
import com.yichede.yichederrpg.experience.ExperienceBalance;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import com.yichede.yichederrpg.platform.RpgPlatform;
import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModEntities;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FiveDomainBossManager {
    public static final String INSTANCE_TAG = "yichederrpg:five_domain_instance";
    private static final String PLAYER_RETURN_INSTANCE_TAG = "yichederrpg:five_domain_return_instance";
    private static final String PLAYER_RETURN_DIM_TAG = "yichederrpg:five_domain_return_dim";
    private static final String PLAYER_RETURN_X_TAG = "yichederrpg:five_domain_return_x";
    private static final String PLAYER_RETURN_Y_TAG = "yichederrpg:five_domain_return_y";
    private static final String PLAYER_RETURN_Z_TAG = "yichederrpg:five_domain_return_z";
    private static final String PLAYER_RETURN_Y_ROT_TAG = "yichederrpg:five_domain_return_y_rot";
    private static final String PLAYER_RETURN_X_ROT_TAG = "yichederrpg:five_domain_return_x_rot";

    private static final BlockPos[] RITUAL_OFFSETS = {
            BlockPos.ZERO,
            new BlockPos(2, 0, 2),
            new BlockPos(2, 0, -2),
            new BlockPos(-2, 0, 2),
            new BlockPos(-2, 0, -2)
    };
    private static final int ARENA_Y = 82;
    private static final int ARENA_SIZE = 49;
    private static final int ARENA_WALL_HEIGHT = 18;
    private static final int ARENA_SPACING = 2048;
    private static final int ARENA_GRID_COLUMNS = 8;
    private static final int ARENA_BASE_X = 100_000;
    private static final int EMPTY_TIMEOUT_TICKS = 20 * 90;
    private static final int VICTORY_EXIT_TIMEOUT_TICKS = 20 * 300;
    private static final int ARENA_CHUNK_TICKET_RADIUS = 4;
    private static final Map<String, Instance> INSTANCES = new ConcurrentHashMap<>();
    private static final Map<UUID, String> GUARDIAN_TO_INSTANCE = new ConcurrentHashMap<>();
    private static final Map<String, String> RITUAL_TO_INSTANCE = new ConcurrentHashMap<>();
    private static int nextArenaIndex = 1;

    private FiveDomainBossManager() {
    }

    public static void clear() {
        INSTANCES.clear();
        GUARDIAN_TO_INSTANCE.clear();
        RITUAL_TO_INSTANCE.clear();
        nextArenaIndex = 1;
    }

    public static void startFromAltar(ServerPlayer player, FiveDomainAltarBlockEntity altar) {
        describeOrRefreshRitual(player, player.level(), altar.getBlockPos());
    }

    public static void onAltarCoreChanged(ServerLevel level, BlockPos altarPos, ServerPlayer player) {
        if (ModDimensions.isRPGDimension(level)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("五域祭壇不能在副本、大廳或巢穴空間內啟動。")
                    .withStyle(ChatFormatting.RED), false);
            return;
        }
        RitualState state = findBestRitual(level, altarPos);
        if (state.complete()) {
            if (activeInstanceFor(level, state.center()) != null) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                        Component.literal("五域試煉正在進行中，請使用仍存在的通道進入。")
                                .withStyle(ChatFormatting.GRAY),
                        false);
                return;
            }
            spawnOrRefreshPortal(level, state.center(), player);
            return;
        }
        FiveDomainAltarBlockEntity altar = altarAt(level, altarPos);
        String coreName = altar == null ? "核心" : altar.insertedCoreName();
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("已嵌入：" + coreName + "。" + ritualStatusText(state))
                .withStyle(ChatFormatting.GREEN), false);
    }

    public static void onAltarCoreRemoved(ServerLevel level, BlockPos altarPos, ServerPlayer player,
            FiveDomainCoreType removedCore) {
        if (ModDimensions.isRPGDimension(level)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("已取出：" + removedCore.displayName())
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        RitualState state = findBestRitual(level, altarPos);
        if (!state.complete()) {
            clearRitualPortals(level, state.center());
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("已取出：" + removedCore.displayName() + "。" + ritualStatusText(state))
                .withStyle(ChatFormatting.YELLOW), false);
    }

    public static void describeOrRefreshRitual(ServerPlayer player, ServerLevel level, BlockPos altarPos) {
        if (ModDimensions.isRPGDimension(level)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("五域祭壇不能在副本、大廳或巢穴空間內啟動。")
                    .withStyle(ChatFormatting.RED), false);
            return;
        }
        RitualState state = findBestRitual(level, altarPos);
        if (state.complete()) {
            if (activeInstanceFor(level, state.center()) != null) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                        Component.literal("五域試煉正在進行中，請使用仍存在的通道進入。")
                                .withStyle(ChatFormatting.GRAY),
                        false);
                return;
            }
            spawnOrRefreshPortal(level, state.center(), player);
            return;
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal(ritualStatusText(state))
                .withStyle(ChatFormatting.GRAY), false);
    }

    public static boolean isRitualComplete(ServerLevel level, BlockPos center) {
        return evaluateRitual(level, center).complete();
    }

    public static boolean hasActiveInstance(String instanceId) {
        Instance instance = INSTANCES.get(instanceId);
        return instance != null && !instance.completed;
    }

    public static boolean hasCompletedInstance(String instanceId) {
        Instance instance = INSTANCES.get(instanceId);
        return instance != null && instance.completed;
    }

    public static boolean hasActiveTrial(ServerLevel level, BlockPos altarPos) {
        if (ModDimensions.isRPGDimension(level)) {
            return false;
        }
        RitualState state = findBestRitual(level, altarPos);
        return activeInstanceFor(level, state.center()) != null;
    }

    public static void enterFromPortal(ServerPlayer player, FiveDomainPortalEntity portal) {
        ServerLevel sourceLevel = player.level();
        BlockPos ritualCenter = portal.getRitualCenter();
        if (ModDimensions.isRPGDimension(sourceLevel)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("此處無法進入五域試煉。")
                    .withStyle(ChatFormatting.RED), false);
            return;
        }
        Instance activeInstance = activeInstanceFor(sourceLevel, ritualCenter);
        if (activeInstance != null) {
            enterExistingInstance(player, portal, activeInstance);
            return;
        }
        if (!isRitualComplete(sourceLevel, ritualCenter)) {
            portal.discard();
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("五域儀式已中斷，通道消散了。")
                    .withStyle(ChatFormatting.GRAY), false);
            return;
        }
        startTrialFromRitual(player, sourceLevel, ritualCenter, portal);
    }

    public static void tick(MinecraftServer server) {
        ServerLevel arenaLevel = server.getLevel(ModDimensions.NEST_SPACE_LEVEL);
        if (arenaLevel == null) {
            return;
        }
        if (server.getTickCount() % 20 == 0) {
            cleanupStaleArenaEntities(arenaLevel);
        }
        long now = arenaLevel.getGameTime();
        for (Instance instance : new ArrayList<>(INSTANCES.values())) {
            keepArenaLoaded(arenaLevel, instance);
            List<ServerPlayer> players = playersInArena(arenaLevel, instance);
            if (!players.isEmpty()) {
                instance.lastActiveGameTime = now;
                instance.participants.addAll(players.stream().map(ServerPlayer::getUUID).toList());
            }

            if (instance.completed) {
                if (players.isEmpty()) {
                    if (now - instance.lastActiveGameTime > VICTORY_EXIT_TIMEOUT_TICKS) {
                        cleanup(server, instance, true);
                    }
                } else {
                    spawnArenaReturnPortal(arenaLevel, instance);
                }
                continue;
            }

            Entity entity = findGuardianEntity(arenaLevel, instance);
            if (!(entity instanceof FiveDomainGuardianEntity guardian) || !guardian.isAlive()) {
                if (players.isEmpty() && now - instance.lastActiveGameTime <= EMPTY_TIMEOUT_TICKS) {
                    continue;
                }
                if (!instance.completed) {
                    fail(server, instance, "五域守衛未被擊敗，試煉已中斷，未發放獎勵。");
                }
                continue;
            }

            keepGuardianInside(guardian, instance);
            if (players.isEmpty() && now - instance.lastActiveGameTime > EMPTY_TIMEOUT_TICKS) {
                arenaLevel.playSound(null, instance.center, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.0F, 0.7F);
                fail(server, instance, "五域競技場因長時間無人挑戰而關閉，未發放獎勵。");
            }
        }
    }

    public static void onGuardianDefeated(FiveDomainGuardianEntity guardian) {
        String id = GUARDIAN_TO_INSTANCE.get(guardian.getUUID());
        if (id == null) {
            id = guardian.getPersistentData().getStringOr(INSTANCE_TAG, "");
        }
        Instance instance = INSTANCES.get(id);
        if (instance == null || instance.completed || !(guardian.level() instanceof ServerLevel level)) {
            return;
        }
        complete(level.getServer(), instance);
    }

    public static boolean isFiveDomainGuardian(Mob mob) {
        return mob instanceof FiveDomainGuardianEntity
                || mob.getPersistentData().getBooleanOr(FiveDomainGuardianEntity.GUARDIAN_TAG, false)
                || !mob.getPersistentData().getStringOr(INSTANCE_TAG, "").isBlank();
    }

    public static boolean returnToEntrance(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (!player.level().dimension().equals(ModDimensions.NEST_SPACE_LEVEL)) {
            return false;
        }
        ServerLevel arenaLevel = server.getLevel(ModDimensions.NEST_SPACE_LEVEL);
        if (arenaLevel == null) {
            return false;
        }
        for (Instance instance : new ArrayList<>(INSTANCES.values())) {
            if (!arenaBounds(instance).contains(player.position())) {
                continue;
            }
            instance.lastActiveGameTime = arenaLevel.getGameTime();
            teleportBack(server, player, instance.returnPoint);
            if (instance.completed) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                        Component.literal("已離開五域試煉。").withStyle(ChatFormatting.GRAY), false);
                if (playersInArena(arenaLevel, instance).isEmpty()) {
                    cleanup(server, instance, true);
                }
                return true;
            }
            ServerLevel entranceLevel = server.getLevel(instance.entranceDimension);
            int remaining = entranceLevel == null ? 0 : remainingPortalCount(entranceLevel, instance.ritualCenter);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("已返回五域門口。再次進入會消耗 1 個入口，剩餘 " + remaining + " 個入口。")
                    .withStyle(ChatFormatting.GRAY), false);
            return true;
        }
        return returnToSavedEntrance(server, player);
    }

    public static boolean isInFiveDomainArena(ServerPlayer player) {
        if (!player.level().dimension().equals(ModDimensions.NEST_SPACE_LEVEL)) {
            return false;
        }
        if (hasSavedReturnPoint(player)) {
            return true;
        }
        Vec3 position = player.position();
        for (Instance instance : new ArrayList<>(INSTANCES.values())) {
            if (!instance.completed && arenaBounds(instance).contains(position)) {
                return true;
            }
        }
        if (player.getX() >= ARENA_BASE_X - ARENA_SPACING) {
            return true;
        }
        ServerLevel level = player.level();
        AABB nearby = new AABB(player.blockPosition()).inflate(96.0D, 64.0D, 96.0D);
        return !level.getEntitiesOfClass(FiveDomainGuardianEntity.class, nearby).isEmpty();
    }

    public static void copySavedReturnPoint(ServerPlayer original, ServerPlayer revived) {
        CompoundTag from = original.getPersistentData();
        CompoundTag to = revived.getPersistentData();
        copyString(from, to, PLAYER_RETURN_INSTANCE_TAG);
        copyString(from, to, PLAYER_RETURN_DIM_TAG);
        copyDouble(from, to, PLAYER_RETURN_X_TAG);
        copyDouble(from, to, PLAYER_RETURN_Y_TAG);
        copyDouble(from, to, PLAYER_RETURN_Z_TAG);
        copyFloat(from, to, PLAYER_RETURN_Y_ROT_TAG);
        copyFloat(from, to, PLAYER_RETURN_X_ROT_TAG);
    }

    private static void startTrialFromRitual(ServerPlayer player, ServerLevel sourceLevel, BlockPos ritualCenter, FiveDomainPortalEntity portal) {
        MinecraftServer server = player.level().getServer();
        ServerLevel arenaLevel = server.getLevel(ModDimensions.NEST_SPACE_LEVEL);
        if (arenaLevel == null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("虛空競技場尚未載入，無法開啟五域試煉。")
                    .withStyle(ChatFormatting.RED), false);
            return;
        }

        String id = UUID.randomUUID().toString();
        BlockPos center = allocateArenaCenter(arenaLevel);
        int bossLevel = com.yichede.yichederrpg.boss.BossBalance.level(Math.max(90, PlayerEffectiveLevel.totalGrowthLevel(player) + 15));
        buildArena(arenaLevel, center);

        FiveDomainGuardianEntity guardian = ModEntities.FIVE_DOMAIN_GUARDIAN.get().create(arenaLevel, EntitySpawnReason.EVENT);
        if (guardian == null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("五域守衛召喚失敗，祭壇核心尚未消耗。")
                    .withStyle(ChatFormatting.RED), false);
            return;
        }
        guardian.setPersistenceRequired();
        guardian.configureBossStats(bossLevel);
        guardian.getPersistentData().putString(INSTANCE_TAG, id);
        guardian.getPersistentData().putBoolean(FiveDomainGuardianEntity.GUARDIAN_TAG, true);
        guardian.setCustomName(Component.literal("五域守衛 Lv." + bossLevel));
        guardian.setCustomNameVisible(true);
        guardian.snapTo(center.getX() + 0.5D, center.getY() + 2.0D, center.getZ() + 0.5D, 180.0F, 0.0F);
        RPGSystemAPI.getMonsterAPI().ifPresent(api -> api.initializeMonster(guardian, bossLevel, Rarity.LEGENDARY));
        guardian.configureBossStats(bossLevel);
        if (!arenaLevel.addFreshEntity(guardian)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("五域守衛生成失敗，祭壇核心未消耗，請稍後再試。")
                    .withStyle(ChatFormatting.RED), false);
            return;
        }

        ReturnPoint returnPoint = new ReturnPoint(sourceLevel.dimension(),
                Vec3.atBottomCenterOf(ritualCenter).add(0.0D, 1.0D, 0.0D),
                player.getYRot(), player.getXRot());
        saveReturnPoint(player, id, returnPoint);
        Instance instance = new Instance(id, center, guardian.getUUID(), returnPoint, sourceLevel.dimension(),
                ritualCenter.immutable(), bossLevel, arenaLevel.getGameTime());
        instance.participants.add(player.getUUID());
        INSTANCES.put(id, instance);
        GUARDIAN_TO_INSTANCE.put(guardian.getUUID(), id);
        RITUAL_TO_INSTANCE.put(ritualKey(sourceLevel, ritualCenter), id);

        assignRitualPortals(sourceLevel, ritualCenter, id);
        portal.discard();
        teleportToArena(player, arenaLevel, center);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("已消耗 1 個五域通道並進入競技場，剩餘 "
                        + remainingPortalCount(sourceLevel, ritualCenter) + " 個入口。擊敗五域守衛才會結算獎勵。")
                .withStyle(ChatFormatting.AQUA), false);
        arenaLevel.playSound(null, center, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1.0F, 0.7F);
    }

    private static void enterExistingInstance(ServerPlayer player, FiveDomainPortalEntity portal, Instance instance) {
        MinecraftServer server = player.level().getServer();
        ServerLevel arenaLevel = server.getLevel(ModDimensions.NEST_SPACE_LEVEL);
        if (arenaLevel == null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("虛空競技場尚未載入，無法進入五域試煉。")
                    .withStyle(ChatFormatting.RED), false);
            return;
        }
        keepArenaLoaded(arenaLevel, instance);
        Entity entity = findGuardianEntity(arenaLevel, instance);
        if (!(entity instanceof FiveDomainGuardianEntity guardian) || !guardian.isAlive()) {
            if (arenaLevel.getGameTime() - instance.lastActiveGameTime <= EMPTY_TIMEOUT_TICKS) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("五域競技場正在重新穩定，入口尚未消耗，請稍後再進入。")
                        .withStyle(ChatFormatting.GRAY), false);
                return;
            }
            portal.discard();
            fail(server, instance, "五域守衛未被擊敗，試煉已中斷，未發放獎勵。");
            return;
        }

        instance.participants.add(player.getUUID());
        instance.lastActiveGameTime = arenaLevel.getGameTime();
        saveReturnPoint(player, instance.id, instance.returnPoint);
        portal.discard();
        teleportToArena(player, arenaLevel, instance.center);
        ServerLevel entranceLevel = server.getLevel(instance.entranceDimension);
        int remaining = entranceLevel == null ? 0 : remainingPortalCount(entranceLevel, instance.ritualCenter);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("已消耗 1 個五域通道並返回競技場，剩餘 " + remaining + " 個入口。")
                .withStyle(ChatFormatting.AQUA), false);
    }

    private static void spawnOrRefreshPortal(ServerLevel level, BlockPos center, ServerPlayer player) {
        List<FiveDomainPortalEntity> portals = portalsFor(level, center);
        boolean spawnedAny = false;
        for (BlockPos offset : RITUAL_OFFSETS) {
            BlockPos anchor = center.offset(offset);
            if (portalAtAnchor(portals, anchor) != null) {
                continue;
            }
            FiveDomainPortalEntity portal = new FiveDomainPortalEntity(level,
                    Vec3.atBottomCenterOf(anchor).add(0.0D, 1.0D, 0.0D), center);
            level.addFreshEntity(portal);
            spawnedAny = true;
        }
        if (spawnedAny) {
            level.playSound(null, center, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.95F, 1.08F);
            for (BlockPos offset : RITUAL_OFFSETS) {
                BlockPos anchor = center.offset(offset);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL,
                        anchor.getX() + 0.5D, anchor.getY() + 1.35D, anchor.getZ() + 0.5D,
                        36, 0.55D, 0.9D, 0.55D, 0.04D);
            }
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("五座祭壇已形成 X 形五域儀式，5 個五域通道已開啟。每次進入會消耗 1 個入口。")
                .withStyle(ChatFormatting.AQUA), false);
    }

    private static void clearRitualPortals(ServerLevel level, BlockPos center) {
        for (FiveDomainPortalEntity portal : portalsFor(level, center)) {
            portal.discard();
        }
    }

    private static void spawnArenaReturnPortal(ServerLevel level, Instance instance) {
        if (!arenaReturnPortals(level, instance).isEmpty()) {
            return;
        }
        FiveDomainPortalEntity portal = new FiveDomainPortalEntity(level,
                Vec3.atBottomCenterOf(instance.center).add(0.0D, 1.0D, 18.5D), instance.ritualCenter);
        portal.setInstanceId(instance.id);
        if (level.addFreshEntity(portal)) {
            level.playSound(null, instance.center, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.95F, 1.05F);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL,
                    portal.getX(), portal.getY() + 0.5D, portal.getZ(),
                    72, 0.85D, 1.1D, 0.85D, 0.05D);
        }
    }

    private static List<FiveDomainPortalEntity> arenaReturnPortals(ServerLevel level, Instance instance) {
        return level.getEntitiesOfClass(FiveDomainPortalEntity.class, arenaBounds(instance),
                portal -> portal.hasInstanceId() && portal.getInstanceId().equals(instance.id));
    }

    private static List<FiveDomainPortalEntity> portalsFor(ServerLevel level, BlockPos center) {
        return level.getEntitiesOfClass(FiveDomainPortalEntity.class,
                new AABB(center).inflate(5.5D, 4.0D, 5.5D),
                portal -> portal.hasRitualCenter(center));
    }

    private static void assignRitualPortals(ServerLevel level, BlockPos center, String instanceId) {
        for (FiveDomainPortalEntity portal : portalsFor(level, center)) {
            portal.setInstanceId(instanceId);
        }
    }

    private static int remainingPortalCount(ServerLevel level, BlockPos center) {
        int count = 0;
        for (FiveDomainPortalEntity portal : portalsFor(level, center)) {
            if (!portal.isRemoved()) {
                count++;
            }
        }
        return count;
    }

    private static FiveDomainPortalEntity portalAtAnchor(List<FiveDomainPortalEntity> portals, BlockPos anchor) {
        Vec3 target = Vec3.atBottomCenterOf(anchor).add(0.0D, 1.0D, 0.0D);
        for (FiveDomainPortalEntity portal : portals) {
            if (!portal.isRemoved() && portal.position().distanceToSqr(target) < 1.75D) {
                return portal;
            }
        }
        return null;
    }

    private static void consumeRitualCores(ServerLevel level, BlockPos center) {
        for (BlockPos offset : RITUAL_OFFSETS) {
            FiveDomainAltarBlockEntity altar = altarAt(level, center.offset(offset));
            if (altar != null) {
                altar.clearInsertedCore();
            }
        }
    }

    private static Instance activeInstanceFor(ServerLevel level, BlockPos ritualCenter) {
        String key = ritualKey(level, ritualCenter);
        String id = RITUAL_TO_INSTANCE.get(key);
        if (id == null) {
            return null;
        }
        Instance instance = INSTANCES.get(id);
        if (instance == null || instance.completed) {
            RITUAL_TO_INSTANCE.remove(key);
            return null;
        }
        return instance;
    }

    private static String ritualKey(ServerLevel level, BlockPos ritualCenter) {
        return ritualKey(level.dimension(), ritualCenter);
    }

    private static String ritualKey(ResourceKey<Level> dimension, BlockPos ritualCenter) {
        return dimension.identifier() + "@" + ritualCenter.asLong();
    }

    private static RitualState findBestRitual(ServerLevel level, BlockPos touchedPos) {
        RitualState best = null;
        for (BlockPos offset : RITUAL_OFFSETS) {
            BlockPos center = touchedPos.offset(-offset.getX(), -offset.getY(), -offset.getZ());
            RitualState state = evaluateRitual(level, center);
            if (state.complete()) {
                return state;
            }
            if (best == null || state.score() > best.score()) {
                best = state;
            }
        }
        return best == null ? evaluateRitual(level, touchedPos) : best;
    }

    private static RitualState evaluateRitual(ServerLevel level, BlockPos center) {
        EnumSet<FiveDomainCoreType> foundCores = EnumSet.noneOf(FiveDomainCoreType.class);
        EnumSet<FiveDomainCoreType> duplicateCores = EnumSet.noneOf(FiveDomainCoreType.class);
        List<BlockPos> missingAltars = new ArrayList<>();
        int altarCount = 0;
        int emptyAltars = 0;
        for (BlockPos offset : RITUAL_OFFSETS) {
            BlockPos pos = center.offset(offset);
            FiveDomainAltarBlockEntity altar = altarAt(level, pos);
            if (altar == null) {
                missingAltars.add(pos);
                continue;
            }
            altarCount++;
            FiveDomainCoreType core = altar.getInsertedCore();
            if (core == null) {
                emptyAltars++;
                continue;
            }
            if (!foundCores.add(core)) {
                duplicateCores.add(core);
            }
        }
        return new RitualState(center, altarCount, emptyAltars, foundCores, duplicateCores, missingAltars);
    }

    private static FiveDomainAltarBlockEntity altarAt(ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).is(ModBlocks.FIVE_DOMAIN_ALTAR.get())) {
            return null;
        }
        if (level.getBlockEntity(pos) instanceof FiveDomainAltarBlockEntity altar) {
            return altar;
        }
        return null;
    }

    private static String ritualStatusText(RitualState state) {
        if (!state.hasFullShape()) {
            return "五域儀式需要 5 座祭壇排成 X：中央一座，四個對角各距離 2 格一座。尚缺 "
                    + state.missingAltars().size() + " 座祭壇。";
        }
        if (!state.duplicateCores().isEmpty()) {
            return "五座祭壇位置正確，但核心不能重複：" + state.duplicateCoreNames()
                    + "。請改用五種不同核心。";
        }
        if (state.emptyAltars() > 0) {
            return "五座祭壇位置正確，尚有 " + state.emptyAltars()
                    + " 座祭壇未嵌入核心。缺少：" + state.missingCoreNames() + "。";
        }
        if (!state.missingCoreNames().equals("無")) {
            return "五座祭壇位置正確，缺少：" + state.missingCoreNames() + "。";
        }
        return "五域儀式已完成。";
    }

    private static void complete(MinecraftServer server, Instance instance) {
        if (instance.completed) {
            return;
        }
        instance.completed = true;
        ServerLevel arenaLevel = server.getLevel(ModDimensions.NEST_SPACE_LEVEL);
        if (arenaLevel == null) {
            return;
        }
        instance.lastActiveGameTime = arenaLevel.getGameTime();
        List<ServerPlayer> arenaPlayers = playersInArena(arenaLevel, instance);
        Set<UUID> rewarded = new HashSet<>(instance.participants);
        for (ServerPlayer player : arenaPlayers) {
            rewarded.add(player.getUUID());
        }
        for (UUID uuid : rewarded) {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player == null) {
                continue;
            }
            giveRewards(player, instance);
            SpiritVeinMainQuestManager.recordFiveDomainGuardianDefeated(player);
        }
        spawnArenaReturnPortal(arenaLevel, instance);
        for (ServerPlayer player : arenaPlayers) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                    Component.literal("五域守衛已被擊敗，回程通道已開啟；整理掉落物後可自行離開。").withStyle(ChatFormatting.AQUA), false);
        }
        arenaLevel.playSound(null, instance.center, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 0.95F);
        ServerLevel entranceLevel = server.getLevel(instance.entranceDimension);
        if (entranceLevel != null) {
            consumeRitualCores(entranceLevel, instance.ritualCenter);
        }
    }

    private static void fail(MinecraftServer server, Instance instance, String message) {
        if (instance.completed) {
            return;
        }
        instance.completed = true;
        ServerLevel arenaLevel = server.getLevel(ModDimensions.NEST_SPACE_LEVEL);
        Set<UUID> notified = new HashSet<>(instance.participants);
        if (arenaLevel != null) {
            for (ServerPlayer player : playersInArena(arenaLevel, instance)) {
                notified.add(player.getUUID());
                teleportBack(server, player, instance.returnPoint);
            }
        }
        for (UUID uuid : notified) {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player != null) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal(message).withStyle(ChatFormatting.GRAY), false);
            }
        }
        cleanup(server, instance, true);
    }

    private static void giveRewards(ServerPlayer player, Instance instance) {
        int baseXp = 2_400 + instance.bossLevel * 5;
        int xp = ExperienceBalance.applyDynamicQuestReward(
                baseXp,
                QuestDifficulty.HARD,
                ExperienceBalance.QuestRewardKind.BOSS,
                player
        );
        com.yichede.yichederrpg.experience.ExperienceBalance.grantExperienceAndGetActual(player, xp);
        giveOrDrop(player, new ItemStack(ModItems.RIFT_WEAPON_FRAGMENT.get(), 3));
        giveOrDrop(player, new ItemStack(ModItems.RIFT_ACCESSORY_FRAGMENT.get(), 3));
        giveOrDrop(player, new ItemStack(ModItems.HEAVENLY_SPIRIT_STONE.get(), 1));
        dropReward(player, FiveDomainRuneRewardService.createUnidentifiedRuneStack(instance.bossLevel));
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                Component.translatable("message.yichederrpg.five_domain_guardian.reward", xp),
                false);
    }

    private static void dropReward(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty()) {
            player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        player.getInventory().setChanged();
    }

    private static void cleanup(MinecraftServer server, Instance instance, boolean keepPlayersReturned) {
        ServerLevel arenaLevel = server.getLevel(ModDimensions.NEST_SPACE_LEVEL);
        if (arenaLevel != null) {
            Entity guardian = arenaLevel.getEntity(instance.guardianUuid);
            if (guardian != null) {
                guardian.discard();
            }
            clearArenaReturnPortals(arenaLevel, instance);
            if (!keepPlayersReturned) {
                for (ServerPlayer player : playersInArena(arenaLevel, instance)) {
                    teleportBack(server, player, instance.returnPoint);
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("五域競技場因長時間無人挑戰而關閉。"), false);
                }
            }
            releaseArenaTicket(arenaLevel, instance);
        }
        clearInstancePortals(server, instance);
        INSTANCES.remove(instance.id);
        GUARDIAN_TO_INSTANCE.remove(instance.guardianUuid);
        RITUAL_TO_INSTANCE.remove(ritualKey(instance.entranceDimension, instance.ritualCenter));
    }

    private static void cleanupStaleArenaEntities(ServerLevel arenaLevel) {
        for (Entity entity : arenaLevel.getAllEntities()) {
            if (entity instanceof FiveDomainGuardianEntity guardian) {
                String instanceId = guardian.getPersistentData().getStringOr(INSTANCE_TAG, "");
                String trackedId = GUARDIAN_TO_INSTANCE.get(guardian.getUUID());
                boolean managedTrialGuardian = trackedId != null || !instanceId.isBlank();
                if (managedTrialGuardian
                        && (trackedId == null || !trackedId.equals(instanceId) || !hasActiveInstance(instanceId))) {
                    guardian.discard();
                }
            } else if (entity instanceof FiveDomainPortalEntity portal && portal.hasInstanceId()
                    && !hasActiveInstance(portal.getInstanceId()) && !hasCompletedInstance(portal.getInstanceId())) {
                portal.discard();
            }
        }
    }

    private static void clearInstancePortals(MinecraftServer server, Instance instance) {
        ServerLevel entranceLevel = server.getLevel(instance.entranceDimension);
        if (entranceLevel != null) {
            clearRitualPortals(entranceLevel, instance.ritualCenter);
        }
    }

    private static void clearArenaReturnPortals(ServerLevel level, Instance instance) {
        for (FiveDomainPortalEntity portal : arenaReturnPortals(level, instance)) {
            portal.discard();
        }
    }

    private static void keepArenaLoaded(ServerLevel arenaLevel, Instance instance) {
        ChunkPos chunk = ChunkPos.containing(instance.center);
        arenaLevel.getChunkSource().addTicketWithRadius(TicketType.PORTAL, chunk, ARENA_CHUNK_TICKET_RADIUS);
        arenaLevel.getChunkAt(instance.center);
    }

    private static void releaseArenaTicket(ServerLevel arenaLevel, Instance instance) {
        ChunkPos chunk = ChunkPos.containing(instance.center);
        arenaLevel.getChunkSource().removeTicketWithRadius(TicketType.PORTAL, chunk, ARENA_CHUNK_TICKET_RADIUS);
    }

    private static Entity findGuardianEntity(ServerLevel arenaLevel, Instance instance) {
        keepArenaLoaded(arenaLevel, instance);
        return arenaLevel.getEntity(instance.guardianUuid);
    }

    private static BlockPos allocateArenaCenter(ServerLevel arenaLevel) {
        for (int attempts = 0; attempts < ARENA_GRID_COLUMNS * 8; attempts++) {
            BlockPos candidate = arenaCenterForIndex(nextArenaIndex++);
            AABB occupiedCheck = new AABB(candidate).inflate(ARENA_SIZE * 1.5D, ARENA_WALL_HEIGHT + 8.0D, ARENA_SIZE * 1.5D);
            if (arenaLevel.getEntitiesOfClass(FiveDomainGuardianEntity.class, occupiedCheck).isEmpty()) {
                return candidate;
            }
        }
        return arenaCenterForIndex(nextArenaIndex++);
    }

    private static BlockPos arenaCenterForIndex(int index) {
        int slot = Math.max(1, index) - 1;
        int column = slot % ARENA_GRID_COLUMNS;
        int row = slot / ARENA_GRID_COLUMNS;
        return new BlockPos(
                ARENA_BASE_X + (column + 1) * ARENA_SPACING,
                ARENA_Y,
                (row + 1) * ARENA_SPACING
        );
    }

    private static void teleportToArena(ServerPlayer player, ServerLevel arenaLevel, BlockPos center) {
        player.teleportTo(arenaLevel, center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 18.5D,
                Set.<Relative>of(), 180.0F, 0.0F, false);
    }

    private static void teleportBack(MinecraftServer server, ServerPlayer player, ReturnPoint returnPoint) {
        ServerLevel returnLevel = server.getLevel(returnPoint.dimension());
        if (returnLevel == null) {
            returnLevel = server.getLevel(Level.OVERWORLD);
        }
        if (returnLevel == null) {
            return;
        }
        Vec3 pos = returnPoint.position();
        player.teleportTo(returnLevel, pos.x, pos.y, pos.z, Set.<Relative>of(), returnPoint.yRot(), returnPoint.xRot(), false);
        clearSavedReturnPoint(player);
    }

    private static boolean returnToSavedEntrance(MinecraftServer server, ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!hasSavedReturnPoint(player)) {
            return false;
        }
        ResourceKey<Level> dimension = dimensionFromId(data.getStringOr(PLAYER_RETURN_DIM_TAG, ""));
        ServerLevel returnLevel = server.getLevel(dimension);
        if (returnLevel == null) {
            returnLevel = server.getLevel(Level.OVERWORLD);
        }
        if (returnLevel == null) {
            return false;
        }
        BlockPos respawnPos = returnLevel.getRespawnData().pos();
        player.teleportTo(returnLevel,
                data.getDoubleOr(PLAYER_RETURN_X_TAG, respawnPos.getX() + 0.5D),
                data.getDoubleOr(PLAYER_RETURN_Y_TAG, respawnPos.getY()),
                data.getDoubleOr(PLAYER_RETURN_Z_TAG, respawnPos.getZ() + 0.5D),
                Set.<Relative>of(),
                data.getFloatOr(PLAYER_RETURN_Y_ROT_TAG, player.getYRot()),
                data.getFloatOr(PLAYER_RETURN_X_ROT_TAG, player.getXRot()),
                false);
        clearSavedReturnPoint(player);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("已返回五域門口。").withStyle(ChatFormatting.GRAY), false);
        return true;
    }

    private static void saveReturnPoint(ServerPlayer player, String instanceId, ReturnPoint returnPoint) {
        CompoundTag data = player.getPersistentData();
        data.putString(PLAYER_RETURN_INSTANCE_TAG, instanceId);
        data.putString(PLAYER_RETURN_DIM_TAG, returnPoint.dimension().identifier().toString());
        data.putDouble(PLAYER_RETURN_X_TAG, returnPoint.position().x);
        data.putDouble(PLAYER_RETURN_Y_TAG, returnPoint.position().y);
        data.putDouble(PLAYER_RETURN_Z_TAG, returnPoint.position().z);
        data.putFloat(PLAYER_RETURN_Y_ROT_TAG, returnPoint.yRot());
        data.putFloat(PLAYER_RETURN_X_ROT_TAG, returnPoint.xRot());
    }

    private static boolean hasSavedReturnPoint(ServerPlayer player) {
        return player.getPersistentData().contains(PLAYER_RETURN_DIM_TAG);
    }

    private static void clearSavedReturnPoint(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        data.remove(PLAYER_RETURN_INSTANCE_TAG);
        data.remove(PLAYER_RETURN_DIM_TAG);
        data.remove(PLAYER_RETURN_X_TAG);
        data.remove(PLAYER_RETURN_Y_TAG);
        data.remove(PLAYER_RETURN_Z_TAG);
        data.remove(PLAYER_RETURN_Y_ROT_TAG);
        data.remove(PLAYER_RETURN_X_ROT_TAG);
    }

    private static ResourceKey<Level> dimensionFromId(String id) {
        Identifier location = RpgPlatform.tryParseId(id);
        if (location == null) {
            return Level.OVERWORLD;
        }
        return RpgPlatform.levelKey(location);
    }

    private static void copyString(CompoundTag from, CompoundTag to, String key) {
        if (from.contains(key)) {
            to.putString(key, from.getStringOr(key, ""));
        }
    }

    private static void copyDouble(CompoundTag from, CompoundTag to, String key) {
        if (from.contains(key)) {
            to.putDouble(key, from.getDoubleOr(key, 0.0D));
        }
    }

    private static void copyFloat(CompoundTag from, CompoundTag to, String key) {
        if (from.contains(key)) {
            to.putFloat(key, from.getFloatOr(key, 0.0F));
        }
    }

    private static void keepGuardianInside(FiveDomainGuardianEntity guardian, Instance instance) {
        double dx = Math.abs(guardian.getX() - (instance.center.getX() + 0.5D));
        double dz = Math.abs(guardian.getZ() - (instance.center.getZ() + 0.5D));
        double limit = ARENA_SIZE / 2.0D - 4.0D;
        if (dx <= limit && dz <= limit && guardian.getY() >= instance.center.getY() && guardian.getY() <= instance.center.getY() + ARENA_WALL_HEIGHT) {
            return;
        }
        guardian.getNavigation().stop();
        guardian.setDeltaMovement(Vec3.ZERO);
        guardian.snapTo(instance.center.getX() + 0.5D, instance.center.getY() + 2.0D, instance.center.getZ() + 0.5D,
                guardian.getYRot(), guardian.getXRot());
    }

    private static List<ServerPlayer> playersInArena(ServerLevel level, Instance instance) {
        return level.getEntitiesOfClass(ServerPlayer.class, arenaBounds(instance));
    }

    private static AABB arenaBounds(Instance instance) {
        int half = ARENA_SIZE / 2 + 2;
        return new AABB(
                instance.center.getX() - half,
                instance.center.getY(),
                instance.center.getZ() - half,
                instance.center.getX() + half,
                instance.center.getY() + ARENA_WALL_HEIGHT + 3,
                instance.center.getZ() + half
        );
    }

    private static void buildArena(ServerLevel level, BlockPos center) {
        int half = ARENA_SIZE / 2;
        int minX = center.getX() - half;
        int maxX = center.getX() + half;
        int minZ = center.getZ() - half;
        int maxZ = center.getZ() + half;
        int floorY = center.getY();
        int roofY = floorY + ARENA_WALL_HEIGHT + 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = floorY; y <= roofY; y++) {
            for (int x = minX - 1; x <= maxX + 1; x++) {
                for (int z = minZ - 1; z <= maxZ + 1; z++) {
                    boolean floor = y == floorY;
                    boolean roof = y == roofY;
                    boolean wall = x == minX - 1 || x == maxX + 1 || z == minZ - 1 || z == maxZ + 1;
                    pos.set(x, y, z);
                    BlockState state = Blocks.AIR.defaultBlockState();
                    if (floor) {
                        state = floorState(x, z, center);
                    } else if (roof) {
                        state = ceilingState(x, z, center);
                    } else if (wall) {
                        state = wallState(y, floorY);
                    }
                    level.setBlock(pos, state, 2);
                }
            }
        }
        decoratePillars(level, center);
    }

    private static BlockState floorState(int x, int z, BlockPos center) {
        int dx = Math.abs(x - center.getX());
        int dz = Math.abs(z - center.getZ());
        if (dx <= 1 && dz <= 1) {
            return Blocks.REINFORCED_DEEPSLATE.defaultBlockState();
        }
        if (dx == dz || dx + dz == 12) {
            return Blocks.SMOOTH_BASALT.defaultBlockState();
        }
        return (x + z) % 2 == 0 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState();
    }

    private static BlockState wallState(int y, int floorY) {
        if (y <= floorY + 2) {
            return Blocks.BEDROCK.defaultBlockState();
        }
        if ((y - floorY) % 6 == 0) {
            return Blocks.CRYING_OBSIDIAN.defaultBlockState();
        }
        return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    }

    private static BlockState ceilingState(int x, int z, BlockPos center) {
        int dx = Math.abs(x - center.getX());
        int dz = Math.abs(z - center.getZ());
        if ((dx == 0 && dz % 12 == 0) || (dz == 0 && dx % 12 == 0)) {
            return Blocks.SEA_LANTERN.defaultBlockState();
        }
        if (dx == dz || dx + dz == 12) {
            return Blocks.CRYING_OBSIDIAN.defaultBlockState();
        }
        return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    }

    private static void decoratePillars(ServerLevel level, BlockPos center) {
        BlockState[] cores = {
                Blocks.GRASS_BLOCK.defaultBlockState(),
                Blocks.BLUE_ICE.defaultBlockState(),
                Blocks.CHISELED_SANDSTONE.defaultBlockState(),
                Blocks.MAGMA_BLOCK.defaultBlockState(),
                Blocks.END_STONE_BRICKS.defaultBlockState()
        };
        BlockPos[] positions = {
                center.offset(0, 1, -17),
                center.offset(16, 1, -5),
                center.offset(10, 1, 14),
                center.offset(-10, 1, 14),
                center.offset(-16, 1, -5)
        };
        for (int i = 0; i < positions.length; i++) {
            BlockPos base = positions[i];
            for (int y = 0; y < 4; y++) {
                level.setBlock(base.above(y), Blocks.OBSIDIAN.defaultBlockState(), 2);
            }
            level.setBlock(base.above(4), cores[i], 2);
        }
    }

    private record RitualState(
            BlockPos center,
            int altarCount,
            int emptyAltars,
            EnumSet<FiveDomainCoreType> foundCores,
            EnumSet<FiveDomainCoreType> duplicateCores,
            List<BlockPos> missingAltars
    ) {
        private boolean hasFullShape() {
            return missingAltars.isEmpty();
        }

        private boolean complete() {
            return hasFullShape()
                    && emptyAltars == 0
                    && duplicateCores.isEmpty()
                    && foundCores.size() == FiveDomainCoreType.values().length;
        }

        private int score() {
            return altarCount * 10 + foundCores.size() - duplicateCores.size() * 3;
        }

        private String missingCoreNames() {
            List<String> missing = new ArrayList<>();
            for (FiveDomainCoreType type : FiveDomainCoreType.values()) {
                if (!foundCores.contains(type)) {
                    missing.add(type.displayName());
                }
            }
            return missing.isEmpty() ? "無" : String.join("、", missing);
        }

        private String duplicateCoreNames() {
            List<String> names = new ArrayList<>();
            for (FiveDomainCoreType type : duplicateCores) {
                names.add(type.displayName());
            }
            return names.isEmpty() ? "無" : String.join("、", names);
        }
    }

    private static final class Instance {
        private final String id;
        private final BlockPos center;
        private final UUID guardianUuid;
        private final ReturnPoint returnPoint;
        private final ResourceKey<Level> entranceDimension;
        private final BlockPos ritualCenter;
        private final int bossLevel;
        private final Set<UUID> participants = ConcurrentHashMap.newKeySet();
        private long lastActiveGameTime;
        private boolean completed;

        private Instance(String id, BlockPos center, UUID guardianUuid, ReturnPoint returnPoint,
                         ResourceKey<Level> entranceDimension, BlockPos ritualCenter, int bossLevel, long createdGameTime) {
            this.id = id;
            this.center = center;
            this.guardianUuid = guardianUuid;
            this.returnPoint = returnPoint;
            this.entranceDimension = entranceDimension;
            this.ritualCenter = ritualCenter;
            this.bossLevel = bossLevel;
            this.lastActiveGameTime = createdGameTime;
        }
    }

    private record ReturnPoint(ResourceKey<Level> dimension, Vec3 position, float yRot, float xRot) {
    }
}
