package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.nest.client.NestClientData;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncNestEventPacket(
        boolean active,
        String title,
        String objective,
        String line1,
        String line2,
        float progress
) implements CustomPacketPayload {
    public static final Type<SyncNestEventPacket> TYPE = new Type<>(ModNetworking.id("sync_nest_event"));

    public static final StreamCodec<ByteBuf, SyncNestEventPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SyncNestEventPacket decode(ByteBuf buffer) {
            boolean active = ByteBufCodecs.BOOL.decode(buffer);
            String title = ByteBufCodecs.STRING_UTF8.decode(buffer);
            String objective = ByteBufCodecs.STRING_UTF8.decode(buffer);
            String line1 = ByteBufCodecs.STRING_UTF8.decode(buffer);
            String line2 = ByteBufCodecs.STRING_UTF8.decode(buffer);
            float progress = buffer.readFloat();
            return new SyncNestEventPacket(active, title, objective, line1, line2, progress);
        }

        @Override
        public void encode(ByteBuf buffer, SyncNestEventPacket packet) {
            ByteBufCodecs.BOOL.encode(buffer, packet.active());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.title());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.objective());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.line1());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.line2());
            buffer.writeFloat(packet.progress());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static SyncNestEventPacket inactive() {
        return new SyncNestEventPacket(false, "", "", "", "", 0.0F);
    }

    public static SyncNestEventPacket active(String title, String objective, String line1, String line2, float progress) {
        return new SyncNestEventPacket(true, title, objective, line1, line2, progress);
    }

    public static void handle(SyncNestEventPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> NestClientData.update(
                packet.active(),
                packet.title(),
                packet.objective(),
                packet.line1(),
                packet.line2(),
                packet.progress()
        ));
    }
}
