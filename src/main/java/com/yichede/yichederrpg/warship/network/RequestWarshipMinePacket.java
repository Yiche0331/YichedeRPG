package com.yichede.yichederrpg.warship.network;

import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import com.yichede.yichederrpg.warship.WarshipMiningService;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RequestWarshipMinePacket(int entityId, BlockPos localPos) implements CustomPacketPayload {
    public static final Type<RequestWarshipMinePacket> TYPE =
            new Type<>(WarshipNetworking.id("request_warship_mine"));
    public static final StreamCodec<ByteBuf, RequestWarshipMinePacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public RequestWarshipMinePacket decode(ByteBuf buffer) {
            return new RequestWarshipMinePacket(
                    ByteBufCodecs.VAR_INT.decode(buffer), BlockPos.STREAM_CODEC.decode(buffer));
        }

        @Override
        public void encode(ByteBuf buffer, RequestWarshipMinePacket packet) {
            ByteBufCodecs.VAR_INT.encode(buffer, packet.entityId());
            BlockPos.STREAM_CODEC.encode(buffer, packet.localPos());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RequestWarshipMinePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.level().getEntity(packet.entityId()) instanceof SpiritWarshipEntity ship) {
                WarshipMiningService.continueMining(player, ship, packet.localPos());
            }
        });
    }
}
