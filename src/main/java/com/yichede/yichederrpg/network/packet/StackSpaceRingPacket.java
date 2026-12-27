package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.accessory.SpaceRingInventory;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record StackSpaceRingPacket() implements CustomPacketPayload {
    public static final Type<StackSpaceRingPacket> TYPE = new Type<>(ModNetworking.id("stack_space_ring"));

    public static final StreamCodec<ByteBuf, StackSpaceRingPacket> STREAM_CODEC =
            StreamCodec.unit(new StackSpaceRingPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StackSpaceRingPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SpaceRingInventory.stackActiveRingIntoOpenMenu(player);
            }
        });
    }
}
