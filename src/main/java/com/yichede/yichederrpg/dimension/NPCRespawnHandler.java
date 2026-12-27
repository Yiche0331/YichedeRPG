package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.quest.QuestNpcMarkerManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class NPCRespawnHandler {

    private static final Map<String, NPCSpawnData> NPC_SPAWN_DATA = new HashMap<>();
    private static final Map<String, Long> PENDING_RESPAWNS = new HashMap<>();
    private static final int FIRST_LOGIN_REFRESH_DELAY_TICKS = 20 * 5;
    private static boolean firstLoginRefreshScheduled = false;
    private static boolean firstLoginRefreshDone = false;
    private static long firstLoginRefreshTick = 0L;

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

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        firstLoginRefreshScheduled = false;
        firstLoginRefreshDone = false;
        firstLoginRefreshTick = 0L;
        PENDING_RESPAWNS.clear();
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (firstLoginRefreshDone || firstLoginRefreshScheduled || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        firstLoginRefreshScheduled = true;
        firstLoginRefreshTick = player.level().getServer().getTickCount() + FIRST_LOGIN_REFRESH_DELAY_TICKS;
        YiCheDeRPG.LOGGER.info("[RPG Hub] Scheduled service NPC refresh 5 seconds after first player login");
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!firstLoginRefreshScheduled || firstLoginRefreshDone || event.getServer().getTickCount() < firstLoginRefreshTick) {
            return;
        }

        if (HubIslandGenerator.refreshHubServiceNPCs(event.getServer())) {
            firstLoginRefreshScheduled = false;
            firstLoginRefreshDone = true;
            YiCheDeRPG.LOGGER.info("[RPG Hub] Refreshed service NPCs after first player login");
        } else {
            firstLoginRefreshTick = event.getServer().getTickCount() + 20;
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof Villager villager
                && event.getLevel() instanceof ServerLevel level
                && ModDimensions.isRPGHub(level)) {
            if (isLegacyClassInstructor(villager)) {
                villager.discard();
                PENDING_RESPAWNS.put("skill_instructor", level.getGameTime() + 20);
                YiCheDeRPG.LOGGER.info("[RPG Hub] Removed legacy skill instructor on entity load");
                return;
            }
            villager.setSilent(true);
        }
    }

    @SubscribeEvent
    public static void onHubVillagerSound(PlayLevelSoundEvent.AtEntity event) {
        if (event.getEntity() instanceof Villager && ModDimensions.isRPGHub(event.getEntity().level())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()
                || !(event.getEntity().level() instanceof ServerLevel level)
                || !ModDimensions.isRPGHub(level)) {
            return;
        }

        if (event.getEntity() instanceof Villager villager) {
            String npcType = villager.getPersistentData().getStringOr("yichederrpg:npc_type", "");
            if (npcType.equals("guard")) {
                villager.discard();
                return;
            }
            if (!NPC_SPAWN_DATA.containsKey(npcType)) {
                return;
            }

            PENDING_RESPAWNS.put(npcType, level.getGameTime() + 100);
            YiCheDeRPG.LOGGER.warn("NPC {} died in RPG hub, respawning in 5 seconds", npcType);
        }

    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel().isClientSide()
                || !(event.getLevel() instanceof ServerLevel level)
                || !ModDimensions.isRPGHub(level)) {
            return;
        }

        long currentTime = level.getGameTime();
        PENDING_RESPAWNS.entrySet().removeIf(entry -> {
            if (currentTime < entry.getValue()) {
                return false;
            }

            NPCSpawnData spawnData = NPC_SPAWN_DATA.get(entry.getKey());
            if (spawnData != null) {
                respawnNPC(level, spawnData);
            }
            return true;
        });

    }

    public static void auditServiceNPCsNow(ServerLevel level) {
        if (level == null || !ModDimensions.isRPGHub(level)) {
            return;
        }
        PENDING_RESPAWNS.clear();
        auditServiceNPCs(level);
    }

    private static void auditServiceNPCs(ServerLevel level) {
        HubIslandGenerator.loadServiceNpcArea(level);
        AABB area = HubIslandGenerator.getServiceNpcArea();
        cleanupLegacyClassInstructors(level, HubIslandGenerator.getClassInstructorMigrationArea());
        Set<String> found = new HashSet<>();

        for (Villager villager : level.getEntitiesOfClass(Villager.class, area, entity -> !entity.isRemoved())) {
            villager.setSilent(true);
            String npcType = villager.getPersistentData().getStringOr("yichederrpg:npc_type", "");
            if (npcType.isEmpty()) {
                villager.discard();
                YiCheDeRPG.LOGGER.info("[RPG Hub] Removed untracked noisy villager");
                continue;
            }
            if (npcType.equals("guard")) {
                villager.discard();
                YiCheDeRPG.LOGGER.info("[RPG Hub] Removed legacy guard villager");
                continue;
            }
            if (isLegacyClassInstructor(villager)) {
                villager.discard();
                YiCheDeRPG.LOGGER.info("[RPG Hub] Removed legacy skill instructor {}", npcType);
                continue;
            }

            String spawnKey = spawnKeyFor(villager, npcType);
            NPCSpawnData spawnData = NPC_SPAWN_DATA.get(spawnKey);
            if (spawnData == null) {
                continue;
            }

            if (found.contains(spawnKey) || !isAtSpawn(villager, spawnData)) {
                villager.discard();
                YiCheDeRPG.LOGGER.info("[RPG Hub] Removed duplicate or misplaced NPC {}", npcType);
                continue;
            }

            applyNPCState(villager, spawnData);
            found.add(spawnKey);
        }

        for (Map.Entry<String, NPCSpawnData> entry : NPC_SPAWN_DATA.entrySet()) {
            if (!found.contains(entry.getKey())) {
                respawnNPC(level, entry.getValue());
            }
        }

        clearClassInstructorDisplays(level, area);
        clearGuardDisplays(level, area);
        QuestNpcMarkerManager.clearMarkers(level, area);
    }

    private static String spawnKeyFor(Villager villager, String npcType) {
        return npcType;
    }

    private static boolean isLegacyClassInstructor(String npcType) {
        return switch (npcType) {
            case "warrior_instructor", "assassin_instructor", "hunter_instructor",
                    "spirit_gunner_instructor", "mage_instructor" -> true;
            default -> false;
        };
    }

    private static boolean isLegacyClassInstructor(Villager villager) {
        return HubIslandGenerator.isLegacyClassInstructorVillager(villager);
    }

    private static void cleanupLegacyClassInstructors(ServerLevel level, AABB area) {
        level.getEntitiesOfClass(Villager.class, area, NPCRespawnHandler::isLegacyClassInstructor).forEach(villager -> {
            String npcType = villager.getPersistentData().getStringOr("yichederrpg:npc_type", "");
            villager.discard();
            YiCheDeRPG.LOGGER.info("[RPG Hub] Removed legacy skill instructor {}", npcType.isBlank() ? villager.getName().getString() : npcType);
        });
    }

    private static boolean isAtSpawn(Villager villager, NPCSpawnData spawnData) {
        int spawnY = spawnData.y();
        if (villager.level() instanceof ServerLevel level) {
            spawnY = HubIslandGenerator.resolveServiceNpcSpawnY(level, spawnData.x(), spawnData.y(), spawnData.z());
        }
        return villager.blockPosition().equals(new BlockPos(spawnData.x(), spawnY, spawnData.z()));
    }

    private static void respawnNPC(ServerLevel level, NPCSpawnData spawnData) {
        BlockPos checkPos = new BlockPos(spawnData.x(), spawnData.y(), spawnData.z());
        level.getChunk(checkPos);
        AABB checkArea = new AABB(checkPos).inflate(1.5);

        List<Villager> existing = level.getEntitiesOfClass(Villager.class, checkArea,
                entity -> spawnData.type().equals(entity.getPersistentData().getStringOr("yichederrpg:npc_type", "")) && !entity.isRemoved()
        );

        if (!existing.isEmpty()) {
            Villager keeper = existing.stream()
                    .filter(villager -> isAtSpawn(villager, spawnData))
                    .findFirst()
                    .orElse(existing.get(0));

            for (Villager villager : existing) {
                if (villager != keeper) {
                    villager.discard();
                    YiCheDeRPG.LOGGER.info("[RPG Hub] Removed stacked NPC {}", spawnData.type());
                }
            }

            int spawnY = HubIslandGenerator.resolveServiceNpcSpawnY(level, spawnData.x(), spawnData.y(), spawnData.z());
            keeper.setPos(spawnData.x() + 0.5, spawnY, spawnData.z() + 0.5);
            applyNPCState(keeper, spawnData);
            return;
        }

        Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.EVENT);
        if (villager == null) {
            return;
        }

        int spawnY = HubIslandGenerator.resolveServiceNpcSpawnY(level, spawnData.x(), spawnData.y(), spawnData.z());
        villager.setPos(spawnData.x() + 0.5, spawnY, spawnData.z() + 0.5);
        applyNPCState(villager, spawnData);
        level.addFreshEntity(villager);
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

    private static void clearClassInstructorDisplays(ServerLevel level, AABB area) {
        level.getEntitiesOfClass(ArmorStand.class, area, HubIslandGenerator::isClassInstructor).forEach(ArmorStand::discard);
    }

    private static void clearGuardDisplays(ServerLevel level, AABB area) {
        level.getEntitiesOfClass(ArmorStand.class, area, NPCRespawnHandler::isGuardDisplay).forEach(ArmorStand::discard);
    }

    private static boolean isGuardDisplay(ArmorStand stand) {
        return stand.getPersistentData().getBooleanOr("yichederrpg:guard_display", false);
    }
}
