package com.yichede.yichederrpg.firearm.network;

import com.yichede.yichederrpg.firearm.FirearmUseHandler;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FirearmAimPacket(boolean aiming) implements CustomPacketPayload {
    public static final Type<FirearmAimPacket> TYPE = new Type<>(ModNetworking.id("firearm_aim"));

    public static final StreamCodec<ByteBuf, FirearmAimPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL,
            FirearmAimPacket::aiming,
            FirearmAimPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FirearmAimPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                FirearmUseHandler.setAiming(player, packet.aiming());
            }
        });
    }
}
