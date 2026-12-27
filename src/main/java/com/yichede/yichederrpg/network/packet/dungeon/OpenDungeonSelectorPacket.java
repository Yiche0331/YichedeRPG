package com.yichede.yichederrpg.network.packet.dungeon;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record OpenDungeonSelectorPacket() implements CustomPacketPayload {
    public static final Type<OpenDungeonSelectorPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "open_dungeon_selector"));

    public static final StreamCodec<FriendlyByteBuf, OpenDungeonSelectorPacket> STREAM_CODEC = StreamCodec.unit(new OpenDungeonSelectorPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
