package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public record SyncVisibleWeaponPacket(UUID playerId, ItemStack weapon) implements CustomPacketPayload {
    public static final Type<SyncVisibleWeaponPacket> TYPE = new Type<>(ModNetworking.id("sync_visible_weapon"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncVisibleWeaponPacket> STREAM_CODEC =
            StreamCodec.composite(
                    UUIDUtil.STREAM_CODEC,
                    SyncVisibleWeaponPacket::playerId,
                    ItemStack.OPTIONAL_STREAM_CODEC,
                    SyncVisibleWeaponPacket::weapon,
                    SyncVisibleWeaponPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void syncTrackingAndSelf(ServerPlayer player) {
        RpgNetworkBridge.sendToTrackingAndSelf(player, packetFor(player));
    }

    public static void syncTo(ServerPlayer viewer, ServerPlayer target) {
        RpgNetworkBridge.sendToPlayer(viewer, packetFor(target));
    }

    public static void clearFor(ServerPlayer viewer, UUID targetId) {
        RpgNetworkBridge.sendToPlayer(viewer, new SyncVisibleWeaponPacket(targetId, ItemStack.EMPTY));
    }

    private static SyncVisibleWeaponPacket packetFor(ServerPlayer player) {
        return new SyncVisibleWeaponPacket(player.getUUID(), ItemStack.EMPTY);
    }
}
