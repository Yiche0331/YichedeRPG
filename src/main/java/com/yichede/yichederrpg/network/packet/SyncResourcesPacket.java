package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.resource.ResourceClientData;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@SuppressWarnings("null")
public record SyncResourcesPacket(
    double currentMana,
    double maxMana,
    double currentStamina,
    double maxStamina
) implements CustomPacketPayload {

    public static final Type<SyncResourcesPacket> TYPE = new Type<>(ModNetworking.id("sync_resources"));

    public static final StreamCodec<ByteBuf, SyncResourcesPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, SyncResourcesPacket::currentMana,
            ByteBufCodecs.DOUBLE, SyncResourcesPacket::maxMana,
            ByteBufCodecs.DOUBLE, SyncResourcesPacket::currentStamina,
            ByteBufCodecs.DOUBLE, SyncResourcesPacket::maxStamina,
            SyncResourcesPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncResourcesPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ResourceClientData.update(
                    packet.currentMana(),
                    packet.maxMana(),
                    packet.currentStamina(),
                    packet.maxStamina()
            );
        });
    }
}








