package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenSkillBookSelectionPacket() implements CustomPacketPayload {
    public static final Type<OpenSkillBookSelectionPacket> TYPE = new Type<>(ModNetworking.id("open_skill_book_selection"));
    public static final StreamCodec<ByteBuf, OpenSkillBookSelectionPacket> STREAM_CODEC =
            StreamCodec.unit(new OpenSkillBookSelectionPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
