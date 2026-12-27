package com.yichede.yichederrpg.network.packet.dungeon;

import com.yichede.yichederrpg.dungeon.client.DungeonTimerClientData;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncDungeonTimerPacket(
        boolean active,
        String dungeonTypeId,
        int remainingSeconds,
        int totalSeconds,
        String objective
) implements CustomPacketPayload {
    public SyncDungeonTimerPacket(boolean active, String type, int remaining, int total) { this(active, type, remaining, total, ""); }
    public static final Type<SyncDungeonTimerPacket> TYPE = new Type<>(ModNetworking.id("sync_dungeon_timer"));

    public static final StreamCodec<ByteBuf, SyncDungeonTimerPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SyncDungeonTimerPacket decode(ByteBuf buffer) {
            return new SyncDungeonTimerPacket(
                    ByteBufCodecs.BOOL.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer)
            );
        }

        @Override
        public void encode(ByteBuf buffer, SyncDungeonTimerPacket packet) {
            ByteBufCodecs.BOOL.encode(buffer, packet.active());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.dungeonTypeId());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.remainingSeconds());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.totalSeconds());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.objective());
        }
    };

    public static SyncDungeonTimerPacket inactive() {
        return new SyncDungeonTimerPacket(false, "", 0, 1);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncDungeonTimerPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> DungeonTimerClientData.update(
                packet.active(),
                packet.dungeonTypeId(),
                packet.remainingSeconds(),
                packet.totalSeconds(), packet.objective()
        ));
    }
}
