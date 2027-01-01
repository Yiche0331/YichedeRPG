package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Cosmetic only. Portal placement, collision and admission remain server-authoritative. */
public record SyncHubPortalPacket(BlockPos center, boolean axisZ, boolean mirror, boolean visible, boolean open)
        implements CustomPacketPayload {
    public static final int RANGE = 32;
    public static final Type<SyncHubPortalPacket> TYPE = new Type<>(ModNetworking.id("sync_hub_portal"));
    public static final StreamCodec<ByteBuf, SyncHubPortalPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override public SyncHubPortalPacket decode(ByteBuf buffer) {
            var center = BlockPos.of(buffer.readLong());
            int flags = buffer.readUnsignedByte();
            return new SyncHubPortalPacket(center, (flags & 1) != 0, (flags & 2) != 0,
                    (flags & 4) != 0, (flags & 8) != 0);
        }

        @Override public void encode(ByteBuf buffer, SyncHubPortalPacket packet) {
            buffer.writeLong(packet.center.asLong());
            buffer.writeByte((packet.axisZ ? 1 : 0) | (packet.mirror ? 2 : 0)
                    | (packet.visible ? 4 : 0) | (packet.open ? 8 : 0));
        }
    };

    public SyncHubPortalPacket {
        center = center.immutable();
    }

    @Override public Type<SyncHubPortalPacket> type() {
        return TYPE;
    }

    public long seed(long gameTime) {
        return center.asLong() ^ (axisZ ? 0x36C8F29BL : 0L) ^ (gameTime / 8L);
    }
}
