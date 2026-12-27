package com.yichede.yichederrpg.warship.network;

import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import com.yichede.yichederrpg.warship.WarshipWeaponMountEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RequestWarshipWeaponControlPacket(
        float yaw,
        float pitch,
        boolean fire,
        boolean lock
) implements CustomPacketPayload {
    public static final Type<RequestWarshipWeaponControlPacket> TYPE =
            new Type<>(WarshipNetworking.id("request_warship_weapon_control"));
    public static final StreamCodec<ByteBuf, RequestWarshipWeaponControlPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.FLOAT, RequestWarshipWeaponControlPacket::yaw,
                    ByteBufCodecs.FLOAT, RequestWarshipWeaponControlPacket::pitch,
                    ByteBufCodecs.BOOL, RequestWarshipWeaponControlPacket::fire,
                    ByteBufCodecs.BOOL, RequestWarshipWeaponControlPacket::lock,
                    RequestWarshipWeaponControlPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RequestWarshipWeaponControlPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (player.getVehicle() instanceof WarshipWeaponMountEntity mount) {
                mount.updateControl(player, packet.yaw(), packet.pitch(), packet.fire(), packet.lock());
            } else if (player.getVehicle() instanceof SpiritWarshipEntity ship) {
                if (packet.lock()) ship.toggleNavigation(player);
                else if (packet.fire()) ship.fireRailgun(player, packet.pitch());
            }
        });
    }
}
