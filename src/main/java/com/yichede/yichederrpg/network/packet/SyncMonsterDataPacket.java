package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.monster.client.MonsterClientData;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@SuppressWarnings("null")
public record SyncMonsterDataPacket(
        int entityId,
        int rarityIndex,
        int level
) implements CustomPacketPayload {

    public static final Type<SyncMonsterDataPacket> TYPE = new Type<>(ModNetworking.id("sync_monster_data"));

    public static final StreamCodec<ByteBuf, SyncMonsterDataPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, SyncMonsterDataPacket::entityId,
            ByteBufCodecs.INT, SyncMonsterDataPacket::rarityIndex,
            ByteBufCodecs.INT, SyncMonsterDataPacket::level,
            SyncMonsterDataPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncMonsterDataPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            MonsterClientData.update(packet.entityId(), packet.rarityIndex(), packet.level());
            if (YiCheDeRPG.LOGGER.isTraceEnabled()) {
                YiCheDeRPG.LOGGER.trace("收到怪物同步封包: entityId={} rarityIndex={} level={}",
                        packet.entityId(), packet.rarityIndex(), packet.level());
            }
        });
    }
}







