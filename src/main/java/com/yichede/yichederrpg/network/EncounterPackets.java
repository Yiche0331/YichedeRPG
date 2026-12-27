package com.yichede.yichederrpg.network;

import com.yichede.yichederrpg.client.NetworkClientHandlers;
import com.yichede.yichederrpg.network.packet.OpenAdventureHandbookPacket;
import com.yichede.yichederrpg.network.packet.OpenSpiritVeinRecordBookPacket;
import com.yichede.yichederrpg.network.packet.RequestMonsterDataPacket;
import com.yichede.yichederrpg.network.packet.SyncChaosDaoFruitMarkerPacket;
import com.yichede.yichederrpg.network.packet.SyncHubRaidEventPacket;
import com.yichede.yichederrpg.network.packet.SyncMonsterDataPacket;
import com.yichede.yichederrpg.network.packet.SyncNestEventPacket;
import com.yichede.yichederrpg.network.packet.SyncNestRiftMarkersPacket;
import com.yichede.yichederrpg.network.packet.dungeon.OpenDungeonSelectorPacket;
import com.yichede.yichederrpg.network.packet.dungeon.RequestEnterDungeonPacket;
import com.yichede.yichederrpg.network.packet.dungeon.SyncDungeonEventMarkersPacket;
import com.yichede.yichederrpg.network.packet.dungeon.SyncDungeonTimerPacket;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import static com.yichede.yichederrpg.network.ModNetworking.clientHandler;

final class EncounterPackets {
    private EncounterPackets() {
    }

    static void registerMonsterData(PayloadRegistrar registrar) {
        registrar.playToClient(SyncMonsterDataPacket.TYPE, SyncMonsterDataPacket.STREAM_CODEC,
                SyncMonsterDataPacket::handle);
    }

    static void registerMarkersAndSelector(PayloadRegistrar registrar) {
        registrar.playToClient(OpenDungeonSelectorPacket.TYPE, OpenDungeonSelectorPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenDungeonSelector));
        registrar.playToClient(SyncDungeonEventMarkersPacket.TYPE, SyncDungeonEventMarkersPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleSyncDungeonEventMarkers));
        registrar.playToClient(SyncChaosDaoFruitMarkerPacket.TYPE, SyncChaosDaoFruitMarkerPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleSyncChaosDaoFruitMarker));
    }

    static void registerFieldGuides(PayloadRegistrar registrar) {
        registrar.playToClient(OpenSpiritVeinRecordBookPacket.TYPE, OpenSpiritVeinRecordBookPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenSpiritVeinRecordBook));
        registrar.playToClient(OpenAdventureHandbookPacket.TYPE, OpenAdventureHandbookPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenAdventureHandbook));
    }

    static void registerEvents(PayloadRegistrar registrar) {
        registrar.playToClient(SyncNestEventPacket.TYPE, SyncNestEventPacket.STREAM_CODEC,
                SyncNestEventPacket::handle);
        registrar.playToClient(SyncHubRaidEventPacket.TYPE, SyncHubRaidEventPacket.STREAM_CODEC,
                SyncHubRaidEventPacket::handle);
        registrar.playToClient(SyncDungeonTimerPacket.TYPE, SyncDungeonTimerPacket.STREAM_CODEC,
                SyncDungeonTimerPacket::handle);
        registrar.playToClient(SyncNestRiftMarkersPacket.TYPE, SyncNestRiftMarkersPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleSyncNestRiftMarkers));
        registrar.playToServer(RequestEnterDungeonPacket.TYPE, RequestEnterDungeonPacket.STREAM_CODEC,
                RequestEnterDungeonPacket::handle);
    }

    static void registerMonsterRequest(PayloadRegistrar registrar) {
        registrar.playToServer(RequestMonsterDataPacket.TYPE, RequestMonsterDataPacket.STREAM_CODEC,
                RequestMonsterDataPacket::handle);
    }
}
