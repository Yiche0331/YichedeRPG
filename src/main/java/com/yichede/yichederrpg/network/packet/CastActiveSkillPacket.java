package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.quest.TutorialQuestManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CastActiveSkillPacket(int slot) implements CustomPacketPayload {

    public static final Type<CastActiveSkillPacket> TYPE = new Type<>(ModNetworking.id("cast_active_skill"));

    public static final StreamCodec<ByteBuf, CastActiveSkillPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            CastActiveSkillPacket::slot,
            CastActiveSkillPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CastActiveSkillPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            RPGSystemAPI.getSkillAPI().ifPresent(skillAPI -> {
                var result = skillAPI.castEquippedActiveSkill(player, packet.slot);
                if (!result.isSuccess() && result.message() != null) {
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, result.message(), true);
                } else if (result.isSuccess() && result.message() != null) {
                    TutorialQuestManager.recordSkillCast(player);
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, result.message(), true);
                } else if (result.isSuccess()) {
                    TutorialQuestManager.recordSkillCast(player);
                }
            });
        });
    }
}
