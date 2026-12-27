package com.yichede.yichederrpg.network;

import com.yichede.yichederrpg.network.packet.InjectAlchemyManaPacket;
import com.yichede.yichederrpg.network.packet.OpenAccessoryPacket;
import com.yichede.yichederrpg.network.packet.OpenRefinePacket;
import com.yichede.yichederrpg.network.packet.RollPotentialPacket;
import com.yichede.yichederrpg.network.packet.SetSpiritForgingAnvilNamePacket;
import com.yichede.yichederrpg.network.packet.StartDismantlePacket;
import com.yichede.yichederrpg.network.packet.StartFusionPacket;
import com.yichede.yichederrpg.network.packet.StartRefinePacket;
import com.yichede.yichederrpg.network.packet.StartRefineTransferPacket;
import com.yichede.yichederrpg.network.packet.StartSpiritTemperingPacket;
import com.yichede.yichederrpg.network.packet.SwitchAlchemyStorageRingPacket;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

final class WorkshopPackets {
    private WorkshopPackets() {
    }

    static void registerCrafting(PayloadRegistrar registrar) {
        registrar.playToServer(StartRefinePacket.TYPE, StartRefinePacket.STREAM_CODEC,
                StartRefinePacket::handle);
        registrar.playToServer(StartRefineTransferPacket.TYPE, StartRefineTransferPacket.STREAM_CODEC,
                StartRefineTransferPacket::handle);
        registrar.playToServer(StartSpiritTemperingPacket.TYPE, StartSpiritTemperingPacket.STREAM_CODEC,
                StartSpiritTemperingPacket::handle);
        registrar.playToServer(SetSpiritForgingAnvilNamePacket.TYPE, SetSpiritForgingAnvilNamePacket.STREAM_CODEC,
                SetSpiritForgingAnvilNamePacket::handle);
        registrar.playToServer(StartFusionPacket.TYPE, StartFusionPacket.STREAM_CODEC,
                StartFusionPacket::handle);
        registrar.playToServer(StartDismantlePacket.TYPE, StartDismantlePacket.STREAM_CODEC,
                StartDismantlePacket::handle);
        registrar.playToServer(RollPotentialPacket.TYPE, RollPotentialPacket.STREAM_CODEC,
                RollPotentialPacket::handle);
        registrar.playToServer(InjectAlchemyManaPacket.TYPE, InjectAlchemyManaPacket.STREAM_CODEC,
                InjectAlchemyManaPacket::handle);
        registrar.playToServer(SwitchAlchemyStorageRingPacket.TYPE, SwitchAlchemyStorageRingPacket.STREAM_CODEC,
                SwitchAlchemyStorageRingPacket::handle);
    }

    static void registerMenus(PayloadRegistrar registrar) {
        registrar.playToServer(OpenRefinePacket.TYPE, OpenRefinePacket.STREAM_CODEC,
                OpenRefinePacket::handle);
        registrar.playToServer(OpenAccessoryPacket.TYPE, OpenAccessoryPacket.STREAM_CODEC,
                OpenAccessoryPacket::handle);
    }
}
