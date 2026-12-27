package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.equipment.BowDrawSpeedHelper;
import com.yichede.yichederrpg.equipment.VirtualBowHandler;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public record SyncVisibleBowChargePacket(UUID playerId, boolean charging, double drawSpeedBonus) implements CustomPacketPayload {
    public static final Type<SyncVisibleBowChargePacket> TYPE = new Type<>(ModNetworking.id("sync_visible_bow_charge"));

    public static final StreamCodec<ByteBuf, SyncVisibleBowChargePacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, SyncVisibleBowChargePacket::playerId,
            ByteBufCodecs.BOOL, SyncVisibleBowChargePacket::charging,
            ByteBufCodecs.DOUBLE, SyncVisibleBowChargePacket::drawSpeedBonus,
            SyncVisibleBowChargePacket::new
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

    public static void stopTrackingAndSelf(ServerPlayer player) {
        RpgNetworkBridge.sendToTrackingAndSelf(player, stopped(player.getUUID()));
    }

    public static void clearFor(ServerPlayer viewer, UUID targetId) {
        RpgNetworkBridge.sendToPlayer(viewer, stopped(targetId));
    }

    private static SyncVisibleBowChargePacket packetFor(ServerPlayer player) {
        boolean charging = VirtualBowHandler.isCharging(player);
        double bonus = charging ? BowDrawSpeedHelper.getTotalDrawSpeedBonusPercent(player) : 0.0D;
        return new SyncVisibleBowChargePacket(player.getUUID(), charging, bonus);
    }

    private static SyncVisibleBowChargePacket stopped(UUID playerId) {
        return new SyncVisibleBowChargePacket(playerId, false, 0.0D);
    }
}
