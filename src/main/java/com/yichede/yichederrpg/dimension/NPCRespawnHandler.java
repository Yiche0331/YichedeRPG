package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.TerrainChunkBridge;
import com.yichede.yichederrpg.registry.ModTerrainTickets;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class NPCRespawnHandler {

    private static final Map<String, NPCSpawnData> NPC_SPAWN_DATA = new HashMap<>();
    private static final int CLEANUP_PER_TICK = 16;
    private static final int AUDIT_INTERVAL = 600;
    private static final int RETRY_INTERVAL = 10;
    // Server thread only. Neither the state nor the work queue retains a world or live entity.
    private static final Map<ServerLevel, Maintenance> STATES = new WeakHashMap<>();

    private static final class Maintenance {
        final Map<String, Long> respawnAfter = new HashMap<>();
        final Map<String, UUID> keepers = new HashMap<>();
        final Deque<UUID> cleanup = new ArrayDeque<>();
        long nextAudit;
        long requestedUntil = -1;
        boolean occupied;
        boolean changed;
    }

    static {
        NPC_SPAWN_DATA.put("quest_master", new NPCSpawnData(
                HubIslandGenerator.CENTER_X,
                HubIslandGenerator.TOP_Y + 1,
                HubIslandGenerator.CENTER_Z - 34,
                0.0f,
                "npc.yichederrpg.quest_master",
                "quest_master"
        ));
        NPC_SPAWN_DATA.put("dismantle_master", new NPCSpawnData(
                HubIslandGenerator.CENTER_X - 1,
                HubIslandGenerator.TOP_Y + 6,
                HubIslandGenerator.CENTER_Z - 34,
                0.0f,
                "npc.yichederrpg.dismantle_master",
                "dismantle_master"
        ));
        NPC_SPAWN_DATA.put("forge_master", new NPCSpawnData(
                HubIslandGenerator.CENTER_X + 1,
                HubIslandGenerator.TOP_Y + 6,
                HubIslandGenerator.CENTER_Z - 34,
                0.0f,
                "npc.yichederrpg.forge_master",
                "forge_master"
        ));
        NPC_SPAWN_DATA.put("nether_teleporter", new NPCSpawnData(
                HubIslandGenerator.CENTER_X,
                HubIslandGenerator.TOP_Y + 11,
                HubIslandGenerator.CENTER_Z - 34,
                0.0f,
                "npc.yichederrpg.dungeon_manager",
                "nether_teleporter"
        ));
        NPC_SPAWN_DATA.put("spirit_main_guide", new NPCSpawnData(
                HubIslandGenerator.CENTER_X + 4,
                HubIslandGenerator.TOP_Y + 11,
                HubIslandGenerator.CENTER_Z - 28,
                180.0f,
                "npc.yichederrpg.spirit_main_guide",
                "spirit_main_guide"
        ));
        NPC_SPAWN_DATA.put("supply_manager", new NPCSpawnData(
                HubIslandGenerator.CENTER_X - 4,
                HubIslandGenerator.TOP_Y + 11,
                HubIslandGenerator.CENTER_Z - 28,
                180.0f,
                "npc.yichederrpg.supply_manager",
                "supply_manager"
        ));
        NPC_SPAWN_DATA.put("party_manager", new NPCSpawnData(
                HubIslandGenerator.CENTER_X,
                HubIslandGenerator.TOP_Y + 16,
                HubIslandGenerator.CENTER_Z - 34,
                0.0f,
                "npc.yichederrpg.party_manager",
                "party_manager"
        ));
        NPC_SPAWN_DATA.put("skill_instructor", new NPCSpawnData(
                HubIslandGenerator.classInstructorSpawnX("skill_instructor"),
                HubIslandGenerator.CLASS_INSTRUCTOR_SPAWN_Y,
                HubIslandGenerator.classInstructorSpawnZ("skill_instructor"),
                180.0f,
                "npc.yichederrpg.skill_instructor",
                "skill_instructor"
        ));
    }

    private record NPCSpawnData(int x, int y, int z, float yaw, String name, String type) {
    }

    private static final List<ChunkPos> SERVICE_CHUNKS = NPC_SPAWN_DATA.values().stream()
            .map(data -> new ChunkPos(data.x() >> 4, data.z() >> 4)).distinct().toList();

    private static Maintenance state(ServerLevel level) {
        return STATES.computeIfAbsent(level, ignored -> new Maintenance());
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        STATES.clear();
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof Villager villager)
                || !(event.getLevel() instanceof ServerLevel level) || !ModDimensions.isRPGHubLike(level)) return;
        // NeoForge fires this BEFORE the entity is indexed. Do not query chunks or spawn from this hook.
        String type = typeOf(villager);
        if (NPC_SPAWN_DATA.containsKey(type) || isRetired(villager, type)) {
            villager.setSilent(true);
            state(level).changed = true;
        }
    }

    @SubscribeEvent
    public static void onHubVillagerSound(PlayLevelSoundEvent.AtEntity event) {
        if (event.getEntity() instanceof Villager villager && ModDimensions.isRPGHub(villager.level())
                && NPC_SPAWN_DATA.containsKey(typeOf(villager))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Villager villager)
                || !(villager.level() instanceof ServerLevel level) || !ModDimensions.isRPGHubLike(level)) return;
        String type = typeOf(villager);
        if (!NPC_SPAWN_DATA.containsKey(type)) return;
        Maintenance state = state(level);
        long deadline = level.getGameTime() + 100;
        state.respawnAfter.put(type, deadline);
        state.nextAudit = Math.min(state.nextAudit, deadline);
    }

    /** Initial construction and explicit operator repair only. Tickets expire without renewal. */
    static void requestServiceChunks(ServerLevel level) {
        for (ChunkPos pos : SERVICE_CHUNKS) {
            TerrainChunkBridge.preload(level, pos.x(), pos.z());
        }
    }

    public static void auditServiceNPCsNow(ServerLevel level) {
        if (level == null || !ModDimensions.isRPGHubLike(level)) return;
        Maintenance state = state(level);
        long now = level.getGameTime();
        if (now > state.requestedUntil) {
            HubIslandGenerator.loadServiceNpcArea(level);
            state.requestedUntil = now + ModTerrainTickets.PRELOAD_TICKS;
        }
        state.nextAudit = now;
    }

    private static boolean ready(ServerLevel level, int x, int z) {
        var chunk = level.getChunkSource().getChunkNow(x, z);
        return chunk != null && chunk.getFullStatus().isOrAfter(FullChunkStatus.FULL)
                && level.areEntitiesLoaded(ChunkPos.pack(x, z));
    }

    private static boolean ready(ServerLevel level, NPCSpawnData data) {
        return ready(level, data.x() >> 4, data.z() >> 4);
    }

    private static String typeOf(Villager villager) {
        return villager.getPersistentData().getStringOr("yichederrpg:npc_type", "");
    }

    private static boolean isRetired(Villager villager, String type) {
        return "guard".equals(type) || HubIslandGenerator.isLegacyClassInstructorVillager(villager);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !ModDimensions.isRPGHubLike(level)) return;
        Maintenance state = state(level);
        long now = level.getGameTime();
        boolean occupied = !level.players().isEmpty();
        if (!occupied && now > state.requestedUntil) {
            if (!state.cleanup.isEmpty()) state.cleanup.clear();
            state.occupied = false;
            return;
        }
        if (occupied && !state.occupied) state.nextAudit = now;
        state.occupied = occupied;
        if (state.cleanup.isEmpty() && (state.changed || now >= state.nextAudit)
                && HubIslandGenerator.isIslandReady(level)) {
            state.changed = false;
            auditServiceNPCs(level);
        }
        drainCleanup(level, state);
    }

    /** During repair, only the chosen NPC for each role should get quest displays. */
    public static boolean isServiceKeeper(ServerLevel level, Villager villager) {
        String type = typeOf(villager);
        return !NPC_SPAWN_DATA.containsKey(type) || villager.getUUID().equals(state(level).keepers.get(type));
    }

    private static BlockPos target(ServerLevel level, NPCSpawnData data) {
        int y = HubIslandGenerator.resolveServiceNpcSpawnY(level, data.x(), data.y(), data.z());
        return new BlockPos(data.x(), y, data.z());
    }

    private static void auditServiceNPCs(ServerLevel level) {
        Maintenance state = state(level);
        long now = level.getGameTime();
        state.nextAudit = now + AUDIT_INTERVAL;
        Map<String, BlockPos> targets = new HashMap<>();
        for (NPCSpawnData data : NPC_SPAWN_DATA.values()) {
            if (ready(level, data)) targets.put(data.type(), target(level, data));
        }
        if (targets.size() != NPC_SPAWN_DATA.size()) state.nextAudit = now + RETRY_INTERVAL;
        if (targets.isEmpty()) return;

        AABB area = HubIslandGenerator.getServiceNpcArea();
        AABB oldArea = HubIslandGenerator.getClassInstructorMigrationArea();
        Map<String, Villager> found = new HashMap<>();
        // One pass over accessible sections, not one scan per role. Resolve ground height only once per slot.
        for (Villager v : level.getEntitiesOfClass(Villager.class, area.minmax(oldArea), Villager::isAlive)) {
            String type = typeOf(v);
            if (isRetired(v, type) && (area.contains(v.position()) || oldArea.contains(v.position()))) {
                state.cleanup.add(v.getUUID());
                continue;
            }
            BlockPos pos = targets.get(type);
            if (pos == null || !area.contains(v.position())) continue;
            Villager previous = found.putIfAbsent(type, v);
            if (previous == null) continue;
            boolean atSlot = v.blockPosition().equals(pos);
            boolean prefer = atSlot && (!previous.blockPosition().equals(pos)
                    || v.getUUID().equals(state.keepers.get(type)));
            state.cleanup.add((prefer ? previous : v).getUUID());
            if (prefer) found.put(type, v);
        }
        // The first creation may initialize villager state and trade data. Spread missing roles
        // over a few turns; existing villagers and duplicate detection still use one pass.
        int remainingSpawns = 2;
        for (var entry : targets.entrySet()) {
            String type = entry.getKey();
            NPCSpawnData data = NPC_SPAWN_DATA.get(type);
            BlockPos pos = entry.getValue();
            Villager keeper = found.get(type);
            if (keeper == null) {
                state.keepers.remove(type);
                long after = state.respawnAfter.getOrDefault(type, 0L);
                if (now < after) {
                    state.nextAudit = Math.min(state.nextAudit, after);
                    continue;
                }
                if (remainingSpawns == 0) {
                    state.nextAudit = now + 1;
                    continue;
                }
                remainingSpawns--;
                keeper = ensurePresent(level, data, pos);
                if (keeper == null) {
                    state.nextAudit = now + RETRY_INTERVAL;
                    continue;
                }
            } else {
                if (!keeper.blockPosition().equals(pos)) keeper.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
                applyNPCState(keeper, data);
            }
            state.keepers.put(type, keeper.getUUID());
            state.respawnAfter.remove(type);
        }
        for (ArmorStand stand : level.getEntitiesOfClass(ArmorStand.class, area.minmax(oldArea),
                NPCRespawnHandler::isRetiredDisplay)) state.cleanup.add(stand.getUUID());
        if (state.cleanup.isEmpty() && targets.size() == NPC_SPAWN_DATA.size()
                && state.keepers.size() == NPC_SPAWN_DATA.size()) state.requestedUntil = -1;
    }

    private static boolean isRetiredDisplay(ArmorStand stand) {
        return HubIslandGenerator.isClassInstructor(stand)
                || stand.getPersistentData().getBooleanOr("yichederrpg:guard_display", false);
    }

    private static void drainCleanup(ServerLevel level, Maintenance state) {
        if (state.cleanup.isEmpty()) return;
        AABB area = HubIslandGenerator.getServiceNpcArea();
        AABB oldArea = HubIslandGenerator.getClassInstructorMigrationArea();
        for (int i = 0; i < CLEANUP_PER_TICK && !state.cleanup.isEmpty(); i++) {
            var entity = level.getEntity(state.cleanup.removeFirst());
            if (entity == null || !entity.isAlive()
                    || !(area.contains(entity.position()) || oldArea.contains(entity.position()))) continue;
            if (entity instanceof ArmorStand stand && isRetiredDisplay(stand)) {
                stand.discard();
            } else if (entity instanceof Villager v) {
                String type = typeOf(v);
                if (isRetired(v, type)) {
                    v.discard();
                    continue;
                }
                var data = NPC_SPAWN_DATA.get(type);
                UUID id = state.keepers.get(type);
                if (data == null || !area.contains(v.position()) || v.getUUID().equals(id)) continue;
                if (id != null && ready(level, data) && level.getEntity(id) instanceof Villager keeper
                        && keeper.isAlive() && type.equals(typeOf(keeper))
                        && keeper.blockPosition().equals(target(level, data))) {
                    v.discard();
                } else {
                    // Re-elect a keeper before deleting anything else. A missing keeper is not a duplicate.
                    state.cleanup.clear();
                    state.changed = true;
                    break;
                }
            }
        }
    }

    private static Villager ensurePresent(ServerLevel level, NPCSpawnData data, BlockPos pos) {
        if (!ready(level, data)) return null;
        var nearby = level.getEntitiesOfClass(Villager.class, new AABB(pos),
                v -> v.isAlive() && data.type().equals(typeOf(v)));
        if (!nearby.isEmpty()) return nearby.getFirst();
        Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.EVENT);
        if (villager == null) return null;
        villager.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        applyNPCState(villager, data);
        return level.addFreshEntity(villager) ? villager : null;
    }

    private static net.minecraft.ChatFormatting npcNameColor(String type) {
        return switch (type) {
            case "nether_teleporter" -> net.minecraft.ChatFormatting.RED;
            case "party_manager" -> net.minecraft.ChatFormatting.GREEN;
            case "spirit_main_guide" -> net.minecraft.ChatFormatting.AQUA;
            case "supply_manager" -> net.minecraft.ChatFormatting.YELLOW;
            case "skill_instructor" -> net.minecraft.ChatFormatting.GOLD;
            default -> net.minecraft.ChatFormatting.GOLD;
        };
    }

    private static void applyNPCState(Villager villager, NPCSpawnData spawnData) {
        villager.setYRot(spawnData.yaw());
        villager.setYBodyRot(spawnData.yaw());
        villager.setYHeadRot(spawnData.yaw());
        villager.setCustomName(Component.translatable(spawnData.name()).withStyle(npcNameColor(spawnData.type())));
        villager.setCustomNameVisible(true);
        villager.setPermanentlyInvulnerable(true);
        villager.setSilent(true);
        villager.setNoAi(true);
        villager.setPersistenceRequired();
        HubNpcAppearance.apply(villager, spawnData.type());
        villager.getPersistentData().putString("yichederrpg:npc_type", spawnData.type());
        villager.getPersistentData().putInt("yichederrpg:rarity", 4);
        villager.getPersistentData().putInt("yichederrpg:level", 999);

        if (spawnData.type().equals("nether_teleporter")) {
            villager.getPersistentData().putInt("yichederrpg:required_level", 30);
        }

        var healthAttr = villager.getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr != null) {
            healthAttr.setBaseValue(9999.0);
            villager.setHealth(9999.0f);
        }
    }
}
