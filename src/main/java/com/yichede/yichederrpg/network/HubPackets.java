package com.yichede.yichederrpg.network;

import com.yichede.yichederrpg.client.NetworkClientHandlers;
import com.yichede.yichederrpg.client.effect.HubPortalEffects;
import com.yichede.yichederrpg.network.packet.SyncHubPortalPacket;
import com.yichede.yichederrpg.network.packet.OpenHubGuardRecruitmentScreenPacket;
import com.yichede.yichederrpg.network.packet.OpenHubRaidRepairScreenPacket;
import com.yichede.yichederrpg.network.packet.OpenHubServiceUnsealScreenPacket;
import com.yichede.yichederrpg.network.packet.OpenPsynergyTeleportScreenPacket;
import com.yichede.yichederrpg.network.packet.OpenSupplyManagerPacket;
import com.yichede.yichederrpg.network.packet.PsynergyTeleportActionPacket;
import com.yichede.yichederrpg.network.packet.SubmitHubGuardRecruitmentPacket;
import com.yichede.yichederrpg.network.packet.SubmitHubRaidRepairPacket;
import com.yichede.yichederrpg.network.packet.SubmitHubServiceUnsealPacket;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import static com.yichede.yichederrpg.network.ModNetworking.clientHandler;

final class HubPackets {
    private HubPackets() {
    }

    static void registerScreens(PayloadRegistrar registrar) {
        registrar.playToClient(SyncHubPortalPacket.TYPE, SyncHubPortalPacket.STREAM_CODEC,
                clientHandler(() -> HubPortalEffects::accept));
        registrar.playToClient(OpenSupplyManagerPacket.TYPE, OpenSupplyManagerPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenSupplyManager));
        registrar.playToClient(OpenHubRaidRepairScreenPacket.TYPE, OpenHubRaidRepairScreenPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenHubRaidRepairScreen));
        registrar.playToClient(OpenHubGuardRecruitmentScreenPacket.TYPE, OpenHubGuardRecruitmentScreenPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenHubGuardRecruitmentScreen));
        registrar.playToClient(OpenHubServiceUnsealScreenPacket.TYPE, OpenHubServiceUnsealScreenPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenHubServiceUnsealScreen));
        registrar.playToClient(OpenPsynergyTeleportScreenPacket.TYPE, OpenPsynergyTeleportScreenPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenPsynergyTeleportScreen));
    }

    static void registerActions(PayloadRegistrar registrar) {
        registrar.playToServer(SubmitHubRaidRepairPacket.TYPE, SubmitHubRaidRepairPacket.STREAM_CODEC,
                SubmitHubRaidRepairPacket::handle);
        registrar.playToServer(SubmitHubGuardRecruitmentPacket.TYPE, SubmitHubGuardRecruitmentPacket.STREAM_CODEC,
                SubmitHubGuardRecruitmentPacket::handle);
        registrar.playToServer(SubmitHubServiceUnsealPacket.TYPE, SubmitHubServiceUnsealPacket.STREAM_CODEC,
                SubmitHubServiceUnsealPacket::handle);
        registrar.playToServer(PsynergyTeleportActionPacket.TYPE, PsynergyTeleportActionPacket.STREAM_CODEC,
                PsynergyTeleportActionPacket::handle);
    }
}
