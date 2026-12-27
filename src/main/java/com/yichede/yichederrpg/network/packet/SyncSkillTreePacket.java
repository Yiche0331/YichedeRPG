package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.HashMap;
import java.util.Map;

public record SyncSkillTreePacket(
        Map<String, Integer> nodeRanks,
        int totalPoints,
        int spentPoints,
        String advancementStageId,
        int classLevel,
        boolean openScreen
) implements CustomPacketPayload {
    public static final Type<SyncSkillTreePacket> TYPE = new Type<>(ModNetworking.id("sync_skill_tree"));
    public static final StreamCodec<ByteBuf, SyncSkillTreePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.INT),
            SyncSkillTreePacket::nodeRanks,
            ByteBufCodecs.INT,
            SyncSkillTreePacket::totalPoints,
            ByteBufCodecs.INT,
            SyncSkillTreePacket::spentPoints,
            ByteBufCodecs.STRING_UTF8,
            SyncSkillTreePacket::advancementStageId,
            ByteBufCodecs.INT,
            SyncSkillTreePacket::classLevel,
            ByteBufCodecs.BOOL,
            SyncSkillTreePacket::openScreen,
            SyncSkillTreePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
