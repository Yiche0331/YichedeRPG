package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public record OpenHubServiceUnsealScreenPacket(
        boolean sealed,
        int progress,
        int required,
        long remainingSeconds,
        long nextDropSeconds,
        String status,
        boolean canSubmit,
        List<Entry> entries
) implements CustomPacketPayload {
    public static final Type<OpenHubServiceUnsealScreenPacket> TYPE =
            new Type<>(ModNetworking.id("open_hub_service_unseal_screen"));

    public static final StreamCodec<ByteBuf, OpenHubServiceUnsealScreenPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public OpenHubServiceUnsealScreenPacket decode(ByteBuf buffer) {
            boolean sealed = ByteBufCodecs.BOOL.decode(buffer);
            int progress = ByteBufCodecs.VAR_INT.decode(buffer);
            int required = ByteBufCodecs.VAR_INT.decode(buffer);
            long remainingSeconds = buffer.readLong();
            long nextDropSeconds = buffer.readLong();
            String status = ByteBufCodecs.STRING_UTF8.decode(buffer);
            boolean canSubmit = ByteBufCodecs.BOOL.decode(buffer);
            int size = ByteBufCodecs.VAR_INT.decode(buffer);
            List<Entry> entries = new ArrayList<>(Math.max(0, size));
            for (int i = 0; i < size; i++) {
                entries.add(new Entry(
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                        ByteBufCodecs.VAR_INT.decode(buffer),
                        ByteBufCodecs.VAR_INT.decode(buffer)
                ));
            }
            return new OpenHubServiceUnsealScreenPacket(sealed, progress, required, remainingSeconds, nextDropSeconds,
                    status, canSubmit, entries);
        }

        @Override
        public void encode(ByteBuf buffer, OpenHubServiceUnsealScreenPacket packet) {
            ByteBufCodecs.BOOL.encode(buffer, packet.sealed());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.progress());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.required());
            buffer.writeLong(packet.remainingSeconds());
            buffer.writeLong(packet.nextDropSeconds());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.status());
            ByteBufCodecs.BOOL.encode(buffer, packet.canSubmit());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.entries().size());
            for (Entry entry : packet.entries()) {
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.id());
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.label());
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.hint());
                ByteBufCodecs.VAR_INT.encode(buffer, entry.points());
                ByteBufCodecs.VAR_INT.encode(buffer, entry.owned());
            }
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static OpenHubServiceUnsealScreenPacket from(Snapshot snapshot) {
        return new OpenHubServiceUnsealScreenPacket(
                snapshot.sealed(),
                snapshot.progress(),
                snapshot.required(),
                snapshot.remainingSeconds(),
                snapshot.nextDropSeconds(),
                snapshot.status(),
                snapshot.canSubmit(),
                List.copyOf(snapshot.entries())
        );
    }

    public record Entry(String id, String label, String hint, int points, int owned) {
    }

    public record Snapshot(
            boolean sealed,
            int progress,
            int required,
            long remainingSeconds,
            long nextDropSeconds,
            String status,
            boolean canSubmit,
            List<Entry> entries
    ) {
    }
}
