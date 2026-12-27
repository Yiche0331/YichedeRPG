package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.hubraid.HubRaidRepairManager;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SubmitHubRaidRepairPacket() implements CustomPacketPayload {
    public static final Type<SubmitHubRaidRepairPacket> TYPE =
            new Type<>(ModNetworking.id("submit_hub_raid_repair"));

    public static final StreamCodec<ByteBuf, SubmitHubRaidRepairPacket> STREAM_CODEC =
            StreamCodec.unit(new SubmitHubRaidRepairPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SubmitHubRaidRepairPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                HubRaidRepairManager.submitFromPlayer(player);
            }
        });
    }
}
