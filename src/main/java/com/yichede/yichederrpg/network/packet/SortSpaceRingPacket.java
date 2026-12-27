package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.accessory.SpaceRingInventory;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SortSpaceRingPacket() implements CustomPacketPayload {
    public static final Type<SortSpaceRingPacket> TYPE = new Type<>(ModNetworking.id("sort_space_ring"));

    public static final StreamCodec<ByteBuf, SortSpaceRingPacket> STREAM_CODEC =
            StreamCodec.unit(new SortSpaceRingPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SortSpaceRingPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SpaceRingInventory.sortActiveRing(player);
            }
        });
    }
}
