package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.hubraid.HubServiceUnsealManager;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SubmitHubServiceUnsealPacket() implements CustomPacketPayload {
    public static final Type<SubmitHubServiceUnsealPacket> TYPE =
            new Type<>(ModNetworking.id("submit_hub_service_unseal"));

    public static final StreamCodec<ByteBuf, SubmitHubServiceUnsealPacket> STREAM_CODEC =
            StreamCodec.unit(new SubmitHubServiceUnsealPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SubmitHubServiceUnsealPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                HubServiceUnsealManager.submitFromPlayer(player);
            }
        });
    }
}
