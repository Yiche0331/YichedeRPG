package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.lottery.MaiLotteryManager;
import com.yichede.yichederrpg.menu.MaiLotteryMenu;
import com.yichede.yichederrpg.network.ModNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ClaimMaiLotteryPacket(String ticketId, int action) implements CustomPacketPayload {
    public static final int ACTION_REDEEM = 0;
    public static final int ACTION_RECYCLE = 1;
    public static final Type<ClaimMaiLotteryPacket> TYPE = new Type<>(ModNetworking.id("claim_mai_lottery"));

    public static final StreamCodec<FriendlyByteBuf, ClaimMaiLotteryPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public ClaimMaiLotteryPacket decode(FriendlyByteBuf buf) {
            return new ClaimMaiLotteryPacket(buf.readUtf(), buf.readVarInt());
        }

        @Override
        public void encode(FriendlyByteBuf buf, ClaimMaiLotteryPacket packet) {
            buf.writeUtf(packet.ticketId());
            buf.writeVarInt(packet.action());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ClaimMaiLotteryPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof MaiLotteryMenu)) {
                return;
            }
            if (packet.action() == ACTION_REDEEM) {
                MaiLotteryManager.redeem(player, packet.ticketId());
            } else if (packet.action() == ACTION_RECYCLE) {
                MaiLotteryManager.recycle(player, packet.ticketId());
            }
        });
    }
}
