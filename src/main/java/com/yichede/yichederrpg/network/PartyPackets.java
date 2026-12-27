package com.yichede.yichederrpg.network;

import com.yichede.yichederrpg.client.NetworkClientHandlers;
import com.yichede.yichederrpg.network.packet.party.OpenPartyManagerPacket;
import com.yichede.yichederrpg.network.packet.party.PartyAcceptPacket;
import com.yichede.yichederrpg.network.packet.party.PartyCancelMatchPacket;
import com.yichede.yichederrpg.network.packet.party.PartyCreatePacket;
import com.yichede.yichederrpg.network.packet.party.PartyInvitePacket;
import com.yichede.yichederrpg.network.packet.party.PartyLeavePacket;
import com.yichede.yichederrpg.network.packet.party.PartyMatchPacket;
import com.yichede.yichederrpg.network.packet.party.SyncPartyMembersPacket;
import com.yichede.yichederrpg.network.packet.party.SyncPartyMembershipPacket;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import static com.yichede.yichederrpg.network.ModNetworking.clientHandler;

final class PartyPackets {
    private PartyPackets() {
    }

    static void registerUpdates(PayloadRegistrar registrar) {
        registrar.playToClient(OpenPartyManagerPacket.TYPE, OpenPartyManagerPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenPartyManager));
        registrar.playToClient(SyncPartyMembershipPacket.TYPE, SyncPartyMembershipPacket.STREAM_CODEC,
                SyncPartyMembershipPacket::handle);
        registrar.playToClient(SyncPartyMembersPacket.TYPE, SyncPartyMembersPacket.STREAM_CODEC,
                SyncPartyMembersPacket::handle);
    }

    static void registerActions(PayloadRegistrar registrar) {
        registrar.playToServer(PartyCreatePacket.TYPE, PartyCreatePacket.STREAM_CODEC,
                PartyCreatePacket::handle);
        registrar.playToServer(PartyMatchPacket.TYPE, PartyMatchPacket.STREAM_CODEC,
                PartyMatchPacket::handle);
        registrar.playToServer(PartyCancelMatchPacket.TYPE, PartyCancelMatchPacket.STREAM_CODEC,
                PartyCancelMatchPacket::handle);
        registrar.playToServer(PartyInvitePacket.TYPE, PartyInvitePacket.STREAM_CODEC,
                PartyInvitePacket::handle);
        registrar.playToServer(PartyAcceptPacket.TYPE, PartyAcceptPacket.STREAM_CODEC,
                PartyAcceptPacket::handle);
        registrar.playToServer(PartyLeavePacket.TYPE, PartyLeavePacket.STREAM_CODEC,
                PartyLeavePacket::handle);
    }
}
