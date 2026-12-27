package com.yichede.yichederrpg.firearm.network;

import com.yichede.yichederrpg.firearm.FirearmUseHandler;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FirearmShootPacket() implements CustomPacketPayload {
    public static final Type<FirearmShootPacket> TYPE = new Type<>(ModNetworking.id("firearm_shoot"));
    public static final StreamCodec<ByteBuf, FirearmShootPacket> STREAM_CODEC = StreamCodec.unit(new FirearmShootPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FirearmShootPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                FirearmUseHandler.shoot(player);
            }
        });
    }
}
