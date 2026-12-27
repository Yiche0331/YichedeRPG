package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public record OpenSpiritVeinRecordBookPacket(
        boolean originValid,
        double originX,
        double originZ,
        List<Entry> entries
) implements CustomPacketPayload {
    public static final Type<OpenSpiritVeinRecordBookPacket> TYPE = new Type<>(ModNetworking.id("open_spirit_vein_record_book"));

    public static final StreamCodec<ByteBuf, OpenSpiritVeinRecordBookPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public OpenSpiritVeinRecordBookPacket decode(ByteBuf buffer) {
            boolean originValid = ByteBufCodecs.BOOL.decode(buffer);
            double originX = ByteBufCodecs.DOUBLE.decode(buffer);
            double originZ = ByteBufCodecs.DOUBLE.decode(buffer);
            int size = ByteBufCodecs.VAR_INT.decode(buffer);
            List<Entry> entries = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                entries.add(new Entry(
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                        ByteBufCodecs.INT.decode(buffer),
                        ByteBufCodecs.VAR_INT.decode(buffer),
                        ByteBufCodecs.VAR_INT.decode(buffer),
                        ByteBufCodecs.VAR_INT.decode(buffer),
                        ByteBufCodecs.VAR_INT.decode(buffer),
                        ByteBufCodecs.VAR_INT.decode(buffer)
                ));
            }
            return new OpenSpiritVeinRecordBookPacket(originValid, originX, originZ, entries);
        }

        @Override
        public void encode(ByteBuf buffer, OpenSpiritVeinRecordBookPacket packet) {
            ByteBufCodecs.BOOL.encode(buffer, packet.originValid());
            ByteBufCodecs.DOUBLE.encode(buffer, packet.originX());
            ByteBufCodecs.DOUBLE.encode(buffer, packet.originZ());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.entries().size());
            for (Entry entry : packet.entries()) {
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.id());
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.tierId());
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.tierName());
                ByteBufCodecs.INT.encode(buffer, entry.color());
                ByteBufCodecs.VAR_INT.encode(buffer, entry.x());
                ByteBufCodecs.VAR_INT.encode(buffer, entry.y());
                ByteBufCodecs.VAR_INT.encode(buffer, entry.z());
                ByteBufCodecs.VAR_INT.encode(buffer, entry.auraPercent());
                ByteBufCodecs.VAR_INT.encode(buffer, entry.stability());
            }
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record Entry(String id, String tierId, String tierName, int color, int x, int y, int z, int auraPercent, int stability) {
    }
}
