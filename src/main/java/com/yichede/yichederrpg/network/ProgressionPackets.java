package com.yichede.yichederrpg.network;

import com.yichede.yichederrpg.client.NetworkClientHandlers;
import com.yichede.yichederrpg.network.packet.AcceptClassQuestPacket;
import com.yichede.yichederrpg.network.packet.AllocatePointPacket;
import com.yichede.yichederrpg.network.packet.CastActiveSkillPacket;
import com.yichede.yichederrpg.network.packet.EquipSkillPacket;
import com.yichede.yichederrpg.network.packet.EquipSkillRunePacket;
import com.yichede.yichederrpg.network.packet.ExchangeSkillPagePacket;
import com.yichede.yichederrpg.network.packet.ForgetLearnedSkillPacket;
import com.yichede.yichederrpg.network.packet.LifeProgressionPacket;
import com.yichede.yichederrpg.network.packet.OpenClassInstructorOptionsPacket;
import com.yichede.yichederrpg.network.packet.OpenClassQuestOfferPacket;
import com.yichede.yichederrpg.network.packet.OpenSkillBookSelectionPacket;
import com.yichede.yichederrpg.network.packet.OpenSkillForgetSelectionPacket;
import com.yichede.yichederrpg.network.packet.OpenSkillPageExchangePacket;
import com.yichede.yichederrpg.network.packet.RequestLifeBreakthroughPacket;
import com.yichede.yichederrpg.network.packet.RequestSkillTreePacket;
import com.yichede.yichederrpg.network.packet.ResetSkillTreePacket;
import com.yichede.yichederrpg.network.packet.SelectClassInstructorActionPacket;
import com.yichede.yichederrpg.network.packet.SelectSkillBookPacket;
import com.yichede.yichederrpg.network.packet.SyncAttributesPacket;
import com.yichede.yichederrpg.network.packet.SyncClassQuestPacket;
import com.yichede.yichederrpg.network.packet.SyncLifeSkillsPacket;
import com.yichede.yichederrpg.network.packet.SyncPlayerClassAuraPacket;
import com.yichede.yichederrpg.network.packet.SyncResourcesPacket;
import com.yichede.yichederrpg.network.packet.SyncSkillRunesPacket;
import com.yichede.yichederrpg.network.packet.SyncSkillTreePacket;
import com.yichede.yichederrpg.network.packet.SyncSkillsPacket;
import com.yichede.yichederrpg.network.packet.UnlockSkillTreeNodePacket;
import com.yichede.yichederrpg.network.packet.UpgradeSkillPacket;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import static com.yichede.yichederrpg.network.ModNetworking.clientHandler;

final class ProgressionPackets {
    private ProgressionPackets() {
    }

