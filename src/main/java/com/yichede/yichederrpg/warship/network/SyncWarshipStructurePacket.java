package com.yichede.yichederrpg.warship.network;

import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

public record SyncWarshipStructurePacket(
        int entityId,
        int revision,
        int width,
        int height,
        int depth,
        List<RenderBlock> blocks
) implements CustomPacketPayload {
    public SyncWarshipStructurePacket { blocks = List.copyOf(blocks); }
    public static final Type<SyncWarshipStructurePacket> TYPE =
            new Type<>(WarshipNetworking.id("sync_warship_structure"));

    private static final StreamCodec<ByteBuf, RenderBlock> BLOCK_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RenderBlock::x,
            ByteBufCodecs.VAR_INT, RenderBlock::y,
            ByteBufCodecs.VAR_INT, RenderBlock::z,
            ByteBufCodecs.VAR_INT, RenderBlock::stateId,
            RenderBlock::new
    );

    public static final StreamCodec<ByteBuf, SyncWarshipStructurePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SyncWarshipStructurePacket::entityId,
            ByteBufCodecs.VAR_INT, SyncWarshipStructurePacket::revision,
            ByteBufCodecs.VAR_INT, SyncWarshipStructurePacket::width,
            ByteBufCodecs.VAR_INT, SyncWarshipStructurePacket::height,
            ByteBufCodecs.VAR_INT, SyncWarshipStructurePacket::depth,
            BLOCK_CODEC.apply(ByteBufCodecs.collection(ArrayList::new)), SyncWarshipStructurePacket::blocks,
            SyncWarshipStructurePacket::new
    );

    public static SyncWarshipStructurePacket from(SpiritWarshipEntity entity) {
        return entity.structureSnapshot();
    }

    public static SyncWarshipStructurePacket capture(SpiritWarshipEntity entity) {
        List<RenderBlock> visible = entity.visibleBlocks().stream()
                .map(block -> new RenderBlock(block.localPos().getX(), block.localPos().getY(),
                        block.localPos().getZ(), Block.getId(block.state())))
                .toList();
        return new SyncWarshipStructurePacket(entity.getId(), entity.structureRevision(),
                entity.shipWidth(), entity.shipHeight(),
                entity.shipDepth(), List.copyOf(visible));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record RenderBlock(int x, int y, int z, int stateId) {
    }
}
