package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenHubGuardRecruitmentScreenPacket(
        boolean active,
        int roleId,
        String roleName,
        int rolePending,
        int totalPending,
        int ironOwned,
        int ironRequired,
        int breadOwned,
        int breadRequired,
        int powderOwned,
        int powderRequired,
        int weaponOwned,
        String weaponLabel,
        int experienceReward,
        boolean canSubmit,
        String pendingSummary
) implements CustomPacketPayload {
    public static final Type<OpenHubGuardRecruitmentScreenPacket> TYPE =
            new Type<>(ModNetworking.id("open_hub_guard_recruitment_screen"));

    public static final StreamCodec<ByteBuf, OpenHubGuardRecruitmentScreenPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public OpenHubGuardRecruitmentScreenPacket decode(ByteBuf buffer) {
            return new OpenHubGuardRecruitmentScreenPacket(
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer)
            );
        }

        @Override
        public void encode(ByteBuf buffer, OpenHubGuardRecruitmentScreenPacket packet) {
            ByteBufCodecs.BOOL.encode(buffer, packet.active());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.roleId());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.roleName());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.rolePending());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.totalPending());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.ironOwned());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.ironRequired());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.breadOwned());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.breadRequired());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.powderOwned());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.powderRequired());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.weaponOwned());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.weaponLabel());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.experienceReward());
            ByteBufCodecs.BOOL.encode(buffer, packet.canSubmit());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.pendingSummary());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static OpenHubGuardRecruitmentScreenPacket from(Snapshot snapshot) {
        return new OpenHubGuardRecruitmentScreenPacket(
                snapshot.active(), snapshot.roleId(), snapshot.roleName(), snapshot.rolePending(),
                snapshot.totalPending(), snapshot.ironOwned(), snapshot.ironRequired(), snapshot.breadOwned(),
                snapshot.breadRequired(), snapshot.powderOwned(), snapshot.powderRequired(), snapshot.weaponOwned(),
                snapshot.weaponLabel(), snapshot.experienceReward(), snapshot.canSubmit(), snapshot.pendingSummary()
        );
    }

    public record Snapshot(
            boolean active,
            int roleId,
            String roleName,
            int rolePending,
            int totalPending,
            int ironOwned,
            int ironRequired,
            int breadOwned,
            int breadRequired,
            int powderOwned,
            int powderRequired,
            int weaponOwned,
            String weaponLabel,
            int experienceReward,
            boolean canSubmit,
            String pendingSummary
    ) {
    }
}
