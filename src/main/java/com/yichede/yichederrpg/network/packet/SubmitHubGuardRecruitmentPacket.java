package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.hubraid.HubRaidGuardRecruitmentManager;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SubmitHubGuardRecruitmentPacket(int roleId) implements CustomPacketPayload {
    public static final Type<SubmitHubGuardRecruitmentPacket> TYPE =
            new Type<>(ModNetworking.id("submit_hub_guard_recruitment"));
    public static final StreamCodec<ByteBuf, SubmitHubGuardRecruitmentPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            SubmitHubGuardRecruitmentPacket::roleId,
            SubmitHubGuardRecruitmentPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SubmitHubGuardRecruitmentPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                HubRaidGuardRecruitmentManager.submitFromPlayer(player, packet.roleId());
            }
        });
    }
}
