package com.yichede.yichederrpg.network.packet.quest;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.quest.TutorialQuestManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record TutorialQuestActionPacket(String action) implements CustomPacketPayload {
    public static final Type<TutorialQuestActionPacket> TYPE = new Type<>(ModNetworking.id("tutorial_quest_action"));

    public static final StreamCodec<ByteBuf, TutorialQuestActionPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            TutorialQuestActionPacket::action,
            TutorialQuestActionPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TutorialQuestActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                TutorialQuestManager.recordAction(player, packet.action());
            }
        });
    }
}
