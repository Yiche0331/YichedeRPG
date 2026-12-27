package com.yichede.yichederrpg.warship.client;

import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import com.yichede.yichederrpg.warship.network.RequestWarshipStructurePacket;
import com.yichede.yichederrpg.warship.network.SyncWarshipDeltaPacket;
import com.yichede.yichederrpg.warship.network.SyncWarshipStructurePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class WarshipClientPacketHandler {
    private static final Map<Integer, SyncWarshipStructurePacket> PENDING = new HashMap<>();
    private static final Map<Integer, List<SyncWarshipDeltaPacket>> PENDING_DELTAS = new HashMap<>();
    private static final Map<Integer, Long> LAST_RESYNC_REQUEST = new HashMap<>();

    private WarshipClientPacketHandler() {
    }

    public static void handle(SyncWarshipStructurePacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            PENDING.clear();
            PENDING_DELTAS.clear();
            LAST_RESYNC_REQUEST.clear();
            return;
        }
        if (minecraft.level.getEntity(packet.entityId()) instanceof SpiritWarshipEntity warship) {
            apply(warship, packet);
        } else {
            PENDING.put(packet.entityId(), packet);
        }
    }

    public static void handle(SyncWarshipDeltaPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            PENDING.clear();
            PENDING_DELTAS.clear();
            LAST_RESYNC_REQUEST.clear();
            return;
        }
        if (minecraft.level.getEntity(packet.entityId()) instanceof SpiritWarshipEntity warship) {
            if (!apply(warship, packet)) {
                requestFull(packet.entityId());
            }
        } else {
            PENDING_DELTAS.computeIfAbsent(packet.entityId(), ignored -> new ArrayList<>()).add(packet);
        }
    }

    public static void clientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            PENDING.clear();
            PENDING_DELTAS.clear();
            LAST_RESYNC_REQUEST.clear();
            return;
        }
        PENDING.entrySet().removeIf(entry -> {
            if (minecraft.level.getEntity(entry.getKey()) instanceof SpiritWarshipEntity warship) {
                apply(warship, entry.getValue());
                return true;
            }
            return false;
        });
        PENDING_DELTAS.entrySet().removeIf(entry -> {
            if (!(minecraft.level.getEntity(entry.getKey()) instanceof SpiritWarshipEntity warship)) {
                return false;
            }
            for (SyncWarshipDeltaPacket packet : entry.getValue()) {
                if (!apply(warship, packet)) {
                    requestFull(packet.entityId());
                    break;
                }
            }
            return true;
        });
    }

    private static void apply(SpiritWarshipEntity warship, SyncWarshipStructurePacket packet) {
        warship.installClientRenderBlocks(packet.blocks().stream()
                        .map(block -> new SpiritWarshipEntity.ClientRenderBlock(
                                block.x(), block.y(), block.z(), Block.stateById(block.stateId())))
                        .toList(),
                packet.width(), packet.height(), packet.depth(), packet.revision());
    }

    private static boolean apply(SpiritWarshipEntity warship, SyncWarshipDeltaPacket packet) {
        return warship.applyClientRenderDelta(packet.changes().stream()
                        .map(change -> new SpiritWarshipEntity.ClientRenderChange(
                                change.x(), change.y(), change.z(), change.removed(),
                                change.removed() ? null : Block.stateById(change.stateId())))
                        .toList(),
                packet.width(), packet.height(), packet.depth(),
                packet.baseRevision(), packet.revision());
    }

    private static void requestFull(int entityId) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        long now = minecraft.level.getGameTime();
        long last = LAST_RESYNC_REQUEST.getOrDefault(entityId, Long.MIN_VALUE / 2L);
        if (now - last < 20L) {
            return;
        }
        LAST_RESYNC_REQUEST.put(entityId, now);
        RpgNetworkBridge.sendToServer(new RequestWarshipStructurePacket(entityId));
    }
}
