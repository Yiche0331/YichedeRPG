package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.skilltree.SkillTreeManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ResetSkillTreePacket() implements CustomPacketPayload {
    public static final Type<ResetSkillTreePacket> TYPE = new Type<>(ModNetworking.id("reset_skill_tree"));
    public static final StreamCodec<ByteBuf, ResetSkillTreePacket> STREAM_CODEC = StreamCodec.unit(new ResetSkillTreePacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ResetSkillTreePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SkillTreeManager.resetWithCost(player);
            }
        });
    }
}
