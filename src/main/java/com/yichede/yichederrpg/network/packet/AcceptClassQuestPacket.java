package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AcceptClassQuestPacket(String classId) implements CustomPacketPayload {
    public static final Type<AcceptClassQuestPacket> TYPE = new Type<>(ModNetworking.id("accept_class_quest"));

    public static final StreamCodec<ByteBuf, AcceptClassQuestPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, AcceptClassQuestPacket::classId,
            AcceptClassQuestPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AcceptClassQuestPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ClassQuestManager.acceptQuest(player, PlayerClass.fromId(packet.classId()));
            }
        });
    }
}
