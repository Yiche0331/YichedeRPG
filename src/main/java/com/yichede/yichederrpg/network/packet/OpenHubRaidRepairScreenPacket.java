package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public record OpenHubRaidRepairScreenPacket(
        boolean active,
        boolean completed,
        boolean expired,
        int participantCount,
        int damagedBlocks,
        long closeSeconds,
        String status,
        boolean canSubmit,
        List<Entry> entries
) implements CustomPacketPayload {
    public static final Type<OpenHubRaidRepairScreenPacket> TYPE =
            new Type<>(ModNetworking.id("open_hub_raid_repair_screen"));

    public static final StreamCodec<ByteBuf, OpenHubRaidRepairScreenPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public OpenHubRaidRepairScreenPacket decode(ByteBuf buffer) {
            boolean active = ByteBufCodecs.BOOL.decode(buffer);
            boolean completed = ByteBufCodecs.BOOL.decode(buffer);
            boolean expired = ByteBufCodecs.BOOL.decode(buffer);
            int participantCount = ByteBufCodecs.VAR_INT.decode(buffer);
            int damagedBlocks = ByteBufCodecs.VAR_INT.decode(buffer);
            long closeSeconds = buffer.readLong();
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
            return new OpenHubRaidRepairScreenPacket(active, completed, expired, participantCount, damagedBlocks,
                    closeSeconds, status, canSubmit, entries);
        }

        @Override
        public void encode(ByteBuf buffer, OpenHubRaidRepairScreenPacket packet) {
            ByteBufCodecs.BOOL.encode(buffer, packet.active());
            ByteBufCodecs.BOOL.encode(buffer, packet.completed());
            ByteBufCodecs.BOOL.encode(buffer, packet.expired());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.participantCount());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.damagedBlocks());
            buffer.writeLong(packet.closeSeconds());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.status());
            ByteBufCodecs.BOOL.encode(buffer, packet.canSubmit());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.entries().size());
            for (Entry entry : packet.entries()) {
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.id());
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.label());
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.acceptedHint());
                ByteBufCodecs.VAR_INT.encode(buffer, entry.submitted());
                ByteBufCodecs.VAR_INT.encode(buffer, entry.required());
            }
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static OpenHubRaidRepairScreenPacket from(Snapshot snapshot) {
        return new OpenHubRaidRepairScreenPacket(
                snapshot.active(),
                snapshot.completed(),
                snapshot.expired(),
                snapshot.participantCount(),
                snapshot.damagedBlocks(),
                snapshot.closeSeconds(),
                snapshot.status(),
                snapshot.canSubmit(),
                List.copyOf(snapshot.entries())
        );
    }

    public record Entry(String id, String label, String acceptedHint, int submitted, int required) {
    }

    public record Snapshot(
            boolean active,
            boolean completed,
            boolean expired,
            int participantCount,
            int damagedBlocks,
            long closeSeconds,
            String status,
            boolean canSubmit,
            List<Entry> entries
    ) {
    }
}
