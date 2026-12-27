package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.progression.LifeProgression;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RequestLifeBreakthroughPacket(int expectedRank) implements CustomPacketPayload {
    public static final Type<RequestLifeBreakthroughPacket> TYPE = new Type<>(ModNetworking.id("request_life_breakthrough"));
    public static final StreamCodec<FriendlyByteBuf, RequestLifeBreakthroughPacket> STREAM_CODEC = new StreamCodec<>() {
        public RequestLifeBreakthroughPacket decode(FriendlyByteBuf b) { return new RequestLifeBreakthroughPacket(b.readVarInt()); }
        public void encode(FriendlyByteBuf b, RequestLifeBreakthroughPacket p) { b.writeVarInt(p.expectedRank); }
    };
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(RequestLifeBreakthroughPacket p, IPayloadContext context) {
        context.enqueueWork(() -> { if (context.player() instanceof ServerPlayer player) LifeProgression.start(player, p.expectedRank); });
    }
}
