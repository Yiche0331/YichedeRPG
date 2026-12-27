package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.lottery.MaiLotteryManager;
import com.yichede.yichederrpg.menu.MaiLotteryMenu;
import com.yichede.yichederrpg.network.ModNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record SubmitMaiLotteryPacket(List<Integer> numbers) implements CustomPacketPayload {
    public static final Type<SubmitMaiLotteryPacket> TYPE = new Type<>(ModNetworking.id("submit_mai_lottery"));

    public static final StreamCodec<FriendlyByteBuf, SubmitMaiLotteryPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SubmitMaiLotteryPacket decode(FriendlyByteBuf buf) {
            int size = buf.readVarInt();
            List<Integer> numbers = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                numbers.add(buf.readVarInt());
            }
            return new SubmitMaiLotteryPacket(numbers);
        }

        @Override
        public void encode(FriendlyByteBuf buf, SubmitMaiLotteryPacket packet) {
            buf.writeVarInt(packet.numbers().size());
            for (int number : packet.numbers()) {
                buf.writeVarInt(number);
            }
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SubmitMaiLotteryPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof MaiLotteryMenu)) {
                return;
            }
            MaiLotteryManager.submit(player, packet.numbers());
        });
    }
}
