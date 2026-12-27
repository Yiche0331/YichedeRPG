package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public record SyncNestRiftMarkersPacket(
        String dimensionId,
        List<Marker> markers
) implements CustomPacketPayload {
    public static final Type<SyncNestRiftMarkersPacket> TYPE = new Type<>(ModNetworking.id("sync_nest_rift_markers"));

    public static final StreamCodec<ByteBuf, SyncNestRiftMarkersPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SyncNestRiftMarkersPacket decode(ByteBuf buffer) {
            String dimensionId = ByteBufCodecs.STRING_UTF8.decode(buffer);
            int size = ByteBufCodecs.VAR_INT.decode(buffer);
            List<Marker> markers = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                String id = ByteBufCodecs.STRING_UTF8.decode(buffer);
                BlockPos pos = BlockPos.STREAM_CODEC.decode(buffer);
                int color = ByteBufCodecs.INT.decode(buffer);
                markers.add(new Marker(id, pos, color));
            }
            return new SyncNestRiftMarkersPacket(dimensionId, markers);
        }

        @Override
        public void encode(ByteBuf buffer, SyncNestRiftMarkersPacket packet) {
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.dimensionId());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.markers().size());
            for (Marker marker : packet.markers()) {
                ByteBufCodecs.STRING_UTF8.encode(buffer, marker.id());
                BlockPos.STREAM_CODEC.encode(buffer, marker.pos());
                ByteBufCodecs.INT.encode(buffer, marker.color());
            }
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record Marker(String id, BlockPos pos, int color) {
    }
}
