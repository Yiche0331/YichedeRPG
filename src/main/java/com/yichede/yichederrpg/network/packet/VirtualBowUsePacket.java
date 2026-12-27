package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.equipment.VirtualBowHandler;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record VirtualBowUsePacket(boolean charging) implements CustomPacketPayload {
    public static final Type<VirtualBowUsePacket> TYPE = new Type<>(ModNetworking.id("virtual_bow_use"));

    public static final StreamCodec<ByteBuf, VirtualBowUsePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL,
            VirtualBowUsePacket::charging,
            VirtualBowUsePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(VirtualBowUsePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (packet.charging()) {
                VirtualBowHandler.start(player);
            } else {
                VirtualBowHandler.release(player);
            }
        });
    }
}
