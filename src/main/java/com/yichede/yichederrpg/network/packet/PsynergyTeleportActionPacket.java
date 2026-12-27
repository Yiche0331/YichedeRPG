package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.teleport.PsynergyTeleportManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PsynergyTeleportActionPacket(BlockPos sourcePos, int action, String destinationKey) implements CustomPacketPayload {
    public static final int ACTION_CHARGE = 1;
    public static final int ACTION_REPAIR = 2;
    public static final int ACTION_TELEPORT = 3;
    public static final int ACTION_RENAME = 4;

    public static final Type<PsynergyTeleportActionPacket> TYPE =
            new Type<>(ModNetworking.id("psynergy_teleport_action"));

    public static final StreamCodec<ByteBuf, PsynergyTeleportActionPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public PsynergyTeleportActionPacket decode(ByteBuf buffer) {
            return new PsynergyTeleportActionPacket(
                    BlockPos.STREAM_CODEC.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer)
            );
        }

        @Override
        public void encode(ByteBuf buffer, PsynergyTeleportActionPacket packet) {
            BlockPos.STREAM_CODEC.encode(buffer, packet.sourcePos());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.action());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.destinationKey());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PsynergyTeleportActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            switch (packet.action()) {
                case ACTION_CHARGE -> PsynergyTeleportManager.charge(player, packet.sourcePos());
                case ACTION_REPAIR -> PsynergyTeleportManager.repair(player, packet.sourcePos());
                case ACTION_TELEPORT -> PsynergyTeleportManager.teleport(player, packet.sourcePos(), packet.destinationKey());
                case ACTION_RENAME -> PsynergyTeleportManager.rename(player, packet.sourcePos(), packet.destinationKey());
                default -> {
                }
            }
        });
    }
}
