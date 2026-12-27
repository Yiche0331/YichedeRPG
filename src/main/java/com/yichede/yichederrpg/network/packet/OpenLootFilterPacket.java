package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.loot.LootFilterSettings;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenLootFilterPacket(
        boolean enabled,
        int minRarity,
        boolean keepMaterials,
        boolean keepTickets,
        boolean keepSkillItems,
        boolean keepFormulas
) implements CustomPacketPayload {
    public static final Type<OpenLootFilterPacket> TYPE = new Type<>(ModNetworking.id("open_loot_filter"));

    public static final StreamCodec<ByteBuf, OpenLootFilterPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL,
            OpenLootFilterPacket::enabled,
            ByteBufCodecs.VAR_INT,
            OpenLootFilterPacket::minRarity,
            ByteBufCodecs.BOOL,
            OpenLootFilterPacket::keepMaterials,
            ByteBufCodecs.BOOL,
            OpenLootFilterPacket::keepTickets,
            ByteBufCodecs.BOOL,
            OpenLootFilterPacket::keepSkillItems,
            ByteBufCodecs.BOOL,
            OpenLootFilterPacket::keepFormulas,
            OpenLootFilterPacket::new
    );

    public static OpenLootFilterPacket from(LootFilterSettings settings) {
        LootFilterSettings normalized = settings.normalize();
        return new OpenLootFilterPacket(
                normalized.enabled(),
                normalized.minRarity(),
                normalized.keepMaterials(),
                normalized.keepTickets(),
                normalized.keepSkillItems(),
                normalized.keepFormulas()
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
