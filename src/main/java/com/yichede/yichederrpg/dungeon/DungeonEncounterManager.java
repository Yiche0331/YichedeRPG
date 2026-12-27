package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.quest.QuestDifficulty;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.entity.AncientCaveLordEntity;
import com.yichede.yichederrpg.equipment.RiftGuardianWeaponHelper;
import com.yichede.yichederrpg.equipment.RiftHunterBowHelper;
import com.yichede.yichederrpg.experience.ExperienceBalance;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.network.packet.dungeon.SyncDungeonEventMarkersPacket;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModEntities;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.worldevent.AncientCaveWorldEventManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DungeonEncounterManager {
    private static final int ENCOUNTERS_PER_INSTANCE = 6;
    private static final int MIN_EVENT_DISTANCE = 160;
    private static final int MAX_EVENT_DISTANCE = 820;
    private static final int TRIGGER_RADIUS = 64;
    private static final int DEFENSE_DURATION_SECONDS = 75;
    private static final int DEFENSE_WAVE_INTERVAL_SECONDS = 15;
    private static final int DEFENSE_CORE_IMPACT_COOLDOWN_SECONDS = 10;
    private static final int DEFENSE_CORE_MAX_IMPACTS = 5;
    private static final int DEFENSE_CORE_MOB_CAP = 18;
    private static final int DEFENSE_CORE_RECOVERY_PER_SECOND = 4;
    private static final int RESCUE_EXTRACTION_DISTANCE_SQR = 9;
    private static final int HAZARD_PULSE_INTERVAL_SECONDS = 3;
    private static final int HAZARD_RADIUS_SQR = 100;
    private static final String EVENT_ID_TAG = "yichederrpg:dungeon_event_id";
    private static final String EVENT_INSTANCE_TAG = "yichederrpg:dungeon_event_instance";
    private static final Map<UUID, List<EventPoint>> EVENTS = new ConcurrentHashMap<>();
    private static final Random REWARD_RANDOM = new Random();

    private DungeonEncounterManager() {
    }

    public static void clearAll() {
        EVENTS.clear();
        BudgetedTerrainWork.clear();
        DungeonCompletionReward.clearAll();
    }

    public static void clearInstance(UUID instanceId) {
        EVENTS.remove(instanceId);
        BudgetedTerrainWork.cancel(instanceId);
        DungeonCompletionReward.clearInstance(instanceId);
    }

    public static void tickPlayer(ServerPlayer player, ServerLevel level, DungeonSavedData.InstanceInfo info) {
        if ("rift".equals(info.typeId()) && info.riftProgress() >= .99F) return; // Boss transition intentionally retires regional mobs.
        if (!DungeonSessions.member(player, info.uuid()) || DungeonSessions.waiting(player)) return;
        if (!isSupported(info.typeId()) || player.tickCount % 20 != 0) {
            return;
        }

        List<EventPoint> events = EVENTS.computeIfAbsent(info.uuid(), id -> createEvents(info));
        if (player.tickCount % 100 == 0) {
            syncEventMarkers(player, level, events);
        }
        for (EventPoint point : events) {
            if (point.generated || point.completed) {
                continue;
            }
            double dx = player.getX() - point.x;
            double dz = player.getZ() - point.z;
            double distance = dx * dx + dz * dz;
            if (distance <= 128 * 128 && !point.generating && !point.terrainReady) {
                queueTerrain(level, info, point);
                return;
            }
            if (distance <= TRIGGER_RADIUS * TRIGGER_RADIUS && point.terrainReady && !point.activating) {
                point.activating = true;
                BudgetedTerrainWork.submit(info.uuid(), level, eventChunks(info, point), List::of,
                        () -> currentPoint(info, point), () -> activePlayer(level, info, point, TRIGGER_RADIUS) != null,
                        () -> {
                            ServerPlayer present = activePlayer(level, info, point, TRIGGER_RADIUS);
                            if (present == null) { point.activating = false; return; }
                            var journal = DungeonSessionData.get(level); var session = journal.session(info.uuid());
                            if (session != null && !session.getBooleanOr("combatStarted", false)) {
                                session.putBoolean("combatStarted", true); journal.setDirty();
                            }
                            generateEvent(level, present, info, point);
                        }, () -> DungeonSessions.abort(level.getServer(), info.uuid(), "EVENT_TERRAIN_UNAVAILABLE", true));
                return;
            }
        }
    }

    public static void onMobDeath(Mob mob, ServerLevel level, DungeonSavedData.InstanceInfo info) {
        if (!mob.getPersistentData().contains(EVENT_ID_TAG) || !isSupported(info.typeId())) {
            return;
        }
        String instanceId = mob.getPersistentData().getStringOr(EVENT_INSTANCE_TAG, "");
        if (!info.uuid().toString().equals(instanceId)) {
            return;
        }

        String eventId = mob.getPersistentData().getStringOr(EVENT_ID_TAG, "");
        List<EventPoint> events = EVENTS.get(info.uuid());
        if (events == null) {
            return;
        }

        for (EventPoint point : events) {
            if (!point.id.equals(eventId) || point.completed) {
                continue;
            }
            point.aliveMobs.remove(mob.getUUID());
            tryCompleteEvent(level, info, point);
            return;
        }
    }

    public static void tickInstance(ServerLevel level, DungeonSavedData.InstanceInfo info) {
        if ("rift".equals(info.typeId()) && info.riftProgress() >= .99F) return;
        for (EventPoint point : EVENTS.getOrDefault(info.uuid(), List.of())) {
            if (!point.generated || point.completed || point.center == null || !level.hasChunkAt(point.center)) continue;
            ServerPlayer nearby = playersInInstance(level, info).stream().filter(p -> !DungeonSessions.waiting(p)
                    && p.distanceToSqr(Vec3.atCenterOf(point.center)) <= 128 * 128).findFirst().orElse(null);
            if (nearby == null) { point.missingSince = 0; continue; }
            if (point.aliveMobs.stream().anyMatch(id -> level.getEntity(id) == null)
                    || !point.specialMob.equals(new UUID(0, 0)) && level.getEntity(point.specialMob) == null && !point.objectivesComplete()) {
                if (point.missingSince == 0) point.missingSince = level.getGameTime();
                else if (level.getGameTime() - point.missingSince > 2400) {
                    DungeonSessions.abort(level.getServer(), info.uuid(), "EVENT_ENTITY_UNAVAILABLE", true); return;
                }
            } else point.missingSince = 0;
            if (point.spawnFailures > 0 && !point.finaleSpawned) spawnObjectiveFinale(level, nearby, info, point);
            tickActiveEvent(level, info, point);
        }
    }

    public static void resetActive(ServerLevel level, DungeonSavedData.InstanceInfo info) {
        List<EventPoint> points = EVENTS.get(info.uuid()); if (points == null) return;
        List<EventPoint> reset = new ArrayList<>();
        for (EventPoint point : points) {
            if (!point.generated || point.completed) { reset.add(point); continue; }
            var journal = DungeonSessionData.get(level); var s = journal.session(info.uuid());
            if (s != null && point.aliveMobs.stream().anyMatch(id -> id.toString().equals(s.getStringOr("boss", "")))) {
                s.remove("boss"); s.remove("pulseDue"); journal.setDirty();
            }
            for (UUID mobId : point.aliveMobs) { Entity mob = level.getEntity(mobId); if (mob != null) mob.discard(); }
            Entity special = level.getEntity(point.specialMob); if (special != null) special.discard();
            reset.add(new EventPoint(point.id, point.type, point.x, point.z));
        }
        EVENTS.put(info.uuid(), reset);
    }

    public static boolean onObjectiveBlockBreak(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!ModDimensions.isDungeon(level)) {
            return false;
        }
        DungeonSavedData.InstanceInfo info = DungeonManager.findInstanceAt(level, pos).orElse(null);
        if (info == null || !isSupported(info.typeId())) {
            return false;
        }

        if (!canInteract(player, info)) return true;
        List<EventPoint> events = EVENTS.get(info.uuid());
        if (events == null) {
            return false;
        }

        BlockPos key = pos.immutable();
        for (EventPoint point : events) {
            if (handleRewardChestBreak(player, point, key)) {
                return true;
            }
            if (!point.generated || point.completed) {
                continue;
            }
            Objective objective = point.objectives.get(key);
            if (objective == null || objective.done) {
                continue;
            }

            if (point.type.mode() == EncounterMode.CHOICE_ALTAR) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 祭壇需要右鍵選擇風險，不能直接破壞。"), true);
                return true;
            }
            if (point.type.mode() == EncounterMode.SEAL_SEQUENCE && objective.sequenceIndex != point.specialProgress) {
                punishWrongSeal(level, player, info, point, key);
                return true;
            }

            objective.done = true;
            if (point.type.mode() == EncounterMode.SEAL_SEQUENCE) {
                point.specialProgress++;
            }
            level.setBlock(key, objective.replacement, 3);
            level.sendParticles(ParticleTypes.GLOW, key.getX() + 0.5D, key.getY() + 0.7D, key.getZ() + 0.5D,
                    24, 0.35D, 0.35D, 0.35D, 0.03D);
            level.playSound(null, key, objective.sound, SoundSource.BLOCKS, 0.9F, 1.05F + level.getRandom().nextFloat() * 0.18F);
            onOriginalObjectiveBroken(level, player, info, point, key);

            int done = point.completedObjectiveCount();
            int total = point.objectives.size();
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                    "message.yichederrpg.dungeon_event_objective_progress",
                    point.type.displayName(),
                    Component.translatable(point.type.objectiveKey()),
                    done,
                    total
            ), true);
            if (done >= total) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                        "message.yichederrpg.dungeon_event_objectives_done",
                        point.type.displayName()
                ), false);
                spawnObjectiveFinale(level, player, info, point);
            }
            tryCompleteEvent(level, info, point);
            syncEventMarkersToInstance(level, info);
            return true;
        }
        return false;
    }

    public static boolean onObjectiveBlockUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!ModDimensions.isDungeon(level)) {
            return false;
        }
        DungeonSavedData.InstanceInfo info = DungeonManager.findInstanceAt(level, pos).orElse(null);
        if (info == null || !isSupported(info.typeId())) {
            return false;
        }

        if (!canInteract(player, info)) return true;
        List<EventPoint> events = EVENTS.get(info.uuid());
        if (events == null) {
            return false;
        }

        BlockPos key = pos.immutable();
        for (EventPoint point : events) {
            if (handleRewardChestUse(player, level, point, key)) {
                return true;
            }
            if (!point.generated || point.completed || point.type.mode() != EncounterMode.CHOICE_ALTAR) {
                continue;
            }
            Objective objective = point.objectives.get(key);
            if (objective == null) {
                continue;
            }
            if (point.specialProgress > 0) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 祭壇已經回應，清掉被引來的敵人。"), true);
                return true;
            }
            activateChoiceAltar(level, player, info, point, objective.sequenceIndex, key);
            return true;
        }
        return false;
    }

    private static boolean isSupported(String typeId) {
        return "plains".equals(typeId) || "desert".equals(typeId) || "ice".equals(typeId)
                || "nether".equals(typeId) || "rift".equals(typeId) || "ancient_cave".equals(typeId);
    }

    private static boolean handleRewardChestBreak(ServerPlayer player, EventPoint point, BlockPos pos) {
        if (!point.generated || point.rewardChestPos == null || !point.rewardChestPos.equals(pos)) {
            return false;
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dungeon_event_reward_chest_protected"), true);
        return true;
    }

    private static boolean handleRewardChestUse(ServerPlayer player, ServerLevel level, EventPoint point, BlockPos pos) {
        if (!point.generated || point.rewardChestPos == null || !point.rewardChestPos.equals(pos)) {
            return false;
        }
        if (!point.completed) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dungeon_event_reward_chest_locked"), true);
            return true;
        }
        LootChestInteractionHandler.openLootGui(player, level);
        return true;
    }

    private static List<EventPoint> createEvents(DungeonSavedData.InstanceInfo info) {
        if ("ancient_cave".equals(info.typeId())) {
            BlockPos center = AncientCaveArenaLayout.centerForInstance(info.centerX(), info.centerZ());
            return List.of(new EventPoint(
                    info.uuid() + ":ancient-cave",
                    EncounterType.ANCIENT_CULTIVATOR_CAVE,
                    center.getX(),
                    center.getZ()
            ));
        }
        List<EncounterType> pool = encounterPool(info.typeId());
        Random random = new Random(info.uuid().getMostSignificantBits() ^ info.uuid().getLeastSignificantBits() ^ info.typeId().hashCode());
        List<EventPoint> result = new ArrayList<>();
        boolean hasAncientCave = random.nextDouble() < 0.34D;
        int ancientCaveSlot = hasAncientCave ? random.nextInt(ENCOUNTERS_PER_INSTANCE) : -1;

        for (int i = 0; i < ENCOUNTERS_PER_INSTANCE; i++) {
            EncounterType type = i == ancientCaveSlot ? EncounterType.ANCIENT_CULTIVATOR_CAVE : pool.get(i % pool.size());
            double angle = random.nextDouble() * Math.PI * 2.0;
            int distance = MIN_EVENT_DISTANCE + random.nextInt(MAX_EVENT_DISTANCE - MIN_EVENT_DISTANCE + 1);
            int x = (int) Math.round(info.centerX() + Math.cos(angle) * distance);
            int z = (int) Math.round(info.centerZ() + Math.sin(angle) * distance);
            result.add(new EventPoint(info.uuid() + ":" + i, type, x, z));
        }
        return result;
    }

    private static List<EncounterType> encounterPool(String typeId) {
        return switch (typeId) {
            case "desert" -> List.of(
                    EncounterType.DESERT_RUIN,
                    EncounterType.MUMMY_AMBUSH,
                    EncounterType.BURIED_TREASURE,
                    EncounterType.GREED_ALTAR,
                    EncounterType.RIFT_SEAL_SEQUENCE,
                    EncounterType.VOLATILE_ZONE
            );
            case "ice" -> List.of(
                    EncounterType.FROZEN_ALTAR,
                    EncounterType.WANDERER_OUTPOST,
                    EncounterType.SNOWSTORM_ZONE,
                    EncounterType.UNSTABLE_CORE,
                    EncounterType.RIFT_SEAL_SEQUENCE,
                    EncounterType.VOLATILE_ZONE
            );
            case "nether" -> List.of(
                    EncounterType.VOLATILE_ZONE,
                    EncounterType.GREED_ALTAR,
                    EncounterType.RIFT_SEAL_SEQUENCE,
                    EncounterType.UNSTABLE_CORE,
                    EncounterType.MONSTER_LAIR,
                    EncounterType.RIFT_STALKER_HUNT
            );
            case "rift" -> List.of(
                    EncounterType.UNSTABLE_CORE,
                    EncounterType.GREED_ALTAR,
                    EncounterType.RIFT_SEAL_SEQUENCE,
                    EncounterType.LOST_WARDEN_RESCUE,
                    EncounterType.RIFT_STALKER_HUNT,
                    EncounterType.VOLATILE_ZONE
            );
            default -> List.of(
                    EncounterType.BANDIT_CAMP,
                    EncounterType.ABANDONED_FARM,
                    EncounterType.MONSTER_LAIR,
                    EncounterType.UNSTABLE_CORE,
                    EncounterType.GREED_ALTAR,
                    EncounterType.LOST_WARDEN_RESCUE
            );
        };
    }

    private static boolean canInteract(ServerPlayer player, DungeonSavedData.InstanceInfo info) {
        var session = DungeonSessionData.get((ServerLevel) player.level()).session(info.uuid());
        return DungeonSessions.member(player, info.uuid()) && !DungeonSessions.waiting(player)
                && session != null && Set.of("RUNNING", "BOSS", "EXTRACTING").contains(session.getStringOr("state", ""));
    }

    private static boolean currentPoint(DungeonSavedData.InstanceInfo info, EventPoint point) {
        return EVENTS.getOrDefault(info.uuid(), List.of()).contains(point) && !point.generated && !point.completed;
    }

    private static List<ChunkPos> eventChunks(DungeonSavedData.InstanceInfo info, EventPoint point) {
        if (point.footprint == null) {
            boolean cave = point.type == EncounterType.ANCIENT_CULTIVATOR_CAVE;
            point.footprint = DungeonFootprints.encounter(point.x, point.z, cave, cave && "ancient_cave".equals(info.typeId()));
        }
        return point.footprint;
    }

    private static ServerPlayer activePlayer(ServerLevel level, DungeonSavedData.InstanceInfo info, EventPoint point, int radius) {
        // Most encounters have no nearby player. Do not build a whole party list or query remote cells.
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(point.x + .5, player.getY(), point.z + .5) > radius * radius
                    || !DungeonSessions.member(player, info.uuid()) || DungeonSessions.waiting(player)) continue;
            if (DungeonManager.findInstanceAt(level, player.blockPosition())
                    .filter(found -> found.uuid().equals(info.uuid())).isPresent()) return player;
        }
        return null;
    }

    private static void queueTerrain(ServerLevel level, DungeonSavedData.InstanceInfo info, EventPoint point) {
        point.generating = true;
        if ("ancient_cave".equals(info.typeId()) && point.type == EncounterType.ANCIENT_CULTIVATOR_CAVE
                && level.getChunkSource().getGenerator() instanceof ArenaChunkGenerator generator) {
            var spawn = new BlockPos(point.x, DungeonManager.SPAWN_PLATFORM_Y, point.z - AncientCaveArenaLayout.EVENT_OFFSET_Z);
            if (generator.supports(DungeonManager.DungeonType.ANCIENT_CAVE, spawn)) {
                point.center = AncientCaveArenaLayout.centerForSpawn(spawn);
                point.footprint = DungeonFootprints.generated(DungeonManager.DungeonType.ANCIENT_CAVE, spawn, true).chunks();
                BudgetedTerrainWork.submit(info.uuid(), level, point.footprint, List::of,
                        () -> currentPoint(info, point), () -> activePlayer(level, info, point, 192) != null,
                        () -> {
                            if (AncientCaveArenaLayout.isPrepared(level, point.center)) {
                                point.generating = false;
                                point.terrainReady = true;
                            } else {
                                // Repairs include the outer air clear: acquire the full mask before any write.
                                point.footprint = null;
                                queueFullTerrain(level, info, point);
                            }
                        }, () -> DungeonSessions.abort(level.getServer(), info.uuid(), "EVENT_TERRAIN_UNAVAILABLE", true));
                return;
            }
        }
        queueFullTerrain(level, info, point);
    }

    private static void queueFullTerrain(ServerLevel level, DungeonSavedData.InstanceInfo info, EventPoint point) {
        BudgetedTerrainWork.submit(info.uuid(), level, eventChunks(info, point), () -> {
            boolean dedicated = "ancient_cave".equals(info.typeId()) && point.type == EncounterType.ANCIENT_CULTIVATOR_CAVE;
            int y = dedicated ? AncientCaveArenaLayout.ARENA_Y : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, point.x, point.z);
            point.center = new BlockPos(point.x, y, point.z);
            if (dedicated) return AncientCaveArenaLayout.isPrepared(level, point.center) ? List.of() : AncientCaveArenaLayout.createPlacements(point.center);
            if (point.type == EncounterType.ANCIENT_CULTIVATOR_CAVE) return DungeonEncounterLayouts.caveShell(point.center);
            return DungeonEncounterLayouts.create(DungeonEncounterLayouts.Theme.valueOf(point.type.name()), point.center);
        }, () -> currentPoint(info, point), () -> activePlayer(level, info, point, 192) != null,
                () -> { point.generating = false; point.terrainReady = true; },
                () -> DungeonSessions.abort(level.getServer(), info.uuid(), "EVENT_TERRAIN_UNAVAILABLE", true));
    }

    private static void generateEvent(ServerLevel level, ServerPlayer player, DungeonSavedData.InstanceInfo info, EventPoint point) {
        BlockPos center = point.center;
        point.generated = true;
        point.activating = false;
        boolean dedicatedAncientCave = "ancient_cave".equals(info.typeId()) && point.type == EncounterType.ANCIENT_CULTIVATOR_CAVE;
        if (dedicatedAncientCave) {
            bindPreparedAncientCave(point, center);
        } else {
            switch (point.type) {
                case BANDIT_CAMP -> buildBanditCamp(level, center, point);
                case ABANDONED_FARM -> buildAbandonedFarm(level, center, point);
                case MONSTER_LAIR -> buildMonsterLair(level, center, point);
                case DESERT_RUIN -> buildDesertRuin(level, center, point);
                case MUMMY_AMBUSH -> buildMummyAmbush(level, center, point);
                case BURIED_TREASURE -> buildBuriedTreasure(level, center, point);
                case FROZEN_ALTAR -> buildFrozenAltar(level, center, point);
                case WANDERER_OUTPOST -> buildWandererOutpost(level, center, point);
                case SNOWSTORM_ZONE -> buildSnowstormZone(level, center, point);
                case UNSTABLE_CORE -> buildUnstableCore(level, center, point);
                case GREED_ALTAR -> buildGreedAltar(level, center, point);
                case RIFT_SEAL_SEQUENCE -> buildRiftSealSequence(level, center, point);
                case LOST_WARDEN_RESCUE -> buildLostWardenRescue(level, center, point);
                case RIFT_STALKER_HUNT -> buildRiftStalkerHunt(level, center, point);
                case VOLATILE_ZONE -> buildVolatileZone(level, center, point);
                case ANCIENT_CULTIVATOR_CAVE -> buildAncientCultivatorCave(level, center, point);
            }
        }
        if (point.type.mode().spawnInitialMobs()) {
            BlockPos mobCenter = point.type == EncounterType.ANCIENT_CULTIVATOR_CAVE ? center.above() : center;
            spawnEventMobs(level, player, info, point, mobCenter);
            ensureInitialMobs(level, player, info, point, mobCenter);
        }
        announceEventMarker(level, center, point.type);
        showEventDiscovery(level, info, point, center);
        syncEventMarkersToInstance(level, info);
    }

    private static void bindPreparedAncientCave(EventPoint point, BlockPos center) {
        point.rewardTier = 3;
        List<BlockPos> seals = AncientCaveArenaLayout.sealPositions(center);
        for (int i = 0; i < seals.size(); i++) {
            point.objectives.put(seals.get(i), new Objective(
                    Blocks.AMETHYST_BLOCK.defaultBlockState(),
                    SoundEvents.AMETHYST_BLOCK.breakSound().orElseThrow().value(),
                    i
            ));
        }
    }

    private static void showEventDiscovery(ServerLevel level, DungeonSavedData.InstanceInfo info, EventPoint point, BlockPos center) {
        Component title = point.type.displayName();
        Component subtitle = Component.translatable(point.type.objectiveKey());
        for (ServerPlayer player : playersInInstance(level, info)) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 55, 16));
            player.connection.send(new ClientboundSetTitleTextPacket(title));
            player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                    eventDiscoveryMessage(player, point, center), false);
        }
    }

    private static Component eventDiscoveryMessage(ServerPlayer player, EventPoint point, BlockPos center) {
        if (hasCarriedItem(player, ModItems.SPIRIT_VEIN_COMPASS.get())) {
            EventLocationHint hint = eventLocationHint(player.blockPosition(), center);
            return Component.translatable(
                    "message.yichederrpg.dungeon_event_discovered_compass",
                    point.type.displayName(),
                    Component.translatable(hint.directionKey()),
                    hint.distance(),
                    hint.heightDetail()
            );
        }
        return Component.translatable("message.yichederrpg.dungeon_event_discovered", point.type.displayName());
    }

    private static boolean hasCarriedItem(ServerPlayer player, Item item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item)) {
                return true;
            }
        }
        return false;
    }

    private static EventLocationHint eventLocationHint(BlockPos origin, BlockPos target) {
        int dx = target.getX() - origin.getX();
        int dy = target.getY() - origin.getY();
        int dz = target.getZ() - origin.getZ();
        int distance = (int) Math.round(Math.sqrt((double) dx * dx + (double) dz * dz));
        return new EventLocationHint(directionKey(dx, dz), distance, heightDetail(dy));
    }

    private static Component heightDetail(int dy) {
        if (Math.abs(dy) <= 5) {
            return Component.empty();
        }
        if (dy > 0) {
            return Component.translatable("message.yichederrpg.dungeon_event_height_above");
        }
        return Component.translatable("message.yichederrpg.dungeon_event_height_below");
    }

    private static String directionKey(int dx, int dz) {
        boolean east = dx > 8;
        boolean west = dx < -8;
        boolean south = dz > 8;
        boolean north = dz < -8;
        if (east && north) {
            return "direction.yichederrpg.northeast";
        }
        if (east && south) {
            return "direction.yichederrpg.southeast";
        }
        if (west && north) {
            return "direction.yichederrpg.northwest";
        }
        if (west && south) {
            return "direction.yichederrpg.southwest";
        }
        if (east) {
            return "direction.yichederrpg.east";
        }
        if (west) {
            return "direction.yichederrpg.west";
        }
        if (north) {
            return "direction.yichederrpg.north";
        }
        if (south) {
            return "direction.yichederrpg.south";
        }
        return "direction.yichederrpg.nearby";
    }

    private static void announceEventMarker(ServerLevel level, BlockPos center, EncounterType type) {
        double x = center.getX() + 0.5D;
        double y = center.getY() + 1.25D;
        double z = center.getZ() + 0.5D;
        int burst = type == EncounterType.ANCIENT_CULTIVATOR_CAVE ? 42 : 24;
        double spread = type == EncounterType.ANCIENT_CULTIVATOR_CAVE ? 3.8D : 2.5D;
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, burst, spread, 1.1D, spread, 0.035D);
        level.sendParticles(ParticleTypes.GLOW, x, y + 0.3D, z, burst, spread * 0.8D, 0.9D, spread * 0.8D, 0.018D);
        SkillVisualEffects.play(level, SkillVisualEffects.DUNGEON_EVENT_MARKER, new Vec3(x, y, z),
                type == EncounterType.ANCIENT_CULTIVATOR_CAVE ? 5.5D : 3.6D, 1.2F, 0);
        level.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS,
                type == EncounterType.ANCIENT_CULTIVATOR_CAVE ? 2.0F : 1.45F, 1.02F);
    }

    private static void buildAncientCultivatorCave(ServerLevel level, BlockPos center, EventPoint point) {
        point.rewardTier = 3;
        List<BlockPos> seals = AncientCaveArenaLayout.sealPositions(center);
        for (int i = 0; i < seals.size(); i++) {
            placeSequenceObjective(level, point, seals.get(i), eventCoreState(),
                    Blocks.AMETHYST_BLOCK.defaultBlockState(), i);
            level.setBlock(seals.get(i).above(), Blocks.END_ROD.defaultBlockState(), 2);
        }
    }

    private static void buildBanditCamp(ServerLevel level, BlockPos center, EventPoint point) {
        placeObjective(level, point, center.offset(-5, 1, -1), Blocks.BARREL.defaultBlockState(), Blocks.AIR.defaultBlockState(), SoundEvents.WOOD.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(3, 1, -5), Blocks.BARREL.defaultBlockState(), Blocks.AIR.defaultBlockState(), SoundEvents.WOOD.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(5, 1, 2), Blocks.BARREL.defaultBlockState(), Blocks.AIR.defaultBlockState(), SoundEvents.WOOD.breakSound().orElseThrow().value());
    }

    private static void buildAbandonedFarm(ServerLevel level, BlockPos center, EventPoint point) {
        placeObjective(level, point, center.offset(-6, 1, 5), Blocks.NETHER_WART_BLOCK.defaultBlockState(), Blocks.AIR.defaultBlockState(), SoundEvents.WOOL.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(1, 1, 7), Blocks.NETHER_WART_BLOCK.defaultBlockState(), Blocks.AIR.defaultBlockState(), SoundEvents.WOOL.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(6, 1, 3), Blocks.NETHER_WART_BLOCK.defaultBlockState(), Blocks.AIR.defaultBlockState(), SoundEvents.WOOL.breakSound().orElseThrow().value());
    }

    private static void buildMonsterLair(ServerLevel level, BlockPos center, EventPoint point) {
        placeObjective(level, point, center.offset(-4, 1, -3), Blocks.SCULK_CATALYST.defaultBlockState(), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), SoundEvents.STONE.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(3, 1, -4), Blocks.SCULK_CATALYST.defaultBlockState(), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), SoundEvents.STONE.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(4, 1, 4), Blocks.SCULK_CATALYST.defaultBlockState(), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), SoundEvents.STONE.breakSound().orElseThrow().value());
    }

    private static void buildDesertRuin(ServerLevel level, BlockPos center, EventPoint point) {
        placeSequenceObjective(level, point, center.offset(-5, 1, 0), Blocks.CHISELED_SANDSTONE.defaultBlockState(), Blocks.CUT_SANDSTONE.defaultBlockState(), 0);
        placeSequenceObjective(level, point, center.offset(5, 1, 0), Blocks.CHISELED_SANDSTONE.defaultBlockState(), Blocks.CUT_SANDSTONE.defaultBlockState(), 1);
        placeSequenceObjective(level, point, center.offset(0, 1, 5), Blocks.CHISELED_SANDSTONE.defaultBlockState(), Blocks.CUT_SANDSTONE.defaultBlockState(), 2);
    }

    private static void buildMummyAmbush(ServerLevel level, BlockPos center, EventPoint point) {
        placeObjective(level, point, center.offset(-4, 1, 0), Blocks.BONE_BLOCK.defaultBlockState(), Blocks.AIR.defaultBlockState(), SoundEvents.STONE.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(0, 1, 0), Blocks.BONE_BLOCK.defaultBlockState(), Blocks.AIR.defaultBlockState(), SoundEvents.STONE.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(4, 1, 0), Blocks.BONE_BLOCK.defaultBlockState(), Blocks.AIR.defaultBlockState(), SoundEvents.STONE.breakSound().orElseThrow().value());
    }

    private static void buildBuriedTreasure(ServerLevel level, BlockPos center, EventPoint point) {
        point.rewardChestPos = center.offset(0, -1, 0).immutable();
        level.setBlock(point.rewardChestPos, Blocks.CHEST.defaultBlockState(), 2);
        placeObjective(level, point, center.offset(-3, 0, 2), Blocks.SUSPICIOUS_SAND.defaultBlockState(), Blocks.SAND.defaultBlockState(), SoundEvents.SAND.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(3, 0, -2), Blocks.SUSPICIOUS_SAND.defaultBlockState(), Blocks.SAND.defaultBlockState(), SoundEvents.SAND.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(0, 0, 5), Blocks.SUSPICIOUS_SAND.defaultBlockState(), Blocks.SAND.defaultBlockState(), SoundEvents.SAND.breakSound().orElseThrow().value());
    }

    private static void buildFrozenAltar(ServerLevel level, BlockPos center, EventPoint point) {
        placeObjective(level, point, center.offset(-5, 3, -5), Blocks.SEA_LANTERN.defaultBlockState(), Blocks.PACKED_ICE.defaultBlockState(), SoundEvents.GLASS.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(5, 3, -5), Blocks.SEA_LANTERN.defaultBlockState(), Blocks.PACKED_ICE.defaultBlockState(), SoundEvents.GLASS.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(-5, 3, 5), Blocks.SEA_LANTERN.defaultBlockState(), Blocks.PACKED_ICE.defaultBlockState(), SoundEvents.GLASS.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(5, 3, 5), Blocks.SEA_LANTERN.defaultBlockState(), Blocks.PACKED_ICE.defaultBlockState(), SoundEvents.GLASS.breakSound().orElseThrow().value());
    }

    private static void buildWandererOutpost(ServerLevel level, BlockPos center, EventPoint point) {
        placeObjective(level, point, center.offset(-6, 1, 3), Blocks.BARREL.defaultBlockState(), Blocks.AIR.defaultBlockState(), SoundEvents.WOOD.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(3, 1, -5), Blocks.BARREL.defaultBlockState(), Blocks.AIR.defaultBlockState(), SoundEvents.WOOD.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(6, 1, 5), Blocks.BARREL.defaultBlockState(), Blocks.AIR.defaultBlockState(), SoundEvents.WOOD.breakSound().orElseThrow().value());
    }

    private static void buildSnowstormZone(ServerLevel level, BlockPos center, EventPoint point) {
        placeObjective(level, point, center.offset(-6, 1, 0), eventCoreState(), Blocks.BLUE_ICE.defaultBlockState(), SoundEvents.AMETHYST_BLOCK.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(6, 1, 0), eventCoreState(), Blocks.BLUE_ICE.defaultBlockState(), SoundEvents.AMETHYST_BLOCK.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(0, 1, -6), eventCoreState(), Blocks.BLUE_ICE.defaultBlockState(), SoundEvents.AMETHYST_BLOCK.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(0, 1, 6), eventCoreState(), Blocks.BLUE_ICE.defaultBlockState(), SoundEvents.AMETHYST_BLOCK.breakSound().orElseThrow().value());
    }

    private static void buildUnstableCore(ServerLevel level, BlockPos center, EventPoint point) {
        level.setBlock(center.above(), eventCoreState(), 2);
        point.specialPos = center.immutable();
        point.specialHealth = 100;
        point.specialStrikes = 0;
        point.nextSpecialImpactSecond = 0L;
        point.rewardTier = 1;
    }

    private static void buildGreedAltar(ServerLevel level, BlockPos center, EventPoint point) {
        placeChoiceObjective(level, point, center.offset(-3, 1, 0), Blocks.EMERALD_BLOCK.defaultBlockState(), 1);
        placeChoiceObjective(level, point, center.offset(0, 1, -3), Blocks.DIAMOND_BLOCK.defaultBlockState(), 2);
        placeChoiceObjective(level, point, center.offset(3, 1, 0), Blocks.CRYING_OBSIDIAN.defaultBlockState(), 3);
    }

    private static void buildRiftSealSequence(ServerLevel level, BlockPos center, EventPoint point) {
        BlockPos[] seals = {
                center.offset(-5, 1, -5), center.offset(5, 1, -5),
                center.offset(5, 1, 5), center.offset(-5, 1, 5)
        };
        for (int i = 0; i < seals.length; i++) {
            placeSequenceObjective(level, point, seals[i], Blocks.END_ROD.defaultBlockState(),
                    Blocks.POLISHED_DEEPSLATE.defaultBlockState(), i);
        }
    }

    private static void buildLostWardenRescue(ServerLevel level, BlockPos center, EventPoint point) {
        point.specialPos = center.offset(9, 0, 0).immutable();
        spawnRescueNpc(level, center, point);
    }

    private static void buildRiftStalkerHunt(ServerLevel level, BlockPos center, EventPoint point) {
        placeObjective(level, point, center.offset(-5, 1, -3), Blocks.SCULK_SENSOR.defaultBlockState(), Blocks.MOSS_BLOCK.defaultBlockState(), SoundEvents.SCULK.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(4, 1, -5), Blocks.SCULK_SENSOR.defaultBlockState(), Blocks.MOSS_BLOCK.defaultBlockState(), SoundEvents.SCULK.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(2, 1, 5), Blocks.SCULK_SENSOR.defaultBlockState(), Blocks.MOSS_BLOCK.defaultBlockState(), SoundEvents.SCULK.breakSound().orElseThrow().value());
    }

    private static void buildVolatileZone(ServerLevel level, BlockPos center, EventPoint point) {
        point.specialPos = center.immutable();
        placeObjective(level, point, center.offset(-5, 1, 0), eventCoreState(), Blocks.MAGMA_BLOCK.defaultBlockState(), SoundEvents.AMETHYST_BLOCK.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(4, 1, -4), eventCoreState(), Blocks.MAGMA_BLOCK.defaultBlockState(), SoundEvents.AMETHYST_BLOCK.breakSound().orElseThrow().value());
        placeObjective(level, point, center.offset(3, 1, 5), eventCoreState(), Blocks.MAGMA_BLOCK.defaultBlockState(), SoundEvents.AMETHYST_BLOCK.breakSound().orElseThrow().value());
    }

    private static BlockState eventCoreState() {
        return ModBlocks.DUNGEON_EVENT_CORE.get().defaultBlockState();
    }

    private static void placeObjective(ServerLevel level, EventPoint point, BlockPos pos, BlockState state, BlockState replacement, SoundEvent sound) {
        placeObjective(level, point, pos, state, replacement, sound, -1);
    }

    private static void placeChoiceObjective(ServerLevel level, EventPoint point, BlockPos pos, BlockState state, int riskLevel) {
        placeObjective(level, point, pos, state, Blocks.AIR.defaultBlockState(), SoundEvents.BEACON_POWER_SELECT, riskLevel);
    }

    private static void placeSequenceObjective(ServerLevel level, EventPoint point, BlockPos pos, BlockState state, BlockState replacement, int sequenceIndex) {
        placeObjective(level, point, pos, state, replacement, SoundEvents.AMETHYST_BLOCK.breakSound().orElseThrow().value(), sequenceIndex);
    }

    private static void placeObjective(ServerLevel level, EventPoint point, BlockPos pos, BlockState state, BlockState replacement, SoundEvent sound, int sequenceIndex) {
        BlockPos key = pos.immutable();
        level.setBlock(key, state, 3);
        point.objectives.put(key, new Objective(replacement, sound, sequenceIndex));
        level.sendParticles(ParticleTypes.END_ROD, key.getX() + 0.5D, key.getY() + 0.9D, key.getZ() + 0.5D,
                12, 0.18D, 0.25D, 0.18D, 0.01D);
    }

    private static void tickActiveEvent(ServerLevel level, DungeonSavedData.InstanceInfo info, EventPoint point) {
        long second = level.getGameTime() / 20L;
        if (point.lastSpecialSecond == second) {
            return;
        }
        point.lastSpecialSecond = second;
        pulseCoreMarkers(level, point);
        tickOriginalStandardEvent(level, info, point);

        switch (point.type.mode()) {
            case DEFENSE -> tickDefenseEvent(level, info, point);
            case RESCUE -> tickRescueEvent(level, info, point);
            case HAZARD -> tickHazardEvent(level, info, point);
            case HUNT -> tickHuntEvent(level, point);
            default -> {
            }
        }
    }

    private static void pulseCoreMarkers(ServerLevel level, EventPoint point) {
        for (Map.Entry<BlockPos, Objective> entry : point.objectives.entrySet()) {
            if (!entry.getValue().done && level.getBlockState(entry.getKey()).is(ModBlocks.DUNGEON_EVENT_CORE.get())) {
                pulseCoreMarker(level, entry.getKey());
            }
        }
        if (point.type.mode() == EncounterMode.DEFENSE && point.specialPos != null) {
            BlockPos corePos = point.specialPos.above();
            if (level.getBlockState(corePos).is(ModBlocks.DUNGEON_EVENT_CORE.get())) {
                pulseCoreMarker(level, corePos);
            }
        }
    }

    private static void pulseCoreMarker(ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 1.05D;
        double z = pos.getZ() + 0.5D;
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, 10, 0.22D, 0.35D, 0.22D, 0.025D);
        level.sendParticles(ParticleTypes.GLOW, x, y + 0.35D, z, 12, 0.3D, 0.45D, 0.3D, 0.02D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y + 0.15D, z, 8, 0.24D, 0.25D, 0.24D, 0.015D);
    }

    private static void tickOriginalStandardEvent(ServerLevel level, DungeonSavedData.InstanceInfo info, EventPoint point) {
        if (point.center == null || point.objectivesComplete()) {
            return;
        }
        if (point.type == EncounterType.ABANDONED_FARM && point.lastSpecialSecond % 5L == 0L) {
            for (ServerPlayer player : playersInInstance(level, info)) {
                if (player.distanceToSqr(Vec3.atCenterOf(point.center)) <= 144.0D) {
                    RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.POISON, 45, 0, false, true, true));
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 腐化根瘤釋放毒霧，清除根瘤可停止蔓延。"), true);
                }
            }
            level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR,
                    point.center.getX() + 0.5D, point.center.getY() + 1.2D, point.center.getZ() + 0.5D,
                    22, 4.5D, 0.8D, 4.5D, 0.02D);
        } else if (point.type == EncounterType.MONSTER_LAIR && point.lastSpecialSecond % 12L == 0L && point.aliveMobs.size() < 7) {
            spawnEventWave(level, info, point, 1);
            broadcastToInstance(level, info, Component.literal("[副本] 巢囊仍在孵化，新的怪物爬了出來。"));
        } else if (point.type == EncounterType.SNOWSTORM_ZONE && point.lastSpecialSecond % 4L == 0L) {
            for (ServerPlayer player : playersInInstance(level, info)) {
                if (player.distanceToSqr(Vec3.atCenterOf(point.center)) <= 169.0D) {
                    RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SLOWNESS, 70, 1, false, true, true));
                    RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.MINING_FATIGUE, 70, 0, false, true, true));
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 暴風雪壓低了行動速度，破壞核心可削弱風暴。"), true);
                }
            }
            level.sendParticles(ParticleTypes.SNOWFLAKE,
                    point.center.getX() + 0.5D, point.center.getY() + 1.5D, point.center.getZ() + 0.5D,
                    36, 5.5D, 1.2D, 5.5D, 0.02D);
        }
    }

    private static void onOriginalObjectiveBroken(ServerLevel level, ServerPlayer player, DungeonSavedData.InstanceInfo info,
            EventPoint point, BlockPos pos) {
        switch (point.type) {
            case BANDIT_CAMP -> {
                spawnEventWave(level, info, point, 1);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 補給箱被破壞，盜賊吹響了求援哨。"), true);
            }
            case ABANDONED_FARM -> {
                applyEffectNear(level, info, point, MobEffects.REGENERATION, 55, 0);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D,
                        20, 0.4D, 0.35D, 0.4D, 0.02D);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 一處腐化根瘤被清除，短暫回復效果擴散開來。"), true);
            }
            case MONSTER_LAIR -> {
                placeWebPatch(level, pos);
                spawnEventWave(level, info, point, 2);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 巢囊破裂，幼體和黏網一起湧出。"), true);
            }
            case DESERT_RUIN -> {
                point.rewardTier++;
                level.sendParticles(ParticleTypes.ENCHANT,
                        pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                        30, 0.45D, 0.55D, 0.45D, 0.03D);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 封印按正確順序解除，遺跡寶庫的氣息變強了。"), true);
            }
            case MUMMY_AMBUSH -> {
                spawnMob(level, player, info, point, ModEntities.MUMMY.get(), findFinaleSpawnPos(level, pos), false);
                if (level.getRandom().nextFloat() < 0.35F) {
                    spawnMob(level, player, info, point, ModEntities.MUMMY.get(), findFinaleSpawnPos(level, pos.offset(1, 0, 1)), false);
                }
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 棺槨被打開，木乃伊從沙塵中甦醒。"), true);
            }
            case BURIED_TREASURE -> {
                if (level.getRandom().nextFloat() < 0.45F) {
                    spawnEventWave(level, info, point, 2);
                    RpgDamageBridge.hurt(player, RpgDamageBridge.magic(player), 1.0F);
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 線索下藏著陷阱，守衛從沙中冒出。"), true);
                } else {
                    point.rewardTier++;
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 找到完整寶藏線索，事件獎勵提升。"), true);
                }
            }
            case FROZEN_ALTAR -> {
                applyEffectNear(level, info, point, MobEffects.SLOWNESS, 90, 1);
                level.sendParticles(ParticleTypes.SNOWFLAKE,
                        pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                        34, 0.7D, 0.55D, 0.7D, 0.03D);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 冰晶碎裂，寒氣爆開。"), true);
            }
            case WANDERER_OUTPOST -> {
                spawnEventWave(level, info, point, 2);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 據點補給被毀，巡邏隊回防。"), true);
            }
            case SNOWSTORM_ZONE -> {
                point.rewardTier++;
                applyEffectNear(level, info, point, MobEffects.RESISTANCE, 45, 0);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 一座暴風雪核心熄滅，風暴短暫露出空隙。"), true);
            }
            default -> {
            }
        }
    }

    private static void applyEffectNear(ServerLevel level, DungeonSavedData.InstanceInfo info, EventPoint point,
            net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int ticks, int amplifier) {
        if (point.center == null) {
            return;
        }
        for (ServerPlayer player : playersInInstance(level, info)) {
            if (player.distanceToSqr(Vec3.atCenterOf(point.center)) <= 169.0D) {
                RpgDamageBridge.addEffect(player, new MobEffectInstance(effect, ticks, amplifier, false, true, true));
            }
        }
    }

    private static void placeWebPatch(ServerLevel level, BlockPos pos) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (Math.abs(dx) + Math.abs(dz) <= 1) {
                    BlockPos webPos = pos.offset(dx, 0, dz);
                    if (level.getBlockState(webPos).getCollisionShape(level, webPos).isEmpty()) {
                        level.setBlock(webPos, Blocks.COBWEB.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private static void tickDefenseEvent(ServerLevel level, DungeonSavedData.InstanceInfo info, EventPoint point) {
        if (point.center == null || point.specialPos == null) {
            return;
        }
        if (point.specialProgress < DEFENSE_DURATION_SECONDS) {
            point.specialProgress++;
            if (point.specialProgress % DEFENSE_WAVE_INTERVAL_SECONDS == 0) {
                spawnCappedDefenseWave(level, info, point, 2 + point.specialProgress / DEFENSE_WAVE_INTERVAL_SECONDS);
                broadcastToInstance(level, info, Component.literal("[副本] 靈核守護剩餘 "
                        + Math.max(0, DEFENSE_DURATION_SECONDS - point.specialProgress) + " 秒。"));
            }
        }

        int pressure = 0;
        Vec3 coreCenter = Vec3.atCenterOf(point.specialPos);
        var iterator = point.aliveMobs.iterator();
        while (iterator.hasNext()) {
            UUID mobId = iterator.next();
            Entity entity = level.getEntity(mobId);
            if (entity == null) continue; // Unloaded is not defeated.
            if (!(entity instanceof Mob mob) || !mob.isAlive()) {
                iterator.remove();
                continue;
            }
            if (mob.distanceToSqr(coreCenter) <= 18.0D) {
                pressure++;
            }
        }
        if (pressure > 0) {
            point.specialHealth = Math.max(0, point.specialHealth - pressure * 3);
        } else if (point.specialHealth < 100) {
            point.specialHealth = Math.min(100, point.specialHealth + DEFENSE_CORE_RECOVERY_PER_SECOND);
        }
        if (point.specialHealth <= 0) {
            handleDefenseCoreImpact(level, info, point);
        }

        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                point.specialPos.getX() + 0.5D, point.specialPos.getY() + 1.3D, point.specialPos.getZ() + 0.5D,
                12, 0.45D, 0.55D, 0.45D, 0.04D);
        if (point.specialProgress >= DEFENSE_DURATION_SECONDS && point.specialPhase == 0) {
            point.specialPhase = 1;
            level.setBlock(point.specialPos.above(), Blocks.BEACON.defaultBlockState(), 3);
            broadcastToInstance(level, info, Component.literal("[副本] 靈核已穩定，清理殘餘敵人即可取得獎勵。"));
        }
        tryCompleteEvent(level, info, point);
    }

    private static void handleDefenseCoreImpact(ServerLevel level, DungeonSavedData.InstanceInfo info, EventPoint point) {
        long second = level.getGameTime() / 20L;
        if (second < point.nextSpecialImpactSecond) {
            point.specialHealth = 1;
            return;
        }

        point.nextSpecialImpactSecond = second + DEFENSE_CORE_IMPACT_COOLDOWN_SECONDS;
        point.specialHealth = 55;
        if (point.specialStrikes >= DEFENSE_CORE_MAX_IMPACTS) {
            broadcastToInstance(level, info, Component.literal("[副本] 靈核護盾進入鎖定，暫時不再吸引更多敵人。"));
            return;
        }

        point.specialStrikes++;
        point.rewardTier = Math.max(0, point.rewardTier - 1);
        int spawned = spawnCappedDefenseWave(level, info, point, 2 + point.specialStrikes);
        if (spawned > 0) {
            broadcastToInstance(level, info, Component.literal("[副本] 靈核受到衝擊，額外敵人被引來。"));
        } else {
            broadcastToInstance(level, info, Component.literal("[副本] 靈核受到衝擊，但周圍敵人已達上限。"));
        }
    }

    private static int spawnCappedDefenseWave(ServerLevel level, DungeonSavedData.InstanceInfo info, EventPoint point, int desiredCount) {
        int active = cleanupTrackedMobs(level, point);
        int remaining = DEFENSE_CORE_MOB_CAP - active;
        if (remaining <= 0) {
            return 0;
        }
        int count = Math.max(0, Math.min(desiredCount, remaining));
        if (count > 0) {
            spawnEventWave(level, info, point, count);
        }
        return count;
    }

    private static int cleanupTrackedMobs(ServerLevel level, EventPoint point) {
        var iterator = point.aliveMobs.iterator();
        while (iterator.hasNext()) {
            Entity entity = level.getEntity(iterator.next());
            if (entity == null) continue; // Keep ownership until an actual death or explicit failure.
            if (!(entity instanceof Mob mob) || !mob.isAlive()) {
                iterator.remove();
            }
        }
        return point.aliveMobs.size();
    }

    private static void tickRescueEvent(ServerLevel level, DungeonSavedData.InstanceInfo info, EventPoint point) {
        if (point.center == null || point.specialPos == null || point.specialProgress > 0) {
            return;
        }
        Entity entity = level.getEntity(point.specialMob);
        if (entity == null && !point.specialMob.equals(new UUID(0, 0))) return;
        if (!(entity instanceof Mob npc) || !npc.isAlive()) {
            spawnRescueNpc(level, point.center, point);
            return;
        }

        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                point.specialPos.getX() + 0.5D, point.specialPos.getY() + 0.2D, point.specialPos.getZ() + 0.5D,
                4, 0.35D, 0.15D, 0.35D, 0.01D);
        if (!point.aliveMobs.isEmpty()) {
            return;
        }

        RpgDamageBridge.addEffect(npc, new MobEffectInstance(MobEffects.RESISTANCE, 80, 4, false, false));
        npc.getNavigation().moveTo(point.specialPos.getX() + 0.5D, point.specialPos.getY(), point.specialPos.getZ() + 0.5D, 1.05D);
        if (npc.distanceToSqr(Vec3.atCenterOf(point.specialPos)) <= RESCUE_EXTRACTION_DISTANCE_SQR) {
            point.specialProgress = 1;
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    npc.getX(), npc.getY() + 1.0D, npc.getZ(), 45, 0.55D, 0.8D, 0.55D, 0.03D);
            broadcastToInstance(level, info, Component.literal("[副本] 失散守望者已抵達安全點。"));
            tryCompleteEvent(level, info, point);
        }
    }

    private static void tickHazardEvent(ServerLevel level, DungeonSavedData.InstanceInfo info, EventPoint point) {
        if (point.center == null || point.objectivesComplete()) {
            return;
        }
        point.specialProgress++;
        level.sendParticles(ParticleTypes.LAVA,
                point.center.getX() + 0.5D, point.center.getY() + 1.1D, point.center.getZ() + 0.5D,
                18, 4.2D, 0.55D, 4.2D, 0.02D);
        if (point.specialProgress % HAZARD_PULSE_INTERVAL_SECONDS != 0) {
            return;
        }

        for (ServerPlayer player : playersInInstance(level, info)) {
            if (player.distanceToSqr(Vec3.atCenterOf(point.center)) <= HAZARD_RADIUS_SQR) {
                RpgDamageBridge.hurt(player, RpgDamageBridge.magic(player), 1.5F);
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SLOWNESS, 55, 0, false, true, true));
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 場地能量爆裂，破壞脈衝核心可以停止傷害。"), true);
            }
        }
    }

    private static void tickHuntEvent(ServerLevel level, EventPoint point) {
        if (point.center == null || point.aliveMobs.isEmpty()) {
            return;
        }
        for (UUID mobId : point.aliveMobs) {
            Entity entity = level.getEntity(mobId);
            if (entity != null) {
                level.sendParticles(ParticleTypes.SCULK_SOUL,
                        entity.getX(), entity.getY() + 0.8D, entity.getZ(),
                        8, 0.35D, 0.45D, 0.35D, 0.02D);
            }
        }
    }

    private static void activateChoiceAltar(ServerLevel level, ServerPlayer player, DungeonSavedData.InstanceInfo info,
            EventPoint point, int riskLevel, BlockPos chosenPos) {
        point.specialProgress = 1;
        point.rewardTier = Math.max(1, riskLevel);
        for (Map.Entry<BlockPos, Objective> entry : point.objectives.entrySet()) {
            entry.getValue().done = true;
            level.setBlock(entry.getKey(), Blocks.AIR.defaultBlockState(), 3);
        }
        level.sendParticles(ParticleTypes.GLOW,
                chosenPos.getX() + 0.5D, chosenPos.getY() + 0.9D, chosenPos.getZ() + 0.5D,
                64, 0.7D, 0.7D, 0.7D, 0.04D);
        level.playSound(null, chosenPos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.1F, 0.75F + riskLevel * 0.2F);
        spawnEventWave(level, info, point, 2 + riskLevel * 2);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 祭壇回應了風險選擇，清掉被引來的敵人。"), false);
    }

    private static void punishWrongSeal(ServerLevel level, ServerPlayer player, DungeonSavedData.InstanceInfo info, EventPoint point, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 1.0F, 0.75F);
        level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D,
                36, 0.45D, 0.45D, 0.45D, 0.03D);
        spawnEventWave(level, info, point, 2);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 封印順序錯誤，裂隙守衛被驚動了。"), true);
    }

    private static void spawnEventWave(ServerLevel level, DungeonSavedData.InstanceInfo info, EventPoint point, int count) {
        if (point.center == null) {
            return;
        }
        List<ServerPlayer> players = playersInInstance(level, info);
        if (players.isEmpty()) {
            return;
        }
        ServerPlayer target = players.getFirst();
        List<EntityType<? extends Mob>> mobs = eventMobTypes(level, point.type);
        if (mobs.isEmpty()) {
            mobs = List.of(EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER);
        }
        int safeCount = Math.max(0, Math.min(DEFENSE_CORE_MOB_CAP - point.aliveMobs.size(),
                (int) Math.ceil(Math.max(1, count) * DungeonSessionData.get(level).difficulty(info.uuid()).getMobDensity())));
        for (int i = 0; i < safeCount; i++) {
            EntityType<? extends Mob> type = mobs.get(i % mobs.size());
            BlockPos pos = point.center.offset(((i % 4) - 1) * 3, 0, ((i / 4) - 1) * 3);
            spawnMob(level, target, info, point, type, findFinaleSpawnPos(level, pos), i == safeCount - 1);
        }
    }

    private static List<ServerPlayer> playersInInstance(ServerLevel level, DungeonSavedData.InstanceInfo info) {
        List<ServerPlayer> players = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (!DungeonSessions.member(player, info.uuid()) || DungeonSessions.waiting(player)) continue;
            DungeonManager.findInstanceAt(level, player.blockPosition())
                    .filter(playerInfo -> playerInfo.uuid().equals(info.uuid()))
                    .ifPresent(playerInfo -> players.add(player));
        }
        return players;
    }

    private static void broadcastToInstance(ServerLevel level, DungeonSavedData.InstanceInfo info, Component message) {
        for (ServerPlayer player : playersInInstance(level, info)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, message, false);
        }
    }

    private static void spawnEventMobs(ServerLevel level, ServerPlayer player, DungeonSavedData.InstanceInfo info, EventPoint point, BlockPos center) {
        List<EntityType<? extends Mob>> mobs = eventMobTypes(level, point.type);
        int extraMobs = point.type == EncounterType.ANCIENT_CULTIVATOR_CAVE
                ? Math.min(10, Math.max(0, playersInInstance(level, info).size() - 1) * 2)
                : 0;

        int total = mobs.size() + extraMobs;
        for (int index = 0; index < total; index++) {
            EntityType<? extends Mob> type = mobs.get(index % mobs.size());
            int x = (index % 3 - 1) * 3;
            int z = (index / 3 - 1) * 3;
            spawnMob(level, player, info, point, type, center.offset(x, 0, z), index == total - 1);
        }
    }

    private static void ensureInitialMobs(ServerLevel level, ServerPlayer player, DungeonSavedData.InstanceInfo info,
            EventPoint point, BlockPos center) {
        cleanupTrackedMobs(level, point);
        if (!point.aliveMobs.isEmpty()) {
            return;
        }
        spawnMob(level, player, info, point, EntityTypes.ZOMBIE, findFinaleSpawnPos(level, center.offset(-2, 0, 0)), false);
        spawnMob(level, player, info, point, EntityTypes.SKELETON, findFinaleSpawnPos(level, center.offset(2, 0, 0)), true);
    }

    private static void spawnRescueNpc(ServerLevel level, BlockPos center, EventPoint point) {
        Mob npc = EntityTypes.VILLAGER.create(level, EntitySpawnReason.EVENT);
        if (npc == null) {
            return;
        }
        npc.snapTo(center.getX() + 0.5D, center.getY(), center.getZ() + 0.5D, 0.0F, 0.0F);
        npc.setPersistenceRequired();
        RpgDamageBridge.addEffect(npc, new MobEffectInstance(MobEffects.GLOWING, 20 * 60 * 8, 0, false, false));
        RpgDamageBridge.addEffect(npc, new MobEffectInstance(MobEffects.RESISTANCE, 20 * 60 * 8, 3, false, false));
        if (npc.getAttribute(Attributes.MOVEMENT_SPEED) != null) {
            npc.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.36D);
        }
        if (level.addFreshEntity(npc)) {
            point.specialMob = npc.getUUID();
        }
    }

    private static List<EntityType<? extends Mob>> eventMobTypes(ServerLevel level, EncounterType type) {
        List<EntityType<? extends Mob>> mobs = new ArrayList<>(switch (type) {
            case BANDIT_CAMP -> List.of(EntityTypes.PILLAGER, EntityTypes.PILLAGER, EntityTypes.VINDICATOR);
            case ABANDONED_FARM -> List.of(EntityTypes.ZOMBIE, EntityTypes.ZOMBIE_VILLAGER, EntityTypes.SPIDER);
            case MONSTER_LAIR -> List.of(EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.CAVE_SPIDER);
            case DESERT_RUIN -> List.of(EntityTypes.HUSK, EntityTypes.HUSK, EntityTypes.SKELETON);
            case MUMMY_AMBUSH -> List.of(
                    ModEntities.MUMMY.get(), ModEntities.MUMMY.get(), ModEntities.MUMMY.get(),
                    ModEntities.MUMMY.get(), ModEntities.MUMMY.get(), ModEntities.MUMMY_CAPTAIN.get()
            );
            case BURIED_TREASURE -> List.of(EntityTypes.HUSK, EntityTypes.SKELETON);
            case FROZEN_ALTAR -> List.of(EntityTypes.STRAY, EntityTypes.STRAY, EntityTypes.SKELETON);
            case WANDERER_OUTPOST -> List.of(EntityTypes.STRAY, EntityTypes.PILLAGER, EntityTypes.STRAY);
            case SNOWSTORM_ZONE -> List.of(EntityTypes.STRAY, EntityTypes.STRAY, EntityTypes.STRAY, EntityTypes.SPIDER);
            case UNSTABLE_CORE -> List.of(EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.CAVE_SPIDER);
            case GREED_ALTAR -> List.of(EntityTypes.PILLAGER, EntityTypes.VINDICATOR, EntityTypes.WITCH);
            case RIFT_SEAL_SEQUENCE -> List.of(EntityTypes.ENDERMAN, EntityTypes.WITCH, EntityTypes.CAVE_SPIDER);
            case LOST_WARDEN_RESCUE -> List.of(EntityTypes.PILLAGER, EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.VINDICATOR);
            case RIFT_STALKER_HUNT -> List.of();
            case VOLATILE_ZONE -> List.of(EntityTypes.BLAZE, EntityTypes.MAGMA_CUBE, EntityTypes.WITHER_SKELETON);
            case ANCIENT_CULTIVATOR_CAVE -> List.of(
                    EntityTypes.ENDERMAN, EntityTypes.WITCH, EntityTypes.VINDICATOR,
                    EntityTypes.SKELETON, EntityTypes.ENDERMAN, EntityTypes.VINDICATOR
            );
        });

        if (type == EncounterType.DESERT_RUIN && level.getRandom().nextFloat() < 0.35F) {
            mobs.add(Math.max(0, mobs.size() - 1), ModEntities.MUMMY.get());
        }
        return mobs;
    }

    private static boolean spawnMob(ServerLevel level, ServerPlayer player, DungeonSavedData.InstanceInfo info, EventPoint point,
            EntityType<? extends Mob> type, BlockPos pos, boolean captain) {
        // New scenery must never embed a wave in a coffin, pedestal, wall or overhang.
        var standing = DungeonEncounterLayouts.findStandingPosition(pos, candidate -> {
            if (!level.getBlockState(candidate.below()).isFaceSturdy(level, candidate.below(), Direction.UP)) return false;
            for (int dy = 0; dy < 3; dy++) {
                BlockPos air = candidate.above(dy);
                if (!level.getBlockState(air).getCollisionShape(level, air).isEmpty()
                        || !level.getFluidState(air).isEmpty()) return false;
            }
            return true;
        });
        if (standing.isEmpty()) return false;
        pos = standing.get();
        Mob mob = type.create(level, null, pos, EntitySpawnReason.EVENT, true, false);
        if (mob == null) {
            return false;
        }

        mob.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        mob.getPersistentData().putString(EVENT_ID_TAG, point.id);
        mob.getPersistentData().putString(EVENT_INSTANCE_TAG, info.uuid().toString());
        mob.setPersistenceRequired();
        mob.setTarget(player);

        boolean mummyCaptain = type == ModEntities.MUMMY_CAPTAIN.get();
        boolean ancientCaveLord = type == ModEntities.ANCIENT_CAVE_LORD.get();
        List<ServerPlayer> participants = ancientCaveLord || point.type == EncounterType.ANCIENT_CULTIVATOR_CAVE
                ? playersInInstance(level, info)
                : List.of();
        int liveTargetLevel = info.targetLevel();
        Rarity rarity = ancientCaveLord ? Rarity.EPIC : mummyCaptain ? Rarity.UNCOMMON : captain ? Rarity.RARE : Rarity.UNCOMMON;
        int levelValue = com.yichede.yichederrpg.boss.BossBalance.level(liveTargetLevel + (ancientCaveLord ? 3 : mummyCaptain ? 1 : captain ? 4 : 1));
        RPGSystemAPI.getMonsterAPI().ifPresent(api -> api.initializeMonster(mob, levelValue, rarity));
        if (mob instanceof AncientCaveLordEntity caveLord) {
            caveLord.configureCaveLord(levelValue, 1);
        }

        if (level.addFreshEntity(mob)) {
            point.aliveMobs.add(mob.getUUID());
            return true;
        }
        return false;
    }

    private static void spawnObjectiveFinale(ServerLevel level, ServerPlayer player, DungeonSavedData.InstanceInfo info, EventPoint point) {
        if (point.finaleSpawned || !point.objectivesComplete() || point.center == null) {
            return;
        }

        BlockPos spawnPos = findFinaleSpawnPos(level, point.center);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, spawnPos.getX() + 0.5D, spawnPos.getY() + 0.9D, spawnPos.getZ() + 0.5D,
                42, 0.6D, 0.7D, 0.6D, 0.04D);
        level.sendParticles(ParticleTypes.GLOW, spawnPos.getX() + 0.5D, spawnPos.getY() + 1.1D, spawnPos.getZ() + 0.5D,
                36, 0.55D, 0.55D, 0.55D, 0.02D);
        level.playSound(null, spawnPos, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.25F, 0.8F);
        point.finaleSpawned = spawnMob(level, player, info, point, finaleMobType(point.type), spawnPos, true);
        if (!point.finaleSpawned) {
            point.spawnFailures++;
            if (point.spawnFailures >= 3) DungeonSessions.abort(level.getServer(), info.uuid(), "EVENT_BOSS_SPAWN_FAILED", true);
        } else point.spawnFailures = 0;
    }

    private static BlockPos findFinaleSpawnPos(ServerLevel level, BlockPos center) {
        for (int radius = 1; radius <= 5; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue;
                    }
                    BlockPos pos = center.offset(dx, 0, dz);
                    if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                            && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
                        return pos;
                    }
                }
            }
        }
        return center.above();
    }

    private static EntityType<? extends Mob> finaleMobType(EncounterType type) {
        return switch (type) {
            case BANDIT_CAMP -> EntityTypes.VINDICATOR;
            case ABANDONED_FARM -> EntityTypes.ZOMBIE_VILLAGER;
            case MONSTER_LAIR -> EntityTypes.CAVE_SPIDER;
            case DESERT_RUIN, BURIED_TREASURE -> EntityTypes.HUSK;
            case MUMMY_AMBUSH -> ModEntities.MUMMY_CAPTAIN.get();
            case FROZEN_ALTAR, SNOWSTORM_ZONE -> EntityTypes.STRAY;
            case WANDERER_OUTPOST -> EntityTypes.PILLAGER;
            case UNSTABLE_CORE, GREED_ALTAR, LOST_WARDEN_RESCUE -> EntityTypes.VINDICATOR;
            case RIFT_SEAL_SEQUENCE, RIFT_STALKER_HUNT -> EntityTypes.ENDERMAN;
            case VOLATILE_ZONE -> EntityTypes.BLAZE;
            case ANCIENT_CULTIVATOR_CAVE -> ModEntities.ANCIENT_CAVE_LORD.get();
        };
    }

    private static void tryCompleteEvent(ServerLevel level, DungeonSavedData.InstanceInfo info, EventPoint point) {
        if (point.spawnFailures > 0) return;
        if (point.completed || !point.generated || !point.objectivesComplete() || !point.aliveMobs.isEmpty()) {
            return;
        }
        completeEvent(level, info, point);
    }

    private static void completeEvent(ServerLevel level, DungeonSavedData.InstanceInfo info, EventPoint point) {
        point.completed = true;
        syncEventMarkersToInstance(level, info);
        DungeonLootSavedData loot = DungeonLootSavedData.get(level);
        List<ServerPlayer> participants = level.players().stream()
                .filter(player -> DungeonManager.findInstanceAt(level, player.blockPosition())
                        .filter(playerInfo -> playerInfo.uuid().equals(info.uuid())).isPresent())
                .toList();
        var journal = DungeonSessionData.get(level); var session = journal.session(info.uuid());
        if (session != null && point.center != null) participants.stream()
                .filter(p -> p.isAlive() && !DungeonSessions.waiting(p) && p.onGround() && p.distanceToSqr(Vec3.atCenterOf(point.center)) < 128 * 128)
                .findFirst().ifPresent(p -> {
                    session.putInt("checkpointx", p.blockPosition().getX());
                    session.putInt("checkpointy", p.blockPosition().getY() - 1);
                    session.putInt("checkpointz", p.blockPosition().getZ()); journal.setDirty();
                });
        int rewardLevel = info.targetLevel();
        List<ItemStack> rewards = createRewards(point, rewardLevel);

        for (UUID id : DungeonCompletionReward.eligible(level, info.uuid())) {
            List<ItemStack> personal = new ArrayList<>(rewards);
            if (point.type == EncounterType.ANCIENT_CULTIVATOR_CAVE) personal.addAll(createAncientCavePersonalRewards(rewardLevel));
            int difficulty = DungeonSessionData.get(level).difficulty(info.uuid()).ordinal();
            var selectedDifficulty = DungeonDifficulty.values()[difficulty];
            personal = personal.stream().map(stack -> {
                ItemStack scaled = stack.copy();
                if (scaled.getMaxStackSize() > 1) scaled.setCount((int) Math.ceil(scaled.getCount() * selectedDifficulty.getLootMultiplier()));
                return scaled;
            }).toList();
            int experience = (int) Math.round(eventBaseExperience(point, rewardLevel) * selectedDifficulty.getExpMultiplier());
            if (loot.grantOnce(id, info.uuid() + "/event:" + point.id, personal, experience)) {
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
                if (player != null) {
                    loot.claimExperience(player);
                    SpiritVeinMainQuestManager.recordDungeonEventCompleted(player, info.typeId());
                    DungeonSessions.tell(player, "事件完成：" + point.type.displayName().getString() + "，經驗與戰利品已結算。");
                }
            }
        }
        DungeonCompletionReward.grant(level, info, "event:" + point.id, participants);
        DungeonSessions.objective(level, info, point.id);
        if (point.type == EncounterType.ANCIENT_CULTIVATOR_CAVE && "ancient_cave".equals(info.typeId())) {
            AncientCaveWorldEventManager.onDungeonCompleted(level.getServer(), info.uuid());
        }
    }

    private static int grantEventExperience(ServerPlayer player, EventPoint point, int targetLevel) {
        int base = eventBaseExperience(point, targetLevel);
        int experience = ExperienceBalance.applyDynamicQuestReward(
                base,
                QuestDifficulty.NORMAL,
                ExperienceBalance.QuestRewardKind.DUNGEON_EVENT,
                player
        );
        com.yichede.yichederrpg.experience.ExperienceBalance.grantExperienceAndGetActual(player, experience);
        return experience;
    }

    private static int eventBaseExperience(EventPoint point, int targetLevel) {
        int level = Math.max(1, targetLevel);
        double modeMultiplier = switch (point.type.mode()) {
            case DEFENSE, SEAL_SEQUENCE, HAZARD -> 1.25D;
            case HUNT, RESCUE, CHOICE_ALTAR -> 1.15D;
            case STANDARD -> 1.0D;
        };
        double tierMultiplier = 1.0D + Math.max(0, point.rewardTier - 1) * 0.12D;
        return Math.max(80, (int) Math.round((120 + level * 8) * modeMultiplier * tierMultiplier));
    }

    private static List<ItemStack> createRewards(EventPoint point, int targetLevel) {
        EncounterType type = point.type;
        List<ItemStack> rewards = new ArrayList<>();
        int levelBonus = Math.max(1, targetLevel / 20);
        addCoreRpgRewards(rewards, levelBonus);
        switch (type) {
            case BANDIT_CAMP -> {
                rewards.add(new ItemStack(Items.EMERALD, 4 + levelBonus));
                rewards.add(new ItemStack(Items.ARROW, 24 + levelBonus * 6));
                rewards.add(new ItemStack(ModItems.REFINE_STONE_ADVANCED.get(), 1));
                addTicketRewards(rewards, 1 + levelBonus / 2);
            }
            case ABANDONED_FARM -> {
                rewards.add(new ItemStack(Items.BREAD, 8 + levelBonus * 2));
                rewards.add(new ItemStack(Items.CARROT, 12 + levelBonus * 3));
                rewards.add(new ItemStack(ModItems.REPAIR_STONE.get(), 1 + levelBonus / 2));
                rewards.add(new ItemStack(ModItems.POTENTIAL_CUBE_BASIC.get(), 1));
            }
            case MONSTER_LAIR -> {
                rewards.add(new ItemStack(Items.BONE, 10 + levelBonus * 3));
                rewards.add(new ItemStack(Items.STRING, 8 + levelBonus * 2));
                rewards.add(new ItemStack(ModItems.REFINE_STONE_ADVANCED.get(), 1 + levelBonus / 2));
                rewards.add(new ItemStack(ModItems.POTENTIAL_CUBE_BASIC.get(), 1));
            }
            case DESERT_RUIN -> {
                rewards.add(new ItemStack(Items.GOLD_INGOT, 6 + levelBonus * 2));
                rewards.add(new ItemStack(Items.EMERALD, 2 + levelBonus));
                rewards.add(new ItemStack(ModItems.REFINE_STONE_ADVANCED.get(), 1 + levelBonus / 2));
                rewards.add(new ItemStack(ModItems.POTENTIAL_CUBE_BASIC.get(), 1));
            }
            case MUMMY_AMBUSH -> {
                rewards.add(new ItemStack(Items.GOLD_NUGGET, 24 + levelBonus * 6));
                rewards.add(new ItemStack(Items.IRON_INGOT, 4 + levelBonus));
                rewards.add(new ItemStack(ModItems.REFINE_STONE_ADVANCED.get(), 1));
                rewards.add(new ItemStack(ModItems.SKILL_UPGRADE_POTION.get(), 1));
            }
            case BURIED_TREASURE -> {
                rewards.add(new ItemStack(Items.DIAMOND, 1));
                rewards.add(new ItemStack(Items.GOLD_INGOT, 8 + levelBonus * 2));
                rewards.add(new ItemStack(ModItems.POTENTIAL_CUBE_BASIC.get(), 1 + levelBonus / 4));
                rewards.add(new ItemStack(ModItems.REFINE_STONE_ADVANCED.get(), 1 + levelBonus / 2));
                addTicketRewards(rewards, 1 + levelBonus);
                if (targetLevel >= 60) {
                    rewards.add(new ItemStack(ModItems.POTENTIAL_CUBE_ADVANCED.get(), 1));
                }
            }
            case FROZEN_ALTAR -> {
                rewards.add(new ItemStack(Items.LAPIS_LAZULI, 16 + levelBonus * 4));
                rewards.add(new ItemStack(Items.BLUE_ICE, 4 + levelBonus * 2));
                rewards.add(new ItemStack(ModItems.REFINE_STONE_ADVANCED.get(), 1 + levelBonus / 2));
                rewards.add(new ItemStack(ModItems.SKILL_UPGRADE_POTION.get(), 1));
                if (targetLevel >= 40) {
                    rewards.add(new ItemStack(ModItems.REFINE_STONE_PREMIUM.get(), 1));
                }
            }
            case WANDERER_OUTPOST -> {
                rewards.add(new ItemStack(Items.IRON_INGOT, 6 + levelBonus * 2));
                rewards.add(new ItemStack(Items.ARROW, 32 + levelBonus * 6));
                rewards.add(new ItemStack(ModItems.REPAIR_STONE.get(), 1 + levelBonus / 2));
                rewards.add(new ItemStack(ModItems.REFINE_STONE_ADVANCED.get(), 1));
            }
            case SNOWSTORM_ZONE -> {
                rewards.add(new ItemStack(Items.PACKED_ICE, 12 + levelBonus * 3));
                rewards.add(new ItemStack(Items.SNOW_BLOCK, 16 + levelBonus * 4));
                rewards.add(new ItemStack(ModItems.REFINE_STONE_PREMIUM.get(), 1 + levelBonus / 3));
                rewards.add(new ItemStack(ModItems.POTENTIAL_CUBE_BASIC.get(), 1));
                if (targetLevel >= 60) {
                    rewards.add(new ItemStack(ModItems.PROTECTION_SCROLL.get(), 1));
                }
            }
            case UNSTABLE_CORE -> {
                rewards.add(new ItemStack(ModItems.POTENTIAL_CUBE_BASIC.get(), 1 + levelBonus / 3));
                rewards.add(new ItemStack(ModItems.REFINE_STONE_ADVANCED.get(), 1 + levelBonus / 3));
                rewards.add(new ItemStack(ModItems.ALCHEMY_FORMULA_CLUE.get(), 1 + levelBonus / 2));
            }
            case GREED_ALTAR -> {
                rewards.add(new ItemStack(Items.GOLD_INGOT, 6 + levelBonus * 2 + point.rewardTier * 4));
                rewards.add(new ItemStack(ModItems.SUPPLY_TICKET.get(), 1 + point.rewardTier));
                rewards.add(new ItemStack(ModItems.ENHANCEMENT_TICKET.get(), 1 + point.rewardTier));
                if (point.rewardTier >= 3) {
                    rewards.add(new ItemStack(ModItems.POTENTIAL_CUBE_ADVANCED.get(), 1));
                }
            }
            case RIFT_SEAL_SEQUENCE -> {
                rewards.add(new ItemStack(ModItems.RIFT_WEAPON_FRAGMENT.get(), 1 + levelBonus / 3));
                rewards.add(new ItemStack(ModItems.ALCHEMY_FORMULA_FRAGMENT.get(), 1));
                rewards.add(new ItemStack(ModItems.REFINE_STONE_PREMIUM.get(), 1));
            }
            case LOST_WARDEN_RESCUE -> {
                rewards.add(new ItemStack(ModItems.REPAIR_STONE.get(), 2 + levelBonus / 2));
                rewards.add(new ItemStack(ModItems.CLASS_SKILL_PAGE_PACK.get(), 1));
                rewards.add(new ItemStack(Items.EMERALD, 4 + levelBonus));
            }
            case RIFT_STALKER_HUNT -> {
                rewards.add(new ItemStack(ModItems.RIFT_ACCESSORY_FRAGMENT.get(), 1 + levelBonus / 3));
                rewards.add(new ItemStack(ModItems.RIFT_WEAPON_FRAGMENT.get(), 1));
                rewards.add(new ItemStack(ModItems.SKILL_UPGRADE_POTION.get(), 1));
            }
            case VOLATILE_ZONE -> {
                rewards.add(new ItemStack(ModItems.PROTECTION_SCROLL.get(), 1));
                rewards.add(new ItemStack(ModItems.REFINE_STONE_PREMIUM.get(), 1 + levelBonus / 4));
                rewards.add(new ItemStack(ModItems.FIRE_WARD_PILL_FORMULA.get(), 1));
            }
            case ANCIENT_CULTIVATOR_CAVE -> {
                rewards.add(new ItemStack(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER.get(), 4 + levelBonus / 2));
                rewards.add(new ItemStack(ModItems.HIGH_SPIRIT_STONE.get(), 1 + levelBonus / 4));
                rewards.add(new ItemStack(ModItems.REFINE_STONE_PREMIUM.get(), 2 + levelBonus / 4));
                rewards.add(new ItemStack(ModItems.POTENTIAL_CUBE_ADVANCED.get(), 1 + levelBonus / 5));
                rewards.add(new ItemStack(Items.DIAMOND, 2 + levelBonus / 3));
            }
        }
        if (point.rewardTier >= 2) {
            addTicketRewards(rewards, point.rewardTier);
        }
        addAlchemyFormulaRewards(rewards, type, targetLevel);
        return rewards;
    }

    private static List<ItemStack> createAncientCavePersonalRewards(int targetLevel) {
        List<ItemStack> rewards = new ArrayList<>();
        int equipmentLevel = Math.max(1, targetLevel);
        double equipmentRoll = REWARD_RANDOM.nextDouble();
        if (equipmentRoll < 0.12D) {
            rewards.add(RiftGuardianWeaponHelper.createRandomWeapon(REWARD_RANDOM, equipmentLevel));
        } else if (equipmentRoll < 0.20D) {
            rewards.add(RiftHunterBowHelper.createRandomBow(REWARD_RANDOM, equipmentLevel));
        }
        if (REWARD_RANDOM.nextDouble() < 0.18D) {
            rewards.add(new ItemStack(ModItems.RIFT_UNIDENTIFIED_ACCESSORY_BOX.get(), 1));
        }
        if (REWARD_RANDOM.nextDouble() < 0.22D) {
            rewards.add(new ItemStack(ModItems.POTENTIAL_CUBE_RADIANT.get(), 1));
        }
        if (REWARD_RANDOM.nextDouble() < 0.10D) {
            rewards.add(new ItemStack(ModItems.REFINE_STONE_LEGENDARY.get(), 1));
        }
        if (REWARD_RANDOM.nextDouble() < 0.13D) {
            rewards.add(REWARD_RANDOM.nextBoolean()
                    ? new ItemStack(ModItems.CLASS_SKILL_PAGE_PACK.get(), 1)
                    : new ItemStack(ModItems.UNIDENTIFIED_FIVE_DOMAIN_RUNE.get(), 1));
        }
        return rewards;
    }

    private static void addAlchemyFormulaRewards(List<ItemStack> rewards, EncounterType type, int targetLevel) {
        double clueChance = switch (type) {
            case DESERT_RUIN, BURIED_TREASURE, FROZEN_ALTAR -> 0.55D;
            case ABANDONED_FARM, MONSTER_LAIR -> 0.42D;
            case RIFT_SEAL_SEQUENCE, RIFT_STALKER_HUNT, UNSTABLE_CORE, ANCIENT_CULTIVATOR_CAVE -> 0.50D;
            case GREED_ALTAR, LOST_WARDEN_RESCUE, VOLATILE_ZONE -> 0.38D;
            default -> 0.32D;
        };
        if (targetLevel >= 15 && REWARD_RANDOM.nextDouble() < clueChance) {
            rewards.add(new ItemStack(ModItems.ALCHEMY_FORMULA_CLUE.get(), 1 + targetLevel / 50));
        }
        if (targetLevel >= 20 && REWARD_RANDOM.nextDouble() < 0.25D) {
            rewards.add(randomMidAlchemyFormula(type));
        }
        if (targetLevel >= 45 && REWARD_RANDOM.nextDouble() < 0.12D) {
            rewards.add(randomHighAlchemyFormula());
        }
    }

    private static ItemStack randomMidAlchemyFormula(EncounterType type) {
        return new ItemStack(switch (type) {
            case ABANDONED_FARM -> ModItems.SPIRIT_GATHERING_PILL_FORMULA.get();
            case FROZEN_ALTAR, SNOWSTORM_ZONE -> ModItems.WATER_WARD_PILL_FORMULA.get();
            case DESERT_RUIN, MUMMY_AMBUSH, VOLATILE_ZONE -> ModItems.FIRE_WARD_PILL_FORMULA.get();
            case WANDERER_OUTPOST -> ModItems.GALE_PILL_FORMULA.get();
            case BANDIT_CAMP -> ModItems.MIND_FOCUS_PILL_FORMULA.get();
            case MONSTER_LAIR, BURIED_TREASURE, UNSTABLE_CORE, GREED_ALTAR, RIFT_SEAL_SEQUENCE, LOST_WARDEN_RESCUE,
                    RIFT_STALKER_HUNT, ANCIENT_CULTIVATOR_CAVE ->
                    ModItems.BODY_TEMPERING_PILL_FORMULA.get();
        });
    }

    private static ItemStack randomHighAlchemyFormula() {
        return new ItemStack(switch (REWARD_RANDOM.nextInt(3)) {
            case 0 -> ModItems.BARRIER_BREAKING_PILL_FORMULA.get();
            case 1 -> ModItems.MERIDIAN_GUARD_PILL_FORMULA.get();
            default -> ModItems.MYSTIC_ORIGIN_PILL_FORMULA.get();
        });
    }

    private static void addCoreRpgRewards(List<ItemStack> rewards, int levelBonus) {
        addTicketRewards(rewards, 1 + levelBonus / 2);
        rewards.add(new ItemStack(ModItems.REPAIR_STONE.get(), 1 + levelBonus / 3));
        rewards.add(new ItemStack(ModItems.REFINE_STONE_NORMAL.get(), 1 + levelBonus / 2));
    }

    private static void addTicketRewards(List<ItemStack> rewards, int count) {
        rewards.add(new ItemStack(ModItems.ENHANCEMENT_TICKET.get(), count));
        rewards.add(new ItemStack(ModItems.SUPPLY_TICKET.get(), count));
    }

    private static void syncEventMarkersToInstance(ServerLevel level, DungeonSavedData.InstanceInfo info) {
        List<EventPoint> events = EVENTS.get(info.uuid());
        if (events == null) {
            return;
        }

        for (ServerPlayer player : level.players()) {
            DungeonManager.findInstanceAt(level, player.blockPosition())
                    .filter(playerInfo -> playerInfo.uuid().equals(info.uuid()))
                    .ifPresent(playerInfo -> syncEventMarkers(player, level, events));
        }
    }

    private static void syncEventMarkers(ServerPlayer player, ServerLevel level, List<EventPoint> events) {
        List<SyncDungeonEventMarkersPacket.Marker> markers = new ArrayList<>();
        for (EventPoint point : events) {
            if (point.generated && !point.completed && point.center != null) {
                markers.add(new SyncDungeonEventMarkersPacket.Marker(
                        point.id,
                        point.center.above(),
                        eventBeamColor(point.type),
                        point.type == EncounterType.ANCIENT_CULTIVATOR_CAVE ? 1 : 0
                ));
            }
        }

        RpgNetworkBridge.sendToPlayer(player, new SyncDungeonEventMarkersPacket(
                level.dimension().identifier().toString(),
                markers
        ));
    }

    private static int eventBeamColor(EncounterType type) {
        return switch (type) {
            case BANDIT_CAMP -> 0x55FF55;
            case ABANDONED_FARM -> 0x66DD66;
            case MONSTER_LAIR -> 0xB05CFF;
            case DESERT_RUIN, MUMMY_AMBUSH -> 0xFFB347;
            case BURIED_TREASURE -> 0xFFE45C;
            case FROZEN_ALTAR, WANDERER_OUTPOST, SNOWSTORM_ZONE -> 0x7FD8FF;
            case UNSTABLE_CORE -> 0x55F0FF;
            case GREED_ALTAR -> 0xFFD54A;
            case RIFT_SEAL_SEQUENCE, RIFT_STALKER_HUNT -> 0xA85CFF;
            case LOST_WARDEN_RESCUE -> 0x70FFB0;
            case VOLATILE_ZONE -> 0xFF5C5C;
            case ANCIENT_CULTIVATOR_CAVE -> 0xFFD66B;
        };
    }

    private record EventLocationHint(String directionKey, int distance, Component heightDetail) {
    }

    private enum EncounterType {
        BANDIT_CAMP("event.yichederrpg.plains_bandit_camp", "event_objective.yichederrpg.bandit_camp"),
        ABANDONED_FARM("event.yichederrpg.plains_abandoned_farm", "event_objective.yichederrpg.abandoned_farm"),
        MONSTER_LAIR("event.yichederrpg.plains_monster_lair", "event_objective.yichederrpg.monster_lair"),
        DESERT_RUIN("event.yichederrpg.desert_ruin", "event_objective.yichederrpg.desert_ruin", EncounterMode.SEAL_SEQUENCE),
        MUMMY_AMBUSH("event.yichederrpg.desert_mummy_ambush", "event_objective.yichederrpg.mummy_ambush"),
        BURIED_TREASURE("event.yichederrpg.desert_buried_treasure", "event_objective.yichederrpg.buried_treasure"),
        FROZEN_ALTAR("event.yichederrpg.ice_frozen_altar", "event_objective.yichederrpg.frozen_altar"),
        WANDERER_OUTPOST("event.yichederrpg.ice_wanderer_outpost", "event_objective.yichederrpg.wanderer_outpost"),
        SNOWSTORM_ZONE("event.yichederrpg.ice_snowstorm_zone", "event_objective.yichederrpg.snowstorm_zone"),
        UNSTABLE_CORE("event.yichederrpg.unstable_core", "event_objective.yichederrpg.unstable_core", EncounterMode.DEFENSE),
        GREED_ALTAR("event.yichederrpg.greed_altar", "event_objective.yichederrpg.greed_altar", EncounterMode.CHOICE_ALTAR),
        RIFT_SEAL_SEQUENCE("event.yichederrpg.rift_seal_sequence", "event_objective.yichederrpg.rift_seal_sequence", EncounterMode.SEAL_SEQUENCE),
        LOST_WARDEN_RESCUE("event.yichederrpg.lost_warden_rescue", "event_objective.yichederrpg.lost_warden_rescue", EncounterMode.RESCUE),
        RIFT_STALKER_HUNT("event.yichederrpg.rift_stalker_hunt", "event_objective.yichederrpg.rift_stalker_hunt", EncounterMode.HUNT),
        VOLATILE_ZONE("event.yichederrpg.volatile_zone", "event_objective.yichederrpg.volatile_zone", EncounterMode.HAZARD),
        ANCIENT_CULTIVATOR_CAVE("event.yichederrpg.ancient_cultivator_cave",
                "event_objective.yichederrpg.ancient_cultivator_cave", EncounterMode.SEAL_SEQUENCE);

        private final String nameKey;
        private final String objectiveKey;
        private final EncounterMode mode;

        EncounterType(String nameKey, String objectiveKey) {
            this(nameKey, objectiveKey, EncounterMode.STANDARD);
        }

        EncounterType(String nameKey, String objectiveKey, EncounterMode mode) {
            this.nameKey = nameKey;
            this.objectiveKey = objectiveKey;
            this.mode = mode;
        }

        Component displayName() {
            return Component.translatable(nameKey);
        }

        String objectiveKey() {
            return objectiveKey;
        }

        EncounterMode mode() {
            return mode;
        }
    }

    private enum EncounterMode {
        STANDARD(true),
        DEFENSE(true),
        CHOICE_ALTAR(false),
        SEAL_SEQUENCE(true),
        RESCUE(true),
        HUNT(false),
        HAZARD(true);

        private final boolean spawnInitialMobs;

        EncounterMode(boolean spawnInitialMobs) {
            this.spawnInitialMobs = spawnInitialMobs;
        }

        boolean spawnInitialMobs() {
            return spawnInitialMobs;
        }
    }

    private static final class EventPoint {
        private final String id;
        private final EncounterType type;
        private final int x;
        private final int z;
        private final Set<UUID> aliveMobs = new HashSet<>();
        private final Map<BlockPos, Objective> objectives = new HashMap<>();
        private boolean generating;
        private boolean terrainReady;
        private List<ChunkPos> footprint;
        private boolean activating;
        private boolean generated;
        private boolean completed;
        private boolean finaleSpawned;
        private BlockPos center;
        private BlockPos specialPos;
        private BlockPos rewardChestPos;
        private UUID specialMob = new UUID(0L, 0L);
        private int specialProgress;
        private int specialHealth;
        private int specialPhase;
        private int specialStrikes;
        private int rewardTier = 1;
        private long lastSpecialSecond = -1L;
        private long nextSpecialImpactSecond;
        private long missingSince;
        private int spawnFailures;

        private EventPoint(String id, EncounterType type, int x, int z) {
            this.id = id;
            this.type = type;
            this.x = x;
            this.z = z;
        }

        private boolean objectivesComplete() {
            if (type.mode() == EncounterMode.DEFENSE) {
                return specialProgress >= DEFENSE_DURATION_SECONDS;
            }
            if (type.mode() == EncounterMode.CHOICE_ALTAR) {
                return specialProgress > 0;
            }
            if (type.mode() == EncounterMode.RESCUE) {
                return specialProgress > 0;
            }
            for (Objective objective : objectives.values()) {
                if (!objective.done) {
                    return false;
                }
            }
            return true;
        }

        private int completedObjectiveCount() {
            int count = 0;
            for (Objective objective : objectives.values()) {
                if (objective.done) {
                    count++;
                }
            }
            return count;
        }
    }

    private static final class Objective {
        private final BlockState replacement;
        private final SoundEvent sound;
        private final int sequenceIndex;
        private boolean done;

        private Objective(BlockState replacement, SoundEvent sound, int sequenceIndex) {
            this.replacement = replacement;
            this.sound = sound;
            this.sequenceIndex = sequenceIndex;
        }
    }
}
