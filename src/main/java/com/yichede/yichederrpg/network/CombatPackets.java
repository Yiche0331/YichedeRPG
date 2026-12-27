package com.yichede.yichederrpg.network;

import com.yichede.yichederrpg.client.NetworkClientHandlers;
import com.yichede.yichederrpg.network.packet.CombatVisualBatchPacket;
import com.yichede.yichederrpg.network.packet.RpgEffectPacket;
import com.yichede.yichederrpg.network.packet.SkillVisualEffectPacket;
import com.yichede.yichederrpg.network.packet.SyncAccessoriesPacket;
import com.yichede.yichederrpg.network.packet.SyncAccessoryLightPacket;
import com.yichede.yichederrpg.network.packet.SyncElementWingFlightPacket;
import com.yichede.yichederrpg.network.packet.SyncPlayerAnimationPacket;
import com.yichede.yichederrpg.network.packet.SyncSwordFlightPacket;
import com.yichede.yichederrpg.network.packet.SyncVisibleBowChargePacket;
import com.yichede.yichederrpg.network.packet.SyncVisibleWeaponPacket;
import com.yichede.yichederrpg.network.packet.SyncWeaponAttackVisualPacket;
import com.yichede.yichederrpg.network.packet.VirtualBowUsePacket;
import com.yichede.yichederrpg.network.packet.VirtualKineticWeaponUsePacket;
import com.yichede.yichederrpg.network.packet.WeaponAttackVisualPacket;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import static com.yichede.yichederrpg.network.ModNetworking.clientHandler;

final class CombatPackets {
    private CombatPackets() {
    }

    static void registerVisuals(PayloadRegistrar registrar) {
        registrar.playToClient(SyncAccessoriesPacket.TYPE, SyncAccessoriesPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleSyncAccessories));
        registrar.playToClient(SyncAccessoryLightPacket.TYPE, SyncAccessoryLightPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleSyncAccessoryLight));
        registrar.playToClient(SyncVisibleWeaponPacket.TYPE, SyncVisibleWeaponPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleSyncVisibleWeapon));
        registrar.playToClient(SyncVisibleBowChargePacket.TYPE, SyncVisibleBowChargePacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleSyncVisibleBowCharge));
        registrar.playToClient(SyncSwordFlightPacket.TYPE, SyncSwordFlightPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleSyncSwordFlight));
        registrar.playToClient(SyncElementWingFlightPacket.TYPE, SyncElementWingFlightPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleSyncElementWingFlight));
        registrar.playToClient(SyncWeaponAttackVisualPacket.TYPE, SyncWeaponAttackVisualPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleSyncWeaponAttackVisual));
        registrar.playToClient(SyncPlayerAnimationPacket.TYPE, SyncPlayerAnimationPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleSyncPlayerAnimation));
        registrar.playToClient(SkillVisualEffectPacket.TYPE, SkillVisualEffectPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleSkillVisualEffect));
        registrar.playToClient(CombatVisualBatchPacket.TYPE, CombatVisualBatchPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleCombatVisuals));
        registrar.playToClient(RpgEffectPacket.TYPE, RpgEffectPacket.STREAM_CODEC,
                clientHandler(() -> NetworkClientHandlers::handleRpgEffect));
    }

    static void registerVirtualWeapons(PayloadRegistrar registrar) {
        registrar.playToServer(VirtualBowUsePacket.TYPE, VirtualBowUsePacket.STREAM_CODEC,
                VirtualBowUsePacket::handle);
        registrar.playToServer(VirtualKineticWeaponUsePacket.TYPE, VirtualKineticWeaponUsePacket.STREAM_CODEC,
                VirtualKineticWeaponUsePacket::handle);
    }

    static void registerAttack(PayloadRegistrar registrar) {
        registrar.playToServer(WeaponAttackVisualPacket.TYPE, WeaponAttackVisualPacket.STREAM_CODEC,
                WeaponAttackVisualPacket::handle);
    }
}
