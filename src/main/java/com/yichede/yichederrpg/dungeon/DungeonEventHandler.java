package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dimension.TeleportManager;
import com.yichede.yichederrpg.dimension.HubIslandGenerator;
import com.yichede.yichederrpg.network.packet.SyncMonsterDataPacket;
import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;
import com.yichede.yichederrpg.worldevent.AncientCaveWorldEventManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class DungeonEventHandler {

    private static final Map<UUID, ServerBossEvent> RIFT_BARS = new ConcurrentHashMap<>();
    private static final Map<UUID, RiftBossCountdown> BOSS_SPAWN_COUNTDOWN = new ConcurrentHashMap<>();
    private static final Map<UUID, BlockPos> LAST_RIFT_KILL_POS = new ConcurrentHashMap<>();
    private static final Random RANDOM = new Random();
    public static final String RIFT_GUARDIAN_TAG = "yichederrpg:rift_guardian";
    public static final String RIFT_GUARDIAN_REDUCTION_TAG = "yichederrpg:rift_guardian_reduction";
    public static final String RIFT_GUARDIAN_LOOT_MULTIPLIER_TAG = "yichederrpg:rift_guardian_loot_multiplier";
    public static final String RIFT_GUARDIAN_EXP_MULTIPLIER_TAG = "yichederrpg:rift_guardian_exp_multiplier";

    private record RiftBossCountdown(ResourceKey<Level> levelKey, int ticks) {
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        DungeonManager.onServerAboutToStart(event.getServer());
        HubIslandGenerator.onServerAboutToStart();
        DungeonEntryInviteManager.clear();
        RIFT_BARS.clear();
        BOSS_SPAWN_COUNTDOWN.clear();
        LAST_RIFT_KILL_POS.clear();
        DungeonEncounterManager.clearAll();
        DungeonCompletionReward.clearAll();
        RiftGuardianTelegraphManager.clear();
        AncientCaveWorldEventManager.onServerAboutToStart(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        DungeonSessions.recover(event.getServer());
        AncientCaveWorldEventManager.onServerAboutToStart(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        DungeonManager.onServerStopping(event.getServer());
        DungeonEntryInviteManager.clear();
        RIFT_BARS.clear();
        BOSS_SPAWN_COUNTDOWN.clear();
        LAST_RIFT_KILL_POS.clear();
        DungeonEncounterManager.clearAll();
        RiftGuardianTelegraphManager.clear();
        AncientCaveWorldEventManager.onServerStopping();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        DungeonManager.onServerStopped(event.getServer());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        HubIslandGenerator.tickPreload(event.getServer());
        DungeonManager.tick(event.getServer());
        BudgetedTerrainWork.tick(event.getServer());
        DungeonSessions.tick(event.getServer());
        DungeonEntryInviteManager.tick(event.getServer());
        RiftGuardianTelegraphManager.tick(event.getServer());
        AncientCaveWorldEventManager.tick(event.getServer());
        if (event.getServer().getTickCount() % 10 == 0) {
            tickRiftGuardianPhases(event.getServer());
        }
        
        if (!BOSS_SPAWN_COUNTDOWN.isEmpty()) {
            for (Map.Entry<UUID, RiftBossCountdown> entry : List.copyOf(BOSS_SPAWN_COUNTDOWN.entrySet())) {
                UUID instanceId = entry.getKey();
                RiftBossCountdown countdown = entry.getValue();
                int timeLeft = countdown.ticks() - 1;

                ServerLevel sl = event.getServer().getLevel(countdown.levelKey());
                DungeonSavedData.InstanceInfo info = findInstanceById(event.getServer(), instanceId);
                if (sl == null || info == null) {
                    clearRiftStateForInstance(instanceId, sl, info);
                    continue;
                }

                // Keep the countdown/session metadata, not chunk activity, while the whole party is away.
                if (playersInInstance(sl, info).isEmpty()) continue;

                if (timeLeft % 10 == 0) {
                    clearTransientRiftMobs(sl, info);
                }

                if (timeLeft <= 0) {
                    BOSS_SPAWN_COUNTDOWN.remove(instanceId);
                    BlockPos spawnPos = findRiftGuardianSpawnPos(sl, info);
                    boolean spawned = spawnRiftGuardian(sl, spawnPos, info.targetLevel());
                    if (spawned) {
                        DungeonSavedData.get(sl).updateProgress(info.uuid(), 1.0f, true);
                        YiCheDeRPG.LOGGER.info("[Dungeon] Rift guardian spawned for instance {} at {}", instanceId, spawnPos);
                    } else {
                        var session = DungeonSessionData.get(sl).session(instanceId);
                        if (session != null) DungeonSessions.spawnFailed(sl, info, session);
                        if (DungeonSessionData.get(sl).session(instanceId) != null) BOSS_SPAWN_COUNTDOWN.put(instanceId, new RiftBossCountdown(countdown.levelKey(), 60));
                        YiCheDeRPG.LOGGER.warn("[Dungeon] Failed to spawn rift guardian for instance {} at {}, retrying shortly", instanceId, spawnPos);
                    }
                } else {
                    BOSS_SPAWN_COUNTDOWN.put(instanceId, new RiftBossCountdown(countdown.levelKey(), timeLeft));
                }
            }
        }
    }

    private static DungeonSavedData.InstanceInfo findInstanceById(MinecraftServer server, UUID instanceId) {
        DungeonSavedData registry = DungeonSavedData.get(server.overworld());
        return registry.getInstances().get(instanceId);
    }

    private static List<ServerPlayer> playersInInstance(ServerLevel level, DungeonSavedData.InstanceInfo info) {
        List<ServerPlayer> players = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (!DungeonSessions.member(player, info.uuid())) continue;
            DungeonManager.findInstanceAt(level, player.blockPosition())
                    .filter(playerInfo -> playerInfo.uuid().equals(info.uuid()))
                    .ifPresent(playerInfo -> players.add(player));
        }
        return players;
    }

    private static boolean entityBelongsToInstance(ServerLevel level, net.minecraft.world.entity.Entity entity,
            DungeonSavedData.InstanceInfo info) {
        return DungeonManager.findInstanceAt(level, entity.blockPosition())
                .filter(entityInfo -> entityInfo.uuid().equals(info.uuid()))
                .isPresent();
    }

    private static void clearTransientRiftMobs(ServerLevel level, DungeonSavedData.InstanceInfo info) {
        double radius = DungeonManager.INSTANCE_RADIUS;
        AABB bounds = new AABB(
                info.centerX() - radius, level.getMinY(), info.centerZ() - radius,
                info.centerX() + radius, level.getMaxY(), info.centerZ() + radius);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, bounds, candidate ->
                !candidate.isRemoved() && !candidate.getPersistentData().contains(RIFT_GUARDIAN_TAG))) {
            if (!mob.isRemoved()) {
                mob.discard();
            }
        }
    }

    private static void broadcastToInstance(ServerLevel level, DungeonSavedData.InstanceInfo info, Component message) {
        playersInInstance(level, info).forEach(player -> com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, message, false));
    }

    private static void clearRiftStateForInstance(UUID instanceId, ServerLevel level, DungeonSavedData.InstanceInfo info) {
        BOSS_SPAWN_COUNTDOWN.remove(instanceId);
        LAST_RIFT_KILL_POS.remove(instanceId);
        ServerBossEvent bar = RIFT_BARS.remove(instanceId);
        if (bar != null && level != null && info != null) {
            playersInInstance(level, info).forEach(bar::removePlayer);
        }
    }

    private static void clearRiftStateForLevel(ServerLevel level) {
        String levelKey = level.dimension().identifier().toString();
        DungeonSavedData registry = DungeonSavedData.get(level);
        for (DungeonSavedData.InstanceInfo info : List.copyOf(registry.getInstances().values())) {
            if (info.levelKey().equals(levelKey)) {
                clearRiftStateForInstance(info.uuid(), level, info);
            }
        }
    }

    private static void cleanupInactiveInstances(ServerLevel level) {
        String levelKey = level.dimension().identifier().toString();
        DungeonSavedData registry = DungeonSavedData.get(level);
        for (DungeonSavedData.InstanceInfo info : List.copyOf(registry.getInstances().values())) {
            if (!info.levelKey().equals(levelKey) || !playersInInstance(level, info).isEmpty()) {
                continue;
            }
            if (DungeonSessionData.get(level).session(info.uuid()) != null) continue;
            expireInstance(level, info);
            YiCheDeRPG.LOGGER.info("[Dungeon] Removed inactive {} instance {}", info.typeId(), info.uuid());
        }
    }

    static void expireInstance(ServerLevel level, DungeonSavedData.InstanceInfo info) {
        DungeonManager.onInstanceReleased(info);
        DungeonLootSavedData.get(level).retireReceipts(info.uuid());
        DungeonSessionData.get(level).close(info.uuid());
        DungeonSavedData.get(level).removeInstance(info.uuid());
        DungeonEncounterManager.clearInstance(info.uuid());
        if ("ancient_cave".equals(info.typeId())) {
            AncientCaveWorldEventManager.onInstanceFailedOrAbandoned(level.getServer(), info.uuid());
        }
        clearRiftStateForInstance(info.uuid(), level, info);
    }

    private static BlockPos findRiftGuardianSpawnPos(ServerLevel level, DungeonSavedData.InstanceInfo info) {
        BlockPos lastKillPos = LAST_RIFT_KILL_POS.get(info.uuid());
        if (lastKillPos != null && level.getWorldBorder().isWithinBounds(lastKillPos)) {
            return lastKillPos;
        }

        for (ServerPlayer player : level.players()) {
            DungeonSavedData.InstanceInfo playerInstance = DungeonManager.findInstanceAt(level, player.blockPosition()).orElse(null);
            if (playerInstance != null && playerInstance.uuid().equals(info.uuid())) {
                return player.blockPosition();
            }
        }

        return new BlockPos((int) Math.round(info.centerX()), 80, (int) Math.round(info.centerZ()));
    }

    private static void clearRiftGuardianSpawnSpace(ServerLevel level, BlockPos center) {
        for (int dx = -2; dx <= 1; dx++) {
            for (int dz = -2; dz <= 1; dz++) {
                for (int dy = 0; dy < 5; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (level.getWorldBorder().isWithinBounds(pos)) {
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityTravel(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (player.level().dimension().equals(ModDimensions.DUNGEON_ANCIENT_CAVE_LEVEL)) {
                if (event.getDimension().equals(Level.OVERWORLD)
                        && TeleportManager.consumeAuthorizedDungeonReturn(player)) {
                    return;
                }
                event.setCanceled(true);
                MinecraftServer server = player.level().getServer();
                if (server != null) {
                    server.execute(() -> TeleportManager.returnDungeonPlayerToLastOverworldPosition(player));
                }
                return;
            }
            if (event.getDimension().equals(ModDimensions.RPG_HUB_LEVEL)) return;
            if (event.getDimension().equals(player.level().dimension())) return;
            if (ModDimensions.isDungeon(player.level())) {
                DungeonSessions.died(player);
                event.setCanceled(true);
                MinecraftServer server = player.level().getServer();
                if (server != null) {
                    server.execute(() -> TeleportManager.teleportToRPGHub(player));
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDungeonEventObjectiveBreak(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (AncientCaveWorldEventManager.onEntranceBlockBreak(player, level, event.getPos())) {
            event.setCanceled(true);
            return;
        }
        if (DungeonEncounterManager.onObjectiveBlockBreak(player, level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDungeonEventObjectiveUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (AncientCaveWorldEventManager.onEntranceUse(player, level, event.getPos())) {
            event.setCanceled(true);
            return;
        }
        if (DungeonEncounterManager.onObjectiveBlockUse(player, level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMobDeath(LivingDeathEvent event) {
        if (event.isCanceled()) return;
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;

        if (entity instanceof ServerPlayer player) {
            if (ModDimensions.isDungeon(player.level())) {
                DungeonManager.clearDungeonTimer(player);
            }
            return;
        }

        if (entity instanceof EnderDragon && entity.level() instanceof ServerLevel endLevel && ModDimensions.isEndPoolDimension(endLevel.dimension())) {
            endLevel.getServer().execute(() -> {
                DungeonManager.scheduleEndDungeonCompletionAfterDragonDeath(endLevel);
            });
            return;
        }

        if (!(entity instanceof Mob mob)) return;
        
        Level level = mob.level();
        if (level instanceof ServerLevel sl && ModDimensions.isDungeon(sl)) {
            DungeonSavedData registry = DungeonSavedData.get(sl);
            DungeonSavedData.InstanceInfo info = DungeonManager.findInstanceAt(sl, mob.blockPosition()).orElse(null);
            
            if (info != null) {
                var journal = DungeonSessionData.get(sl); var session = journal.session(info.uuid());
                if (session != null && mob.getUUID().toString().equals(session.getStringOr("boss", ""))) {
                    session.remove("boss"); session.remove("pulseDue"); session.remove("tailDue"); session.remove("dead"); journal.setDirty();
                }
                if (mob.getPersistentData().getBooleanOr(DungeonSessions.MAIN_BOSS, false)
                        && info.uuid().equals(DungeonSessions.owner(mob))) DungeonSessions.complete(sl, info);
                DungeonEncounterManager.onMobDeath(mob, sl, info);
            }

            if (info != null && HerbRealmDungeon.onGatekeeperDeath(mob, sl, info)) {
                registry.updateProgress(info.uuid(), 1.0f, true);
                DungeonCompletionReward.grantToInstancePlayers(sl, info, "herb_realm_gatekeeper");
                DungeonSessions.complete(sl, info);
            }

            if (info != null && mob.getPersistentData().getBooleanOr(RIFT_GUARDIAN_TAG, false)) {
                RiftGuardianTelegraphManager.unregisterGuardian(mob);
                DungeonCompletionReward.grantToInstancePlayers(sl, info, "rift_guardian");
                DungeonSessions.complete(sl, info);
                for (ServerPlayer player : sl.players()) {
                    DungeonSavedData.InstanceInfo playerInfo = DungeonManager.findInstanceAt(sl, player.blockPosition()).orElse(null);
                    if (playerInfo != null && playerInfo.uuid().equals(info.uuid())) {
                        SpiritVeinMainQuestManager.recordRiftGuardianDefeated(player);
                    }
                }
            }

            if (info != null && "rift".equals(info.typeId()) && !info.bossSpawned()) {
                LAST_RIFT_KILL_POS.put(info.uuid(), mob.blockPosition());

                float add = 0.02f;
                Rarity rarity = RPGSystemAPI.getMonsterAPI().map(api -> api.getRarity(mob)).orElse(Rarity.COMMON);
                add += rarity.ordinal() * 0.05f;
                
                float oldProgress = info.riftProgress();
                float newProgress = Math.min(1.0f, oldProgress + add);
                // Treat near-full progress as complete to avoid floating point precision stalls.
                boolean shouldSpawnBoss = newProgress >= 0.99f;
                
                YiCheDeRPG.LOGGER.info("[DungeonEvent] Rift progress: {} -> {} ({})", oldProgress, newProgress, sl.dimension().identifier());
                
                registry.updateProgress(info.uuid(), newProgress, false);
                updateRiftBar(sl, info, newProgress);
                
                if (shouldSpawnBoss && !BOSS_SPAWN_COUNTDOWN.containsKey(info.uuid())) {
                    YiCheDeRPG.LOGGER.info("[DungeonEvent] Rift progress complete; starting boss spawn countdown for instance {}", info.uuid());
                    clearTransientRiftMobs(sl, info);
                    BOSS_SPAWN_COUNTDOWN.put(info.uuid(), new RiftBossCountdown(sl.dimension(), 40));
                    broadcastToInstance(sl, info, Component.translatable("message.yichederrpg.rift_guardian_warning"));
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void updateRiftBar(ServerLevel level, DungeonSavedData.InstanceInfo info, float progress) {
        ServerBossEvent bar = RIFT_BARS.get(info.uuid());
        if (bar == null) {
            try {
                Class<?> colorClass = null;
                Class<?> overlayClass = null;
                for (Class<?> c : BossEvent.class.getDeclaredClasses()) {
                    if (c.getSimpleName().equals("Color")) colorClass = c;
                    else if (c.getSimpleName().equals("Overlay")) overlayClass = c;
                }
                if (colorClass != null && overlayClass != null) {
                    Object purple = Enum.valueOf((Class<Enum>) colorClass, "PURPLE");
                    Object progressStyle = Enum.valueOf((Class<Enum>) overlayClass, "PROGRESS");
                    Constructor<ServerBossEvent> ctor = ServerBossEvent.class.getConstructor(Component.class, colorClass, overlayClass);
                    bar = ctor.newInstance(Component.translatable("bossbar.yichederrpg.rift_progress"), purple, progressStyle);
                    RIFT_BARS.put(info.uuid(), bar);
                }
            } catch (Exception e) {}
        }
        
        if (bar != null) {
            bar.setProgress(progress);
            playersInInstance(level, info).forEach(bar::addPlayer);
            if (progress >= 1.0f) {
                playersInInstance(level, info).forEach(bar::removePlayer);
                RIFT_BARS.remove(info.uuid());
            }
        } else {
            StringBuilder sb = new StringBuilder("§d秘境探索進度: §8[");
            int filled = (int)(progress * 20);
            for (int i = 0; i < 20; i++) {
                sb.append(i < filled ? "§d|" : "§7|");
            }
            sb.append("§8] §d").append((int)(progress * 100)).append("%");
            Component msg = Component.translatable("message.yichederrpg.rift_progress", sb.toString());
            playersInInstance(level, info).forEach(p -> com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(p, msg, true));
        }
    }

    private static boolean spawnRiftGuardian(ServerLevel level, BlockPos pos, int levelValue) {
        LightningBolt lightning = EntityTypes.LIGHTNING_BOLT.create(level, null, pos, EntitySpawnReason.EVENT, true, false);
        if (lightning != null) {
            lightning.setVisualOnly(true);
            level.addFreshEntity(lightning);
        }

        EntityType<? extends Mob>[] pool = getBossPool();
        EntityType<? extends Mob> type = pool[RANDOM.nextInt(pool.length)];
        GuardianSpec spec = GuardianSpec.legendary(type);
        int guardianLevel = com.yichede.yichederrpg.boss.BossBalance.level(levelValue + 5);

        for (int attempt = 0; attempt < 8; attempt++) {
            BlockPos spawnPos = attempt == 0 ? pos : pos.offset(RANDOM.nextInt(9) - 4, 0, RANDOM.nextInt(9) - 4);
            clearRiftGuardianSpawnSpace(level, spawnPos);
            Mob boss = type.create(level, null, spawnPos, EntitySpawnReason.EVENT, true, false);
            if (boss == null) {
                continue;
            }

            boss.setCustomName(Component.empty()
                    .append(Component.literal("["))
                    .append(spec.rarity().getDisplayComponent())
                    .append(Component.literal("] "))
                    .append(Component.translatable("entity.yichederrpg.rift_guardian", type.getDescription())));
            boss.setCustomNameVisible(true);
            boss.getPersistentData().putBoolean(RIFT_GUARDIAN_TAG, true);
            boss.getPersistentData().putInt(RiftGuardianCombatRules.RIFT_GUARDIAN_LEVEL_TAG, guardianLevel);
            boss.getPersistentData().putDouble(RIFT_GUARDIAN_REDUCTION_TAG, spec.reductionPercent());
            boss.getPersistentData().putDouble(RIFT_GUARDIAN_LOOT_MULTIPLIER_TAG, spec.lootMultiplier());
            boss.getPersistentData().putDouble(RIFT_GUARDIAN_EXP_MULTIPLIER_TAG, spec.expMultiplier());
            boss.setPersistenceRequired();

            RPGSystemAPI.getMonsterAPI().ifPresent(api -> {
                api.initializeMonster(boss, guardianLevel, spec.rarity());
                com.yichede.yichederrpg.boss.BossEncounterRules.configure(boss,
                        com.yichede.yichederrpg.boss.BossBalance.Profile.RIFT, guardianLevel,
                        RiftGuardianCombatRules.healthFactor(boss.getType()), RiftGuardianCombatRules.attackFactor(boss.getType()));
                var healthAttr = boss.getAttribute(Attributes.MAX_HEALTH);
                if (healthAttr != null) {
                    double hp = RiftGuardianCombatRules.getTargetHealth(boss.getType(), guardianLevel);
                    healthAttr.setBaseValue(hp);
                    boss.setHealth((float) hp);
                }
                var attackAttr = boss.getAttribute(Attributes.ATTACK_DAMAGE);
                if (attackAttr != null) {
                    attackAttr.setBaseValue(RiftGuardianCombatRules.getPrimaryDamage(boss.getType(), guardianLevel));
                }
                var scaleAttr = boss.getAttribute(Attributes.SCALE);
                if (scaleAttr != null) {
                    scaleAttr.setBaseValue(spec.scale());
                }
                var knockbackAttr = boss.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
                if (knockbackAttr != null) {
                    knockbackAttr.setBaseValue(Math.max(knockbackAttr.getBaseValue(), 0.9));
                }
            });

            DungeonManager.findInstanceAt(level, spawnPos).ifPresent(owner -> playersInInstance(level, owner).stream().findFirst().ifPresent(boss::setTarget));
            if (level.addFreshEntity(boss)) {
                RiftGuardianTelegraphManager.registerGuardian(level, boss);
                syncBossData(level, boss, spec.rarity(), guardianLevel);
                level.players().forEach(p -> com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(p, Component.translatable(
                        "message.yichederrpg.rift_guardian_spawned",
                        spec.rarity().getDisplayComponent(),
                        guardianLevel,
                        spawnPos.getX(),
                        spawnPos.getY(),
                        spawnPos.getZ()
                ), false));
                return true;
            }
        }
        return false;
    }

    private static void tickRiftGuardianPhases(MinecraftServer server) {
        for (Mob mob : RiftGuardianTelegraphManager.livingGuardians(server)) {
            if (mob.level() instanceof ServerLevel level) {
                DungeonSavedData.InstanceInfo info = DungeonManager.findInstanceAt(level, mob.blockPosition()).orElse(null);
                if (info == null || playersInInstance(level, info).isEmpty()) continue;
                BossPhaseSystem.checkAndTriggerPhase(mob, level);
            }
        }
    }

    private static GuardianSpec rollGuardianSpec(EntityType<? extends Mob> type) {
        double roll = RANDOM.nextDouble();
        if (roll < 0.05) {
            return GuardianSpec.legendary(type);
        }
        if (roll < 0.20) {
            return GuardianSpec.epic(type);
        }
        if (roll < 0.50) {
            return GuardianSpec.rare(type);
        }
        return GuardianSpec.common(type);
    }

    private record GuardianSpec(
            Rarity rarity,
            double scale,
            double healthMultiplier,
            double attackMultiplier,
            double reductionPercent,
            double lootMultiplier,
            double expMultiplier
    ) {
        static GuardianSpec common(EntityType<? extends Mob> type) {
            return new GuardianSpec(Rarity.COMMON, scaleFor(type, 1.4, 1.25), 8.0, 1.5, 8.0, 3.0, 3.0);
        }

        static GuardianSpec rare(EntityType<? extends Mob> type) {
            return new GuardianSpec(Rarity.RARE, scaleFor(type, 1.4, 1.25), 12.0, 2.0, 14.0, 4.0, 4.0);
        }

        static GuardianSpec epic(EntityType<? extends Mob> type) {
            return new GuardianSpec(Rarity.EPIC, scaleFor(type, 1.7, 1.3), 18.0, 2.8, 20.0, 5.0, 5.0);
        }

        static GuardianSpec legendary(EntityType<? extends Mob> type) {
            return new GuardianSpec(Rarity.LEGENDARY, scaleFor(type, 2.0, 1.35), 25.0, 3.5, 25.0, 6.0, 6.0);
        }

        private static double scaleFor(EntityType<? extends Mob> type, double normalScale, double largeScale) {
            return type == EntityTypes.WARDEN || type == EntityTypes.WITHER ? largeScale : normalScale;
        }
    }

    private static void syncBossData(ServerLevel level, Mob boss, Rarity rarity, int levelValue) {
        SyncMonsterDataPacket packet = new SyncMonsterDataPacket(boss.getId(), rarity.ordinal(), levelValue);
        net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket mcPacket = 
            new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(packet);
        level.players().forEach(p -> p.connection.send(mcPacket));
    }

    @SuppressWarnings("unchecked")
    private static EntityType<? extends Mob>[] getBossPool() {
        return new EntityType[]{
            EntityTypes.WITHER,
            EntityTypes.EVOKER,
            EntityTypes.WARDEN,
            EntityTypes.WITCH,
            EntityTypes.ZOMBIE,
            EntityTypes.SKELETON,
            EntityTypes.ENDERMAN
        };
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Level level = player.level();
            if (level instanceof ServerLevel sl && ModDimensions.isDungeon(sl)) {
                UUID owned = DungeonSessions.owner(player);
                var ownedInfo = owned == null ? null : DungeonSavedData.get(sl).getInstances().get(owned);
                if (ownedInfo == null) {
                    if (player.tickCount % 20 == 0) DungeonSessions.evacuate(player, "");
                    return;
                }
                double ownedX = player.getX() - ownedInfo.centerX(), ownedZ = player.getZ() - ownedInfo.centerZ();
                if (ownedX * ownedX + ownedZ * ownedZ > DungeonManager.INSTANCE_RADIUS * (double) DungeonManager.INSTANCE_RADIUS
                        || player.getY() < sl.getMinY() + 2 || player.getY() >= sl.getMaxY() - 2) {
                    DungeonSessions.checkpoint(player, DungeonSessionData.get(sl).session(owned)); return;
                }
                if ((player.tickCount + player.getId()) % 10 == 0) {
                    DungeonSavedData.InstanceInfo playerInstance = DungeonManager.findInstanceAt(sl, player.blockPosition()).orElse(null);
                    for (Mob guardian : RiftGuardianTelegraphManager.livingGuardians(sl)) {
                        if (guardian.getTarget() != null || playerInstance == null) {
                            continue;
                        }
                        DungeonManager.findInstanceAt(sl, guardian.blockPosition())
                                .filter(info -> info.uuid().equals(playerInstance.uuid()))
                                .ifPresent(info -> guardian.setTarget(player));
                    }
                }
                
                if (player.getY() < -65 || player.getY() > 320) {
                     TeleportManager.teleportPlayerToDimension(player, sl, player.getX(), Math.max(-60, Math.min(310, player.getY())), player.getZ());
                }

                if ((player.tickCount + player.getId()) % 100 == 0) {
                    DungeonManager.findInstanceAt(sl, player.blockPosition())
                            .ifPresentOrElse(
                                    info -> DungeonManager.syncDungeonTimer(player, info),
                                    () -> DungeonManager.clearDungeonTimer(player));
                }

                DungeonManager.findInstanceAt(sl, player.blockPosition()).ifPresent(info -> {
                    DungeonEncounterManager.tickPlayer(player, sl, info);
                    HerbRealmDungeon.tickPlayer(player, sl, info);

                    double dx = player.getX() - info.centerX();
                    double dz = player.getZ() - info.centerZ();
                    double distanceSqr = dx * dx + dz * dz;
                    double radius = DungeonManager.INSTANCE_RADIUS;
                    if (distanceSqr > radius * radius) {
                        double distance = Math.sqrt(distanceSqr);
                        double scale = (radius - 4.0) / Math.max(1.0, distance);
                        double x = info.centerX() + dx * scale;
                        double z = info.centerZ() + dz * scale;
                        TeleportManager.teleportPlayerToDimension(player, sl, x, player.getY(), z);
                        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dungeon_boundary"), true);
                    }
                });
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DungeonSessions.disconnected(player);
            if (player.level() instanceof ServerLevel sl && ModDimensions.isDungeon(sl)) {
                player.getPersistentData().putBoolean("InDungeonOnDisconnect", true);
                MinecraftServer server = sl.getServer();
                if (server != null) {
                    server.execute(() -> {
                        cleanupInactiveInstances(sl);
                        if (sl.players().isEmpty() && !hasRetainedSessions(sl)) {
                            DungeonManager.requestDestruction(sl);
                            clearRiftStateForLevel(sl);
                        }
                    });
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getPersistentData().remove("dungeon_request_after");
            DungeonSessionData.get((ServerLevel) player.level()).remember(player);
            DungeonLootSavedData.get((ServerLevel) player.level()).claimExperience(player);
            DungeonManager.clearDungeonTimer(player);
            if (DungeonSessions.reconnect(player)) {
                player.getPersistentData().remove("InDungeonOnDisconnect");
                return;
            }
            if (player.getPersistentData().contains("InDungeonOnDisconnect") || ModDimensions.isDungeon(player.level())) {
                player.getPersistentData().remove("InDungeonOnDisconnect");
                if (player.level().dimension().equals(ModDimensions.DUNGEON_ANCIENT_CAVE_LEVEL)) {
                    player.level().getServer().execute(() -> TeleportManager.returnDungeonPlayerToLastOverworldPosition(player));
                } else {
                    player.level().getServer().execute(() -> TeleportManager.teleportToRPGHub(player));
                }
            }
            DungeonSessions.departed(player);
            AncientCaveWorldEventManager.syncPlayerMarker(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DungeonManager.clearDungeonTimer(player);
            player.level().getServer().execute(() -> DungeonSessions.respawn(player));
        }
    }

    @SubscribeEvent
    public static void onPlayerChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DungeonManager.clearDungeonTimer(player);
            MinecraftServer server = player.level().getServer();
            if (server != null) {
                ServerLevel fromLevel = server.getLevel(event.getFrom());
                if (fromLevel != null && ModDimensions.isDungeon(fromLevel)) {
                    DungeonSessions.departed(player);
                    cleanupInactiveInstances(fromLevel);
                    if (fromLevel.players().isEmpty() && !hasRetainedSessions(fromLevel)) {
                        DungeonManager.requestDestruction(fromLevel);
                        clearRiftStateForLevel(fromLevel);
                    }
                }
                AncientCaveWorldEventManager.syncPlayerMarker(player);
            }
        }
    }

    private static boolean hasRetainedSessions(ServerLevel level) {
        return DungeonSavedData.get(level).getInstances().values().stream()
                .anyMatch(info -> info.levelKey().equals(level.dimension().identifier().toString())
                        && DungeonSessionData.get(level).session(info.uuid()) != null);
    }
}
