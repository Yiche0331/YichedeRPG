package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public record OpenPsynergyTeleportScreenPacket(
        BlockPos sourcePos,
        String sourceKey,
        String sourceName,
        boolean broken,
        int energy,
        List<RepairEntry> repairEntries,
        List<Destination> destinations
) implements CustomPacketPayload {
    public static final Type<OpenPsynergyTeleportScreenPacket> TYPE =
            new Type<>(ModNetworking.id("open_psynergy_teleport_screen"));

    public static final StreamCodec<ByteBuf, OpenPsynergyTeleportScreenPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public OpenPsynergyTeleportScreenPacket decode(ByteBuf buffer) {
            BlockPos sourcePos = BlockPos.STREAM_CODEC.decode(buffer);
            String sourceKey = ByteBufCodecs.STRING_UTF8.decode(buffer);
            String sourceName = ByteBufCodecs.STRING_UTF8.decode(buffer);
            boolean broken = ByteBufCodecs.BOOL.decode(buffer);
            int energy = ByteBufCodecs.VAR_INT.decode(buffer);
            int repairSize = ByteBufCodecs.VAR_INT.decode(buffer);
            List<RepairEntry> repairEntries = new ArrayList<>(Math.max(0, repairSize));
            for (int i = 0; i < repairSize; i++) {
                repairEntries.add(new RepairEntry(
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                        ByteBufCodecs.VAR_INT.decode(buffer),
                        ByteBufCodecs.VAR_INT.decode(buffer)
                ));
            }
            int destinationSize = ByteBufCodecs.VAR_INT.decode(buffer);
            List<Destination> destinations = new ArrayList<>(Math.max(0, destinationSize));
            for (int i = 0; i < destinationSize; i++) {
                destinations.add(new Destination(
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                        ByteBufCodecs.STRING_UTF8.decode(buffer),
                        BlockPos.STREAM_CODEC.decode(buffer),
                        ByteBufCodecs.VAR_INT.decode(buffer),
                        ByteBufCodecs.BOOL.decode(buffer)
                ));
            }
            return new OpenPsynergyTeleportScreenPacket(sourcePos, sourceKey, sourceName, broken, energy, repairEntries, destinations);
        }

        @Override
        public void encode(ByteBuf buffer, OpenPsynergyTeleportScreenPacket packet) {
            BlockPos.STREAM_CODEC.encode(buffer, packet.sourcePos());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.sourceKey());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.sourceName());
            ByteBufCodecs.BOOL.encode(buffer, packet.broken());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.energy());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.repairEntries().size());
            for (RepairEntry entry : packet.repairEntries()) {
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.id());
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.label());
                ByteBufCodecs.VAR_INT.encode(buffer, entry.owned());
                ByteBufCodecs.VAR_INT.encode(buffer, entry.required());
            }
            ByteBufCodecs.VAR_INT.encode(buffer, packet.destinations().size());
            for (Destination destination : packet.destinations()) {
                ByteBufCodecs.STRING_UTF8.encode(buffer, destination.key());
                ByteBufCodecs.STRING_UTF8.encode(buffer, destination.name());
                ByteBufCodecs.STRING_UTF8.encode(buffer, destination.dimensionId());
                BlockPos.STREAM_CODEC.encode(buffer, destination.pos());
                ByteBufCodecs.VAR_INT.encode(buffer, destination.cost());
                ByteBufCodecs.BOOL.encode(buffer, destination.sameDimension());
            }
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record RepairEntry(String id, String label, int owned, int required) {
    }

    public record Destination(String key, String name, String dimensionId, BlockPos pos, int cost, boolean sameDimension) {
    }
}