    static void registerPlayerState(PayloadRegistrar registrar) {
        registrar.playToClient(LifeProgressionPacket.TYPE, LifeProgressionPacket.STREAM_CODEC,
                LifeProgressionPacket::handle);
        registrar.playToServer(RequestLifeBreakthroughPacket.TYPE, RequestLifeBreakthroughPacket.STREAM_CODEC,
                RequestLifeBreakthroughPacket::handle);
        registrar.playToClient(SyncAttributesPacket.TYPE, SyncAttributesPacket.STREAM_CODEC,
                SyncAttributesPacket::handle);
        registrar.playToClient(SyncResourcesPacket.TYPE, SyncResourcesPacket.STREAM_CODEC,
                SyncResourcesPacket::handle);
        registrar.playToClient(SyncSkillsPacket.TYPE, SyncSkillsPacket.STREAM_CODEC,
                SyncSkillsPacket::handle);
        registrar.playToClient(SyncSkillRunesPacket.TYPE, SyncSkillRunesPacket.STREAM_CODEC,
                SyncSkillRunesPacket::handle);
        registrar.playToClient(SyncSkillTreePacket.TYPE, SyncSkillTreePacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleSyncSkillTree));
    }

    static void registerLifeSkills(PayloadRegistrar registrar) {
        registrar.playToClient(SyncLifeSkillsPacket.TYPE, SyncLifeSkillsPacket.STREAM_CODEC,
                SyncLifeSkillsPacket::handle);
    }

    static void registerSkillScreens(PayloadRegistrar registrar) {
        registrar.playToClient(OpenSkillBookSelectionPacket.TYPE, OpenSkillBookSelectionPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenSkillBookSelection));
        registrar.playToClient(OpenSkillPageExchangePacket.TYPE, OpenSkillPageExchangePacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenSkillPageExchange));
        registrar.playToClient(OpenClassInstructorOptionsPacket.TYPE, OpenClassInstructorOptionsPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenClassInstructorOptions));
        registrar.playToClient(OpenSkillForgetSelectionPacket.TYPE, OpenSkillForgetSelectionPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenSkillForgetSelection));
        registrar.playToClient(OpenClassQuestOfferPacket.TYPE, OpenClassQuestOfferPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleOpenClassQuestOffer));
    }

    static void registerClassUpdates(PayloadRegistrar registrar) {
        registrar.playToClient(SyncClassQuestPacket.TYPE, SyncClassQuestPacket.STREAM_CODEC,
                SyncClassQuestPacket::handle);
        registrar.playToClient(SyncPlayerClassAuraPacket.TYPE, SyncPlayerClassAuraPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleSyncPlayerClassAura));
    }

    static void registerPlayerActions(PayloadRegistrar registrar) {
        registrar.playToServer(AllocatePointPacket.TYPE, AllocatePointPacket.STREAM_CODEC,
                AllocatePointPacket::handle);
        registrar.playToServer(EquipSkillPacket.TYPE, EquipSkillPacket.STREAM_CODEC,
                EquipSkillPacket::handle);
        registrar.playToServer(CastActiveSkillPacket.TYPE, CastActiveSkillPacket.STREAM_CODEC,
                CastActiveSkillPacket::handle);
        registrar.playToServer(AcceptClassQuestPacket.TYPE, AcceptClassQuestPacket.STREAM_CODEC,
                AcceptClassQuestPacket::handle);
    }

    static void registerSkillActions(PayloadRegistrar registrar) {
        registrar.playToServer(UpgradeSkillPacket.TYPE, UpgradeSkillPacket.STREAM_CODEC,
                UpgradeSkillPacket::handle);
        registrar.playToServer(EquipSkillRunePacket.TYPE, EquipSkillRunePacket.STREAM_CODEC,
                EquipSkillRunePacket::handle);
        registrar.playToServer(RequestSkillTreePacket.TYPE, RequestSkillTreePacket.STREAM_CODEC,
                RequestSkillTreePacket::handle);
        registrar.playToServer(UnlockSkillTreeNodePacket.TYPE, UnlockSkillTreeNodePacket.STREAM_CODEC,
                UnlockSkillTreeNodePacket::handle);
        registrar.playToServer(ResetSkillTreePacket.TYPE, ResetSkillTreePacket.STREAM_CODEC,
                ResetSkillTreePacket::handle);
        registrar.playToServer(SelectSkillBookPacket.TYPE, SelectSkillBookPacket.STREAM_CODEC,
                SelectSkillBookPacket::handle);
        registrar.playToServer(ExchangeSkillPagePacket.TYPE, ExchangeSkillPagePacket.STREAM_CODEC,
                ExchangeSkillPagePacket::handle);
        registrar.playToServer(SelectClassInstructorActionPacket.TYPE, SelectClassInstructorActionPacket.STREAM_CODEC,
                SelectClassInstructorActionPacket::handle);
    }

    static void registerSkillForget(PayloadRegistrar registrar) {
        registrar.playToServer(ForgetLearnedSkillPacket.TYPE, ForgetLearnedSkillPacket.STREAM_CODEC,
                ForgetLearnedSkillPacket::handle);
    }
}
