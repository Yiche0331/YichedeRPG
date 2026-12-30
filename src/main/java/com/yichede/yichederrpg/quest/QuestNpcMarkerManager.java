package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.quest.Quest;
import com.yichede.yichederrpg.dimension.HubIslandGenerator;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dimension.NPCRespawnHandler;
import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class QuestNpcMarkerManager {
    public static final String QUEST_MARKER_TAG = "yichederrpg:quest_marker";

    private static final String OWNER_TAG = "yichederrpg:quest_marker_owner";
    private static final String KIND_TAG = "yichederrpg:quest_marker_kind";
    private static final int UPDATE_INTERVAL_TICKS = 60;
    private static final double PLAYER_RANGE = 96.0D;
    private static final double MARKER_Y_OFFSET = 2.75D;
    private static final Map<UUID, UUID> MARKER_BY_OWNER = new ConcurrentHashMap<>();

    private QuestNpcMarkerManager() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel().isClientSide()
                || !(event.getLevel() instanceof ServerLevel level)
                || level.getGameTime() % UPDATE_INTERVAL_TICKS != 0
                || level.players().isEmpty()) {
            return;
        }

        if (ModDimensions.isRPGHub(level)) {
            syncArea(level, HubIslandGenerator.getServiceNpcArea(), false, new HashSet<>());
        } else if (level.dimension() == Level.OVERWORLD) {
            Set<UUID> processed = new HashSet<>();
            for (ServerPlayer player : level.players()) {
                AABB nearby = player.getBoundingBox().inflate(PLAYER_RANGE, 48.0D, PLAYER_RANGE);
                syncArea(level, nearby, true, processed);
            }
        }
    }

    public static boolean isQuestMarker(ArmorStand stand) {
        return stand.getPersistentData().getBooleanOr(QUEST_MARKER_TAG, false)
                || stand.entityTags().contains(QUEST_MARKER_TAG)
                || isLegacyQuestMarker(stand);
    }

    public static void clearMarkers(ServerLevel level, AABB area) {
        level.getEntitiesOfClass(ArmorStand.class, area, QuestNpcMarkerManager::isQuestMarker)
                .forEach(ArmorStand::discard);
    }

    private static void syncArea(ServerLevel level, AABB area, boolean wardensOnly, Set<UUID> processed) {
        cleanupOrphanMarkers(level, area.inflate(0.0D, 4.0D, 0.0D));
        for (Villager villager : level.getEntitiesOfClass(Villager.class, area, entity -> isQuestNpc(entity, wardensOnly))) {
            if (!wardensOnly && !NPCRespawnHandler.isServiceKeeper(level, villager)) continue;
            if (!processed.add(villager.getUUID())) {
                continue;
            }
            syncMarker(level, villager);
        }
    }

    private static boolean isQuestNpc(Villager villager, boolean wardensOnly) {
        String type = villager.getPersistentData().getStringOr("yichederrpg:npc_type", "");
        if (wardensOnly) {
            return type.equals("spirit_vein_warden");
        }
        return switch (type) {
            case "quest_master", "forge_master", "dismantle_master", "nether_teleporter",
                    ClassQuestManager.SKILL_INSTRUCTOR_NPC_TYPE,
                    "spirit_main_guide", "spirit_vein_warden" -> true;
            default -> false;
        };
    }

    private static void syncMarker(ServerLevel level, Villager villager) {
        MarkerKind kind = markerKindFor(villager);
        List<ArmorStand> markers = markersFor(level, villager);

        if (kind == MarkerKind.NONE) {
            markers.forEach(ArmorStand::discard);
            MARKER_BY_OWNER.remove(villager.getUUID());
            return;
        }

        ArmorStand marker = markers.isEmpty() ? createMarker(level, villager) : markers.get(0);
        for (int i = 1; i < markers.size(); i++) {
            markers.get(i).discard();
        }
        updateMarker(marker, villager, kind);
    }

    private static MarkerKind markerKindFor(Villager villager) {
        MarkerKind result = MarkerKind.NONE;
        for (ServerPlayer player : nearbyPlayers(villager)) {
            result = result.best(markerKindForPlayer(villager, player));
            if (result == MarkerKind.TURN_IN) {
                return result;
            }
        }
        return result;
    }

    private static List<ServerPlayer> nearbyPlayers(Villager villager) {
        List<ServerPlayer> players = new ArrayList<>();
        double maxDistanceSqr = PLAYER_RANGE * PLAYER_RANGE;
        if (!(villager.level() instanceof ServerLevel level)) {
            return players;
        }
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.distanceToSqr(villager) <= maxDistanceSqr) {
                players.add(player);
            }
        }
        return players;
    }

    private static MarkerKind markerKindForPlayer(Villager villager, ServerPlayer player) {
        String type = villager.getPersistentData().getStringOr("yichederrpg:npc_type", "");
        return switch (type) {
            case "quest_master" -> questMasterMarker(player);
            case "forge_master" -> questMarkerFor(player, "tutorial_11_meet_forge_master");
            case "dismantle_master" -> questMarkerFor(player, "tutorial_14_meet_dismantle_master");
            case "nether_teleporter" -> questMarkerFor(player, "tutorial_17_open_dungeon_selector");
            case ClassQuestManager.SKILL_INSTRUCTOR_NPC_TYPE ->
                    classInstructorMarker(player, type).best(questMarkerFor(player, "tutorial_18_meet_class_instructor"));
            case "spirit_main_guide" -> {
                if (SpiritVeinMainQuestManager.shouldShowGuideTurnIn(player)) {
                    yield MarkerKind.TURN_IN;
                }
                if (SpiritVeinMainQuestManager.shouldShowGuideInProgress(player)) {
                    yield MarkerKind.IN_PROGRESS;
                }
                yield SpiritVeinMainQuestManager.shouldShowGuideAvailable(player) ? MarkerKind.AVAILABLE : MarkerKind.NONE;
            }
            case "spirit_vein_warden" -> {
                if (SpiritVeinMainQuestManager.shouldShowWardenTurnIn(player, villager)) {
                    yield MarkerKind.TURN_IN;
                }
                if (SpiritVeinMainQuestManager.shouldShowWardenInProgress(player)) {
                    yield MarkerKind.IN_PROGRESS;
                }
                yield SpiritVeinMainQuestManager.shouldShowWardenAvailable(player) ? MarkerKind.AVAILABLE : MarkerKind.NONE;
            }
            default -> MarkerKind.NONE;
        };
    }

    private static MarkerKind questMasterMarker(ServerPlayer player) {
        MarkerKind tutorialMarker = questMarkerFor(player, "tutorial_16_open_quest_board");
        if (tutorialMarker != MarkerKind.NONE) {
            return tutorialMarker.best(normalQuestMarker(player));
        }
        return normalQuestMarker(player);
    }

    private static MarkerKind normalQuestMarker(ServerPlayer player) {
        if (hasCompletedNormalQuest(player)) {
            return MarkerKind.TURN_IN;
        }
        if (hasActiveNormalQuest(player)) {
            return MarkerKind.IN_PROGRESS;
        }
        return hasAvailableNormalQuest(player) ? MarkerKind.AVAILABLE : MarkerKind.NONE;
    }

    private static MarkerKind questMarkerFor(ServerPlayer player, String questId) {
        Quest quest = RpgPlayerBridge.quests(player).getActiveQuests().get(questId);
        return markerKindForStatus(QuestProgressHelper.statusForActive(player, quest));
    }

    private static MarkerKind classInstructorMarker(ServerPlayer player, String npcType) {
        if (ClassQuestManager.shouldShowInstructorTurnIn(player, npcType)) {
            return MarkerKind.TURN_IN;
        }
        if (ClassQuestManager.shouldShowInstructorInProgress(player, npcType)) {
            return MarkerKind.IN_PROGRESS;
        }
        return ClassQuestManager.shouldShowInstructorAvailable(player, npcType) ? MarkerKind.AVAILABLE : MarkerKind.NONE;
    }

    private static boolean hasCompletedNormalQuest(ServerPlayer player) {
        QuestContainer container = RpgPlayerBridge.quests(player);
        for (Quest quest : container.getActiveQuests().values()) {
            if (!TutorialQuestManager.isTutorialQuest(quest)
                    && !SpiritVeinMainQuestManager.isMainQuest(quest)
                    && QuestProgressHelper.statusForActive(player, quest) == QuestProgressHelper.Status.TURN_IN) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasActiveNormalQuest(ServerPlayer player) {
        QuestContainer container = RpgPlayerBridge.quests(player);
        for (Quest quest : container.getActiveQuests().values()) {
            if (!TutorialQuestManager.isTutorialQuest(quest)
                    && !SpiritVeinMainQuestManager.isMainQuest(quest)
                    && QuestProgressHelper.statusForActive(player, quest) == QuestProgressHelper.Status.IN_PROGRESS) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasAvailableNormalQuest(ServerPlayer player) {
        QuestContainer container = RpgPlayerBridge.quests(player);
        for (Quest quest : container.getAvailableQuests()) {
            if (!TutorialQuestManager.isTutorialQuest(quest)
                    && !SpiritVeinMainQuestManager.isMainQuest(quest)
                    && QuestProgressHelper.statusForAvailable(quest) == QuestProgressHelper.Status.AVAILABLE) {
                return true;
            }
        }
        return false;
    }

    private static MarkerKind markerKindForStatus(QuestProgressHelper.Status status) {
        return switch (status) {
            case AVAILABLE -> MarkerKind.AVAILABLE;
            case IN_PROGRESS -> MarkerKind.IN_PROGRESS;
            case TURN_IN -> MarkerKind.TURN_IN;
            case COMPLETED -> MarkerKind.NONE;
        };
    }

    private static ArmorStand createMarker(ServerLevel level, Villager villager) {
        ArmorStand marker = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.EVENT);
        if (marker == null) {
            marker = new ArmorStand(level, villager.getX(), villager.getY() + MARKER_Y_OFFSET, villager.getZ());
        }
        marker.setPos(villager.getX(), villager.getY() + MARKER_Y_OFFSET, villager.getZ());
        marker.setInvisible(true);
        marker.setNoGravity(true);
        marker.setPermanentlyInvulnerable(true);
        marker.setSilent(true);
        setArmorStandFlag(marker, 16, true);
        marker.addTag(QUEST_MARKER_TAG);
        marker.getPersistentData().putBoolean(QUEST_MARKER_TAG, true);
        marker.getPersistentData().putString(OWNER_TAG, villager.getUUID().toString());
        level.addFreshEntity(marker);
        MARKER_BY_OWNER.put(villager.getUUID(), marker.getUUID());
        return marker;
    }

    private static void updateMarker(ArmorStand marker, Villager villager, MarkerKind kind) {
        marker.setPos(villager.getX(), villager.getY() + MARKER_Y_OFFSET, villager.getZ());
        marker.setInvisible(true);
        marker.setNoGravity(true);
        marker.setPermanentlyInvulnerable(true);
        marker.setSilent(true);
        setArmorStandFlag(marker, 16, true);
        marker.setCustomNameVisible(true);
        marker.addTag(QUEST_MARKER_TAG);
        marker.getPersistentData().putBoolean(QUEST_MARKER_TAG, true);
        marker.getPersistentData().putString(OWNER_TAG, villager.getUUID().toString());
        if (!kind.name().equals(marker.getPersistentData().getStringOr(KIND_TAG, ""))) {
            marker.setCustomName(Component.literal(kind.symbol).withStyle(kind.color, ChatFormatting.BOLD));
            marker.getPersistentData().putString(KIND_TAG, kind.name());
        }
    }

    private static List<ArmorStand> markersFor(ServerLevel level, Villager villager) {
        UUID cachedId = MARKER_BY_OWNER.get(villager.getUUID());
        if (cachedId != null && level.getEntity(cachedId) instanceof ArmorStand cached && isQuestMarker(cached)) {
            return List.of(cached);
        }
        String owner = villager.getUUID().toString();
        AABB area = villager.getBoundingBox().inflate(1.5D, 4.0D, 1.5D);
        List<ArmorStand> markers = level.getEntitiesOfClass(ArmorStand.class, area, stand -> {
            if (!isQuestMarker(stand)) {
                return false;
            }
            String markerOwner = stand.getPersistentData().getStringOr(OWNER_TAG, "");
            return markerOwner.isBlank() || owner.equals(markerOwner);
        });
        if (!markers.isEmpty()) {
            MARKER_BY_OWNER.put(villager.getUUID(), markers.get(0).getUUID());
        }
        return markers;
    }

    private static void cleanupOrphanMarkers(ServerLevel level, AABB area) {
        level.getEntitiesOfClass(ArmorStand.class, area, QuestNpcMarkerManager::isQuestMarker).forEach(marker -> {
            Entity owner = ownerOf(level, marker);
            if (!(owner instanceof Villager villager)
                    || villager.isRemoved()
                    || !isQuestNpc(villager, false)
                    || marker.distanceToSqr(villager) > 25.0D) {
                if (owner instanceof Villager villager) {
                    MARKER_BY_OWNER.remove(villager.getUUID(), marker.getUUID());
                }
                marker.discard();
            }
        });
    }

    private static Entity ownerOf(ServerLevel level, ArmorStand marker) {
        String raw = marker.getPersistentData().getStringOr(OWNER_TAG, "");
        if (raw.isBlank()) {
            return null;
        }
        try {
            return level.getEntity(UUID.fromString(raw));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static boolean isLegacyQuestMarker(ArmorStand stand) {
        if (!stand.isInvisible() || !stand.isNoGravity() || !stand.isCustomNameVisible() || stand.getCustomName() == null) {
            return false;
        }
        String text = stand.getCustomName().getString();
        return "!".equals(text) || "?".equals(text);
    }

    private static void setArmorStandFlag(ArmorStand stand, int flag, boolean value) {
        byte current = stand.getEntityData().get(ArmorStand.DATA_CLIENT_FLAGS);
        byte updated = value ? (byte) (current | flag) : (byte) (current & ~flag);
        if (current != updated) {
            stand.getEntityData().set(ArmorStand.DATA_CLIENT_FLAGS, updated);
        }
    }

    private enum MarkerKind {
        NONE("", 0, ChatFormatting.YELLOW),
        AVAILABLE("!", 1, ChatFormatting.YELLOW),
        IN_PROGRESS("?", 2, ChatFormatting.GRAY),
        TURN_IN("?", 3, ChatFormatting.YELLOW);

        private final String symbol;
        private final int priority;
        private final ChatFormatting color;

        MarkerKind(String symbol, int priority, ChatFormatting color) {
            this.symbol = symbol;
            this.priority = priority;
            this.color = color;
        }

        private MarkerKind best(MarkerKind other) {
            return other.priority > priority ? other : this;
        }
    }
}
