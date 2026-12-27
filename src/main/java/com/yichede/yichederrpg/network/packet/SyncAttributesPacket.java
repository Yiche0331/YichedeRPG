package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.attribute.client.AttributeClientData;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;

@SuppressWarnings("null")
public record SyncAttributesPacket(
    Map<String, Double> attributes,
    Map<String, Double> baseAttributes,
    int availablePoints,
    String playerClassId
) implements CustomPacketPayload {

    public static final Type<SyncAttributesPacket> TYPE = new Type<>(ModNetworking.id("sync_attributes"));

    public static final StreamCodec<ByteBuf, SyncAttributesPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.DOUBLE),
            SyncAttributesPacket::attributes,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.DOUBLE),
            SyncAttributesPacket::baseAttributes,
            ByteBufCodecs.INT,
            SyncAttributesPacket::availablePoints,
            ByteBufCodecs.STRING_UTF8,
            SyncAttributesPacket::playerClassId,
            SyncAttributesPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncAttributesPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            AttributeClientData.update(packet.attributes, packet.baseAttributes, packet.availablePoints, packet.playerClassId);
        });
    }
}








