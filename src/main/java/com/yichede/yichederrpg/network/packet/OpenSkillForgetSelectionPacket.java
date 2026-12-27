package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenSkillForgetSelectionPacket() implements CustomPacketPayload {
    public static final Type<OpenSkillForgetSelectionPacket> TYPE = new Type<>(ModNetworking.id("open_skill_forget_selection"));
    public static final StreamCodec<ByteBuf, OpenSkillForgetSelectionPacket> STREAM_CODEC =
            StreamCodec.unit(new OpenSkillForgetSelectionPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
