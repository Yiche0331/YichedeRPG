package com.yichede.yichederrpg.network;

import com.yichede.yichederrpg.client.NetworkClientHandlers;
import com.yichede.yichederrpg.network.packet.ClaimMaiLotteryPacket;
import com.yichede.yichederrpg.network.packet.ExchangeEnhancementTicketPacket;
import com.yichede.yichederrpg.network.packet.ExchangeIslandGuardMedalPacket;
import com.yichede.yichederrpg.network.packet.ExchangeSupplyTicketPacket;
import com.yichede.yichederrpg.network.packet.ExchangeWorldBossEquipmentPacket;
import com.yichede.yichederrpg.network.packet.LootChestActionPacket;
import com.yichede.yichederrpg.network.packet.OpenLootFilterPacket;
import com.yichede.yichederrpg.network.packet.SaveLootFilterPacket;
import com.yichede.yichederrpg.network.packet.SortSpaceRingPacket;
import com.yichede.yichederrpg.network.packet.StackSpaceRingPacket;
import com.yichede.yichederrpg.network.packet.SubmitMaiLotteryPacket;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import static com.yichede.yichederrpg.network.ModNetworking.clientHandler;

final class LootPackets {
    private LootPackets() {
    }

    static void registerFilter(PayloadRegistrar registrar) {
        registrar.playToClient(OpenLootFilterPacket.TYPE, OpenLootFilterPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenLootFilter));
    }

    static void registerActions(PayloadRegistrar registrar) {
        registrar.playToServer(SortSpaceRingPacket.TYPE, SortSpaceRingPacket.STREAM_CODEC,
                SortSpaceRingPacket::handle);
        registrar.playToServer(StackSpaceRingPacket.TYPE, StackSpaceRingPacket.STREAM_CODEC,
                StackSpaceRingPacket::handle);
        registrar.playToServer(LootChestActionPacket.TYPE, LootChestActionPacket.STREAM_CODEC,
                LootChestActionPacket::handle);
        registrar.playToServer(ExchangeIslandGuardMedalPacket.TYPE, ExchangeIslandGuardMedalPacket.STREAM_CODEC,
                ExchangeIslandGuardMedalPacket::handle);
        registrar.playToServer(ExchangeWorldBossEquipmentPacket.TYPE, ExchangeWorldBossEquipmentPacket.STREAM_CODEC,
                ExchangeWorldBossEquipmentPacket::handle);
        registrar.playToServer(SaveLootFilterPacket.TYPE, SaveLootFilterPacket.STREAM_CODEC,
                SaveLootFilterPacket::handle);
        registrar.playToServer(ExchangeEnhancementTicketPacket.TYPE, ExchangeEnhancementTicketPacket.STREAM_CODEC,
                ExchangeEnhancementTicketPacket::handle);
        registrar.playToServer(ExchangeSupplyTicketPacket.TYPE, ExchangeSupplyTicketPacket.STREAM_CODEC,
                ExchangeSupplyTicketPacket::handle);
        registrar.playToServer(SubmitMaiLotteryPacket.TYPE, SubmitMaiLotteryPacket.STREAM_CODEC,
                SubmitMaiLotteryPacket::handle);
        registrar.playToServer(ClaimMaiLotteryPacket.TYPE, ClaimMaiLotteryPacket.STREAM_CODEC,
                ClaimMaiLotteryPacket::handle);
    }
}
