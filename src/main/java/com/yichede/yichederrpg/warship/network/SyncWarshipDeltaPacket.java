package com.yichede.yichederrpg.warship.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public record SyncWarshipDeltaPacket(
        int entityId,
        int baseRevision,
        int revision,
        int width,
        int height,
        int depth,
        List<Change> changes
) implements CustomPacketPayload {
    private static final int MAX_CHANGES = 65_536;
    public static final Type<SyncWarshipDeltaPacket> TYPE =
            new Type<>(WarshipNetworking.id("sync_warship_delta"));

    public static final StreamCodec<ByteBuf, SyncWarshipDeltaPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SyncWarshipDeltaPacket decode(ByteBuf buffer) {
            int entityId = ByteBufCodecs.VAR_INT.decode(buffer);
            int baseRevision = ByteBufCodecs.VAR_INT.decode(buffer);
            int revision = ByteBufCodecs.VAR_INT.decode(buffer);
            int width = ByteBufCodecs.VAR_INT.decode(buffer);
            int height = ByteBufCodecs.VAR_INT.decode(buffer);
            int depth = ByteBufCodecs.VAR_INT.decode(buffer);
            int count = ByteBufCodecs.VAR_INT.decode(buffer);
            if (count < 0 || count > MAX_CHANGES) {
                throw new IllegalArgumentException("Invalid warship delta size: " + count);
            }
            List<Change> changes = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                int x = ByteBufCodecs.VAR_INT.decode(buffer);
                int y = ByteBufCodecs.VAR_INT.decode(buffer);
                int z = ByteBufCodecs.VAR_INT.decode(buffer);
                boolean removed = buffer.readBoolean();
                int stateId = removed ? 0 : ByteBufCodecs.VAR_INT.decode(buffer);
                changes.add(new Change(x, y, z, removed, stateId));
            }
            return new SyncWarshipDeltaPacket(entityId, baseRevision, revision,
                    width, height, depth, List.copyOf(changes));
        }

        @Override
        public void encode(ByteBuf buffer, SyncWarshipDeltaPacket packet) {
            ByteBufCodecs.VAR_INT.encode(buffer, packet.entityId());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.baseRevision());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.revision());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.width());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.height());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.depth());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.changes().size());
            for (Change change : packet.changes()) {
                ByteBufCodecs.VAR_INT.encode(buffer, change.x());
                ByteBufCodecs.VAR_INT.encode(buffer, change.y());
                ByteBufCodecs.VAR_INT.encode(buffer, change.z());
                buffer.writeBoolean(change.removed());
                if (!change.removed()) {
                    ByteBufCodecs.VAR_INT.encode(buffer, change.stateId());
                }
            }
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record Change(int x, int y, int z, boolean removed, int stateId) {
        public static Change remove(int x, int y, int z) {
            return new Change(x, y, z, true, 0);
        }

        public static Change upsert(int x, int y, int z, int stateId) {
            return new Change(x, y, z, false, stateId);
        }
    }
}
