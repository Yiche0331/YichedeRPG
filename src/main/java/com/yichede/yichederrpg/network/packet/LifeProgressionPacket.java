package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.progression.LifeProgressionClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record LifeProgressionPacket(int rank, long reserve, int trialTicks) implements CustomPacketPayload {
    public static final Type<LifeProgressionPacket> TYPE = new Type<>(ModNetworking.id("life_progression"));
    public static final StreamCodec<FriendlyByteBuf, LifeProgressionPacket> STREAM_CODEC = new StreamCodec<>() {
        public LifeProgressionPacket decode(FriendlyByteBuf b) { return new LifeProgressionPacket(b.readVarInt(), b.readVarLong(), b.readVarInt()); }
        public void encode(FriendlyByteBuf b, LifeProgressionPacket p) { b.writeVarInt(p.rank); b.writeVarLong(p.reserve); b.writeVarInt(p.trialTicks); }
    };
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(LifeProgressionPacket p, IPayloadContext context) {
        context.enqueueWork(() -> LifeProgressionClient.update(p.rank, p.reserve, p.trialTicks));
    }
}
