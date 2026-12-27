package com.yichede.yichederrpg.network;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.platform.RpgPlatform;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.function.Consumer;
import java.util.function.Supplier;

public class ModNetworking {

    public static final String PROTOCOL_VERSION = "6";

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(YiCheDeRPG.MOD_ID)
                .versioned(PROTOCOL_VERSION);

        // Keep the existing registration order even where feature groups are interleaved.
        ProgressionPackets.registerPlayerState(registrar);
        CombatPackets.registerVisuals(registrar);
        ProgressionPackets.registerLifeSkills(registrar);
        EncounterPackets.registerMonsterData(registrar);
        PartyPackets.registerUpdates(registrar);
        QuestPackets.registerUpdates(registrar);
        HubPackets.registerScreens(registrar);
        EncounterPackets.registerMarkersAndSelector(registrar);
        ProgressionPackets.registerSkillScreens(registrar);
        EncounterPackets.registerFieldGuides(registrar);
        LootPackets.registerFilter(registrar);
        ProgressionPackets.registerClassUpdates(registrar);
        FirearmPackets.registerFeedback(registrar);
        EncounterPackets.registerEvents(registrar);

        ProgressionPackets.registerPlayerActions(registrar);
        EncounterPackets.registerMonsterRequest(registrar);
        WorkshopPackets.registerCrafting(registrar);
        LootPackets.registerActions(registrar);
        WorkshopPackets.registerMenus(registrar);
        ProgressionPackets.registerSkillActions(registrar);
        QuestPackets.registerManager(registrar);
        HubPackets.registerActions(registrar);
        ProgressionPackets.registerSkillForget(registrar);
        CombatPackets.registerVirtualWeapons(registrar);
        FirearmPackets.registerControls(registrar);
        CombatPackets.registerAttack(registrar);
        PartyPackets.registerActions(registrar);
        QuestPackets.registerActions(registrar);

        YiCheDeRPG.LOGGER.info("Network payloads registered");
    }

    // Don't resolve a client-only method reference on a physical server.
    static <T extends CustomPacketPayload> IPayloadHandler<T> clientHandler(Supplier<Consumer<T>> factory) {
        if (!FMLEnvironment.getDist().isClient()) {
            return (payload, context) -> {};
        }
        Consumer<T> handler = factory.get();
        return (payload, context) -> context.enqueueWork(() -> handler.accept(payload));
    }

    public static Identifier id(String path) {
        return RpgPlatform.id(path);
    }

    public static <T extends CustomPacketPayload> void sendToPlayer(net.minecraft.server.level.ServerPlayer player, T packet) {
        RpgNetworkBridge.sendToPlayer(player, packet);
    }
}
