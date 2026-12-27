package com.yichede.yichederrpg.network;

import com.yichede.yichederrpg.client.NetworkClientHandlers;
import com.yichede.yichederrpg.network.packet.OpenQuestManagerOptionsPacket;
import com.yichede.yichederrpg.network.packet.SelectQuestManagerActionPacket;
import com.yichede.yichederrpg.network.packet.quest.AbandonQuestPacket;
import com.yichede.yichederrpg.network.packet.quest.AcceptQuestPacket;
import com.yichede.yichederrpg.network.packet.quest.CompleteQuestPacket;
import com.yichede.yichederrpg.network.packet.quest.OpenQuestBoardPacket;
import com.yichede.yichederrpg.network.packet.quest.RequestQuestRefreshPacket;
import com.yichede.yichederrpg.network.packet.quest.SyncQuestsPacket;
import com.yichede.yichederrpg.network.packet.quest.TutorialQuestActionPacket;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import static com.yichede.yichederrpg.network.ModNetworking.clientHandler;

final class QuestPackets {
    private QuestPackets() {
    }

    static void registerUpdates(PayloadRegistrar registrar) {
        registrar.playToClient(SyncQuestsPacket.TYPE, SyncQuestsPacket.STREAM_CODEC,
                SyncQuestsPacket::handle);
        registrar.playToClient(OpenQuestBoardPacket.TYPE, OpenQuestBoardPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenQuestBoard));
        registrar.playToClient(OpenQuestManagerOptionsPacket.TYPE, OpenQuestManagerOptionsPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenQuestManagerOptions));
    }

    static void registerManager(PayloadRegistrar registrar) {
        registrar.playToServer(SelectQuestManagerActionPacket.TYPE, SelectQuestManagerActionPacket.STREAM_CODEC,
                SelectQuestManagerActionPacket::handle);
    }

    static void registerActions(PayloadRegistrar registrar) {
        registrar.playToServer(AcceptQuestPacket.TYPE, AcceptQuestPacket.STREAM_CODEC,
                AcceptQuestPacket::handle);
        registrar.playToServer(CompleteQuestPacket.TYPE, CompleteQuestPacket.STREAM_CODEC,
                CompleteQuestPacket::handle);
        registrar.playToServer(AbandonQuestPacket.TYPE, AbandonQuestPacket.STREAM_CODEC,
                AbandonQuestPacket::handle);
        registrar.playToServer(TutorialQuestActionPacket.TYPE, TutorialQuestActionPacket.STREAM_CODEC,
                TutorialQuestActionPacket::handle);
        registrar.playToServer(RequestQuestRefreshPacket.TYPE, RequestQuestRefreshPacket.STREAM_CODEC,
                RequestQuestRefreshPacket::handle);
    }
}
