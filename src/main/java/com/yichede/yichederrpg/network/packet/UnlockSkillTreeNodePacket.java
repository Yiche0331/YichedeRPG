package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.skilltree.SkillTreeManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record UnlockSkillTreeNodePacket(String nodeId) implements CustomPacketPayload {
    public static final Type<UnlockSkillTreeNodePacket> TYPE = new Type<>(ModNetworking.id("unlock_skill_tree_node"));
    public static final StreamCodec<ByteBuf, UnlockSkillTreeNodePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, UnlockSkillTreeNodePacket::nodeId,
            UnlockSkillTreeNodePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UnlockSkillTreeNodePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SkillTreeManager.unlockNode(player, packet.nodeId());
            }
        });
    }
}
