package com.yichede.yichederrpg.warship.network;

import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RequestWarshipStructurePacket(int entityId) implements CustomPacketPayload {
    // Main-thread only; weak identities do not survive player reconnects, dimension copies or entity unloads.
    private static final java.util.Map<ServerPlayer, java.util.Map<SpiritWarshipEntity, Long>> LAST_SENT = new java.util.WeakHashMap<>();
    public static void clearSession() { LAST_SENT.clear(); }
    public static boolean due(long now, Long last) { return last == null || now < last || now-last >= 20; }
    public static final Type<RequestWarshipStructurePacket> TYPE =
            new Type<>(WarshipNetworking.id("request_warship_structure"));
    public static final StreamCodec<ByteBuf, RequestWarshipStructurePacket> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, RequestWarshipStructurePacket::entityId,
                    RequestWarshipStructurePacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RequestWarshipStructurePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.level().getEntity(packet.entityId()) instanceof SpiritWarshipEntity ship
                    && player.distanceToSqr(ship) <= 512.0D * 512.0D) {
                var sent = LAST_SENT.computeIfAbsent(player, ignored -> new java.util.WeakHashMap<>());
                long now = player.level().getGameTime();
                if (!due(now, sent.get(ship))) return;
                sent.put(ship, now);
                RpgNetworkBridge.sendToPlayer(player, SyncWarshipStructurePacket.from(ship));
            }
        });
    }
}
