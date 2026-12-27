package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.item.ItemEntity;

import java.util.UUID;

public record SyncChaosDaoFruitMarkerPacket(
        UUID entityId,
        int entityNetworkId,
        String dimensionId,
        BlockPos pos,
        boolean active
) implements CustomPacketPayload {
    public static final Type<SyncChaosDaoFruitMarkerPacket> TYPE =
            new Type<>(ModNetworking.id("sync_chaos_dao_fruit_marker"));

    public static final StreamCodec<ByteBuf, SyncChaosDaoFruitMarkerPacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, SyncChaosDaoFruitMarkerPacket::entityId,
            ByteBufCodecs.VAR_INT, SyncChaosDaoFruitMarkerPacket::entityNetworkId,
            ByteBufCodecs.STRING_UTF8, SyncChaosDaoFruitMarkerPacket::dimensionId,
            BlockPos.STREAM_CODEC, SyncChaosDaoFruitMarkerPacket::pos,
            ByteBufCodecs.BOOL, SyncChaosDaoFruitMarkerPacket::active,
            SyncChaosDaoFruitMarkerPacket::new
    );

    public static SyncChaosDaoFruitMarkerPacket active(ItemEntity item) {
        return of(item, true);
    }

    public static SyncChaosDaoFruitMarkerPacket inactive(ItemEntity item) {
        return of(item, false);
    }

    private static SyncChaosDaoFruitMarkerPacket of(ItemEntity item, boolean active) {
        return new SyncChaosDaoFruitMarkerPacket(
                item.getUUID(),
                item.getId(),
                item.level().dimension().identifier().toString(),
                item.blockPosition(),
                active
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
