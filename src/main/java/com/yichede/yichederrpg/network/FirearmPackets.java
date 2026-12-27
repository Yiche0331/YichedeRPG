package com.yichede.yichederrpg.network;

import com.yichede.yichederrpg.firearm.client.FirearmClientState;
import com.yichede.yichederrpg.firearm.network.FirearmAimPacket;
import com.yichede.yichederrpg.firearm.network.FirearmRecoilPacket;
import com.yichede.yichederrpg.firearm.network.FirearmReloadPacket;
import com.yichede.yichederrpg.firearm.network.FirearmReloadProgressPacket;
import com.yichede.yichederrpg.firearm.network.FirearmShootPacket;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import static com.yichede.yichederrpg.network.ModNetworking.clientHandler;

final class FirearmPackets {
    private FirearmPackets() {
    }

    static void registerFeedback(PayloadRegistrar registrar) {
        registrar.playToClient(FirearmRecoilPacket.TYPE, FirearmRecoilPacket.STREAM_CODEC,
                clientHandler(() -> payload -> FirearmClientState.applyRecoil(payload.pitch(), payload.yaw())));
        registrar.playToClient(FirearmReloadProgressPacket.TYPE, FirearmReloadProgressPacket.STREAM_CODEC,
                clientHandler(() -> payload -> FirearmClientState.setReloadProgress(payload.totalTicks())));
    }

    static void registerControls(PayloadRegistrar registrar) {
        registrar.playToServer(FirearmAimPacket.TYPE, FirearmAimPacket.STREAM_CODEC,
                FirearmAimPacket::handle);
        registrar.playToServer(FirearmShootPacket.TYPE, FirearmShootPacket.STREAM_CODEC,
                FirearmShootPacket::handle);
        registrar.playToServer(FirearmReloadPacket.TYPE, FirearmReloadPacket.STREAM_CODEC,
                FirearmReloadPacket::handle);
    }
}
