package com.yichede.yichederrpg.firearm.network;

import com.yichede.yichederrpg.firearm.FirearmUseHandler;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FirearmReloadPacket() implements CustomPacketPayload {
    public static final Type<FirearmReloadPacket> TYPE = new Type<>(ModNetworking.id("firearm_reload"));
    public static final StreamCodec<ByteBuf, FirearmReloadPacket> STREAM_CODEC = StreamCodec.unit(new FirearmReloadPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FirearmReloadPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                FirearmUseHandler.reload(player);
            }
        });
    }
}
