package com.yichede.yichederrpg.network.packet.quest;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record OpenQuestBoardPacket() implements CustomPacketPayload {
    
    public static final Type<OpenQuestBoardPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "open_quest_board"));
    
    public static final StreamCodec<FriendlyByteBuf, OpenQuestBoardPacket> STREAM_CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> {}, buffer -> new OpenQuestBoardPacket());
    
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
