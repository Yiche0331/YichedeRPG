package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.item.SkillPageExchange;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ExchangeSkillPagePacket(String instructorClassId, String skillId) implements CustomPacketPayload {
    public static final Type<ExchangeSkillPagePacket> TYPE = new Type<>(ModNetworking.id("exchange_skill_page"));

    public static final StreamCodec<ByteBuf, ExchangeSkillPagePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ExchangeSkillPagePacket::instructorClassId,
            ByteBufCodecs.STRING_UTF8, ExchangeSkillPagePacket::skillId,
            ExchangeSkillPagePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ExchangeSkillPagePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SkillPageExchange.exchange(player, PlayerClass.fromId(packet.instructorClassId()), packet.skillId());
            }
        });
    }
}
