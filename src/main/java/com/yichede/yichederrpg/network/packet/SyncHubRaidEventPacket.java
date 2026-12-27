package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.hubraid.client.HubRaidClientData;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncHubRaidEventPacket(
        boolean active,
        String title,
        String objective,
        String line1,
        String line2,
        float progress,
        float crackProgress
) implements CustomPacketPayload {
    public static final Type<SyncHubRaidEventPacket> TYPE = new Type<>(ModNetworking.id("sync_hub_raid_event"));

    public static final StreamCodec<ByteBuf, SyncHubRaidEventPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SyncHubRaidEventPacket decode(ByteBuf buffer) {
            boolean active = ByteBufCodecs.BOOL.decode(buffer);
            String title = ByteBufCodecs.STRING_UTF8.decode(buffer);
            String objective = ByteBufCodecs.STRING_UTF8.decode(buffer);
            String line1 = ByteBufCodecs.STRING_UTF8.decode(buffer);
            String line2 = ByteBufCodecs.STRING_UTF8.decode(buffer);
            float progress = buffer.readFloat();
            float crackProgress = buffer.readFloat();
            return new SyncHubRaidEventPacket(active, title, objective, line1, line2, progress, crackProgress);
        }

        @Override
        public void encode(ByteBuf buffer, SyncHubRaidEventPacket packet) {
            ByteBufCodecs.BOOL.encode(buffer, packet.active());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.title());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.objective());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.line1());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.line2());
            buffer.writeFloat(packet.progress());
            buffer.writeFloat(packet.crackProgress());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static SyncHubRaidEventPacket inactive() {
        return new SyncHubRaidEventPacket(false, "", "", "", "", 0.0F, 0.0F);
    }

    public static SyncHubRaidEventPacket active(String title, String objective, String line1, String line2,
                                                float progress, float crackProgress) {
        return new SyncHubRaidEventPacket(true, title, objective, line1, line2, progress, crackProgress);
    }

    public static void handle(SyncHubRaidEventPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> HubRaidClientData.update(
                packet.active(),
                packet.title(),
                packet.objective(),
                packet.line1(),
                packet.line2(),
                packet.progress(),
                packet.crackProgress()
        ));
    }
}
