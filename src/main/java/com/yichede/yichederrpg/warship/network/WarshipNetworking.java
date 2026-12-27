package com.yichede.yichederrpg.warship.network;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class WarshipNetworking {
    private WarshipNetworking() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, path);
    }

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(YiCheDeRPG.MOD_ID + "_warship").versioned("2");
        registrar.playToClient(
                SyncWarshipStructurePacket.TYPE,
                SyncWarshipStructurePacket.STREAM_CODEC,
                FMLEnvironment.getDist().isClient()
                        ? (payload, context) -> context.enqueueWork(() ->
                        com.yichede.yichederrpg.warship.client.WarshipClientPacketHandler.handle(payload))
                        : (payload, context) -> {
                        }
        );
        registrar.playToClient(
                SyncWarshipDeltaPacket.TYPE,
                SyncWarshipDeltaPacket.STREAM_CODEC,
                FMLEnvironment.getDist().isClient()
                        ? (payload, context) -> context.enqueueWork(() ->
                        com.yichede.yichederrpg.warship.client.WarshipClientPacketHandler.handle(payload))
                        : (payload, context) -> {
                        }
        );
        registrar.playToServer(
                RequestWarshipDismountPacket.TYPE,
                RequestWarshipDismountPacket.STREAM_CODEC,
                RequestWarshipDismountPacket::handle
        );
        registrar.playToServer(
                RequestWarshipMinePacket.TYPE,
                RequestWarshipMinePacket.STREAM_CODEC,
                RequestWarshipMinePacket::handle
        );
        registrar.playToServer(
                RequestWarshipWeaponControlPacket.TYPE,
                RequestWarshipWeaponControlPacket.STREAM_CODEC,
                RequestWarshipWeaponControlPacket::handle
        );
        registrar.playToServer(
                RequestWarshipStructurePacket.TYPE,
                RequestWarshipStructurePacket.STREAM_CODEC,
                RequestWarshipStructurePacket::handle
        );
    }
}
